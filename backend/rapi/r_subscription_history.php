<?php
/**
 * API: Get Subscription Delivery History for Delivery Boy
 * Path: rapi/r_subscription_history.php
 * Method: POST
 * 
 * Purpose: Get delivery history for a delivery boy (delivered, ongoing, rejected orders)
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "limit": 10,  // Optional: default 10
 *     "offset": 0,  // Optional: default 0 for pagination
 *     "filter_date": "2026-03-16"  // Optional: filter by specific date
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "History fetched successfully",
 *     "total_completed": 15,
 *     "total_earnings": "2500.00",
 *     "history": [
 *         {
 *             "order_id": 10,
 *             "customer_name": "Jane Smith",
 *             "customer_mobile": "9876543210",
 *             "restaurant_name": "Food House",
 *             "amount": "500.00",
 *             "delivery_status": "delivered",
 *             "completed_date": "2026-03-15",
 *             "completed_time": "14:30:45",
 *             "plan_title": "5 Day Breakfast Plan",
 *             "delivery_address": "456 Oak Ave, Suite 2"
 *         }
 *     ]
 * }
 */

require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['rider_id'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Rider ID is required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($data['rider_id']);
}
$limit = isset($data['limit']) ? intval($data['limit']) : 10;
$offset = isset($data['offset']) ? intval($data['offset']) : 0;
$filter_date = isset($data['filter_date']) ? $data['filter_date'] : null;

try {
    ensureSubscriptionDeliveryColumns($mysqli);

    // Verify rider exists
    $rider_check = $mysqli->query("SELECT id, title FROM tbl_rider WHERE id = $rider_id");
    if($rider_check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Delivery boy not found!"
        ]);
        exit;
    }

    // Build date filters for queries with and without table alias
    $date_condition_plain = "";
    $date_condition_alias = "";
    if($filter_date) {
        $safe_filter_date = $mysqli->real_escape_string($filter_date);
        $date_condition_plain = "AND DATE(created_at) = '$safe_filter_date'";
        $date_condition_alias = "AND DATE(so.created_at) = '$safe_filter_date'";
    }

// Get total count (delivered and active picked-up/accepted entries)
        $count_query = "
        SELECT COUNT(*) as total 
        FROM subscription_products sp
        INNER JOIN subscription_orders so ON so.id = sp.order_id
        WHERE sp.delivery_boy_id = $rider_id 
        AND sp.delivery_status IN ('delivered', 'accepted', 'picked_up')
        AND so.status = 'active'
        " . (!empty($date_condition_plain) ? str_replace('created_at', 'sp.delivery_date', $date_condition_plain) : '') . "
    ";

    $count_result = $mysqli->query($count_query)->fetch_assoc();
    $total_records = intval($count_result['total']);

// Get earnings approximation from item prices (only delivered entries)
        $earnings_query = "
        SELECT SUM(COALESCE(mi.price, 0)) as total_earnings 
        FROM subscription_products sp
        INNER JOIN subscription_orders so ON so.id = sp.order_id
        LEFT JOIN menu_item mi ON mi.id = sp.product_id
        WHERE sp.delivery_boy_id = $rider_id 
        AND sp.delivery_status = 'delivered'
        AND so.status = 'active'
        " . (!empty($date_condition_plain) ? str_replace('created_at', 'sp.delivery_date', $date_condition_plain) : '') . "
    ";

    $earnings_result = $mysqli->query($earnings_query)->fetch_assoc();
    $total_earnings = $earnings_result['total_earnings'] ?? 0;

    // Get delivery entry history
    $history_query = "
        SELECT so.*, 
               sp.id AS delivery_entry_id,
               sp.meal_type,
               sp.delivery_date AS entry_delivery_date,
               sp.delivery_status AS entry_delivery_status,
               mi.price AS item_price,
               u.name as customer_name, 
               u.mobile as customer_mobile,
               rd.title as restaurant_name,
               tsp.title as plan_title
        FROM subscription_products sp
        INNER JOIN subscription_orders so ON so.id = sp.order_id
        LEFT JOIN menu_item mi ON mi.id = sp.product_id
        LEFT JOIN tbl_user u ON so.user_id = u.id
        LEFT JOIN rest_details rd ON so.rest_id = rd.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        WHERE sp.delivery_boy_id = $rider_id 
        AND sp.delivery_status IN ('delivered', 'accepted', 'picked_up')
        " . (!empty($date_condition_alias) ? str_replace('so.created_at', 'sp.delivery_date', $date_condition_alias) : '') . "
        ORDER BY sp.delivery_date DESC, FIELD(sp.meal_type, 'breakfast','lunch','dinner') ASC, sp.updated_at DESC
        LIMIT $limit OFFSET $offset
    ";

    $history_result = $mysqli->query($history_query);
    
    $history = [];
    if($history_result->num_rows > 0) {
        while($record = $history_result->fetch_assoc()) {
            $delivery_date = $record['entry_delivery_date'] ?? $record['created_at'];
            $history[] = [
                "delivery_entry_id" => intval($record['delivery_entry_id']),
                "meal_id" => intval($record['delivery_entry_id']),
                "order_id" => intval($record['id']),
                "customer_name" => $record['customer_name'] ?? 'N/A',
                "customer_mobile" => $record['customer_mobile'] ?? 'N/A',
                "restaurant_name" => $record['restaurant_name'] ?? 'N/A',
                "amount" => floatval($record['item_price'] ?? 0),
                "meal_type" => $record['meal_type'] ?? '',
                "delivery_status" => $record['entry_delivery_status'],
                "completed_date" => $delivery_date ? date('Y-m-d', strtotime($delivery_date)) : null,
                "completed_time" => $delivery_date ? date('H:i:s', strtotime($delivery_date)) : null,
                "is_scheduled" => 1,
                "schedule_date" => $record['entry_delivery_date'] ?? ($record['start_date'] ?? ''),
                "schedule_time" => '',
                "schedule_display_date" => !empty($record['entry_delivery_date']) ? date('d M Y', strtotime($record['entry_delivery_date'])) : '',
                "schedule_display_time" => '',
                "order_type" => 'subscription',
                "takeaway_time" => '',
                "estimated_delivery_time" => 0,
                "order_end_time" => null,
                "plan_title" => $record['plan_title'] ?? 'N/A',
                "delivery_address" => $record['delivery_address'] ?? 'N/A'
            ];
        }
    }

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "History fetched successfully",
        "total_completed" => $total_records,
        "total_earnings" => strval($total_earnings),
        "page_info" => [
            "limit" => $limit,
            "offset" => $offset,
            "has_more" => ($offset + $limit) < $total_records
        ],
        "history" => $history
    ]);

} catch(Exception $e) {
    http_response_code(500);
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Error: " . $e->getMessage()
    ]);
}
?>
