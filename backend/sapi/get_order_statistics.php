<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
}
else 
{
    try {
        // Total orders
        $total_orders = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id
        ")->fetch_assoc()['total'];
        
        // Active orders
        $active_orders = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id AND status = 'active'
        ")->fetch_assoc()['total'];
        
        // Pending orders
        $pending_orders = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id AND status = 'pending'
        ")->fetch_assoc()['total'];
        
        // Completed orders
        $completed_orders = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id AND status = 'completed'
        ")->fetch_assoc()['total'];
        
        // Cancelled orders
        $cancelled_orders = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id AND status = 'cancelled'
        ")->fetch_assoc()['total'];
        
        // Total revenue
        $total_revenue = $mysqli->query("
            SELECT COALESCE(SUM(amount), 0) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id AND status IN ('active', 'completed')
        ")->fetch_assoc()['total'];
        
        // Active revenue
        $active_revenue = $mysqli->query("
            SELECT COALESCE(SUM(amount), 0) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id AND status = 'active'
        ")->fetch_assoc()['total'];
        
        // Total customers (unique)
        $total_customers = $mysqli->query("
            SELECT COUNT(DISTINCT user_id) as total 
            FROM subscription_orders 
            WHERE rest_id = $rest_id
        ")->fetch_assoc()['total'];
        
        // Total deliveries scheduled
        $total_deliveries = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_products sp
            LEFT JOIN subscription_orders so ON sp.order_id = so.id
            WHERE so.rest_id = $rest_id
        ")->fetch_assoc()['total'];
        
        // Total deliveries completed
        $completed_deliveries = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_products sp
            LEFT JOIN subscription_orders so ON sp.order_id = so.id
            WHERE so.rest_id = $rest_id AND sp.status = 'delivered'
        ")->fetch_assoc()['total'];
        
        // Total holidays
        $total_holidays = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_products sp
            LEFT JOIN subscription_orders so ON sp.order_id = so.id
            WHERE so.rest_id = $rest_id AND sp.is_holiday = 1
        ")->fetch_assoc()['total'];
        
        $statistics = array(
            "total_orders" => (int)$total_orders,
            "active_orders" => (int)$active_orders,
            "pending_orders" => (int)$pending_orders,
            "completed_orders" => (int)$completed_orders,
            "cancelled_orders" => (int)$cancelled_orders,
            "total_revenue" => number_format($total_revenue, 2),
            "active_revenue" => number_format($active_revenue, 2),
            "total_customers" => (int)$total_customers,
            "total_deliveries_scheduled" => (int)$total_deliveries,
            "total_deliveries_completed" => (int)$completed_deliveries,
            "total_holidays" => (int)$total_holidays
        );
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Statistics retrieved successfully!",
            "statistics" => $statistics
        );
    }
    catch(Exception $e) {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server error: " . $e->getMessage()
        );
    }
}

echo json_encode($returnArr);
?>
