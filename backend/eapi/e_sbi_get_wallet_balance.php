<?php
/**
 * SBI Bank Cashback - Get User Wallet Balance
 * 
 * Endpoint: /eapi/e_sbi_get_wallet_balance.php
 * Method: POST
 * 
 * REQUEST:
 * {
 *   "uid": "user_id"
 * }
 * 
 * RESPONSE (Success):
 * {
 *   "status": true,
 *   "wallet_balance": 5000.50,
 *   "total_cashback_earned": 250.00,
 *   "total_amount_added": 5000.50,
 *   "transactions_count": 5,
 *   "pending_transactions": 1,
 *   "completed_transactions": 4,
 *   "failed_transactions": 0,
 *   "message": "Wallet details fetched successfully"
 * }
 * 
 * RESPONSE (Error):
 * {
 *   "status": false,
 *   "message": "User not found" | "Invalid request"
 * }
 */

header('Content-Type: application/json');
require '../include/restconfig.php';
require '../include/jwt_helper.php';

$response = ['status' => false, 'message' => 'Invalid request'];

try {
    $input = json_decode(file_get_contents('php://input'), true);
    
    if (!isset($input['uid']) || empty($input['uid'])) {
        http_response_code(400);
        $response['message'] = 'User ID is required';
        echo json_encode($response);
        exit;
    }
    
    $jwt_claims = validateJwtOptional();
    if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
        $uid = intval($jwt_claims['uid']);
    } else {
        $uid = intval($input['uid']);
    }

    // Check if user exists
    $user_check = $mysqli->query("SELECT id, wallet FROM tbl_user WHERE id = " . $uid . " LIMIT 1");
    if (!$user_check || $user_check->num_rows == 0) {
        http_response_code(404);
        $response['message'] = 'User not found';
        echo json_encode($response);
        exit;
    }
    
    $user = $user_check->fetch_assoc();
    $wallet_balance = floatval($user['wallet']);
    
    // Get total cashback earned
    $cashback_query = $mysqli->query("
        SELECT SUM(cashback_amount) as total_cashback 
        FROM tbl_sbi_cashback_transactions 
        WHERE uid = " . $uid . " AND payment_status = 'completed' AND wallet_credited = 1
    ");
    $cashback_row = $cashback_query->fetch_assoc();
    $total_cashback = floatval($cashback_row['total_cashback'] ?? 0);
    
    // Get total amount added
    $amount_query = $mysqli->query("
        SELECT SUM(amount) as total_amount 
        FROM tbl_sbi_cashback_transactions 
        WHERE uid = " . $uid . " AND payment_status = 'completed' AND wallet_credited = 1
    ");
    $amount_row = $amount_query->fetch_assoc();
    $total_amount = floatval($amount_row['total_amount'] ?? 0);
    
    // Get transaction counts
    $trans_count = $mysqli->query("
        SELECT 
            COUNT(*) as total,
            SUM(CASE WHEN payment_status = 'pending' THEN 1 ELSE 0 END) as pending,
            SUM(CASE WHEN payment_status = 'completed' THEN 1 ELSE 0 END) as completed,
            SUM(CASE WHEN payment_status = 'failed' THEN 1 ELSE 0 END) as failed
        FROM tbl_sbi_cashback_transactions 
        WHERE uid = " . $uid . "
    ");
    $counts = $trans_count->fetch_assoc();
    
    $response = [
        'status' => true,
        'wallet_balance' => round($wallet_balance, 2),
        'total_cashback_earned' => round($total_cashback, 2),
        'total_amount_added' => round($total_amount, 2),
        'transactions_count' => intval($counts['total'] ?? 0),
        'pending_transactions' => intval($counts['pending'] ?? 0),
        'completed_transactions' => intval($counts['completed'] ?? 0),
        'failed_transactions' => intval($counts['failed'] ?? 0),
        'message' => 'Wallet details fetched successfully'
    ];
    
    http_response_code(200);
    echo json_encode($response);
    
} catch (Exception $e) {
    http_response_code(500);
    error_log('SBI Wallet Balance Error: ' . $e->getMessage());
    $response['message'] = 'Server error: ' . $e->getMessage();
    echo json_encode($response);
}
?>
