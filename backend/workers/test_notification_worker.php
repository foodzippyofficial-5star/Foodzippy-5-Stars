<?php
/**
 * Consumer for 'foodzippy.test.notification' — the debug/test FCM queue used
 * by eapi/test_notification.php.
 * Run continuously (via Supervisor): php workers/test_notification_worker.php
 */

require dirname(__DIR__) . '/include/rabbitmq_config.php';
require dirname(__DIR__) . '/include/firebase.php';

rabbitmq_consume('foodzippy.test.notification', function (array $payload) {
    if (empty($payload['fcm_token']) || empty($payload['title']) || empty($payload['body'])) {
        throw new \InvalidArgumentException('Missing fcm_token/title/body in message payload');
    }

    sendFCMNotification(
        $payload['fcm_token'],
        $payload['title'],
        $payload['body'],
        $payload['data'] ?? []
    );
});
