<?php
require 'db.php';
require '../include/jwt_helper.php';
require '../include/delivery_distance_earning_helper.php';
require '../include/subscription_distance_earning_helper.php';

header('Content-Type: application/json');

ensureDeliveryDistanceEarningColumns($mysqli);
ensureSubscriptionDistanceEarningColumns($mysqli);

$data = json_decode(file_get_contents('php://input'), true);
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rid = intval($jwt_claims['rider_id']);
} else {
    $rid = isset($data['rid']) ? intval($data['rid']) : 0;
}

if($rid <= 0) {
    echo json_encode([
        'ResponseCode' => '401',
        'Result' => 'false',
        'ResponseMsg' => 'Something Went wrong  try again !'
    ]);
    mysqli_close($mysqli);
    exit;
}

$riderdata = $mysqli->query("SELECT * FROM tbl_rider WHERE id={$rid} LIMIT 1")->fetch_assoc();
if(!$riderdata) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'Rider not found'
    ]);
    mysqli_close($mysqli);
    exit;
}

$fareConfig = getDeliveryFareConfig($mysqli);
$defaultPerKm = number_format(floatval($fareConfig['per_km_rate'] ?? 0), 2, '.', '');
$defaultBaseFare = number_format(floatval($fareConfig['base_fare'] ?? 0), 2, '.', '');

$regularEarningExpr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$defaultPerKm} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$defaultBaseFare} END)) ELSE 0 END";
$subEarningExpr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$defaultPerKm} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$defaultBaseFare} END)) ELSE 0 END";

$regularStats = $mysqli->query(" 
    SELECT
        COUNT(*) AS completed_orders,
        COALESCE(SUM({$regularEarningExpr}), 0) AS total_earn,
        COALESCE(SUM(tip), 0) AS total_tip
    FROM tbl_order
    WHERE rid={$rid} AND LOWER(o_status)='completed'
")->fetch_assoc();

$totalReceiveOrder = $mysqli->query("SELECT COUNT(*) AS total_orders FROM tbl_order WHERE rid={$rid}")->fetch_assoc();

$subscriptionStats = [
    'completed_orders' => 0,
    'total_earn' => 0
];
$subCheck = @$mysqli->query("SHOW TABLES LIKE 'subscription_products'");
if($subCheck && $subCheck->num_rows > 0) {
    $subResult = $mysqli->query(" 
        SELECT
            COUNT(*) AS completed_orders,
            COALESCE(SUM({$subEarningExpr}), 0) AS total_earn
        FROM subscription_products
        WHERE delivery_boy_id={$rid} AND delivery_status='delivered'
    ");

    if($subResult) {
        $subRow = $subResult->fetch_assoc();
        if(is_array($subRow)) {
            $subscriptionStats['completed_orders'] = intval($subRow['completed_orders'] ?? 0);
            $subscriptionStats['total_earn'] = floatval($subRow['total_earn'] ?? 0);
        }
    }
}

$regularSale = floatval($regularStats['total_earn'] ?? 0);
$subscriptionSale = floatval($subscriptionStats['total_earn'] ?? 0);
$totalSale = $regularSale + $subscriptionSale;
$totalTips = floatval($regularStats['total_tip'] ?? 0);

$ratingData = $mysqli->query(" 
    SELECT COALESCE(AVG(rider_rate), 0) AS rate_rider
    FROM tbl_order
    WHERE rid={$rid} AND LOWER(o_status)='completed' AND rider_rate != 0
")->fetch_assoc();

$codSales = $mysqli->query(" 
    SELECT COALESCE(SUM(o_total), 0) AS full_total
    FROM tbl_order
    WHERE rid={$rid} AND LOWER(o_status)='completed' AND p_method_id=2
")->fetch_assoc();

$payoutCash = $mysqli->query("SELECT COALESCE(SUM(amt), 0) AS full_payouts FROM tbl_cash WHERE rid={$rid}")->fetch_assoc();

$riderCashHand = floatval($codSales['full_total'] ?? 0) - floatval($payoutCash['full_payouts'] ?? 0);
if($riderCashHand < 0) {
    $riderCashHand = 0;
}

$pok = [];
$pok['total_complete_order'] = intval($regularStats['completed_orders'] ?? 0) + intval($subscriptionStats['completed_orders'] ?? 0);
$pok['total_receive_order'] = intval($totalReceiveOrder['total_orders'] ?? 0);
$pok['total_reject_order'] = intval($riderdata['reject'] ?? 0);
$pok['total_sale'] = number_format($totalSale, 2, '.', '');
$pok['regular_sale'] = number_format($regularSale, 2, '.', '');
$pok['subscription_sale'] = number_format($subscriptionSale, 2, '.', '');
$pok['total_tips'] = number_format($totalTips, 2, '.', '');
$pok['rider_rate'] = number_format(floatval($ratingData['rate_rider'] ?? 0), 2, '.', '');
$pok['rider_cash_hand'] = number_format($riderCashHand, 2, '.', '');

$returnArr = [
    'order_data' => $pok,
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Order Status Get Successfully!!!!!'
];

echo json_encode($returnArr);
mysqli_close($mysqli);
?>
