<?php
/**
 * SBI Bank Cashback - Razorpay Payment Initialization
 * Creates Razorpay order and returns order details to frontend
 * 
 * Request: POST
 * {
 *   "amount": 500,
 *   "uid": 123
 * }
 * 
 * Response:
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "ResponseMsg": "Order created successfully",
 *   "razorpay_key": "rzp_live_...",
 *   "order_id": "order_...",
 *   "amount": 500,
 *   "currency": "INR",
 *   "user_id": 123
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/Resteggy.php';

header('Content-type: application/json');
ini_set('display_errors', 0);

$data = json_decode(file_get_contents('php://input'), true);

// Validate input
if (empty($data['amount']) || empty($data['uid'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Amount and User ID are required!"
    ]);
    exit;
}

$amount = floatval($data['amount']);
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = intval($data['uid']);
}

// Get SBI settings
$settings = $mysqli->query("SELECT * FROM tbl_sbi_cashback_settings WHERE is_active=1 LIMIT 1");
if (!$settings || $settings->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "SBI Cashback is not configured!"
    ]);
    exit;
}

$setting = $settings->fetch_assoc();

// Check minimum amount
if ($amount < $setting['min_amount']) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Minimum amount is Rs. " . number_format($setting['min_amount'], 2)
    ]);
    exit;
}

// Get Razorpay credentials from existing payment gateway configuration
$razorpay_gateway = $mysqli->query("SELECT attributes FROM tbl_payment_list WHERE title='Razorpay' AND status=1 LIMIT 1");
if (!$razorpay_gateway || $razorpay_gateway->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Razorpay payment gateway not configured!"
    ]);
    exit;
}

$razorpay_data = $razorpay_gateway->fetch_assoc();
$attributes = $razorpay_data['attributes'];

// Parse Razorpay credentials from attributes
preg_match('/RaZorpay_key=([^,]+),RaZorpay_secret=(.+)/', $attributes, $matches);
if (count($matches) < 3) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Razorpay keys not configured properly!"
    ]);
    exit;
}

$razorpay_key_id = $matches[1];
$razorpay_key_secret = $matches[2];

// Check if user exists
$user_check = $mysqli->query("SELECT id FROM tbl_user WHERE id=" . $uid);
if (!$user_check || $user_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User not found!"
    ]);
    exit;
}

// Calculate cashback
$cashback_amount = 0;
if ($setting['cashback_type'] == 'fixed') {
    $cashback_amount = floatval($setting['cashback_amount']);
} else {
    $cashback_amount = ($amount * floatval($setting['cashback_percentage'])) / 100;
}

// Generate unique transaction ID
$transaction_id = "TXN_" . $uid . "_" . time() . "_" . rand(1000, 9999);

// Create Razorpay order using API
try {
    // Razorpay API endpoint
    $razorpay_api_url = "https://api.razorpay.com/v1/orders";
    
    // Prepare request data
    $order_data = array(
        'amount' => intval($amount * 100), // Amount in paise (smallest unit)
        'currency' => 'INR',
        'receipt' => $transaction_id,
        'payment_capture' => 1 // Auto capture payment
    );
    
    // Create context for API call
    $auth = base64_encode($razorpay_key_id . ':' . $razorpay_key_secret);
    
    $context = stream_context_create(array(
        'http' => array(
            'method' => 'POST',
            'header' => "Authorization: Basic " . $auth . "\r\nContent-Type: application/x-www-form-urlencoded\r\n",
            'content' => http_build_query($order_data),
            'timeout' => 10
        ),
        'https' => array(
            'method' => 'POST',
            'header' => "Authorization: Basic " . $auth . "\r\nContent-Type: application/x-www-form-urlencoded\r\n",
            'content' => http_build_query($order_data),
            'timeout' => 10
        )
    ));
    
    $response = @file_get_contents($razorpay_api_url, false, $context);
    
    if ($response === false) {
        throw new Exception("Failed to connect to Razorpay API");
    }
    
    $razorpay_order = json_decode($response, true);
    
    if (!isset($razorpay_order['id'])) {
        throw new Exception("Failed to create Razorpay order: " . json_encode($razorpay_order));
    }
    
    $razorpay_order_id = $razorpay_order['id'];
    
    // Store transaction in database
    $sql = "INSERT INTO tbl_sbi_cashback_transactions 
            (uid, amount, cashback_amount, transaction_id, razorpay_order_id, payment_status) 
            VALUES 
            (" . $uid . ", " . $amount . ", " . $cashback_amount . ", '" . $mysqli->real_escape_string($transaction_id) . "', 
            '" . $mysqli->real_escape_string($razorpay_order_id) . "', 'pending')";
    
    $result = $mysqli->query($sql);
    
    if (!$result) {
        throw new Exception("Failed to create transaction record: " . $mysqli->error);
    }
    
    // Return success response
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Order created successfully",
        "razorpay_key" => $razorpay_key_id,
        "order_id" => $razorpay_order_id,
        "amount" => intval($amount * 100), // In paise
        "currency" => "INR",
        "user_id" => $uid,
        "transaction_id" => $transaction_id,
        "cashback_amount" => $cashback_amount
    ]);
    
} catch (Exception $e) {
    error_log("SBI Cashback - Razorpay Order Creation Failed: " . $e->getMessage());
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to create payment order. Please try again."
    ]);
}

?>
