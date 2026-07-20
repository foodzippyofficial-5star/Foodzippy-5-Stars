<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/notification_events.php';

// Get raw JSON input
$data = json_decode(file_get_contents('php://input'), true);

// Validate input
if(empty($data['user_id']) || empty($data['token'])) {

    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID or Token missing!"
    );

} else {

    // Ensure notification token column exists
    ensureNotificationTokenColumns($mysqli);

    // Sanitize inputs
    $jwt_claims = validateJwtOptional();
    if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
        $user_id = mysqli_real_escape_string($mysqli, $jwt_claims['uid']);
    } else {
        $user_id = mysqli_real_escape_string($mysqli, $data['user_id']);
    }
    $token   = mysqli_real_escape_string($mysqli, $data['token']);

    // Check user exists
    $checkUser = $mysqli->query("SELECT id FROM tbl_user WHERE id='$user_id'");

    if($checkUser->num_rows > 0) {

        // Update token
        $update = $mysqli->query("UPDATE tbl_user SET fcm_token='$token' WHERE id='$user_id'");

        if($update) {
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Token saved successfully"
            );
        } else {
            $returnArr = array(
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Database update failed"
            );
        }

    } else {

        $returnArr = array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "User not found"
        );
    }
}

// Return JSON response
echo json_encode($returnArr);