<?php
/**
 * SBI Bank Cashback - Check Payment Status
 * 
 * Endpoint: /eapi/e_sbi_check_payment_status.php
 * Method: POST
 * 
 * REQUEST:
 * {
 *   "transaction_id": "SBI_123_1707481735_abc123"
 * }
 * 
 * RESPONSE (Success):
 * {
 *   "status": true,
 *   "transaction_id": "SBI_123_1707481735_abc123",
 *   "payment_status": "completed",
 *   "wallet_credited": 1,
 *   "amount": 1000.00,
 *   "cashback_amount": 100.00,
 *   "razorpay_payment_id": "pay_xxx",
 *   "razorpay_order_id": "order_xxx",
 *   "created_at": "2026-02-09 13:48:55",
 *   "message": "Payment status retrieved successfully"
 * }
 * 
 * RESPONSE (Error):
 * {
 *   "status": false,
 *   "message": "Transaction not found" | "Invalid transaction ID"
 * }
 */

header('Content-Type: application/json');
require '../include/restconfig.php';

$response = ['status' => false, 'message' => 'Invalid request'];

try {
    $input = json_decode(file_get_contents('php://input'), true);
    
    if (!isset($input['transaction_id']) || empty($input['transaction_id'])) {
        http_response_code(400);
        $response['message'] = 'Transaction ID is required';
        echo json_encode($response);
        exit;
    }
    
    $transaction_id = $mysqli->real_escape_string($input['transaction_id']);
    
    // Get transaction details
    $query = "
        SELECT 
            id,
            uid,
            amount,
            cashback_amount,
            transaction_id,
            razorpay_payment_id,
            razorpay_order_id,
            razorpay_signature,
            payment_status,
            wallet_credited,
            created_at,
            updated_at
        FROM tbl_sbi_cashback_transactions
        WHERE transaction_id = '" . $transaction_id . "'
        LIMIT 1
    ";
    
    $result = $mysqli->query($query);
    
    if (!$result || $result->num_rows == 0) {
        http_response_code(404);
        $response['message'] = 'Transaction not found';
        echo json_encode($response);
        exit;
    }
    
    $transaction = $result->fetch_assoc();
    
    $response = [
        'status' => true,
        'transaction_id' => $transaction['transaction_id'],
        'uid' => intval($transaction['uid']),
        'payment_status' => $transaction['payment_status'],
        'wallet_credited' => intval($transaction['wallet_credited']),
        'amount' => floatval($transaction['amount']),
        'cashback_amount' => floatval($transaction['cashback_amount']),
        'razorpay_payment_id' => $transaction['razorpay_payment_id'],
        'razorpay_order_id' => $transaction['razorpay_order_id'],
        'created_at' => $transaction['created_at'],
        'updated_at' => $transaction['updated_at'],
        'message' => 'Payment status retrieved successfully'
    ];
    
    http_response_code(200);
    echo json_encode($response);
    
} catch (Exception $e) {
    http_response_code(500);
    error_log('SBI Check Payment Error: ' . $e->getMessage());
    $response['message'] = 'Server error: ' . $e->getMessage();
    echo json_encode($response);
}
?>
