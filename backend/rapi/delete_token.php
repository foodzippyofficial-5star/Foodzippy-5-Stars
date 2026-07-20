<?php
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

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

if($rider_id <= 0) {
    echo json_encode(array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "rider_id is required"
    ));
    exit;
}

$check = $mysqli->query("SELECT id FROM tbl_rider WHERE id={$rider_id} LIMIT 1");
if(!$check || $check->num_rows == 0) {
    echo json_encode(array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "Delivery boy not found"
    ));
    exit;
}

$ok = $mysqli->query("UPDATE tbl_rider SET fcm_token='' WHERE id={$rider_id}");

if($ok) {
    echo json_encode(array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Rider FCM token deleted successfully"
    ));
} else {
    echo json_encode(array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database update failed"
    ));
}
?>
