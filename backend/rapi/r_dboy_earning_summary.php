<?php 
header('Content-Type: application/json');
include '../include/restconfig.php';
require '../include/jwt_helper.php';
require '../include/delivery_distance_earning_helper.php';
require '../include/subscription_distance_earning_helper.php';

ensureDeliveryDistanceEarningColumns($mysqli);
ensureSubscriptionDistanceEarningColumns($mysqli);

/**
 * API: r_dboy_earning_summary.php
 * Purpose: Get comprehensive earning summary for a delivery boy
 * UPDATED: Now uses KM-based earning for both regular AND subscription orders
 * STRICT RULE: No earning when travel km = 0
 * 
 * Request: POST
 * Body: {
 *   "rider_id": 5,
 *   "start_date": "2024-01-01",  // Optional
 *   "end_date": "2024-12-31"     // Optional
 * }
 */

$input = json_decode(file_get_contents('php://input'), true);

if(!isset($input['rider_id']) || empty($input['rider_id'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Rider ID required'
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($input['rider_id']);
}
$start_date = isset($input['start_date']) ? trim((string)$input['start_date']) : '';
$end_date = isset($input['end_date']) ? trim((string)$input['end_date']) : '';

$start_date_ok = '';
$end_date_ok = '';

if($start_date !== '') {
    $sd = DateTime::createFromFormat('Y-m-d', $start_date);
    if($sd && $sd->format('Y-m-d') === $start_date) {
        $start_date_ok = $start_date;
    }
}

if($end_date !== '') {
    $ed = DateTime::createFromFormat('Y-m-d', $end_date);
    if($ed && $ed->format('Y-m-d') === $end_date) {
        $end_date_ok = $end_date;
    }
}

// Validate rider exists
$rider = $mysqli->query("SELECT * FROM tbl_rider WHERE id={$rider_id}")->fetch_assoc();
if(!$rider) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'Rider not found'
    ]);
    exit;
}

// Build date filters
$date_filter_regular = '';
$date_filter_sub = '';
$invalid_range = (!empty($start_date_ok) && !empty($end_date_ok) && $start_date_ok > $end_date_ok);

if($invalid_range) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Invalid date range: start_date should be less than or equal to end_date'
    ]);
    exit;
}

if(!empty($start_date_ok) && !empty($end_date_ok)) {
    $date_filter_regular = " AND DATE(odate) BETWEEN '{$start_date_ok}' AND '{$end_date_ok}'";
    $date_filter_sub = " AND DATE(created_at) BETWEEN '{$start_date_ok}' AND '{$end_date_ok}'";
} elseif(!empty($start_date_ok)) {
    $date_filter_regular = " AND DATE(odate) >= '{$start_date_ok}'";
    $date_filter_sub = " AND DATE(created_at) >= '{$start_date_ok}'";
} elseif(!empty($end_date_ok)) {
    $date_filter_regular = " AND DATE(odate) <= '{$end_date_ok}'";
    $date_filter_sub = " AND DATE(created_at) <= '{$end_date_ok}'";
}

// Get fare config for per-km calculation
$fare_config = getDeliveryFareConfig($mysqli);
$default_per_km_rate = number_format(floatval($fare_config['per_km_rate'] ?? 0), 2, '.', '');
$default_base_fare = number_format(floatval($fare_config['base_fare'] ?? 0), 2, '.', '');

$regular_earning_expr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)) ELSE 0 END";
$sub_earning_expr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)) ELSE 0 END";

// Regular food orders stats - with distance metrics
$regular_stats = $mysqli->query("
    SELECT 
        COUNT(*) as order_count,
        COALESCE(SUM(o_total), 0) as total_order_value,
        COALESCE(SUM(d_charge), 0) as delivery_charges,
        COALESCE(SUM(tip), 0) as tips,
        COALESCE(SUM(rest_to_user_distance_km), 0) as total_distance_km,
        COALESCE(SUM({$regular_earning_expr}), 0) as distance_based_earnings,
        COALESCE(SUM({$regular_earning_expr}), 0) as commission_earned
    FROM tbl_order 
    WHERE rid={$rider_id} AND LOWER(o_status)='completed'{$date_filter_regular}
")->fetch_assoc();

// Subscription orders stats aligned with admin KM logic
$sub_stats = [
    'order_count' => 0,
    'total_km' => 0,
    'total_earnings' => 0,
    'deliveries_with_km' => 0,
    'deliveries_without_km' => 0
];

$sub_check = @$mysqli->query("SHOW TABLES LIKE 'subscription_products'");
if($sub_check && $sub_check->num_rows > 0) {
    $sub_query = $mysqli->query("
        SELECT
            COUNT(*) AS order_count,
            COALESCE(SUM(rest_to_user_distance_km), 0) AS total_km,
            COALESCE(SUM({$sub_earning_expr}), 0) AS total_earnings,
            SUM(CASE WHEN rest_to_user_distance_km > 0 THEN 1 ELSE 0 END) AS deliveries_with_km,
            SUM(CASE WHEN rest_to_user_distance_km <= 0 THEN 1 ELSE 0 END) AS deliveries_without_km
        FROM subscription_products
        WHERE delivery_boy_id={$rider_id} AND delivery_status='delivered'{$date_filter_sub}
    ");

    if($sub_query) {
        $sub_row = $sub_query->fetch_assoc();
        if(is_array($sub_row)) {
            $sub_stats['order_count'] = intval($sub_row['order_count'] ?? 0);
            $sub_stats['total_km'] = floatval($sub_row['total_km'] ?? 0);
            $sub_stats['total_earnings'] = floatval($sub_row['total_earnings'] ?? 0);
            $sub_stats['deliveries_with_km'] = intval($sub_row['deliveries_with_km'] ?? 0);
            $sub_stats['deliveries_without_km'] = intval($sub_row['deliveries_without_km'] ?? 0);
        }
    }
}

// Get additional stats from subscription_products for compatibility
$sub_additional_stats = [
    'distance_based_earnings' => $sub_stats['total_earnings'],
    'deliveries_with_km' => $sub_stats['deliveries_with_km'],
    'deliveries_without_km' => $sub_stats['deliveries_without_km']
];

// Payout history
$payouts = $mysqli->query("
    SELECT COALESCE(SUM(amt), 0) as total_paid 
    FROM payout_ride_setting 
    WHERE rid={$rider_id} AND status='completed'
")->fetch_assoc();

// Calculate totals
$total_regular_orders = intval($regular_stats['order_count']);
$total_sub_orders = intval($sub_stats['order_count']);
$total_orders = $total_regular_orders + $total_sub_orders;

$regular_earnings = floatval($regular_stats['commission_earned']);
$sub_earnings = floatval($sub_stats['total_earnings']); // Now km-based
$total_earnings = $regular_earnings + $sub_earnings;

$total_paid = floatval($payouts['total_paid']);
$available_balance = $total_earnings - $total_paid;

// Calculate total distance (regular + subscription)
$total_distance_km = floatval($regular_stats['total_distance_km']) + floatval($sub_stats['total_km']);

// Rating
$rating_query = $mysqli->query("
    SELECT 
        COUNT(*) as rating_count,
        COALESCE(AVG(rider_rate), 0) as avg_rating
    FROM tbl_order 
    WHERE rid={$rider_id} AND LOWER(o_status)='completed' AND rider_rate != 0
")->fetch_assoc();

echo json_encode([
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Earning summary retrieved successfully',
    'rider_info' => [
        'rider_id' => $rider_id,
        'rider_name' => $rider['title'],
        'rating' => number_format(floatval($rating_query['avg_rating']), 2),
        'rating_count' => intval($rating_query['rating_count'])
    ],
    'per_km_rate_config' => [
        'per_km_rate' => number_format($fare_config['per_km_rate'], 2),
        'base_fare' => number_format($fare_config['base_fare'], 2)
    ],
    'regular_food_orders' => [
        'order_count' => $total_regular_orders,
        'total_order_value' => number_format(floatval($regular_stats['total_order_value']), 2),
        'delivery_charges' => number_format(floatval($regular_stats['delivery_charges']), 2),
        'tips' => number_format(floatval($regular_stats['tips']), 2),
        'total_distance_km' => number_format(floatval($regular_stats['total_distance_km']), 3),
        'distance_based_earnings' => number_format(floatval($regular_stats['distance_based_earnings']), 2),
        'earnings' => number_format($regular_earnings, 2),
        'earnings_breakdown' => [
            'distance_based' => number_format(floatval($regular_stats['distance_based_earnings']), 2),
            'commission_fallback' => number_format($regular_earnings - floatval($regular_stats['distance_based_earnings']), 2)
        ]
    ],
    'subscription_orders' => [
        'order_count' => $total_sub_orders,
        'total_distance_km' => number_format(floatval($sub_stats['total_km']), 3),
        'earnings' => number_format($sub_earnings, 2),
        'deliveries_with_km' => intval($sub_additional_stats['deliveries_with_km']),
        'deliveries_without_km' => intval($sub_additional_stats['deliveries_without_km']),
        'earning_method' => 'km_based',
        'note' => 'Earnings calculated based on KM traveled. Zero earning for deliveries with 0 km.'
    ],
    'summary' => [
        'total_orders' => $total_orders,
        'total_distance_km' => number_format($total_distance_km, 3),
        'total_regular_earnings' => number_format($regular_earnings, 2),
        'total_subscription_earnings' => number_format($sub_earnings, 2),
        'total_earnings' => number_format($total_earnings, 2),
        'total_paid_out' => number_format($total_paid, 2),
        'available_balance' => number_format($available_balance, 2),
        'currency' => $set['currency'],
        'earning_rule' => 'KM-based for all orders. No earning when travel km = 0.'
    ],
    'filter_applied' => [
        'start_date' => $start_date_ok ?: 'all-time',
        'end_date' => $end_date_ok ?: 'all-time'
    ]
]);
?>
