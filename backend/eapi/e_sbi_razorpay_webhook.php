<?php
/**
 * SBI Bank Cashback - Razorpay Webhook Handler
 * 
 * This endpoint receives payment update webhooks from Razorpay
 * Configure this in Razorpay Dashboard under Webhooks:
 * - URL: https://yourdomain.com/eapi/e_sbi_razorpay_webhook.php
 * - Events: payment.authorized, payment.failed, payment.captured
 * 
 * WEBHOOK PAYLOAD (Razorpay sends):
 * {
 *   "event": "payment.authorized",
 *   "created_at": 1234567890,
 *   "payload": {
 *     "payment": {
 *       "entity": "payment",
 *       "id": "pay_xxx",
 *       "amount": 100000,
 *       "currency": "INR",
 *       "status": "authorized"
 *     }
 *   }
 * }
 */

header('Content-Type: application/json');
require '../include/restconfig.php';

$response = ['status' => false, 'message' => 'Invalid webhook'];

try {
    // Get webhook payload
    $webhook_data = file_get_contents('php://input');
    $webhook_json = json_decode($webhook_data, true);
    
    // Log webhook for debugging
    error_log('SBI Webhooks Received: ' . $webhook_data);
    
    if (!$webhook_json || !isset($webhook_json['event'])) {
        http_response_code(400);
        $response['message'] = 'Invalid webhook payload';
        echo json_encode($response);
        exit;
    }
    
    $event = $webhook_json['event'];
    $payload = $webhook_json['payload'] ?? [];
    
    // Handle different events
    switch ($event) {
        case 'payment.authorized':
        case 'payment.captured':
            // Payment was successful
            handlePaymentSuccess($payload, $mysqli);
            break;
            
        case 'payment.failed':
            // Payment failed
            handlePaymentFailed($payload, $mysqli);
            break;
            
        default:
            error_log('SBI Webhook: Unknown event - ' . $event);
    }
    
    $response = [
        'status' => true,
        'message' => 'Webhook processed successfully',
        'event' => $event
    ];
    
    http_response_code(200);
    echo json_encode($response);
    
} catch (Exception $e) {
    http_response_code(500);
    error_log('SBI Webhook Error: ' . $e->getMessage());
    $response['message'] = 'Server error: ' . $e->getMessage();
    echo json_encode($response);
}

/**
 * Handle successful payment
 */
function handlePaymentSuccess($payload, $mysqli) {
    if (!isset($payload['payment']['id'])) {
        error_log('SBI Webhook: Missing payment ID in payload');
        return false;
    }
    
    $razorpay_payment_id = $mysqli->real_escape_string($payload['payment']['id']);
    $payment_status = $payload['payment']['status'] ?? 'authorized';
    
    // Find transaction by razorpay_payment_id
    $query = "
        SELECT id, uid, amount, cashback_amount, payment_status, wallet_credited
        FROM tbl_sbi_cashback_transactions
        WHERE razorpay_payment_id = '" . $razorpay_payment_id . "'
        LIMIT 1
    ";
    
    $result = $mysqli->query($query);
    if (!$result || $result->num_rows == 0) {
        error_log('SBI Webhook: Transaction not found for payment ID: ' . $razorpay_payment_id);
        return false;
    }
    
    $transaction = $result->fetch_assoc();
    $uid = intval($transaction['uid']);
    
    // Only credit if not already credited
    if ($transaction['wallet_credited'] == 0) {
        // Get current wallet balance
        $user_query = "SELECT wallet FROM tbl_user WHERE id = " . $uid . " LIMIT 1";
        $user_result = $mysqli->query($user_query);
        $user = $user_result->fetch_assoc();
        
        $amount = floatval($transaction['amount']);
        $cashback = floatval($transaction['cashback_amount']);
        $total_credit = $amount + $cashback;
        $new_wallet = floatval($user['wallet']) + $total_credit;
        
        // Update wallet
        $update_wallet = "UPDATE tbl_user SET wallet = " . $new_wallet . " WHERE id = " . $uid . " LIMIT 1";
        $mysqli->query($update_wallet);
        
        // Update transaction
        $update_trans = "
            UPDATE tbl_sbi_cashback_transactions
            SET payment_status = 'completed', wallet_credited = 1, updated_at = NOW()
            WHERE id = " . intval($transaction['id']) . "
            LIMIT 1
        ";
        $mysqli->query($update_trans);
        
        // Log in wallet_report
        $log_query = "
            INSERT INTO wallet_report (uid, recharge_amount, wallet_points, recharge_type, narration, created_at)
            VALUES (
                " . $uid . ",
                " . $amount . ",
                " . $total_credit . ",
                'SBI_Cashback_Razorpay',
                'SBI Bank Cashback via Razorpay - Payment ID: " . $razorpay_payment_id . " | Cashback: " . $cashback . "',
                NOW()
            )
        ";
        $mysqli->query($log_query);
        
        error_log('SBI Webhook: Payment success processed for transaction ID ' . $transaction['id']);
        return true;
    }
    
    return true;
}

/**
 * Handle failed payment
 */
function handlePaymentFailed($payload, $mysqli) {
    if (!isset($payload['payment']['id'])) {
        error_log('SBI Webhook: Missing payment ID in failed payment');
        return false;
    }
    
    $razorpay_payment_id = $mysqli->real_escape_string($payload['payment']['id']);
    
    // Find transaction by razorpay_payment_id
    $query = "
        SELECT id FROM tbl_sbi_cashback_transactions
        WHERE razorpay_payment_id = '" . $razorpay_payment_id . "'
        LIMIT 1
    ";
    
    $result = $mysqli->query($query);
    if ($result && $result->num_rows > 0) {
        $transaction = $result->fetch_assoc();
        
        // Update transaction status to failed
        $update = "
            UPDATE tbl_sbi_cashback_transactions
            SET payment_status = 'failed', updated_at = NOW()
            WHERE id = " . intval($transaction['id']) . "
            LIMIT 1
        ";
        $mysqli->query($update);
        
        error_log('SBI Webhook: Payment failed for transaction ID ' . $transaction['id']);
    }
    
    return true;
}
?>
