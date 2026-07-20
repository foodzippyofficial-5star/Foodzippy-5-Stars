<?php
/**
 * API: Update Individual Meal Delivery Status
 * Path: rapi/r_update_meal_status.php
 * Method: POST
 * 
 * Purpose: Mark individual meal as delivered while delivery boy is making delivery
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "order_id": 7,
 *     "meal_id": 123,  // subscription_products.id
 *     "status": "delivered"  // Options: scheduled, delivered, skipped
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "Meal status updated successfully",
 *     "meal_id": 123,
 *     "meal_type": "breakfast",
 *     "new_status": "delivered",
 *     "all_meals_delivered": false
 * }
 */

require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
require dirname( dirname(__FILE__) ).'/include/subscription_distance_earning_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['rider_id']) || empty($data['order_id']) || empty($data['meal_id']) || empty($data['status'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Rider ID, Order ID, Meal ID and Status are required!"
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
$meal_id = intval($data['meal_id']);
$new_status = $mysqli->real_escape_string($data['status']);

// Validate status
$allowed_statuses = ['pending', 'delivered', 'skipped'];
if(!in_array($new_status, $allowed_statuses)) {
    echo json_encode([
        "ResponseCode" => "400",
        "Result" => "false",
            "ResponseMsg" => "Invalid status. Allowed: pending, delivered, skipped"
    ]);
    exit;
}

try {
    // Verify rider exists
    $rider_check = $mysqli->query("SELECT id FROM tbl_rider WHERE id = $rider_id");
    if($rider_check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Delivery boy not found!"
        ]);
        exit;
    }

    ensureSubscriptionDeliveryColumns($mysqli);

    // Get meal details
    $meal_check = $mysqli->query("SELECT sp.id, sp.order_id, sp.meal_type, sp.status, sp.delivery_status, sp.delivery_boy_id, sp.delivery_date, so.start_date, so.user_id, so.status AS subscription_status FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE sp.id = $meal_id AND sp.order_id = $order_id");
    if($meal_check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Meal not found for this order!"
        ]);
        exit;
    }

    $meal = $meal_check->fetch_assoc();

    if(intval($meal['delivery_boy_id']) != $rider_id) {
        echo json_encode([
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Meal task is not assigned to this rider!"
        ]);
        exit;
    }

    if($meal['subscription_status'] != 'active') {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Subscription is not active"
        ]);
        exit;
    }

    if($new_status == 'delivered' && !in_array($meal['delivery_status'], ['accepted', 'picked_up'])) {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Meal can be delivered only after accepted/picked_up stage"
        ]);
        exit;
    }

    // Update meal status
    $entry_delivery_status = ($new_status == 'delivered') ? 'delivered' : $meal['delivery_status'];
    $delivered_at_sql = ($new_status == 'delivered') ? 'NOW()' : 'NULL';
    $update_query = "UPDATE subscription_products SET status = '$new_status', delivery_status = '" . $mysqli->real_escape_string($entry_delivery_status) . "', delivered_at = {$delivered_at_sql}, updated_at = NOW() WHERE id = $meal_id";
    
    if(!$mysqli->query($update_query)) {
        throw new Exception("Failed to update meal status: " . $mysqli->error);
    }

    // Calculate distance-based earning when meal is delivered
    if($new_status == 'delivered') {
        try {
            // Queued — computeSubscriptionDeliveryDistanceEarning() makes a real
            // Google Routes API call; the result is never used in this response.
            queueSubscriptionDistanceEarning($mysqli, $meal_id);
        } catch(Exception $earning_error) {
            // Log error but don't fail the delivery status update
            error_log("Failed to calculate subscription earning for meal $meal_id: " . $earning_error->getMessage());
        }
    }

    // Check if all meals for today are delivered
    $today = $mysqli->real_escape_string($meal['delivery_date']);
    $all_meals_check = $mysqli->query("
        SELECT COUNT(*) as total,
               SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as delivered_count
        FROM subscription_products
        WHERE order_id = $order_id 
        AND delivery_date = '$today'
        AND status NOT IN ('holiday', 'skipped')
    ")->fetch_assoc();

    $all_meals_delivered = ($all_meals_check['total'] > 0 && $all_meals_check['total'] == $all_meals_check['delivered_count']);

    if($new_status == 'delivered') {
        $mysqli->query("UPDATE subscription_orders SET delivery_status = 'on_the_way', delivery_date = '$today', updated_at = NOW() WHERE id = $order_id");
        if($all_meals_delivered) {
            $mysqli->query("UPDATE subscription_orders SET delivery_status = 'delivered', last_delivery_date = NOW(), delivery_date = '$today', updated_at = NOW() WHERE id = $order_id");
            refreshRiderAssignStateByLoad($mysqli, $rider_id);
        }
    }

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Meal status updated successfully",
        "meal_id" => $meal_id,
        "meal_type" => $meal['meal_type'],
        "new_status" => $new_status,
        "all_meals_delivered" => $all_meals_delivered,
        "is_scheduled" => 1,
        "delivery_entry_id" => $meal_id,
        "meal_id" => $meal_id,
        "meal_delivery_status" => $entry_delivery_status,
        "schedule_date" => $meal['delivery_date'] ?? ($meal['start_date'] ?? ''),
        "schedule_time" => '',
        "schedule_display_date" => !empty($meal['delivery_date']) ? date('d M Y', strtotime($meal['delivery_date'])) : '',
        "schedule_display_time" => '',
        "order_type" => 'subscription',
        "takeaway_time" => '',
        "estimated_delivery_time" => 0,
        "order_end_time" => null,
        "today_stats" => [
            "total_meals" => intval($all_meals_check['total']),
            "delivered_count" => intval($all_meals_check['delivered_count'])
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
