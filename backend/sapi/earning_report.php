<?php 
/**
 * Vendor Earning Report API
 * 
 * This API provides detailed earning report for restaurant/vendor
 * Can be filtered by date range
 * 
 * @author FoodZippy
 * @version 1.0
 */

require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
header('Content-type: application/json');
ini_set('display_errors', 1); 
ini_set('display_startup_errors', 1); 
error_reporting(E_ALL);

// Get JSON input
$data = json_decode(file_get_contents('php://input'), true);

// Validate required parameters - accept both 'sid' and 'rest_id'
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $sid = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $sid = '';
    if (isset($data['sid'])) {
        $sid = $mysqli->real_escape_string($data['sid']);
    } elseif (isset($data['rest_id'])) {
        $sid = $mysqli->real_escape_string($data['rest_id']);
    }
}

$start_date = isset($data['start_date']) ? $mysqli->real_escape_string($data['start_date']) : '';
$end_date = isset($data['end_date']) ? $mysqli->real_escape_string($data['end_date']) : '';

// Check if store ID is provided
if (empty($sid)) {
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required! Use 'sid' or 'rest_id' parameter."
    );
    echo json_encode($returnArr);
    exit();
}

// Verify restaurant exists
$restaurant = $mysqli->query("SELECT * FROM rest_details WHERE id=" . $sid);
if ($restaurant->num_rows == 0) {
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "Restaurant not found!"
    );
    echo json_encode($returnArr);
    exit();
}
$rest_data = $restaurant->fetch_assoc();

// Get currency setting
$settingsQuery = $mysqli->query("SELECT * FROM tbl_setting");
$currency = '₹'; // Default currency
if ($settingsQuery && $settings = $settingsQuery->fetch_assoc()) {
    $currency = isset($settings['currency']) ? $settings['currency'] : '₹';
}

// Build query based on date filter
$query = "SELECT * FROM `tbl_order` WHERE rest_id=" . $sid . " AND o_status='Completed'";

if (!empty($start_date) && !empty($end_date)) {
    $query .= " AND DATE(odate) BETWEEN '" . $start_date . "' AND '" . $end_date . "'";
} elseif (!empty($start_date)) {
    $query .= " AND DATE(odate) >= '" . $start_date . "'";
} elseif (!empty($end_date)) {
    $query .= " AND DATE(odate) <= '" . $end_date . "'";
}

$query .= " ORDER BY odate DESC";

// Build subscription revenue query (same date-filter window)
$subscription_query = "SELECT COUNT(*) as total_orders, SUM(amount) as total_revenue FROM subscription_orders WHERE rest_id=" . $sid . " AND status IN ('active','completed')";

if (!empty($start_date) && !empty($end_date)) {
    $subscription_query .= " AND DATE(created_at) BETWEEN '" . $start_date . "' AND '" . $end_date . "'";
} elseif (!empty($start_date)) {
    $subscription_query .= " AND DATE(created_at) >= '" . $start_date . "'";
} elseif (!empty($end_date)) {
    $subscription_query .= " AND DATE(created_at) <= '" . $end_date . "'";
}

$subscription_result = $mysqli->query($subscription_query);
$subscription_data = $subscription_result ? $subscription_result->fetch_assoc() : array('total_orders' => 0, 'total_revenue' => 0);
$total_subscription_orders = intval($subscription_data['total_orders'] ?? 0);
$total_subscription_revenue = floatval($subscription_data['total_revenue'] ?? 0);

// Execute query
$stmt = $mysqli->query($query);

if (!$stmt) {
    $returnArr = array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database error: " . $mysqli->error
    );
    echo json_encode($returnArr);
    exit();
}

// Prepare response data
$orders = array();
$total_earning = 0;
$total_orders = 0;
$total_amount = 0;
$total_delivery_charge = 0;
$total_delivery_tip = 0;
$total_admin_commission = 0;

while ($row = $stmt->fetch_assoc()) {
    // Get customer data
    $user_query = $mysqli->query("SELECT * FROM tbl_user WHERE id=" . $row['uid']);
    $user_data = $user_query->fetch_assoc();
    
    // Calculate commission and earning for this order
    $order_subtotal = $row['o_total'] - ($row['d_charge'] + $row['tip']);
    $admin_commission = ($order_subtotal * $row['vcommission']) / 100;
    $vendor_earning = $order_subtotal - $admin_commission;
    
    // Add to totals
    $total_earning += $vendor_earning;
    $total_amount += $row['o_total'];
    $total_delivery_charge += $row['d_charge'];
    $total_delivery_tip += $row['tip'];
    $total_admin_commission += $admin_commission;
    $total_orders++;
    
    // Prepare order data
    $order_data = array(
        "order_id" => $row['id'],
        "order_number" => "#" . str_pad($row['id'], 6, '0', STR_PAD_LEFT),
        "order_date" => date("M d, Y h:i A", strtotime($row['odate'])),
        "order_date_raw" => $row['odate'],
        "customer_name" => isset($user_data['name']) ? $user_data['name'] : 'N/A',
        "customer_email" => isset($user_data['email']) ? $user_data['email'] : '',
        "customer_phone" => isset($user_data['mobile']) ? $user_data['mobile'] : '',
        "order_total" => number_format((float)$row['o_total'], 2, '.', ''),
        "delivery_charge" => number_format((float)$row['d_charge'], 2, '.', ''),
        "delivery_tip" => number_format((float)$row['tip'], 2, '.', ''),
        "admin_commission_rate" => $row['vcommission'] . "%",
        "admin_commission_amount" => number_format((float)$admin_commission, 2, '.', ''),
        "vendor_earning" => number_format((float)$vendor_earning, 2, '.', ''),
        "payment_method" => $row['p_method_id'],
        "order_status" => $row['o_status'],
        "currency" => $currency
    );
    
    $orders[] = $order_data;
}

// Calculate summary statistics
$combined_total_earning = $total_earning + $total_subscription_revenue;

$summary = array(
    "total_orders" => $total_orders,
    "total_orders_with_subscription" => ($total_orders + $total_subscription_orders),
    "total_regular_orders" => $total_orders,
    "total_subscription_orders" => $total_subscription_orders,
    "total_amount" => number_format((float)$total_amount, 2, '.', ''),
    "total_delivery_charge" => number_format((float)$total_delivery_charge, 2, '.', ''),
    "total_delivery_tip" => number_format((float)$total_delivery_tip, 2, '.', ''),
    "total_admin_commission" => number_format((float)$total_admin_commission, 2, '.', ''),
    "total_regular_earning" => number_format((float)$total_earning, 2, '.', ''),
    "total_subscription_revenue" => number_format((float)$total_subscription_revenue, 2, '.', ''),
    "total_earning" => number_format((float)$combined_total_earning, 2, '.', ''),
    "total_combined_earning" => number_format((float)$combined_total_earning, 2, '.', ''),
    "currency" => $currency,
    "currency_symbol" => $currency
);

// Add date filter info if applied
if (!empty($start_date) || !empty($end_date)) {
    $summary['date_filter_applied'] = true;
    $summary['start_date'] = $start_date;
    $summary['end_date'] = $end_date;
} else {
    $summary['date_filter_applied'] = false;
}

// Prepare final response
if ($total_orders > 0) {
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Earning report retrieved successfully!",
        "restaurant_name" => $rest_data['title'],
        "restaurant_id" => $sid,
        "summary" => $summary,
        "subscription_summary" => array(
            "total_subscription_orders" => $total_subscription_orders,
            "total_subscription_revenue" => number_format((float)$total_subscription_revenue, 2, '.', ''),
            "currency" => $currency
        ),
        "orders" => $orders
    );
} else {
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "No completed orders found for the selected period.",
        "restaurant_name" => $rest_data['title'],
        "restaurant_id" => $sid,
        "summary" => $summary,
        "subscription_summary" => array(
            "total_subscription_orders" => $total_subscription_orders,
            "total_subscription_revenue" => number_format((float)$total_subscription_revenue, 2, '.', ''),
            "currency" => $currency
        ),
        "orders" => array()
    );
}

echo json_encode($returnArr);
mysqli_close($mysqli);
?>
