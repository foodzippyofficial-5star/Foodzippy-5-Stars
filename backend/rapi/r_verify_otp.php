<?php
/**
 * API: Verify OTP and Start Delivery
 * Path: rapi/r_verify_otp.php
 * Method: POST
 * 
 * Purpose: Delivery boy verifies OTP from restaurant and changes status ongoing → on_the_way
 * 
 * Request Body:
 * {
 *     "rider_id": 5,
 *     "order_id": 7,
 *     "otp": "123456"
 * }
 * 
 * Response Success (200):
 * {
 *     "ResponseCode": "200",
 *     "Result": "true",
 *     "ResponseMsg": "OTP verified successfully. Status changed to on_the_way",
 *     "order_id": 7,
 *     "delivery_status": "on_the_way",
 *     "message": "You are now heading to customer address with order items"
 * }
 * 
 * Response Error:
 * {
 *     "ResponseCode": "400",
 *     "Result": "false",
 *     "ResponseMsg": "Invalid OTP or order not in ongoing status"
 * }
 */

require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['rider_id']) || (empty($data['order_id']) && empty($data['delivery_entry_id']) && empty($data['meal_id'])) || empty($data['otp'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Rider ID, OTP and (Order ID or Delivery Entry ID) are required!"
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
$otp_entered = trim($data['otp']);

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
        $pick_entry = $mysqli->query("SELECT id FROM subscription_products WHERE order_id = {$order_id} AND delivery_boy_id = {$rider_id} AND is_holiday = 0 AND delivery_status = 'accepted' AND delivery_date <= '{$today}' ORDER BY delivery_date ASC, FIELD(meal_type, 'breakfast','lunch','dinner') ASC, id ASC LIMIT 1");
        if($pick_entry && $pick_entry->num_rows > 0) {
            $delivery_entry_id = intval($pick_entry->fetch_assoc()['id']);
        }
    }

    if($delivery_entry_id <= 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "No OTP-verifiable delivery entry found!"
        ]);
        exit;
    }

    $entry_check = $mysqli->query("SELECT sp.id, sp.order_id, sp.meal_type, sp.delivery_date, sp.delivery_boy_id, sp.delivery_status, sp.otp, sp.otp_expiry_at, so.user_id, so.rest_id, so.status, so.start_date, so.end_date FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE sp.id = {$delivery_entry_id} LIMIT 1");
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

    if($entry['delivery_status'] != 'accepted') {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Delivery entry must be in 'accepted' status. Current status: " . $entry['delivery_status']
        ]);
        exit;
    }

    // Check if OTP was generated
    if(empty($entry['otp'])) {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "No OTP generated for this order. Please accept order again."
        ]);
        exit;
    }

    // Check if OTP has expired
    $current_time = date('Y-m-d H:i:s');
    $expiry_time = $entry['otp_expiry_at'];
    if($current_time > $expiry_time) {
        // Generate new OTP
        $new_otp = str_pad(rand(0, 9999), 4, '0', STR_PAD_LEFT);
        $new_expiry = date('Y-m-d H:i:s', strtotime('+10 minutes'));
        $mysqli->query("UPDATE subscription_products SET otp = '$new_otp', otp_expiry_at = '$new_expiry', otp_generated_at = NOW(), updated_at = NOW() WHERE id = {$delivery_entry_id}");
        
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "OTP expired. A new OTP has been generated.",
            "new_otp" => $new_otp,
            "new_otp_expiry_minutes" => 10
        ]);
        exit;
    }

    // Validate OTP
    if($otp_entered !== $entry['otp']) {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Invalid OTP. Please try again.",
            "remaining_attempts" => 3
        ]);
        exit;
    }

    // Check if subscription is active
    if($entry['status'] != 'active') {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Subscription is no longer active"
        ]);
        exit;
    }

    // For now, accept any OTP (in production, verify against sent OTP)
    // TODO: Integrate with OTP service or store OTP in a table
    if(strlen($otp_entered) < 4) {
        echo json_encode([
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Invalid OTP format"
        ]);
        exit;
    }

    // Update entry status to picked_up and clear OTP.
    $update_query = "UPDATE subscription_products SET delivery_status = 'picked_up', otp = NULL, picked_up_at = NOW(), updated_at = NOW() WHERE id = {$delivery_entry_id}";
    
    if(!$mysqli->query($update_query)) {
        throw new Exception("Failed to update order status: " . $mysqli->error);
    }

    $mysqli->query("UPDATE subscription_orders SET delivery_status = 'on_the_way', delivery_boy_id = {$rider_id}, delivery_date = '" . $mysqli->real_escape_string($entry['delivery_date']) . "', updated_at = NOW() WHERE id = {$order_id}");

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "OTP verified successfully. Status changed to picked_up",
        "order_id" => $order_id,
        "delivery_entry_id" => $delivery_entry_id,
        "meal_id" => $delivery_entry_id,
        "meal_type" => $entry['meal_type'] ?? '',
        "delivery_status" => "picked_up",
        "is_scheduled" => 1,
        "schedule_date" => $entry['delivery_date'] ?? ($entry['start_date'] ?? ''),
        "schedule_time" => '',
        "schedule_display_date" => !empty($entry['delivery_date']) ? date('d M Y', strtotime($entry['delivery_date'])) : '',
        "schedule_display_time" => '',
        "order_type" => 'subscription',
        "takeaway_time" => '',
        "estimated_delivery_time" => 0,
        "order_end_time" => null,
        "message" => "You are now heading to customer address with order items"
    ]);

    notifyUserOutForDelivery($mysqli, 'subscription', $order_id, intval($entry['user_id']));

} catch(Exception $e) {
    http_response_code(500);
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Error: " . $e->getMessage()
    ]);
}
?>
