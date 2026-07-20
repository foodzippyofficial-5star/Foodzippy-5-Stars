<?php
/**
 * API: Mark Subscription Order Delivery as Delivered
 * Path: rapi/r_subscription_complete.php
 * Method: POST
 * 
 * Purpose: Mark a subscription order delivery as delivered by delivery boy (on_the_way → delivered)
 * Note: All meals must be marked as delivered first via r_update_meal_status.php
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "order_id": 12,
 *     "notes": "Delivered at entry door",
 *     "delivery_date": "2026-03-16"  // Optional: auto-set to today if not provided
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "Delivery marked as delivered",
 *     "delivery_info": {
 *         "order_id": 12,
 *         "user_id": 419,
 *         "customer_name": "John Doe",
 *         "delivery_status": "delivered",
 *         "completed_date": "2026-03-16",
 *         "completed_time": "14:30:45"
 *     }
 * }
 * 
 * Error Cases:
 * 401 - Missing required fields
 * 403 - Order not assigned to this rider
 * 404 - Order not found
 * 409 - Order already delivered/cancelled/rejected
 */

require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
require dirname( dirname(__FILE__) ).'/include/subscription_distance_earning_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['rider_id']) || (empty($data['order_id']) && empty($data['delivery_entry_id']) && empty($data['meal_id']))) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Rider ID and (Order ID or Delivery Entry ID) are required!"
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
$delivery_entry_id = isset($data['delivery_entry_id']) ? intval($data['delivery_entry_id']) : 0;
if($delivery_entry_id <= 0 && !empty($data['meal_id'])) {
    $delivery_entry_id = intval($data['meal_id']);
}
$notes = isset($data['notes']) ? trim($data['notes']) : '';
$delivery_date = isset($data['delivery_date']) ? $data['delivery_date'] : date('Y-m-d');

try {
    ensureSubscriptionDeliveryColumns($mysqli);

    if($delivery_entry_id <= 0 && $order_id > 0) {
        $safe_delivery_date = $mysqli->real_escape_string($delivery_date);
        $pick_entry = $mysqli->query("SELECT id FROM subscription_products WHERE order_id = {$order_id} AND delivery_boy_id = {$rider_id} AND is_holiday = 0 AND delivery_status IN ('accepted', 'picked_up') AND delivery_date = '{$safe_delivery_date}' ORDER BY FIELD(meal_type, 'breakfast','lunch','dinner') ASC, id ASC LIMIT 1");
        if($pick_entry && $pick_entry->num_rows > 0) {
            $delivery_entry_id = intval($pick_entry->fetch_assoc()['id']);
        }
    }

    if($delivery_entry_id <= 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "No completable delivery entry found!"
        ]);
        exit;
    }

    $entry_q = $mysqli->query("SELECT sp.id, sp.order_id, sp.meal_type, sp.delivery_date, sp.delivery_boy_id, sp.delivery_status, so.user_id, so.status, so.start_date FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE sp.id = {$delivery_entry_id} LIMIT 1");
    if(!$entry_q || $entry_q->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Delivery entry not found!"
        ]);
        exit;
    }

    $entry = $entry_q->fetch_assoc();
    $order_id = intval($entry['order_id']);

    if(intval($entry['delivery_boy_id']) != $rider_id) {
        echo json_encode([
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "This delivery entry is not assigned to you!"
        ]);
        exit;
    }

    if(!in_array($entry['delivery_status'], ['accepted', 'picked_up'])) {
        echo json_encode([
            "ResponseCode" => "409",
            "Result" => "false",
            "ResponseMsg" => "Delivery entry must be in 'accepted' or 'picked_up' status. Current status: " . $entry['delivery_status'],
            "current_status" => $entry['delivery_status']
        ]);
        exit;
    }

    if($entry['status'] != 'active') {
        echo json_encode([
            "ResponseCode" => "409",
            "Result" => "false",
            "ResponseMsg" => "Subscription is no longer active (Status: " . $entry['status'] . ")"
        ]);
        exit;
    }

    $safe_delivery_date = $mysqli->real_escape_string($entry['delivery_date']);
    $update_entry = "UPDATE subscription_products SET status = 'delivered', delivery_status = 'delivered', delivered_at = NOW(), notes = '" . $mysqli->real_escape_string($notes) . "', updated_at = NOW() WHERE id = {$delivery_entry_id}";
    if(!$mysqli->query($update_entry)) {
        throw new Exception("Failed to update delivery entry: " . $mysqli->error);
    }

    // Calculate distance-based earning for delivered subscription — queued
    // (computeSubscriptionDeliveryDistanceEarning() makes a real Google Routes
    // API call; the result is never used in this response).
    try {
        queueSubscriptionDistanceEarning($mysqli, $delivery_entry_id);
    } catch(Exception $earning_error) {
        // Log error but don't fail the delivery status update
        error_log("Failed to calculate subscription earning for delivery entry $delivery_entry_id: " . $earning_error->getMessage());
    }

    $meals_check = $mysqli->query(" 
        SELECT COUNT(*) as total,
               SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as delivered_count,
               SUM(CASE WHEN status IN ('holiday', 'skipped') THEN 1 ELSE 0 END) as skipped_count
        FROM subscription_products
        WHERE order_id = {$order_id}
        AND delivery_date = '{$safe_delivery_date}'
    ")->fetch_assoc();

    $deliverable_meals = intval($meals_check['total']) - intval($meals_check['skipped_count']);
    $all_meals_delivered = ($deliverable_meals <= 0) ? true : (intval($meals_check['delivered_count']) >= $deliverable_meals);

    if($all_meals_delivered) {
        $mysqli->query("UPDATE subscription_orders SET delivery_status = 'delivered', last_delivery_date = NOW(), delivery_date = '{$safe_delivery_date}', updated_at = NOW() WHERE id = {$order_id}");
    } else {
        $mysqli->query("UPDATE subscription_orders SET delivery_status = 'on_the_way', delivery_date = '{$safe_delivery_date}', updated_at = NOW() WHERE id = {$order_id}");
    }

    $active_task_q = $mysqli->query("SELECT COUNT(*) AS cnt FROM subscription_products WHERE delivery_boy_id = {$rider_id} AND delivery_status IN ('assigned','accepted','picked_up')");
    $active_task = ($active_task_q && $active_task_q->num_rows > 0) ? intval($active_task_q->fetch_assoc()['cnt']) : 0;
    if($active_task <= 0) {
        refreshRiderAssignStateByLoad($mysqli, $rider_id);
    }

    $updated_order = $mysqli->query(" 
        SELECT so.*, u.name as customer_name
        FROM subscription_orders so
        LEFT JOIN tbl_user u ON so.user_id = u.id
        WHERE so.id = {$order_id}
    ")->fetch_assoc();

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Delivery entry marked as delivered successfully.",
        "delivery_info" => [
            "order_id" => $updated_order['id'],
            "delivery_entry_id" => $delivery_entry_id,
            "meal_id" => $delivery_entry_id,
            "meal_type" => $entry['meal_type'] ?? '',
            "user_id" => $updated_order['user_id'],
            "customer_name" => $updated_order['customer_name'],
            "delivery_status" => 'delivered',
            "completed_date" => date('Y-m-d', strtotime($updated_order['last_delivery_date'])),
            "completed_time" => date('H:i:s', strtotime($updated_order['last_delivery_date'])),
            "is_scheduled" => 1,
            "schedule_date" => $entry['delivery_date'] ?? ($updated_order['start_date'] ?? ''),
            "schedule_time" => '',
            "schedule_display_date" => !empty($entry['delivery_date']) ? date('d M Y', strtotime($entry['delivery_date'])) : '',
            "schedule_display_time" => '',
            "order_type" => 'subscription',
            "takeaway_time" => '',
            "estimated_delivery_time" => 0,
            "order_end_time" => null,
            "meals_stats" => $meals_check
        ]
    ]);

    if($all_meals_delivered) {
        notifyUserDelivered($mysqli, 'subscription', $order_id, intval($entry['user_id']));
    }

} catch(Exception $e) {
    http_response_code(500);
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Error: " . $e->getMessage()
    ]);
}
?>
