<?php
/**
 * SBI Bank Cashback - Get User Transactions History
 * 
 * Endpoint: /eapi/e_sbi_get_transactions.php
 * Method: POST
 * 
 * REQUEST:
 * {
 *   "uid": "user_id",
 *   "limit": 10,           // optional, default 10
 *   "offset": 0,           // optional, default 0
 *   "status": "completed"  // optional filter: completed, pending, failed, all
 * }
 * 
 * RESPONSE (Success):
 * {
 *   "status": true,
 *   "transactions": [
 *     {
 *       "id": 1,
 *       "amount": 1000.00,
 *       "cashback_amount": 100.00,
 *       "transaction_id": "SBI_123_1707481735_abc123",
 *       "razorpay_payment_id": "pay_xxx",
 *       "payment_status": "completed",
 *       "wallet_credited": 1,
 *       "created_at": "2026-02-09 13:48:55"
 *     }
 *   ],
 *   "total_count": 25,
 *   "current_page": 0,
 *   "message": "Transactions fetched successfully"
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
    $limit = isset($input['limit']) ? intval($input['limit']) : 10;
    $offset = isset($input['offset']) ? intval($input['offset']) : 0;
    $status_filter = isset($input['status']) ? trim($input['status']) : 'all';
    
    // Validate limit
    if ($limit > 100) $limit = 100;
    if ($limit < 1) $limit = 10;
    
    // Check if user exists
    $user_check = $mysqli->query("SELECT id FROM tbl_user WHERE id = " . $uid . " LIMIT 1");
    if (!$user_check || $user_check->num_rows == 0) {
        http_response_code(404);
        $response['message'] = 'User not found';
        echo json_encode($response);
        exit;
    }
    
    // Build query
    $where = "WHERE uid = " . $uid;
    
    if ($status_filter !== 'all' && in_array($status_filter, ['completed', 'pending', 'failed'])) {
        $where .= " AND payment_status = '" . $status_filter . "'";
    }
    
    // Get total count
    $count_result = $mysqli->query("SELECT COUNT(*) as total FROM tbl_sbi_cashback_transactions " . $where);
    $count_row = $count_result->fetch_assoc();
    $total_count = intval($count_row['total']);
    
    // Get transactions
    $query = "
        SELECT 
            id,
            amount,
            cashback_amount,
            transaction_id,
            razorpay_payment_id,
            payment_status,
            wallet_credited,
            created_at
        FROM tbl_sbi_cashback_transactions
        " . $where . "
        ORDER BY created_at DESC
        LIMIT " . $limit . " OFFSET " . $offset . "
    ";
    
    $result = $mysqli->query($query);
    $transactions = [];
    
    if ($result && $result->num_rows > 0) {
        while ($row = $result->fetch_assoc()) {
            $transactions[] = [
                'id' => intval($row['id']),
                'amount' => floatval($row['amount']),
                'cashback_amount' => floatval($row['cashback_amount']),
                'transaction_id' => $row['transaction_id'],
                'razorpay_payment_id' => $row['razorpay_payment_id'],
                'payment_status' => $row['payment_status'],
                'wallet_credited' => intval($row['wallet_credited']),
                'created_at' => $row['created_at']
            ];
        }
    }
    
    $response = [
        'status' => true,
        'transactions' => $transactions,
        'total_count' => $total_count,
        'current_page' => intval($offset / $limit),
        'message' => 'Transactions fetched successfully'
    ];
    
    http_response_code(200);
    echo json_encode($response);
    
} catch (Exception $e) {
    http_response_code(500);
    error_log('SBI Get Transactions Error: ' . $e->getMessage());
    $response['message'] = 'Server error: ' . $e->getMessage();
    echo json_encode($response);
}
?>
