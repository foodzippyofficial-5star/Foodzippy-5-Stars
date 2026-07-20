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
$status_filter = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : 'all';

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
        // Build status filter
        $filter = '';
        if($status_filter != 'all') {
            $filter = " AND so.status = '$status_filter'";
        }
        
        // Get subscription orders list
        $query = "
            SELECT so.*, 
                u.name as customer_name, 
                u.mobile as customer_mobile,
                u.ccode as customer_ccode,
                tsp.title as plan_title,
                tsp.days as plan_days,
                COUNT(sp.id) as total_deliveries,
                SUM(CASE WHEN sp.status = 'delivered' THEN 1 ELSE 0 END) as completed_deliveries,
                SUM(CASE WHEN sp.status = 'pending' THEN 1 ELSE 0 END) as pending_deliveries,
                SUM(CASE WHEN sp.is_holiday = 1 THEN 1 ELSE 0 END) as holidays
            FROM subscription_orders so
            LEFT JOIN tbl_user u ON so.user_id = u.id
            LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
            LEFT JOIN subscription_products sp ON so.id = sp.order_id
            WHERE so.rest_id = $rest_id $filter
            GROUP BY so.id
            ORDER BY so.created_at DESC
        ";
        
        $stmt = $mysqli->query($query);
        
        $orders_list = array();
        
        while($row = $stmt->fetch_assoc()) {
            // Calculate progress percentage
            $progress_percentage = ($row['total_deliveries'] > 0) ? 
                round(($row['completed_deliveries'] / $row['total_deliveries']) * 100) : 0;
            
            // Format dates
            $start_date_text = date('d M Y', strtotime($row['start_date']));
            $end_date_text = date('d M Y', strtotime($row['end_date']));
            $created_at_text = date('d M Y', strtotime($row['created_at']));
            
            // Per day price
            $per_day_price = ($row['plan_days'] > 0) ? 
                round($row['amount'] / $row['plan_days'], 2) : 0;
            
            // Status text
            $status_text = ucfirst($row['status']);
            
            // Payment method text
            $method_text = $row['method'];
            switch($row['method']) {
                case 'ONLINE': $method_text = 'Online Payment'; break;
                case 'COD': $method_text = 'Cash on Delivery'; break;
                case 'WALLET': $method_text = 'Wallet Payment'; break;
            }
            
            $temp = array();
            $temp['order_id'] = $row['id'];
            $temp['customer_id'] = $row['user_id'];
            $temp['customer_name'] = $row['customer_name'];
            $temp['customer_mobile'] = $row['customer_mobile'];
            $temp['customer_ccode'] = $row['customer_ccode'];
            
            $temp['plan_id'] = $row['sid'];
            $temp['plan_title'] = $row['plan_title'];
            $temp['plan_days'] = $row['plan_days'];
            
            $temp['start_date'] = $row['start_date'];
            $temp['start_date_text'] = $start_date_text;
            $temp['end_date'] = $row['end_date'];
            $temp['end_date_text'] = $end_date_text;
            
            $temp['amount'] = $row['amount'];
            $temp['per_day_price'] = number_format($per_day_price, 2);
            
            $temp['payment_method'] = $row['method'];
            $temp['payment_method_text'] = $method_text;
            $temp['transaction_no'] = $row['txn_no'];
            
            $temp['status'] = $row['status'];
            $temp['status_text'] = $status_text;
            
            $temp['total_deliveries'] = (int)$row['total_deliveries'];
            $temp['completed_deliveries'] = (int)$row['completed_deliveries'];
            $temp['pending_deliveries'] = (int)$row['pending_deliveries'];
            $temp['holidays'] = (int)$row['holidays'];
            $temp['progress_percentage'] = $progress_percentage;
            
            $temp['created_at'] = $row['created_at'];
            $temp['created_at_text'] = $created_at_text;
            
            // Add OTP fields
            $temp['otp'] = $row['otp'] ?? null;
            $temp['otp_generated_at'] = $row['otp_generated_at'] ?? null;
            $temp['otp_expiry_at'] = $row['otp_expiry_at'] ?? null;
            
            // Format OTP expiry time for display
            if(!empty($row['otp_expiry_at'])) {
                $temp['otp_expiry_text'] = date('d M Y H:i', strtotime($row['otp_expiry_at']));
                $temp['otp_is_expired'] = strtotime($row['otp_expiry_at']) < time() ? true : false;
            } else {
                $temp['otp_expiry_text'] = null;
                $temp['otp_is_expired'] = false;
            }
            
            $orders_list[] = $temp;
        }
        
        $returnArr = array(
            "SubscriptionOrdersList" => $orders_list,
            "total_orders" => count($orders_list),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Subscription orders retrieved successfully!"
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
