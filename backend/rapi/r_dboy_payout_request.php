<?php 
header('Content-Type: application/json');
include '../include/restconfig.php';
require '../include/jwt_helper.php';
require '../include/delivery_distance_earning_helper.php';
require '../include/subscription_distance_earning_helper.php';

ensureDeliveryDistanceEarningColumns($mysqli);
ensureSubscriptionDistanceEarningColumns($mysqli);

/**
 * API: r_dboy_payout_request.php
 * Purpose: Create a payout request from delivery boy app
 * 
 * Request: POST
 * Body: {
 *   "rider_id": 5,
 *   "amount": 500.00,
 *   "payment_method": "Bank Transfer|UPI|Cash",
 *   "device_id": "ABC123" // Optional - for tracking
 * }
 */

$input = json_decode(file_get_contents('php://input'), true);

// Validate required fields
if(!isset($input['rider_id']) || empty($input['rider_id'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Rider ID required'
    ]);
    exit;
}

if(!isset($input['amount']) || $input['amount'] <= 0) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Valid amount required'
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($input['rider_id']);
}
$amount = floatval($input['amount']);
$payment_method = isset($input['payment_method']) ? mysqli_real_escape_string($mysqli, $input['payment_method']) : 'Bank Transfer';

// Verify rider exists
$rider = $mysqli->query("SELECT * FROM tbl_rider WHERE id={$rider_id}")->fetch_assoc();
if(!$rider) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'Rider not found'
    ]);
    exit;
}

// Get rider's current balance
$fare_config = getDeliveryFareConfig($mysqli);
$default_per_km_rate = number_format(floatval($fare_config['per_km_rate'] ?? 0), 2, '.', '');
$default_base_fare = number_format(floatval($fare_config['base_fare'] ?? 0), 2, '.', '');

$regular_earning_expr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)) ELSE 0 END";
$sub_earning_expr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)) ELSE 0 END";

$regular_earnings = $mysqli->query("
    SELECT COALESCE(SUM({$regular_earning_expr}), 0) as total 
    FROM tbl_order 
	WHERE rid={$rider_id} AND LOWER(o_status)='completed'
")->fetch_assoc();

$sub_total = 0;
$sub_table = @$mysqli->query("SHOW TABLES LIKE 'subscription_products'");
if($sub_table && $sub_table->num_rows > 0) {
    $sub_earnings = $mysqli->query("
        SELECT COALESCE(SUM({$sub_earning_expr}), 0) as total
        FROM subscription_products
        WHERE delivery_boy_id={$rider_id} AND delivery_status='delivered'
    ");
    if($sub_earnings) {
        $sub_row = $sub_earnings->fetch_assoc();
        $sub_total = floatval($sub_row['total']);
    }
}

$total_earnings = floatval($regular_earnings['total']) + $sub_total;

$payouts = $mysqli->query("
    SELECT COALESCE(SUM(amt), 0) as total 
    FROM payout_ride_setting 
    WHERE rid={$rider_id} AND status='completed'
")->fetch_assoc();

$total_paid = floatval($payouts['total']);
$available_balance = $total_earnings - $total_paid;

// Check minimum withdrawal amount
$min_withdrawal = isset($set['pstore']) ? floatval($set['pstore']) : 50;

if($available_balance < $min_withdrawal) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Minimum withdrawal amount is ' . number_format($min_withdrawal, 2) . ' ' . $set['currency'],
        'minimum_amount' => $min_withdrawal,
        'current_balance' => number_format($available_balance, 2),
        'needed_amount' => number_format($min_withdrawal - $available_balance, 2),
        'currency' => $set['currency']
    ]);
    exit;
}

// Check if amount exceeds available balance
if($amount > $available_balance) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Insufficient balance. Maximum available: ' . number_format($available_balance, 2) . ' ' . $set['currency'],
        'available_balance' => number_format($available_balance, 2),
        'requested_amount' => number_format($amount, 2),
        'currency' => $set['currency']
    ]);
    exit;
}

// Check if already pending request
$pending_check = $mysqli->query("
    SELECT id FROM payout_ride_setting 
    WHERE rid={$rider_id} AND status='pending' 
    LIMIT 1
")->fetch_assoc();

if($pending_check) {
    echo json_encode([
        'ResponseCode' => '409',
        'Result' => 'false',
        'ResponseMsg' => 'You already have a pending payout request. Please wait for admin approval.',
        'request_id' => $pending_check['id']
    ]);
    exit;
}

// Generate unique request ID
$request_id = 'DBOY-' . date('YmdHis') . '-' . $rider_id;

// Create payout request with schema-aware columns
$payout_columns = [];
$payout_col_res = $mysqli->query("SHOW COLUMNS FROM payout_ride_setting");
if($payout_col_res) {
    while($col = $payout_col_res->fetch_assoc()) {
        $payout_columns[] = strtolower($col['Field']);
    }
}

$insert_cols = ['rid', 'amt', 'r_date', 'status'];
$insert_vals = [intval($rider_id), floatval($amount), 'NOW()', "'pending'"];

if(in_array('riderid', $payout_columns, true)) {
    $insert_cols[] = 'riderid';
    $insert_vals[] = intval($rider_id);
}
if(in_array('payment_method', $payout_columns, true)) {
    $insert_cols[] = 'payment_method';
    $insert_vals[] = "'{$payment_method}'";
}
if(in_array('p_by', $payout_columns, true)) {
    $insert_cols[] = 'p_by';
    $insert_vals[] = "'{$payment_method}'";
}
if(in_array('rid_request_id', $payout_columns, true)) {
    $insert_cols[] = 'rid_request_id';
    $insert_vals[] = "'{$request_id}'";
}
if(in_array('proof', $payout_columns, true)) {
    $insert_cols[] = 'proof';
    $insert_vals[] = "''";
}

$cols_sql = implode(', ', $insert_cols);
$vals_sql = implode(', ', $insert_vals);
$insert = $mysqli->query("INSERT INTO payout_ride_setting ({$cols_sql}) VALUES ({$vals_sql})");

if($insert) {
    echo json_encode([
        'ResponseCode' => '200',
        'Result' => 'true',
        'ResponseMsg' => 'Payout request created successfully',
        'request_id' => $request_id,
        'rider_id' => $rider_id,
        'amount_requested' => number_format($amount, 2),
        'status' => 'pending',
        'created_at' => date('Y-m-d H:i:s'),
        'expected_approval_time' => 'Within 24-48 hours',
        'currency' => $set['currency']
    ]);
} else {
    echo json_encode([
        'ResponseCode' => '500',
        'Result' => 'false',
        'ResponseMsg' => 'Error creating payout request: ' . $mysqli->error
    ]);
}
?>
