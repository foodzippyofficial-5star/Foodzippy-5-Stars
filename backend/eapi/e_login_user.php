<?php

require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

header('Content-Type: application/json');

// Get JSON input
$data = json_decode(file_get_contents('php://input'), true);

// Validate mobile number input
if (empty($data['mobile'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Mobile number required"
    ]);
    exit;
}

// Sanitize mobile number
$mobile = strip_tags(trim($data['mobile']));

// Validate mobile number format (optional but recommended)
if (!preg_match('/^[0-9+\-\s()]+$/', $mobile)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Invalid mobile number format"
    ]);
    exit;
}

// Use prepared statement to prevent SQL injection
$stmt = $mysqli->prepare("SELECT * FROM tbl_user WHERE mobile = ?");

if (!$stmt) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database error occurred"
    ]);
    exit;
}

$stmt->bind_param("s", $mobile);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows != 0) {
    // User exists - Check if active
    $user = $result->fetch_assoc();
    
    // Check if user account is active
    if ($user['status'] == 1) {
        // ✅ User is active - Allow login
        
        // Check if user has saved addresses
        $stmt2 = $mysqli->prepare("SELECT COUNT(*) as address_count FROM tbl_address WHERE uid = ?");
        $stmt2->bind_param("i", $user['id']);
        $stmt2->execute();
        $addressResult = $stmt2->get_result();
        $addressData = $addressResult->fetch_assoc();
        $addressCount = $addressData['address_count'];
        
        // Phase 1 (JWT rollout): issue a token alongside the existing response.
        // Purely additive — current app builds ignore unknown fields, so this
        // cannot break any already-installed client.
        $jwt_token = generateJwt([
            'uid'  => intval($user['id']),
            'role' => 'customer',
        ]);

        $returnArr = array(
            "UserLogin" => array(
                "id" => $user['id'],
                "name" => $user['name'] ?? '',
                "mobile" => $user['mobile'],
                "email" => $user['email'] ?? '',
                "profile_pic" => $user['profile_pic'] ?? '',
                "refercode" => $user['refercode'] ?? '',
                "wallet" => $user['wallet'] ?? '0',
                "rdate" => $user['rdate'] ?? '',
                "status" => $user['status']
            ),
            "AddressExist" => $addressCount > 0 ? true : false,
            "token" => $jwt_token,
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Login successful"
        );
        
        $stmt2->close();
        
    } else {
        // ❌ User account is inactive/blocked
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Your account has been deactivated. Please contact support."
        );
    }
    
} else {
    // ❌ User does not exist - No auto-registration
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "User not found please register your account"
    );
}

$stmt->close();
$mysqli->close();

echo json_encode($returnArr);
exit;

?>
