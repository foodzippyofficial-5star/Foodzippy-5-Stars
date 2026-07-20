<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

date_default_timezone_set('Asia/Kolkata');
header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$order_id = isset($data['order_id']) ? $mysqli->real_escape_string($data['order_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($order_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Order ID and Restaurant ID are required!"
    );
}
else 
{
    try {
        // Get order details
        $query = "
            SELECT so.*, 
                u.name as customer_name, 
                u.mobile as customer_mobile,
                u.ccode as customer_ccode,
                tsp.title as plan_title,
                tsp.description as plan_description,
                tsp.days as plan_days
            FROM subscription_orders so
            LEFT JOIN tbl_user u ON so.user_id = u.id
            LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
            WHERE so.id = $order_id AND so.rest_id = $rest_id
        ";
        
        $result = $mysqli->query($query);
        
        if($result->num_rows == 0) {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid order ID or restaurant ID!"
            );
        }
        else {
            $order = $result->fetch_assoc();
            
            // Get delivery statistics
            $stats_query = "
                SELECT 
                    COUNT(*) as total_deliveries,
                    SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed_deliveries,
                    SUM(CASE WHEN status = 'pending' THEN 1 ELSE 0 END) as pending_deliveries,
                    SUM(CASE WHEN status = 'cancelled' THEN 1 ELSE 0 END) as cancelled_deliveries,
                    SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as holidays
                FROM subscription_products 
                WHERE order_id = $order_id
            ";
            $stats = $mysqli->query($stats_query)->fetch_assoc();
            
            // Get meal breakdown
            $meal_breakdown_query = "
                SELECT 
                    SUM(CASE WHEN meal_type = 'breakfast' THEN 1 ELSE 0 END) as breakfast_count,
                    SUM(CASE WHEN meal_type = 'lunch' THEN 1 ELSE 0 END) as lunch_count,
                    SUM(CASE WHEN meal_type = 'dinner' THEN 1 ELSE 0 END) as dinner_count
                FROM subscription_products 
                WHERE order_id = $order_id AND is_holiday = 0
            ";
            $meal_breakdown = $mysqli->query($meal_breakdown_query)->fetch_assoc();
            
            // Calculate progress
            $progress_percentage = ($stats['total_deliveries'] > 0) ? 
                round(($stats['completed_deliveries'] / $stats['total_deliveries']) * 100) : 0;
            
            // Per day price
            $per_day_price = ($order['plan_days'] > 0) ? 
                number_format($order['amount'] / $order['plan_days'], 2) : "0.00";
            
            // Format dates
            $start_date_text = date('d M Y', strtotime($order['start_date']));
            $end_date_text   = date('d M Y', strtotime($order['end_date']));

            // created_at is now stored in IST in DB — format directly
            $created_at_text = date('d M Y, h:i A', strtotime($order['created_at']));

            // Days remaining
            $end_dt     = new DateTime($order['end_date']);
            $today_dt   = new DateTime(date('Y-m-d'));
            $days_remaining = ($end_dt >= $today_dt) ? (int)$today_dt->diff($end_dt)->days : 0;

            // Days elapsed
            $start_dt    = new DateTime($order['start_date']);
            $days_elapsed = ($today_dt > $start_dt) ? (int)$start_dt->diff(min($today_dt, $end_dt))->days : 0;
            
            // Customer Info
            $customer_info = array(
                "customer_id" => $order['user_id'],
                "name" => $order['customer_name'],
                "mobile" => $order['customer_mobile'],
                "ccode" => $order['customer_ccode'],
            );
            
            // Plan Info
            $plan_info = array(
                "plan_id" => $order['sid'],
                "plan_title" => $order['plan_title'],
                "plan_description" => $order['plan_description'],
                "days" => $order['plan_days'],
                "days_text" => $order['plan_days'] . " Days"
            );
            
            // Order Info
            $order_info = array(
                "start_date"       => $order['start_date'],
                "start_date_text"  => $start_date_text,
                "end_date"         => $order['end_date'],
                "end_date_text"    => $end_date_text,
                "days_remaining"   => $days_remaining,
                "days_elapsed"     => $days_elapsed,
                "total_amount"     => $order['amount'],
                "per_day_price"    => $per_day_price,
                "status"           => $order['status'],
                "status_text"      => ucfirst($order['status']),
                "created_at"       => $order['created_at'],
                "created_at_text"  => $created_at_text
            );
            
            // Payment Info
            $method_text = $order['method'];
            switch(strtolower($order['method'])) {
                case 'online': $method_text = 'Online Payment';    break;
                case 'cod':    $method_text = 'Cash on Delivery';  break;
                case 'wallet': $method_text = 'Wallet Payment';    break;
            }
            
            $payment_info = array(
                "method" => $order['method'],
                "method_text" => $method_text,
                "transaction_no" => $order['txn_no'],
                "payment_status" => "completed",
                "payment_status_text" => "Completed"
            );
            
            // Delivery Summary
            $delivery_summary = array(
                "total_deliveries" => (int)$stats['total_deliveries'],
                "completed_deliveries" => (int)$stats['completed_deliveries'],
                "pending_deliveries" => (int)$stats['pending_deliveries'],
                "cancelled_deliveries" => (int)$stats['cancelled_deliveries'],
                "holidays" => (int)$stats['holidays'],
                "progress_percentage" => $progress_percentage
            );
            
            // Meal Breakdown
            $meal_breakdown_data = array(
                "breakfast_count" => (int)$meal_breakdown['breakfast_count'],
                "lunch_count" => (int)$meal_breakdown['lunch_count'],
                "dinner_count" => (int)$meal_breakdown['dinner_count']
            );
            
            $order_details = array(
                "order_id" => $order['id'],
                "order_number" => "#ORD-SUB-" . $order['id'],
                "customer_info" => $customer_info,
                "plan_info" => $plan_info,
                "order_info" => $order_info,
                "payment_info" => $payment_info,
                "delivery_summary" => $delivery_summary,
                "meal_breakdown" => $meal_breakdown_data
            );
            
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Order details retrieved successfully!",
                "order_details" => $order_details
            );
        }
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
