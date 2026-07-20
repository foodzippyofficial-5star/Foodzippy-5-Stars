<?php
require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);
if(!is_array($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($data['rider_id'] ?? 0);
}
$token = trim($data['token'] ?? ($data['fcm_token'] ?? ''));

if($rider_id <= 0 || $token === '') {
    echo json_encode(array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "rider_id and token are required"
    ));
    exit;
}

ensureNotificationTokenColumns($mysqli);

$check = $mysqli->query("SELECT id FROM tbl_rider WHERE id={$rider_id} LIMIT 1");
if(!$check || $check->num_rows == 0) {
    echo json_encode(array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "Delivery boy not found"
    ));
    exit;
}

$token = $mysqli->real_escape_string($token);
$ok = $mysqli->query("UPDATE tbl_rider SET fcm_token='{$token}' WHERE id={$rider_id}");

if($ok) {
    echo json_encode(array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Rider FCM token saved successfully"
    ));
} else {
    echo json_encode(array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database update failed"
    ));
}
?>
