<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/rabbitmq_config.php';

// 🔹 Change user_id here
$user_id = 419;

// 🔹 Get token from DB
$getUser = $mysqli->query("SELECT fcm_token FROM tbl_user WHERE id='$user_id'");
$userData = $getUser->fetch_assoc();

if(empty($userData['fcm_token'])) {
    echo "Token not found!";
    exit;
}

$token = $userData['fcm_token'];

// 🔥 Publish to queue instead of sending inline — a background worker
// (workers/test_notification_worker.php) performs the actual FCM send.
// If RabbitMQ is unreachable, rabbitmq_publish() logs the error and returns
// false — this script still responds normally either way.
$queued = rabbitmq_publish('foodzippy.test.notification', [
    'fcm_token' => $token,
    'title'     => 'FoodZippy Test 🍔',
    'body'      => 'Your notification is working successfully!',
]);

echo $queued ? 'Notification queued successfully!' : 'Queue unavailable — notification was not queued.';