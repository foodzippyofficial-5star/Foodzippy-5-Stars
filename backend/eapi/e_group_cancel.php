<?php
header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$input = json_decode(file_get_contents('php://input'), true);

$token = isset($input['token']) ? $mysqli->real_escape_string(trim($input['token'])) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($input['uid']) ? intval($input['uid']) : 0;
}

if (empty($token) || $uid <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'token and uid required']);
    exit;
}

$group = $mysqli->query("
    SELECT * FROM tbl_group_order
    WHERE token='{$token}' AND status IN ('active','locked')
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Group not found or already completed']);
    exit;
}

if ($group['host_uid'] != $uid) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'Only the host can cancel the group order']);
    exit;
}

$mysqli->query("UPDATE tbl_group_order SET status='cancelled' WHERE token='{$token}'");

echo json_encode([
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Group order cancelled',
    'group_token'  => $token,
    'status'       => 'cancelled'
]);
?>
