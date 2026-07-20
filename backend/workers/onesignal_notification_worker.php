<?php
/**
 * Consumer for 'foodzippy.notifications.onesignal' — sends the actual
 * OneSignal push (vendor/rider/customer, tag-filtered).
 * Run continuously (via Supervisor): php workers/onesignal_notification_worker.php
 */

require dirname(__DIR__) . '/include/rabbitmq_config.php';
require dirname(__DIR__) . '/include/notification_events.php';

rabbitmq_consume('foodzippy.notifications.onesignal', function (array $payload) {
    $required = ['app_id', 'app_hash', 'tag_key', 'tag_value', 'title', 'body'];
    foreach ($required as $field) {
        if (empty($payload[$field])) {
            throw new \InvalidArgumentException("Missing '{$field}' in message payload");
        }
    }

    $result = sendOneSignalNotificationByTagDirect(
        $payload['app_id'],
        $payload['app_hash'],
        $payload['tag_key'],
        $payload['tag_value'],
        $payload['title'],
        $payload['body'],
        $payload['data'] ?? [],
        $payload['big_picture'] ?? ''
    );

    if (empty($result['sent'])) {
        // Throw so the generic consumer retries / eventually DLQs it.
        throw new \RuntimeException('OneSignal send failed: ' . ($result['reason'] ?? 'unknown'));
    }
});
