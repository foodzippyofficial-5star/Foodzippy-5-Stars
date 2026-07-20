<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

// Get raw JSON input
$data = json_decode(file_get_contents('php://input'), true);

// Fallback to POST if JSON not provided
if(!is_array($data)) {
    $data = $_POST;
}

// Validate input
if(empty($data['user_id'])) {
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!",
        "Data" => array()
    );
    echo json_encode($returnArr);
    exit;
}

// Sanitize inputs
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}

// Check if user exists
$userCheck = $mysqli->query("SELECT id, name, mobile, ccode FROM tbl_user WHERE id=" . $user_id . "");

if($userCheck->num_rows <= 0) {
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "User not found!",
        "Data" => array()
    );
    echo json_encode($returnArr);
    exit;
}

$userData = $userCheck->fetch_assoc();

// Logout successful - keep FCM token for notifications even after logout
$returnArr = array(
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "Logout successful",
    "Data" => array(
        "user_id" => intval($userData['id']),
        "user_name" => $userData['name'],
        "user_mobile" => trim(($userData['ccode'] ?? '') . ' ' . $userData['mobile']),
        "logout_timestamp" => date("Y-m-d H:i:s")
    )
);

echo json_encode($returnArr);
?>
