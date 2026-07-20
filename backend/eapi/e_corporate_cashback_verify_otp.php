<?php
/**
 * Corporate Cashback - Verify OTP and Credit Wallet API
 * Verifies OTP and credits cashback amount to user's e-wallet
 * 
 * Request: POST
 * {
 *   "email": "user@example.com",
 *   "otp": "123456",
 *   "uid": 1
 * }
 * 
 * Response:
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "ResponseMsg": "OTP verified! Cashback credited to your wallet.",
 *   "wallet_balance": 500.00,
 *   "cashback_amount": 100.00
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/Resteggy.php';
require dirname(dirname(__FILE__)) . '/include/wallet_audit_helper.php';

header('Content-type: application/json');
ini_set('display_errors', 0);

$raw_input = file_get_contents('php://input');
$data = json_decode($raw_input, true);

// Debug: Log what we received (remove in production)
error_log("Raw Input: " . $raw_input);
error_log("Decoded Data: " . print_r($data, true));

// Validate input with better error messages
$email = isset($data['email']) ? trim($data['email']) : '';
$otp = isset($data['otp']) ? trim($data['otp']) : '';
$uid = isset($data['uid']) ? trim((string)$data['uid']) : '';

// Check for missing fields
if (empty($email)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Email is required!",
        "debug" => "Email field is empty or missing"
    ]);
    exit;
}

if (empty($otp)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "OTP is required!",
        "debug" => "OTP field is empty or missing"
    ]);
    exit;
}

if (empty($uid)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!",
        "debug" => "UID field is empty or missing"
    ]);
    exit;
}

$email = strip_tags(mysqli_real_escape_string($mysqli, trim($data['email'])));
$otp = strip_tags(mysqli_real_escape_string($mysqli, trim($data['otp'])));
$uid = intval($data['uid']);

// Phase 2 (JWT rollout): if a valid token is present, its uid takes priority
// over the body-derived uid above (which remains the fallback, unchanged).
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
}

// Validate email format
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Invalid email format!"
    ]);
    exit;
}

// Check if user exists
$user_check = $mysqli->query("SELECT id, wallet FROM tbl_user WHERE id=" . $uid);
if (!$user_check || $user_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User not found!"
    ]);
    exit;
}

$user = $user_check->fetch_assoc();

// Check if OTP record exists and is not already verified
$otp_check = $mysqli->query("SELECT * FROM tbl_corporate_cashback_otp WHERE email='" . $email . "'");

if (!$otp_check || $otp_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "No OTP request found for this email!"
    ]);
    exit;
}

$otp_record = $otp_check->fetch_assoc();

// Check if already verified
if ($otp_record['is_verified'] == 1) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "This email has already been verified!"
    ]);
    exit;
}

// Check if OTP has expired
if (strtotime($otp_record['expires_at']) < time()) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "OTP has expired. Please request a new one!"
    ]);
    exit;
}

// Check max attempts
if ($otp_record['attempts'] >= 5) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Maximum OTP attempts exceeded. Please request a new OTP!"
    ]);
    exit;
}

// Verify OTP
if ($otp_record['otp'] !== $otp) {
    // Increment attempts
    $new_attempts = $otp_record['attempts'] + 1;
    $mysqli->query("UPDATE tbl_corporate_cashback_otp SET attempts=" . $new_attempts . " WHERE id=" . $otp_record['id']);
    
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Invalid OTP! Attempts remaining: " . (5 - $new_attempts)
    ]);
    exit;
}

// OTP is valid - Get cashback amount from active settings
$settings = $mysqli->query("SELECT cashback_amount, is_active FROM tbl_corporate_cashback_settings LIMIT 1");
if (!$settings || $settings->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Corporate cashback settings not found!"
    ]);
    exit;
}

$setting = $settings->fetch_assoc();
if (intval($setting['is_active']) !== 1) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Corporate cashback is currently inactive!"
    ]);
    exit;
}

$cashback_amount = floatval($setting['cashback_amount']);

if ($cashback_amount <= 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Cashback amount is not configured!"
    ]);
    exit;
}

// Update OTP record as verified
$verified_at = date("Y-m-d H:i:s");
$otp_update = $mysqli->query("UPDATE tbl_corporate_cashback_otp SET is_verified=1, verified_at='" . $verified_at . "' WHERE id=" . $otp_record['id']);

if (!$otp_update) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database error during verification!"
    ]);
    exit;
}

// Credit wallet
$new_wallet = $user['wallet'] + $cashback_amount;

// Update user wallet
$table = "tbl_user";
$field = array('wallet' => $new_wallet);
$where = "WHERE id=" . $uid;

$h = new Resteggy();
$wallet_update = $h->RestupdateData_Api($field, $table, $where);

if (!$wallet_update) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to update wallet!"
    ]);
    exit;
}

// Record wallet transaction — queued (wallet balance above already committed)
$timestamp = date("Y-m-d H:i:s");
queueWalletAudit($mysqli, $uid, "Corporate Cashback - Email Verified", "Credit", $cashback_amount, $timestamp);

// Success response
echo json_encode([
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "OTP verified! Cashback of Rs. " . $cashback_amount . " has been credited to your wallet!",
    "wallet_balance" => $new_wallet,
    "cashback_amount" => $cashback_amount,
    "email" => $email
]);

?>
