<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['order_id']) || empty($data['status'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Order ID and Status are required!"
    ]);
    exit;
}

$order_id = intval($data['order_id']);
$status = $data['status'];

// Validate status
$allowed_statuses = ['active', 'pending', 'completed', 'cancelled'];
if(!in_array($status, $allowed_statuses)) {
    echo json_encode([
        "ResponseCode" => "402",
        "Result" => "false",
        "ResponseMsg" => "Invalid status! Allowed: active, pending, completed, cancelled"
    ]);
    exit;
}

try {
    // Check if order exists
    $order_check = $mysqli->query("SELECT * FROM subscription_orders WHERE id = $order_id");
    
    if($order_check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Subscription order not found!"
        ]);
        exit;
    }
    
    $order = $order_check->fetch_assoc();
    
    // Start transaction
    $mysqli->begin_transaction();
    
    // Update subscription order status
    $update = $mysqli->prepare("UPDATE subscription_orders SET status = ?, updated_at = NOW() WHERE id = ?");
    $update->bind_param("si", $status, $order_id);
    
    if(!$update->execute()) {
        throw new Exception("Failed to update order status");
    }
    
    // If status is cancelled, update all scheduled deliveries to skipped
    if($status == 'cancelled') {
        $mysqli->query("UPDATE subscription_products 
            SET status = 'skipped', notes = 'Subscription cancelled', updated_at = NOW() 
            WHERE order_id = $order_id AND status = 'scheduled'");
    }
    
    // If status is completed, update remaining scheduled deliveries
    if($status == 'completed') {
        $mysqli->query("UPDATE subscription_products 
            SET status = 'skipped', notes = 'Subscription completed', updated_at = NOW() 
            WHERE order_id = $order_id AND status = 'scheduled'");
    }
    
    // Commit transaction
    $mysqli->commit();
    
    // Get updated order details
    $updated_order = $mysqli->query("SELECT so.*, 
        u.name as customer_name,
        tsp.title as plan_title
        FROM subscription_orders so
        LEFT JOIN tbl_user u ON so.user_id = u.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        WHERE so.id = $order_id")->fetch_assoc();
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Subscription status updated successfully!",
        "order_data" => [
            "order_id" => $updated_order['id'],
            "customer_name" => $updated_order['customer_name'],
            "plan_title" => $updated_order['plan_title'],
            "status" => $updated_order['status'],
            "updated_at" => $updated_order['updated_at']
        ]
    ]);
    
} catch(Exception $e) {
    // Rollback on error
    $mysqli->rollback();
    
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to update status: " . $e->getMessage()
    ]);
}
?>
