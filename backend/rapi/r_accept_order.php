<?php
/**
 * API: Accept Subscription Order
 * Path: rapi/r_accept_order.php
 * Method: POST
 * 
 * Purpose: Delivery boy accepts a pending subscription order (pending → ongoing)
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "order_id": 6
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "Order accepted successfully. Status changed to ongoing",
 *     "order_id": 6,
 *     "delivery_status": "ongoing",
 *     "message": "You have accepted this order. Complete delivery when ready."
 * }
 * 
 * Response Error (400/404/500):
 * {
 *     "ResponseCode": "400",
 *     "Result": "false",
 *     "ResponseMsg": "Order is already accepted or delivered"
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
            "ResponseMsg" => "No assignable delivery entry found!"
        ]);
        exit;
    }

    $entry_check = $mysqli->query("SELECT sp.id, sp.order_id, sp.meal_type, sp.delivery_date, sp.delivery_boy_id, sp.delivery_status, so.user_id, so.rest_id, so.start_date, so.end_date, so.status FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE sp.id = {$delivery_entry_id} LIMIT 1");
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

    if(!in_array($entry['delivery_status'], ['assigned', 'pending'])) {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Delivery entry is already " . $entry['delivery_status'] . ". Cannot accept!"
        ]);
        exit;
    }

    if($entry['status'] != 'active') {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Subscription is no longer active"
        ]);
        exit;
    }

    // Generate 4-digit OTP
    $otp = str_pad(rand(0, 9999), 4, '0', STR_PAD_LEFT);
    $otp_expiry = date('Y-m-d H:i:s', strtotime('+10 minutes'));

    // Update entry status to accepted and store OTP.
    $update_query = "UPDATE subscription_products SET delivery_status = 'accepted', otp = '$otp', otp_generated_at = NOW(), otp_expiry_at = '$otp_expiry', accepted_at = NOW(), updated_at = NOW() WHERE id = {$delivery_entry_id}";
    
    if(!$mysqli->query($update_query)) {
        throw new Exception("Failed to accept order: " . $mysqli->error);
    }

    setRiderAssignState($mysqli, $rider_id, 1);

    $mysqli->query("UPDATE subscription_orders SET delivery_status = 'ongoing', delivery_boy_id = {$rider_id}, delivery_date = '" . $mysqli->real_escape_string($entry['delivery_date']) . "', updated_at = NOW() WHERE id = {$order_id}");

    notifyVendorRiderAcceptedWithOtp(
        $mysqli,
        'subscription',
        $order_id,
        intval($entry['rest_id'] ?? 0),
        $rider_id,
        (string)$otp
    );

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Delivery entry accepted successfully. OTP generated.",
        "order_id" => $order_id,
        "delivery_entry_id" => $delivery_entry_id,
        "meal_id" => $delivery_entry_id,
        "meal_type" => $entry['meal_type'] ?? '',
        "delivery_status" => "accepted",
        "is_scheduled" => 1,
        "schedule_date" => $entry['delivery_date'] ?? ($entry['start_date'] ?? ''),
        "schedule_time" => '',
        "schedule_display_date" => !empty($entry['delivery_date']) ? date('d M Y', strtotime($entry['delivery_date'])) : '',
        "schedule_display_time" => '',
        "order_type" => 'subscription',
        "takeaway_time" => '',
        "estimated_delivery_time" => 0,
        "order_end_time" => null,
        "otp" => $otp,
        "otp_expiry_minutes" => 10,
        "message" => "Share this OTP with restaurant staff to collect items"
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
