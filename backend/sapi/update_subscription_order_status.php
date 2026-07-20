<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
require dirname( dirname(__FILE__) ).'/include/subscription_distance_earning_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$order_id = isset($data['order_id']) ? $mysqli->real_escape_string($data['order_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '';
$notes = isset($data['notes']) ? $mysqli->real_escape_string($data['notes']) : '';

if($order_id == '' || $rest_id == '' || $status == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Order ID, Restaurant ID and Status are required!"
    );
}
else 
{
    // Validate status
    $allowed_statuses = ['active', 'cancelled', 'completed', 'pending'];
    if(!in_array($status, $allowed_statuses)) {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid status! Allowed: active, cancelled, completed, pending"
        );
    }
    else {
        try {
            // Verify order exists and belongs to this restaurant
            $order_check = $mysqli->query("
                SELECT id, status, delivery_boy_id, rest_id, user_id FROM subscription_orders 
                WHERE id = $order_id AND rest_id = $rest_id
            ");
            
            if($order_check->num_rows == 0) {
                $returnArr = array(
                    "ResponseCode" => "401",
                    "Result" => "false",
                    "ResponseMsg" => "Invalid order ID or restaurant ID!"
                );
            }
            else {
                $current_order = $order_check->fetch_assoc();
                $current_status = $current_order['status'];
                $assignment_info = null;
                $assignment_batch = array();

                ensureSubscriptionDeliveryColumns($mysqli);
                
                // Start transaction
                $mysqli->begin_transaction();
                
                // Update order status
                $update_order = $mysqli->prepare("
                    UPDATE subscription_orders 
                    SET status = ?, updated_at = NOW() 
                    WHERE id = ? AND rest_id = ?
                ");
                $update_order->bind_param("sss", $status, $order_id, $rest_id);
                
                if(!$update_order->execute()) {
                    throw new Exception("Failed to update order status");
                }
                
                // Update delivery products based on status change
                if($status == 'cancelled') {
                    // Cancel all future deliveries
                    $today = date('Y-m-d');
                    $riders_to_refresh = array();
                    $rider_rows = $mysqli->query("SELECT DISTINCT delivery_boy_id FROM subscription_products WHERE order_id = $order_id AND delivery_boy_id > 0");
                    if($rider_rows) {
                        while($rr = $rider_rows->fetch_assoc()) {
                            $rid = intval($rr['delivery_boy_id'] ?? 0);
                            if($rid > 0) {
                                $riders_to_refresh[$rid] = $rid;
                            }
                        }
                    }

                    $mysqli->query("
                        UPDATE subscription_products 
                        SET status = 'cancelled', 
                            delivery_status = 'delivered',
                            delivery_boy_id = 0,
                            notes = 'Subscription cancelled by vendor', 
                            updated_at = NOW() 
                        WHERE order_id = $order_id 
                        AND delivery_date >= '$today' 
                        AND status IN ('pending', 'scheduled')
                    ");

                    foreach($riders_to_refresh as $rid) {
                        refreshRiderAssignStateByLoad($mysqli, intval($rid));
                    }
                }
                else if($status == 'active' && $current_status == 'pending') {
                    // Activate all pending deliveries
                    $mysqli->query("
                        UPDATE subscription_products 
                        SET status = 'pending', 
                            notes = 'Subscription activated', 
                            updated_at = NOW() 
                        WHERE order_id = $order_id 
                        AND status IN ('pending', 'scheduled')
                    ");

                    $today = date('Y-m-d');
                    $entry_q = $mysqli->query("SELECT id FROM subscription_products WHERE order_id = " . intval($order_id) . " AND is_holiday = 0 AND delivery_boy_id = 0 AND delivery_status = 'pending' AND delivery_date <= '" . $today . "' ORDER BY delivery_date ASC, FIELD(meal_type, 'breakfast','lunch','dinner') ASC, id ASC LIMIT 20");
                    if($entry_q) {
                        while($entry = $entry_q->fetch_assoc()) {
                            $entry_assign = autoAssignSubscriptionDeliveryEntry(
                                $mysqli,
                                intval($entry['id']),
                                intval($current_order['rest_id'] ?? $rest_id),
                                5
                            );
                            if(!empty($entry_assign['assigned'])) {
                                $assignment_info = $entry_assign;
                                $assignment_batch[] = $entry_assign;

                                // Calculate distance-based earning for assigned delivery — queued
                                try {
                                    queueSubscriptionDistanceEarning($mysqli, intval($entry['id']));
                                } catch(Exception $earning_error) {
                                    error_log("Failed to calculate subscription earning for entry {$entry['id']}: " . $earning_error->getMessage());
                                }

                                notifyRiderOrderAssigned(
                                    $mysqli,
                                    'subscription',
                                    intval($order_id),
                                    intval($entry_assign['rider_id'] ?? 0),
                                    intval($current_order['rest_id'] ?? $rest_id)
                                );
                            }
                        }
                    }

                    notifyUserVendorAccepted(
                        $mysqli,
                        'subscription',
                        intval($order_id),
                        intval($current_order['user_id'] ?? 0),
                        intval($current_order['rest_id'] ?? $rest_id)
                    );
                }
                else if($status == 'cancelled' || $status == 'completed') {
                    $assigned_rider_id = intval($current_order['delivery_boy_id'] ?? 0);
                    if($assigned_rider_id > 0) {
                        setRiderAssignState($mysqli, $assigned_rider_id, 0);
                    }
                }
                
                // Commit transaction
                $mysqli->commit();
                
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Order status updated successfully!",
                    "order_data" => array(
                        "order_id" => $order_id,
                        "new_status" => $status,
                        "status_text" => ucfirst($status),
                        "updated_at" => date('Y-m-d H:i:s')
                    ),
                    "rider_assignment" => array(
                        "assigned" => !empty($assignment_info['assigned']),
                        "rider_id" => intval($assignment_info['rider_id'] ?? 0),
                        "delivery_entry_id" => intval($assignment_info['delivery_entry_id'] ?? 0),
                        "meal_type" => (string)($assignment_info['meal_type'] ?? ''),
                        "delivery_date" => (string)($assignment_info['delivery_date'] ?? ''),
                        "assigned_entries" => count($assignment_batch),
                        "distance_km" => isset($assignment_info['distance_km']) ? $assignment_info['distance_km'] : null,
                        "source" => isset($assignment_info['source']) ? $assignment_info['source'] : '',
                        "wait_message" => (!empty($status) && $status == 'active' && empty($assignment_info['assigned']))
                            ? 'No delivery boy is currently available within 5 km. We are fetching delivery boy and will assign as soon as available.'
                            : ''
                    )
                );
            }
        }
        catch(Exception $e) {
            $mysqli->rollback();
            $returnArr = array(
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Server error: " . $e->getMessage()
            );
        }
    }
}

echo json_encode($returnArr);
?>
