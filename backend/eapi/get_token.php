<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = trim((string) $jwt_claims['uid']);
} else {
    $user_id = isset($_GET['user_id']) ? trim($_GET['user_id']) : '';
}

if (empty($user_id)) {
    echo json_encode([
        'ResponseCode' => '401',
        'Result'       => 'false',
        'ResponseMsg'  => 'user_id is required'
    ]);
    exit;
}

$user_id = mysqli_real_escape_string($mysqli, $user_id);
$row = $mysqli->query("SELECT fcm_token FROM tbl_user WHERE id='$user_id'")->fetch_assoc();

if (!$row) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result'       => 'false',
        'ResponseMsg'  => 'User not found'
    ]);
    exit;
}

echo json_encode([
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Token fetched successfully',
    'fcm_token'    => $row['fcm_token'] ?? ''
]);
