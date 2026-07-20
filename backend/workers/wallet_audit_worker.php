<?php
/**
 * Consumer for 'foodzippy.wallet.audit' — writes the wallet_report audit-log
 * row. The actual wallet balance is always updated synchronously by the
 * caller before this runs; this queue only defers the bookkeeping insert.
 * Run continuously (via Supervisor): php workers/wallet_audit_worker.php
 */

require dirname(__DIR__) . '/include/rabbitmq_config.php';
require dirname(__DIR__) . '/include/restconfig.php';

rabbitmq_consume('foodzippy.wallet.audit', function (array $payload) use ($mysqli) {
    $required = ['uid', 'message', 'status', 'amt'];
    foreach ($required as $field) {
        if (!isset($payload[$field]) || $payload[$field] === '') {
            throw new \InvalidArgumentException("Missing '{$field}' in message payload");
        }
    }

    $uid     = intval($payload['uid']);
    $message = $mysqli->real_escape_string($payload['message']);
    $status  = $mysqli->real_escape_string($payload['status']);
    $amt     = floatval($payload['amt']);
    $tdate   = $payload['tdate'] ?? date('Y-m-d H:i:s');

    $ok = $mysqli->query(
        "INSERT INTO wallet_report (uid, message, status, amt, tdate) VALUES ({$uid}, '{$message}', '{$status}', {$amt}, '{$tdate}')"
    );

    if (!$ok) {
        throw new \RuntimeException('wallet_report insert failed: ' . $mysqli->error);
    }
});
