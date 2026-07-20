<?php 
header('Content-Type: application/json');
include '../include/restconfig.php';
require '../include/jwt_helper.php';
require '../include/delivery_distance_earning_helper.php';
require '../include/subscription_distance_earning_helper.php';

ensureDeliveryDistanceEarningColumns($mysqli);
ensureSubscriptionDistanceEarningColumns($mysqli);

// Get delivery boy balance
$input = json_decode(file_get_contents('php://input'), true);

if(!isset($input['rid']) || empty($input['rid'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Rider ID required'
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rid = intval($jwt_claims['rider_id']);
} else {
    $rid = intval($input['rid']);
}

// Get rider info
$rider = $mysqli->query("SELECT * FROM tbl_rider WHERE id={$rid}")->fetch_assoc();
if(!$rider) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'Rider not found'
    ]);
    exit;
}

// Use same KM-based formula as super admin report.
$fare_config = getDeliveryFareConfig($mysqli);
$default_per_km_rate = number_format(floatval($fare_config['per_km_rate'] ?? 0), 2, '.', '');
$default_base_fare = number_format(floatval($fare_config['base_fare'] ?? 0), 2, '.', '');

$regular_earning_expr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)) ELSE 0 END";
$regular_earnings = $mysqli->query("
    SELECT COALESCE(SUM({$regular_earning_expr}), 0) as total 
    FROM tbl_order 
    WHERE rid={$rid} AND LOWER(o_status)='completed'
")->fetch_assoc();

// Subscription earnings
$sub_total = 0;
$sub_table = @$mysqli->query("SHOW TABLES LIKE 'subscription_products'");
if($sub_table && $sub_table->num_rows > 0) {
    $sub_earnings = $mysqli->query("
        SELECT COALESCE(SUM(CASE 
            WHEN rest_to_user_distance_km > 0 THEN 
                (rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)
            ELSE 0 
        END), 0) as total 
        FROM subscription_products 
        WHERE delivery_boy_id={$rid} AND delivery_status='delivered'
    ");
    if($sub_earnings) {
        $sub_row = $sub_earnings->fetch_assoc();
        $sub_total = floatval($sub_row['total']);
    }
}

$total_earnings = floatval($regular_earnings['total']) + $sub_total;

// Total payouts
$payouts = $mysqli->query("
    SELECT COALESCE(SUM(amt), 0) as total 
    FROM payout_ride_setting 
    WHERE rid={$rid} AND status='completed'
")->fetch_assoc();

$total_paid = floatval($payouts['total']);
$available_balance = $total_earnings - $total_paid;

echo json_encode([
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Balance retrieved successfully',
    'rider_id' => $rid,
    'rider_name' => $rider['title'],
    'regular_earnings' => number_format(floatval($regular_earnings['total']), 2),
    'subscription_earnings' => number_format($sub_total, 2),
    'total_earnings' => number_format($total_earnings, 2),
    'total_paid' => number_format($total_paid, 2),
    'balance' => number_format($available_balance, 2),
    'balance_numeric' => $available_balance,
    'currency' => $set['currency']
]);
?>
