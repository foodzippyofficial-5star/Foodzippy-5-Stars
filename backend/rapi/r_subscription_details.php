<?php
/**
 * API: Get Subscription Order Details for Delivery Boy
 * Path: rapi/r_subscription_details.php
 * Method: POST
 * 
 * Purpose: Get detailed information about a specific subscription order
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "order_id": 12
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "Order details fetched successfully",
 *     "order_details": {
 *         "order_id": 12,
 *         "user_id": 419,
 *         "customer_name": "John Doe",
 *         "customer_mobile": "9876543210",
 *         "restaurant_id": 14,
 *         "restaurant_name": "Food House",
 *         "restaurant_mobile": "9999999999",
 *         "restaurant_address": "Branch 1",
 *         "restaurant_lats": "28.5244",
 *         "restaurant_longs": "77.2068",
 *         "plan_title": "5 Day Breakfast Plan",
 *         "plan_days": 5,
 *         "start_date": "2026-03-14",
 *         "end_date": "2026-03-20",
 *         "amount": "500.00",
 *         "payment_method": "online",
 *         "subscription_status": "active",
 *         "delivery_status": "pending",
 *         "delivery_date": "2026-03-16",
 *         "delivery_address": "123 Main St, Apt 4B",
 *         "delivery_lats": "28.7041",
 *         "delivery_longs": "77.1025",
 *         "delivery_city": "Delhi",
 *         "delivery_state": "Delhi",
 *         "delivery_pincode": "110001",
 *         "delivery_landmark": "Near Park",
 *         "order_created_at": "2026-03-14 10:30:00",
 *         "last_delivery_at": null,
 *         "meals": [
 *             {
 *                 "day": 1,
 *                 "meal_type": "breakfast",
 *                 "item_id": 45,
 *                 "item_name": "Aloo Paratha",
 *                 "item_price": "100.00",
 *                 "quantity": 1,
 *                 "status": "pending"
 *             }
 *         ]
 *     }
 * }
 */

require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['rider_id']) || empty($data['order_id'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Rider ID and Order ID are required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($data['rider_id']);
}
$order_id = intval($data['order_id']);

try {
    // Get subscription order
    $order_query = "
        SELECT so.*, 
               u.name as customer_name, 
               u.mobile as customer_mobile,
               rd.title as restaurant_name,
               rd.mobile as restaurant_mobile,
               rd.landmark as restaurant_address,
               rd.lats as restaurant_lats,
               rd.longs as restaurant_longs,
               tsp.title as plan_title,
               tsp.days as plan_days
        FROM subscription_orders so
        LEFT JOIN tbl_user u ON so.user_id = u.id
        LEFT JOIN rest_details rd ON so.rest_id = rd.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        WHERE so.id = $order_id
    ";

    $order_result = $mysqli->query($order_query);
    
    if($order_result->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Subscription order not found!"
        ]);
        exit;
    }

    $order = $order_result->fetch_assoc();

    ensureSubscriptionDeliveryColumns($mysqli);

    // Verify rider has at least one delivery entry in this subscription order.
    $rider_entry_check = $mysqli->query("SELECT COUNT(*) AS cnt FROM subscription_products WHERE order_id = $order_id AND delivery_boy_id = $rider_id");
    $rider_entry_count = ($rider_entry_check && $rider_entry_check->num_rows > 0) ? intval($rider_entry_check->fetch_assoc()['cnt']) : 0;
    if($rider_entry_count <= 0) {
        echo json_encode([
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "This order is not assigned to you!"
        ]);
        exit;
    }

    // Get meal items from subscription_products (actual delivery status)
    $meals = [];
    
    // Fetch individual meals with their current delivery status
    $meals_query = "
         SELECT sp.id as meal_id, sp.meal_type, sp.delivery_date, sp.status as meal_status, sp.delivery_status as entry_delivery_status,
               mi.id as item_id, mi.title as item_name, mi.price as item_price
        FROM subscription_products sp
        LEFT JOIN menu_item mi ON sp.product_id = mi.id
        WHERE sp.order_id = $order_id
        ORDER BY sp.delivery_date ASC, 
                 FIELD(sp.meal_type, 'breakfast', 'lunch', 'dinner') ASC
    ";

    $meals_result = $mysqli->query($meals_query);
    
    if($meals_result && $meals_result->num_rows > 0) {
        // Group meals by delivery date
        $meals_by_date = [];
        while($meal = $meals_result->fetch_assoc()) {
            $delivery_date = $meal['delivery_date'];
            if(!isset($meals_by_date[$delivery_date])) {
                $meals_by_date[$delivery_date] = [];
            }
            
            // Calculate day number from start_date
            $start_date = new DateTime($order['start_date']);
            $meal_date = new DateTime($delivery_date);
            $day_num = ($meal_date->diff($start_date)->days) + 1;
            
            $meals_by_date[$delivery_date][] = [
                "meal_id" => intval($meal['meal_id']),
                "day" => $day_num,
                "meal_type" => $meal['meal_type'] ?? 'N/A',
                "item_id" => isset($meal['item_id']) ? intval($meal['item_id']) : 0,
                "item_name" => $meal['item_name'] ?? 'N/A',
                "item_price" => isset($meal['item_price']) ? floatval($meal['item_price']) : 0,
                "delivery_date" => $delivery_date,
                "status" => $meal['entry_delivery_status'] ?? ($meal['meal_status'] ?? 'pending')
            ];
        }
        
        // Flatten into a single array
        foreach($meals_by_date as $date => $date_meals) {
            foreach($date_meals as $meal) {
                $meals[] = $meal;
            }
        }
    }

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Order details fetched successfully",
        "order_details" => [
            "order_id" => intval($order['id']),
            "user_id" => intval($order['user_id']),
            "customer_name" => $order['customer_name'] ?? 'N/A',
            "customer_mobile" => $order['customer_mobile'] ?? 'N/A',
            "restaurant_id" => intval($order['rest_id']),
            "restaurant_name" => $order['restaurant_name'] ?? 'N/A',
            "restaurant_mobile" => $order['restaurant_mobile'] ?? 'N/A',
            "restaurant_address" => $order['restaurant_address'] ?? 'N/A',
            "restaurant_lats" => $order['restaurant_lats'] ?? 'N/A',
            "restaurant_longs" => $order['restaurant_longs'] ?? 'N/A',
            "plan_title" => $order['plan_title'] ?? 'N/A',
            "plan_days" => intval($order['plan_days']),
            "start_date" => $order['start_date'],
            "end_date" => $order['end_date'],
            "amount" => $order['amount'],
            "payment_method" => $order['method'],
            "subscription_status" => $order['status'],
            "delivery_status" => $order['delivery_status'],
            "delivery_date" => $order['delivery_date'],
            "is_scheduled" => 1,
            "schedule_date" => $order['delivery_date'] ?? ($order['start_date'] ?? ''),
            "schedule_time" => '',
            "schedule_display_date" => !empty($order['delivery_date']) ? date('d M Y', strtotime($order['delivery_date'])) : '',
            "schedule_display_time" => '',
            "order_type" => 'subscription',
            "takeaway_time" => '',
            "estimated_delivery_time" => 0,
            "order_end_time" => null,
            "delivery_address" => $order['delivery_address'],
            "delivery_lats" => $order['delivery_lats'],
            "delivery_longs" => $order['delivery_longs'],
            "delivery_city" => $order['delivery_city'] ?? 'N/A',
            "delivery_state" => $order['delivery_state'] ?? 'N/A',
            "delivery_pincode" => $order['delivery_pincode'] ?? 'N/A',
            "delivery_landmark" => $order['delivery_landmark'] ?? 'N/A',
            "order_created_at" => $order['created_at'],
            "last_delivery_at" => $order['last_delivery_date'],
            "meals" => $meals
        ]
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
