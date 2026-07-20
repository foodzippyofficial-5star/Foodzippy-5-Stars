<?php
/**
 * API: Get Pending Subscription Orders for Delivery Boy
 * Path: rapi/r_subscription_pending.php
 * Method: POST
 * 
 * Purpose: Fetch all pending and ongoing subscription orders assigned to a delivery boy
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "status": "pending"  // Options: pending, ongoing, delivered, all
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "Orders fetched successfully",
 *     "total_pending": 5,
 *     "pending_orders": [
 *         {
 *             "order_id": 12,
 *             "user_id": 419,
 *             "customer_name": "John Doe",
 *             "customer_mobile": "9876543210",
 *             "restaurant_id": 14,
 *             "restaurant_name": "Food House",
 *             "plan_title": "5 Day Breakfast Plan",
 *             "plan_days": 5,
 *             "start_date": "2026-03-14",
 *             "end_date": "2026-03-20",
 *             "days_remaining": 3,
 *             "delivery_address": "123 Main St, Apt 4B",
 *             "delivery_lats": "28.7041",
 *             "delivery_longs": "77.1025",
 *             "delivery_landmark": "Near Park",
 *             "delivery_status": "pending",
 *             "delivery_date": "2026-03-16",
 *             "amount": "500.00",
 *             "payment_method": "online",
 *             "order_created_at": "2026-03-14 10:30:00"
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
$status_filter = isset($data['status']) ? $data['status'] : 'pending';

try {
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

    ensureSubscriptionDeliveryColumns($mysqli);
    autoReassignTimedOutSubscriptionEntries($mysqli, 2, 20);
    processAllOrderAutoEscalations($mysqli, 5, 20, 20);

    // Build status filter based on per-entry status.
    $status_condition = "";
    if($status_filter == 'pending') {
        $status_condition = "AND sp.delivery_status IN ('pending', 'assigned')";
    } else if($status_filter == 'ongoing') {
        $status_condition = "AND sp.delivery_status IN ('accepted', 'picked_up')";
    } else if($status_filter == 'delivered') {
        $status_condition = "AND sp.delivery_status = 'delivered'";
    }

    // Get subscription delivery entries assigned to this rider.
    $query = "
        SELECT so.*, 
               sp.id AS delivery_entry_id,
               sp.meal_type,
               sp.delivery_date AS entry_delivery_date,
               sp.delivery_status AS entry_delivery_status,
               u.name as customer_name, 
               u.mobile as customer_mobile,
               rd.title as restaurant_name,
               rd.rimg as restaurant_img,
               tsp.title as plan_title,
               tsp.days as plan_days,
               DATEDIFF(so.end_date, CURDATE()) as days_remaining
        FROM subscription_products sp
        INNER JOIN subscription_orders so ON so.id = sp.order_id
        LEFT JOIN tbl_user u ON so.user_id = u.id
        LEFT JOIN rest_details rd ON so.rest_id = rd.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        WHERE sp.delivery_boy_id = $rider_id 
        AND so.status = 'active'
        AND sp.is_holiday = 0
        $status_condition
        ORDER BY sp.delivery_date ASC, FIELD(sp.meal_type, 'breakfast','lunch','dinner') ASC, so.created_at DESC
    ";

    $orders_result = $mysqli->query($query);
    
    if($orders_result->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "No pending orders found",
            "total_pending" => 0,
            "pending_orders" => []
        ]);
        exit;
    }

    $orders = [];
    while($order = $orders_result->fetch_assoc()) {
        $orders[] = [
            "delivery_entry_id" => intval($order['delivery_entry_id']),
            "meal_id" => intval($order['delivery_entry_id']),
            "order_id" => intval($order['id']),
            "user_id" => $order['user_id'],
            "customer_name" => $order['customer_name'] ?? 'N/A',
            "customer_mobile" => $order['customer_mobile'] ?? 'N/A',
            "restaurant_id" => $order['rest_id'],
            "restaurant_name" => $order['restaurant_name'] ?? 'N/A',
            "plan_title" => $order['plan_title'] ?? 'N/A',
            "plan_days" => $order['plan_days'],
            "start_date" => $order['start_date'],
            "end_date" => $order['end_date'],
            "days_remaining" => max(0, intval($order['days_remaining'])),
            "delivery_address" => $order['delivery_address'],
            "delivery_lats" => $order['delivery_lats'],
            "delivery_longs" => $order['delivery_longs'],
            "delivery_landmark" => $order['delivery_landmark'],
            "delivery_city" => $order['delivery_city'],
            "delivery_state" => $order['delivery_state'],
            "delivery_pincode" => $order['delivery_pincode'],
            "meal_type" => $order['meal_type'] ?? '',
            "delivery_status" => $order['entry_delivery_status'],
            "entry_delivery_status" => $order['entry_delivery_status'],
            "delivery_date" => $order['entry_delivery_date'],
            "is_scheduled" => 1,
            "schedule_date" => $order['entry_delivery_date'] ?? ($order['start_date'] ?? ''),
            "schedule_time" => '',
            "schedule_display_date" => !empty($order['entry_delivery_date']) ? date('d M Y', strtotime($order['entry_delivery_date'])) : '',
            "schedule_display_time" => '',
            "order_type" => 'subscription',
            "takeaway_time" => '',
            "estimated_delivery_time" => 0,
            "order_end_time" => null,
            "amount" => $order['amount'],
            "payment_method" => $order['method'],
            "order_created_at" => $order['created_at']
        ];
    }

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Orders fetched successfully",
        "total_pending" => count($orders),
        "pending_orders" => $orders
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
