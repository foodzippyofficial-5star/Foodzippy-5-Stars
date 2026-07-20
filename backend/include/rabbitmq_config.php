<?php
/**
 * RabbitMQ connection wrapper — foodzippy.
 *
 * Every function here fails gracefully: if the broker is unreachable, callers
 * get `false`/`null` back and an error_log entry — they NEVER throw, so a
 * dead queue can never break an existing API's response to the app.
 */

require_once __DIR__ . '/../vendor/autoload.php';

use PhpAmqpLib\Connection\AMQPStreamConnection;
use PhpAmqpLib\Message\AMQPMessage;

// ── Connection settings ─────────────────────────────────────────────────────
// Local RabbitMQ broker (Windows/XAMPP dev box). Move these to env vars /
// tbl_setting before deploying to a shared/production server.
if (!defined('RABBITMQ_HOST')) {
    define('RABBITMQ_HOST', '127.0.0.1');
    define('RABBITMQ_PORT', 5672);
    define('RABBITMQ_USER', 'guest');
    define('RABBITMQ_PASS', 'guest');
    define('RABBITMQ_VHOST', '/');
    define('RABBITMQ_CONNECT_TIMEOUT', 2);   // seconds — fail fast, never hang the API
    define('RABBITMQ_READ_WRITE_TIMEOUT', 3);
}

/**
 * Open a fresh connection + channel. Returns null (and logs) on any failure —
 * never throws, so a caller can just check for null and move on.
 *
 * @return array{0: AMQPStreamConnection, 1: \PhpAmqpLib\Channel\AMQPChannel}|null
 */
if (!function_exists('rabbitmq_get_channel')) {
    function rabbitmq_get_channel()
    {
        // php-amqplib v2.x's AMQPStreamConnection constructor triggers
        // E_DEPRECATED notices on PHP 8.x (optional-before-required parameter
        // ordering in the library itself). Callers with display_errors on
        // would otherwise get these warnings leaked straight into their JSON
        // response body, corrupting it. Suppress just for this instantiation.
        $previousErrorReporting = error_reporting();
        error_reporting($previousErrorReporting & ~E_DEPRECATED);

        try {
            $connection = new AMQPStreamConnection(
                RABBITMQ_HOST,
                RABBITMQ_PORT,
                RABBITMQ_USER,
                RABBITMQ_PASS,
                RABBITMQ_VHOST,
                false,                          // insist
                'AMQPLAIN',                      // login method
                null,                             // login response
                'en_US',                          // locale
                RABBITMQ_CONNECT_TIMEOUT,
                RABBITMQ_READ_WRITE_TIMEOUT,
                null,                            // context
                false,                           // keepalive
                0                                // heartbeat — off; connection is short-lived (connect-publish-close)
            );
            $channel = $connection->channel();
            return [$connection, $channel];
        } catch (\Throwable $e) {
            rabbitmq_log('CONNECTION_FAILED', '', $e->getMessage());
            return null;
        } finally {
            error_reporting($previousErrorReporting);
        }
    }
}

/**
 * Declare a queue plus its matching dead-letter queue/exchange, idempotently.
 * Safe to call on every publish/consume — RabbitMQ no-ops if already declared
 * with the same arguments.
 */
if (!function_exists('rabbitmq_declare_queue_with_dlx')) {
    function rabbitmq_declare_queue_with_dlx($channel, $queueName)
    {
        $dlxExchange = $queueName . '.dlx';
        $dlqName     = $queueName . '.dlq';

        // Dead-letter exchange + queue (where messages land after max retries)
        $channel->exchange_declare($dlxExchange, 'fanout', false, true, false);
        $channel->queue_declare($dlqName, false, true, false, false);
        $channel->queue_bind($dlqName, $dlxExchange);

        // Main queue, routes rejected/expired messages to the DLX above
        $channel->queue_declare(
            $queueName,
            false,
            true,   // durable
            false,
            false,
            false,
            new \PhpAmqpLib\Wire\AMQPTable([
                'x-dead-letter-exchange' => $dlxExchange,
            ])
        );
    }
}

/**
 * Publish a message to a queue. This is the producer entry point every
 * existing API should call — it NEVER throws and NEVER blocks the caller's
 * response on a broker problem.
 *
 * @param string $queueName e.g. 'foodzippy.order.notifications'
 * @param array  $payload   any JSON-serializable array
 * @return bool  true if published, false if the broker was unreachable
 *               (caller should treat false as "non-critical, continue anyway")
 */
if (!function_exists('rabbitmq_publish')) {
    function rabbitmq_publish($queueName, array $payload)
    {
        $pair = rabbitmq_get_channel();
        if ($pair === null) {
            rabbitmq_log('PUBLISH_SKIPPED_NO_CONNECTION', $queueName, json_encode(rabbitmq_redact_payload($payload)));
            return false;
        }
        [$connection, $channel] = $pair;

        try {
            rabbitmq_declare_queue_with_dlx($channel, $queueName);

            // Full, unredacted payload is what actually gets sent to RabbitMQ.
            $body = json_encode($payload);
            $message = new AMQPMessage($body, [
                'content_type'  => 'application/json',
                'delivery_mode' => AMQPMessage::DELIVERY_MODE_PERSISTENT,
                'timestamp'     => time(),
            ]);

            $channel->basic_publish($message, '', $queueName);
            // Only the redacted version is written to the log.
            rabbitmq_log('PUBLISHED', $queueName, json_encode(rabbitmq_redact_payload($payload)));
            return true;
        } catch (\Throwable $e) {
            rabbitmq_log('PUBLISH_FAILED', $queueName, $e->getMessage());
            return false;
        } finally {
            try { $channel->close(); } catch (\Throwable $e) {}
            try { $connection->close(); } catch (\Throwable $e) {}
        }
    }
}

/**
 * Generic consumer runner shared by every worker script in workers/. Handles
 * connect, queue+DLX declare, retry-count tracking, and ack/nack — a worker
 * file just supplies the queue name and a handler closure that does the real
 * work and throws on failure. Compatible with php-amqplib v2.x (no
 * is_consuming()/ack()/nack() message-object sugar — those are v3.x-only).
 *
 * @param string   $queueName
 * @param callable $handler    function(array $payload): void — throw to signal failure
 * @param int      $maxRetries
 */
if (!function_exists('rabbitmq_consume')) {
    function rabbitmq_consume($queueName, callable $handler, $maxRetries = 3)
    {
        $pair = rabbitmq_get_channel();
        if ($pair === null) {
            fwrite(STDERR, "[{$queueName}] Could not connect to RabbitMQ. Exiting.\n");
            exit(1);
        }
        [$connection, $channel] = $pair;

        rabbitmq_declare_queue_with_dlx($channel, $queueName);
        $channel->basic_qos(null, 1, null); // one message at a time per worker

        echo "[{$queueName}] Waiting for messages...\n";

        $callback = function ($msg) use ($handler, $queueName, $maxRetries) {
            $payload = json_decode($msg->getBody(), true);
            $msgChannel = $msg->delivery_info['channel'];
            $deliveryTag = $msg->delivery_info['delivery_tag'];

            $retryCount = 0;
            if ($msg->has('application_headers')) {
                $headersArr = $msg->get('application_headers')->getNativeData();
                $retryCount = intval($headersArr['x-retry-count'] ?? 0);
            }

            try {
                rabbitmq_log('CONSUME_START', $queueName, json_encode(rabbitmq_redact_payload($payload)));
                $handler($payload);
                rabbitmq_log('CONSUME_SUCCESS', $queueName, '');
                $msgChannel->basic_ack($deliveryTag);
            } catch (\Throwable $e) {
                rabbitmq_log('CONSUME_FAILED', $queueName, $e->getMessage() . " (retry {$retryCount})");

                if ($retryCount >= $maxRetries) {
                    $msgChannel->basic_reject($deliveryTag, false); // -> DLQ
                    rabbitmq_log('MOVED_TO_DLQ', $queueName, $e->getMessage());
                } else {
                    $newHeaders = new \PhpAmqpLib\Wire\AMQPTable(['x-retry-count' => $retryCount + 1]);
                    $retryMsg = new AMQPMessage($msg->getBody(), [
                        'content_type'  => 'application/json',
                        'delivery_mode' => AMQPMessage::DELIVERY_MODE_PERSISTENT,
                        'application_headers' => $newHeaders,
                    ]);
                    $msgChannel->basic_publish($retryMsg, '', $queueName);
                    $msgChannel->basic_ack($deliveryTag);
                }
            }
        };

        $channel->basic_consume($queueName, '', false, false, false, false, $callback);

        while (count($channel->callbacks)) {
            $channel->wait();
        }

        $channel->close();
        $connection->close();
    }
}

/**
 * Mask known-sensitive fields (OTP codes, device tokens, API secrets) before
 * a payload is written to a log file. The full, unredacted payload still
 * goes to RabbitMQ itself — this only affects what gets logged for debugging.
 */
if (!function_exists('rabbitmq_redact_payload')) {
    function rabbitmq_redact_payload($payload)
    {
        if (!is_array($payload)) {
            return $payload;
        }

        $sensitiveKeys = ['token', 'fcm_token', 'app_hash', 'html_body', 'text_body', 'otp', 'password'];

        $redacted = [];
        foreach ($payload as $key => $value) {
            if (in_array(strtolower((string) $key), $sensitiveKeys, true)) {
                $redacted[$key] = '***REDACTED***';
            } elseif (is_array($value)) {
                $redacted[$key] = rabbitmq_redact_payload($value);
            } else {
                $redacted[$key] = $value;
            }
        }

        return $redacted;
    }
}

/**
 * Single logging entry point for producers AND consumers, so every queue
 * interaction shows up in one place during debugging.
 */
if (!function_exists('rabbitmq_log')) {
    function rabbitmq_log($event, $queueName, $detail = '')
    {
        $line = sprintf(
            "[%s] %s queue=%s %s\n",
            date('Y-m-d H:i:s'),
            $event,
            $queueName,
            $detail
        );
        error_log('[RabbitMQ] ' . trim($line));

        $logFile = __DIR__ . '/../logs/rabbitmq.log';
        $logDir  = dirname($logFile);
        if (!is_dir($logDir)) {
            @mkdir($logDir, 0755, true);
        }
        @file_put_contents($logFile, $line, FILE_APPEND);
    }
}
