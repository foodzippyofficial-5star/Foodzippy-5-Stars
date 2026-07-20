<?php
/**
 * API: Reject Subscription Order
 * Path: rapi/r_reject_order.php
 * Method: POST
 * 
 * Purpose: Delivery boy rejects a pending subscription order (pending → rejected)
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "order_id": 6,
 *     "reason": "Cannot deliver to this area"  // Optional
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "Order rejected successfully",
 *     "order_id": 6,
 *     "delivery_status": "rejected",
 *     "message": "Order has been rejected and will be reassigned"
 * }
 * 
 * Response Error (400/404/500):
 * {
 *     "ResponseCode": "400",
 *     "Result": "false",
 *     "ResponseMsg": "Order cannot be rejected at this stage"
 * }
 */

require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';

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
$reason = isset($data['reason']) ? $mysqli->real_escape_string($data['reason']) : 'No reason provided';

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

    $rider = $rider_check->fetch_assoc();
    $rider_name = !empty($rider['title']) ? $rider['title'] : ('Delivery Boy #' . $rider_id);

    if($delivery_entry_id <= 0 && $order_id > 0) {
        $today = date('Y-m-d');
        $pick_entry = $mysqli->query("SELECT id FROM subscription_products WHERE order_id = {$order_id} AND delivery_boy_id = {$rider_id} AND is_holiday = 0 AND delivery_status IN ('assigned','pending') AND delivery_date <= '{$today}' ORDER BY delivery_date ASC, FIELD(meal_type, 'breakfast','lunch','dinner') ASC, id ASC LIMIT 1");
        if($pick_entry && $pick_entry->num_rows > 0) {
            $delivery_entry_id = intval($pick_entry->fetch_assoc()['id']);
        }
    }

    if($delivery_entry_id <= 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "No rejectable delivery entry found!"
        ]);
        exit;
    }

    $entry_check = $mysqli->query("SELECT sp.id, sp.order_id, sp.meal_type, sp.delivery_date, sp.delivery_boy_id, sp.delivery_status, so.rest_id, so.start_date, so.end_date FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE sp.id = {$delivery_entry_id} LIMIT 1");
    if(!$entry_check || $entry_check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Delivery entry not found!"
        ]);
        exit;
    }

    $entry = $entry_check->fetch_assoc();
    $order_id = intval($entry['order_id']);

    if(intval($entry['delivery_boy_id']) != $rider_id) {
        echo json_encode([
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "This delivery entry is not assigned to you!"
        ]);
        exit;
    }

    if(!in_array($entry['delivery_status'], ['pending', 'assigned'])) {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Delivery entry cannot be rejected at current status: " . $entry['delivery_status']
        ]);
        exit;
    }

    // Reset this delivery entry and clear assignment for reassign.
    $update_query = "UPDATE subscription_products SET delivery_status = 'pending', delivery_boy_id = 0, otp = NULL, otp_generated_at = NULL, otp_expiry_at = NULL, updated_at = NOW() WHERE id = {$delivery_entry_id}";
    
    if(!$mysqli->query($update_query)) {
        throw new Exception("Failed to reject order: " . $mysqli->error);
    }

    refreshRiderAssignStateByLoad($mysqli, $rider_id);

    $reassign_info = autoAssignSubscriptionDeliveryEntry(
        $mysqli,
        $delivery_entry_id,
        intval($entry['rest_id'] ?? 0),
        5,
        array(intval($rider_id))
    );

    if(!empty($reassign_info['assigned'])) {
        notifyRiderOrderAssigned(
            $mysqli,
            'subscription',
            $order_id,
            intval($reassign_info['rider_id'] ?? 0),
            intval($entry['rest_id'] ?? 0)
        );
    }

    $vendorMsg = $rider_name . ' rejected your delivery task (' . ($entry['meal_type'] ?? 'meal') . ') for order #' . $order_id . '. We are assigning another delivery boy.';
    if(!empty($reassign_info['assigned'])) {
        $vendorMsg = $rider_name . ' rejected your delivery task (' . ($entry['meal_type'] ?? 'meal') . ') for order #' . $order_id . '. Another delivery boy has been assigned.';
    }

    notifyVendorRiderRejectedReassigning(
        $mysqli,
        'subscription',
        $order_id,
        intval($entry['rest_id'] ?? 0),
        $rider_id,
        $vendorMsg
    );

    // Optional: Log rejection reason (if you have a rejection_log table)
    // $log_query = "INSERT INTO delivery_rejection_log (order_id, rider_id, reason) VALUES ($order_id, $rider_id, '$reason')";
    // $mysqli->query($log_query);

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Delivery entry rejected successfully",
        "order_id" => $order_id,
        "delivery_entry_id" => $delivery_entry_id,
        "meal_id" => $delivery_entry_id,
        "meal_type" => $entry['meal_type'] ?? '',
        "delivery_status" => "pending",
        "is_scheduled" => 1,
        "schedule_date" => $entry['delivery_date'] ?? ($entry['start_date'] ?? ''),
        "schedule_time" => '',
        "schedule_display_date" => !empty($entry['delivery_date']) ? date('d M Y', strtotime($entry['delivery_date'])) : '',
        "schedule_display_time" => '',
        "order_type" => 'subscription',
        "takeaway_time" => '',
        "estimated_delivery_time" => 0,
        "order_end_time" => null,
        "message" => "Delivery entry has been rejected and will be reassigned",
        "vendor_message" => $vendorMsg,
        "rider_assignment" => [
            "assigned" => !empty($reassign_info['assigned']),
            "rider_id" => intval($reassign_info['rider_id'] ?? 0),
            "distance_km" => isset($reassign_info['distance_km']) ? $reassign_info['distance_km'] : null,
            "source" => isset($reassign_info['source']) ? $reassign_info['source'] : '',
            "wait_message" => !empty($reassign_info['assigned']) ? '' : 'As soon as we find an available delivery boy, we will assign soon.'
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
