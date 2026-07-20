<?php
/**
 * SBI Bank Cashback - Payment Verification & Wallet Credit
 * Verifies Razorpay payment signature and credits wallet
 * 
 * Request: POST
 * {
 *   "razorpay_payment_id": "pay_...",
 *   "razorpay_order_id": "order_...",
 *   "razorpay_signature": "signature...",
 *   "transaction_id": "SBI_..."
 * }
 * 
 * Response:
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "ResponseMsg": "Payment verified and wallet credited!",
 *   "wallet_balance": 1500,
 *   "amount_added": 500,
 *   "cashback": 50
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/Resteggy.php';

header('Content-type: application/json');
ini_set('display_errors', 0);

$raw_input = file_get_contents('php://input');
$data = json_decode($raw_input, true);

// Validate input
$razorpay_payment_id = isset($data['razorpay_payment_id']) ? trim($data['razorpay_payment_id']) : '';
$razorpay_order_id = isset($data['razorpay_order_id']) ? trim($data['razorpay_order_id']) : '';
$razorpay_signature = isset($data['razorpay_signature']) ? trim($data['razorpay_signature']) : '';
$transaction_id = isset($data['transaction_id']) ? trim($data['transaction_id']) : '';

if (empty($razorpay_payment_id) || empty($razorpay_order_id) || empty($razorpay_signature) || empty($transaction_id)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Missing required parameters!"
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

// Parse Razorpay secret from attributes
preg_match('/RaZorpay_key=([^,]+),RaZorpay_secret=(.+)/', $attributes, $matches);
if (count($matches) < 3) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Razorpay keys not configured properly!"
    ]);
    exit;
}

$razorpay_key_secret = $matches[2];

// Verify Razorpay signature
$signature_string = $razorpay_order_id . "|" . $razorpay_payment_id;
$signature_hash = hash_hmac('sha256', $signature_string, $razorpay_key_secret);

if ($signature_hash !== $razorpay_signature) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Payment verification failed! Invalid signature."
    ]);
    exit;
}

// Get transaction details
$transaction_check = $mysqli->query("SELECT * FROM tbl_sbi_cashback_transactions WHERE transaction_id='" . $mysqli->real_escape_string($transaction_id) . "'");

if (!$transaction_check || $transaction_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Transaction not found!"
    ]);
    exit;
}

$transaction = $transaction_check->fetch_assoc();

// Check if already credited
if ($transaction['wallet_credited'] == 1) {
    $user = $mysqli->query("SELECT wallet FROM tbl_user WHERE id=" . $transaction['uid'])->fetch_assoc();
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Payment already verified and wallet credited!",
        "wallet_balance" => $user['wallet'],
        "amount_added" => $transaction['amount'],
        "cashback" => $transaction['cashback_amount']
    ]);
    exit;
}

// Get user current wallet
$user_check = $mysqli->query("SELECT wallet FROM tbl_user WHERE id=" . $transaction['uid']);
if (!$user_check || $user_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User not found!"
    ]);
    exit;
}

$user = $user_check->fetch_assoc();
$total_credit = $transaction['amount'] + $transaction['cashback_amount'];
$new_wallet = $user['wallet'] + $total_credit;

// Update user wallet
$table = "tbl_user";
$field = array('wallet' => $new_wallet);
$where = "WHERE id=" . $transaction['uid'];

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

// Update transaction as completed and credited
$timestamp = date("Y-m-d H:i:s");
$update_sql = "UPDATE tbl_sbi_cashback_transactions 
               SET payment_status='completed', 
                   wallet_credited=1, 
                   razorpay_payment_id='" . $mysqli->real_escape_string($razorpay_payment_id) . "',
                   razorpay_signature='" . $mysqli->real_escape_string($razorpay_signature) . "',
                   updated_at='" . $timestamp . "' 
               WHERE id=" . $transaction['id'];

$update_result = $mysqli->query($update_sql);

if (!$update_result) {
    error_log("Failed to update transaction: " . $mysqli->error);
}

// Record wallet transaction
$trans_timestamp = date("Y-m-d H:i:s");
$transaction_table = "wallet_report";
$transaction_fields = array("uid", "message", "status", "amt", "tdate");
$transaction_data = array(
    $transaction['uid'], 
    "SBI Bank Cashback - Amount: Rs. " . number_format($transaction['amount'], 2) . " + Cashback: Rs. " . number_format($transaction['cashback_amount'], 2), 
    "Credit", 
    $total_credit, 
    $trans_timestamp
);

$transaction_insert = $h->restinsertdata_Api($transaction_fields, $transaction_data, $transaction_table);

if (!$transaction_insert) {
    error_log("Failed to insert wallet transaction for user " . $transaction['uid']);
}

// Success response
echo json_encode([
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "Payment verified! Rs. " . number_format($transaction['amount'], 2) . " + Rs. " . number_format($transaction['cashback_amount'], 2) . " cashback added to your wallet!",
    "wallet_balance" => $new_wallet,
    "amount_added" => $transaction['amount'],
    "cashback" => $transaction['cashback_amount'],
    "total_credited" => $total_credit
]);

?>
