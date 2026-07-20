<?php
/**
 * Consumer for 'foodzippy.notifications.fcm' — sends the actual FCM push.
 * Run continuously (via Supervisor): php workers/fcm_notification_worker.php
 */

require dirname(__DIR__) . '/include/rabbitmq_config.php';
require dirname(__DIR__) . '/include/firebase.php';

rabbitmq_consume('foodzippy.notifications.fcm', function (array $payload) {
    if (empty($payload['token']) || empty($payload['title']) || empty($payload['body'])) {
        throw new \InvalidArgumentException('Missing token/title/body in message payload');
    }

    sendFCMNotification(
        $payload['token'],
        $payload['title'],
        $payload['body'],
        $payload['data'] ?? []
    );
});
