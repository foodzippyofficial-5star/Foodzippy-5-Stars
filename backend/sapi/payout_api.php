<?php
/**
 * Payout API for Vendor Mobile App
 * Handles payout request and status checking
 */

header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: POST, GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');

// Handle OPTIONS request
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit();
}

require 'db.php';

// Get request method
$method = $_SERVER['REQUEST_METHOD'];

// Get input data
$input = json_decode(file_get_contents('php://input'), true);

/**
 * Response helper function
 */
function sendResponse($success, $message, $data = null, $code = 200) {
    http_response_code($code);
    echo json_encode([
        'success' => $success,
        'message' => $message,
        'data' => $data,
        'timestamp' => date('Y-m-d H:i:s')
    ]);
    exit();
}

/**
 * Validate restaurant session/token
 */
function validateVendor($mysqli, $vendor_id, $email) {
    $stmt = $mysqli->prepare("SELECT * FROM rest_details WHERE id = ? AND email = ?");
    $stmt->bind_param("is", $vendor_id, $email);
    $stmt->execute();
    $result = $stmt->get_result();
    
    if ($result->num_rows === 0) {
        sendResponse(false, 'Invalid vendor credentials', null, 401);
    }
    
    return $result->fetch_assoc();
}

/**
 * Calculate vendor earnings and wallet balance (regular + subscription)
 */
function calculateVendorWallet($mysqli, $vendor_id) {
    $regular_sales = $mysqli->query("SELECT SUM((o_total - (d_charge + tip)) - (o_total - (d_charge + tip)) * vcommission/100) as full_total 
                                    FROM tbl_order 
                                    WHERE o_status='completed' AND rest_id={$vendor_id}")->fetch_assoc();

    $subscription_sales = $mysqli->query("SELECT SUM(amount) as full_total 
                                         FROM subscription_orders 
                                         WHERE rest_id={$vendor_id} AND status IN ('active','completed')")->fetch_assoc();

    $payout = $mysqli->query("SELECT SUM(amt) as full_payout 
                              FROM payout_setting 
                              WHERE vid={$vendor_id}")->fetch_assoc();

    $regular_earning = floatval($regular_sales['full_total'] ?? 0);
    $subscription_revenue = floatval($subscription_sales['full_total'] ?? 0);
    $total_earnings = $regular_earning + $subscription_revenue;
    $total_payouts = floatval($payout['full_payout'] ?? 0);
    $wallet_balance = $total_earnings - $total_payouts;

    return array(
        'regular_earning' => $regular_earning,
        'subscription_revenue' => $subscription_revenue,
        'total_earnings' => $total_earnings,
        'total_payouts' => $total_payouts,
        'wallet_balance' => $wallet_balance
    );
}

// Route handling
switch ($method) {
    case 'POST':
        handlePostRequest($mysqli, $input, $set);
        break;
    case 'GET':
        handleGetRequest($mysqli, $set);
        break;
    default:
        sendResponse(false, 'Method not allowed', null, 405);
}

/**
 * Handle POST requests (Create payout request)
 */
function handlePostRequest($mysqli, $input, $set) {
    $action = isset($input['action']) ? $input['action'] : '';
    
    switch ($action) {
        case 'request_payout':
            requestPayout($mysqli, $input, $set);
            break;
        case 'get_wallet_balance':
            getWalletBalance($mysqli, $input, $set);
            break;
        case 'get_bank_details':
            getBankDetails($mysqli, $input);
            break;
        default:
            sendResponse(false, 'Invalid action');
    }
}

/**
 * Handle GET requests (Get payout history)
 */
function handleGetRequest($mysqli, $set) {
    $action = isset($_GET['action']) ? $_GET['action'] : '';
    
    switch ($action) {
        case 'payout_history':
            getPayoutHistory($mysqli, $set);
            break;
        case 'payout_details':
            getPayoutDetails($mysqli, $set);
            break;
        default:
            sendResponse(false, 'Invalid action');
    }
}

/**
 * Request new payout
 */
function requestPayout($mysqli, $input, $set) {
    // Validate required fields
    if (!isset($input['vendor_id']) || !isset($input['email']) || !isset($input['amount'])) {
        sendResponse(false, 'Missing required fields: vendor_id, email, amount', null, 400);
    }
    
    $vendor_id = intval($input['vendor_id']);
    $email = $mysqli->real_escape_string($input['email']);
    $amount = floatval($input['amount']);
    
    // Validate vendor
    $vendor = validateVendor($mysqli, $vendor_id, $email);
    
    // Check bank details
    if (empty($vendor['bank_name']) || empty($vendor['acc_number']) || empty($vendor['ifsc'])) {
        sendResponse(false, 'Please update your bank account details before requesting payout', [
            'bank_details_complete' => false
        ], 400);
    }
    
    // Validate minimum amount
    if ($amount < $set['pstore']) {
        sendResponse(false, "Minimum withdrawal amount is {$set['pstore']} {$set['currency']}", [
            'minimum_amount' => $set['pstore'],
            'currency' => $set['currency']
        ], 400);
    }
    
    // Calculate wallet balance from regular + subscription earnings
    $wallet_data = calculateVendorWallet($mysqli, $vendor_id);
    $wallet_balance = $wallet_data['wallet_balance'];
    
    // Check if vendor has enough balance
    if ($wallet_balance < $amount) {
        sendResponse(false, 'Insufficient wallet balance', [
            'wallet_balance' => number_format($wallet_balance, 2),
            'requested_amount' => number_format($amount, 2),
            'currency' => $set['currency']
        ], 400);
    }
    
    // Create payout request
    $timestamp = date("Y-m-d H:i:s");
    $request_id = substr(md5(microtime()), rand(0, 26), 3) . '-' . $timestamp;
    
    $stmt = $mysqli->prepare("INSERT INTO payout_setting (amt, status, vid, r_date, rid) VALUES (?, 'pending', ?, ?, ?)");
    $stmt->bind_param("diss", $amount, $vendor_id, $timestamp, $request_id);
    
    if ($stmt->execute()) {
        sendResponse(true, 'Payout request submitted successfully', [
            'request_id' => $request_id,
            'amount' => number_format($amount, 2),
            'status' => 'pending',
            'wallet_balance' => number_format($wallet_balance - $amount, 2),
            'regular_earnings' => number_format($wallet_data['regular_earning'], 2),
            'subscription_revenue' => number_format($wallet_data['subscription_revenue'], 2),
            'total_earnings' => number_format($wallet_data['total_earnings'], 2),
            'total_payouts' => number_format($wallet_data['total_payouts'], 2),
            'currency' => $set['currency']
        ]);
    } else {
        sendResponse(false, 'Failed to create payout request: ' . $mysqli->error, null, 500);
    }
}

/**
 * Get wallet balance
 */
function getWalletBalance($mysqli, $input, $set) {
    if (!isset($input['vendor_id']) || !isset($input['email'])) {
        sendResponse(false, 'Missing required fields: vendor_id, email', null, 400);
    }
    
    $vendor_id = intval($input['vendor_id']);
    $email = $mysqli->real_escape_string($input['email']);
    
    // Validate vendor
    validateVendor($mysqli, $vendor_id, $email);
    
    // Calculate wallet balance from regular + subscription earnings
    $wallet_data = calculateVendorWallet($mysqli, $vendor_id);
    $wallet_balance = $wallet_data['wallet_balance'];
    
    sendResponse(true, 'Wallet balance retrieved successfully', [
        'wallet_balance' => number_format($wallet_balance, 2),
        'regular_earnings' => number_format($wallet_data['regular_earning'], 2),
        'subscription_revenue' => number_format($wallet_data['subscription_revenue'], 2),
        'total_earnings' => number_format($wallet_data['total_earnings'], 2),
        'total_payouts' => number_format($wallet_data['total_payouts'], 2),
        'minimum_withdrawal' => $set['pstore'],
        'currency' => $set['currency']
    ]);
}

/**
 * Get bank details
 */
function getBankDetails($mysqli, $input) {
    if (!isset($input['vendor_id']) || !isset($input['email'])) {
        sendResponse(false, 'Missing required fields: vendor_id, email', null, 400);
    }
    
    $vendor_id = intval($input['vendor_id']);
    $email = $mysqli->real_escape_string($input['email']);
    
    // Validate vendor
    $vendor = validateVendor($mysqli, $vendor_id, $email);
    
    $bank_details_complete = !empty($vendor['bank_name']) && !empty($vendor['acc_number']) && 
                            !empty($vendor['ifsc']) && !empty($vendor['receipt_name']);
    
    sendResponse(true, 'Bank details retrieved successfully', [
        'bank_name' => $vendor['bank_name'] ?? '',
        'account_number' => $vendor['acc_number'] ?? '',
        'account_holder_name' => $vendor['receipt_name'] ?? '',
        'ifsc_code' => $vendor['ifsc'] ?? '',
        'upi_id' => $vendor['upi_id'] ?? '',
        'bank_details_complete' => $bank_details_complete
    ]);
}

/**
 * Get payout history
 */
function getPayoutHistory($mysqli, $set) {
    if (!isset($_GET['vendor_id']) || !isset($_GET['email'])) {
        sendResponse(false, 'Missing required parameters: vendor_id, email', null, 400);
    }
    
    $vendor_id = intval($_GET['vendor_id']);
    $email = $mysqli->real_escape_string($_GET['email']);
    
    // Validate vendor
    validateVendor($mysqli, $vendor_id, $email);
    
    // Get payout history
    $limit = isset($_GET['limit']) ? intval($_GET['limit']) : 50;
    $offset = isset($_GET['offset']) ? intval($_GET['offset']) : 0;
    
    $query = "SELECT * FROM payout_setting WHERE vid = {$vendor_id} ORDER BY r_date DESC LIMIT {$limit} OFFSET {$offset}";
    $result = $mysqli->query($query);
    
    $payouts = [];
    while ($row = $result->fetch_assoc()) {
        $payouts[] = [
            'request_id' => $row['rid'],
            'amount' => number_format($row['amt'], 2),
            'status' => ucfirst($row['status']),
            'request_date' => date("F d, Y h:i A", strtotime($row['r_date'])),
            'payment_method' => $row['p_by'] ?? '',
            'payment_proof' => $row['proof'] ?? '',
            'currency' => $set['currency']
        ];
    }
    
    // Get total count
    $total_count = $mysqli->query("SELECT COUNT(*) as total FROM payout_setting WHERE vid = {$vendor_id}")->fetch_assoc()['total'];
    
    sendResponse(true, 'Payout history retrieved successfully', [
        'payouts' => $payouts,
        'total_count' => $total_count,
        'limit' => $limit,
        'offset' => $offset
    ]);
}

/**
 * Get payout details by request ID
 */
function getPayoutDetails($mysqli, $set) {
    if (!isset($_GET['request_id']) || !isset($_GET['vendor_id']) || !isset($_GET['email'])) {
        sendResponse(false, 'Missing required parameters: request_id, vendor_id, email', null, 400);
    }
    
    $request_id = $mysqli->real_escape_string($_GET['request_id']);
    $vendor_id = intval($_GET['vendor_id']);
    $email = $mysqli->real_escape_string($_GET['email']);
    
    // Validate vendor
    $vendor = validateVendor($mysqli, $vendor_id, $email);
    
    // Get payout details
    $result = $mysqli->query("SELECT * FROM payout_setting WHERE rid = '{$request_id}' AND vid = {$vendor_id}");
    
    if ($result->num_rows === 0) {
        sendResponse(false, 'Payout request not found', null, 404);
    }
    
    $payout = $result->fetch_assoc();
    
    sendResponse(true, 'Payout details retrieved successfully', [
        'request_id' => $payout['rid'],
        'amount' => number_format($payout['amt'], 2),
        'status' => ucfirst($payout['status']),
        'request_date' => date("F d, Y h:i A", strtotime($payout['r_date'])),
        'payment_method' => $payout['p_by'] ?? 'Pending',
        'payment_proof' => $payout['proof'] ?? '',
        'bank_details' => [
            'bank_name' => $vendor['bank_name'],
            'account_number' => $vendor['acc_number'],
            'account_holder_name' => $vendor['receipt_name'],
            'ifsc_code' => $vendor['ifsc'],
            'upi_id' => $vendor['upi_id']
        ],
        'currency' => $set['currency']
    ]);
}
?>
