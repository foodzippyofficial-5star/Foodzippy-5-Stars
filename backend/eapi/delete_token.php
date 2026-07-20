<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

if(empty($data['user_id'])) {
    echo json_encode(array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!"
    ));
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}

$check = $mysqli->query("SELECT id FROM tbl_user WHERE id={$user_id} LIMIT 1");
if(!$check || $check->num_rows == 0) {
    echo json_encode(array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "User not found"
    ));
    exit;
}

$ok = $mysqli->query("UPDATE tbl_user SET fcm_token='' WHERE id={$user_id}");

if($ok) {
    echo json_encode(array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Token deleted successfully"
    ));
} else {
    echo json_encode(array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database update failed"
    ));
}
?>
