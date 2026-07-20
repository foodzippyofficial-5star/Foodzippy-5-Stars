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
            $filter = " AND shr.status = '$status_filter'";
        }
        
        // Get holiday requests list
        $query = "
            SELECT shr.*, 
                u.name as customer_name, 
                u.mobile as customer_mobile,
                u.ccode as customer_ccode,
                so.id as order_id,
                so.start_date as subscription_start_date,
                so.end_date as subscription_end_date,
                tsp.title as plan_title,
                tsp.days as plan_days
            FROM subscription_holiday_requests shr
            LEFT JOIN tbl_user u ON shr.user_id = u.id
            LEFT JOIN subscription_orders so ON shr.order_id = so.id
            LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
            WHERE so.rest_id = $rest_id $filter
            ORDER BY shr.created_at DESC
        ";
        
        $result = $mysqli->query($query);
        
        $requests_list = array();
        $today = date('Y-m-d');
        
        while($row = $result->fetch_assoc()) {
            // Check if date is today or past
            $is_today = (date('Y-m-d', strtotime($row['requested_date'])) == $today);
            $is_past = (strtotime($row['requested_date']) < strtotime($today));
            
            // Format dates
            $requested_date_text = date('d M Y', strtotime($row['requested_date']));
            $day_name = date('l', strtotime($row['requested_date']));
            $created_at_text = date('d M Y, h:i A', strtotime($row['created_at']));
            $subscription_period = date('d M', strtotime($row['subscription_start_date'])) . ' - ' . 
                                   date('d M Y', strtotime($row['subscription_end_date']));
            
            $approved_at_text = null;
            if($row['approved_at']) {
                $approved_at_text = date('d M Y, h:i A', strtotime($row['approved_at']));
            }
            
            // Status text
            $status_text = ucfirst($row['status']);
            
            $temp = array();
            $temp['request_id'] = $row['id'];
            $temp['order_id'] = $row['order_id'];
            $temp['order_number'] = "#" . $row['order_id'];
            
            $temp['customer_id'] = $row['user_id'];
            $temp['customer_name'] = $row['customer_name'];
            $temp['customer_mobile'] = $row['customer_mobile'];
            $temp['customer_ccode'] = $row['customer_ccode'];
            
            $temp['plan_title'] = $row['plan_title'];
            $temp['plan_days'] = $row['plan_days'];
            
            $temp['subscription_start_date'] = $row['subscription_start_date'];
            $temp['subscription_end_date'] = $row['subscription_end_date'];
            $temp['subscription_period'] = $subscription_period;
            
            $temp['requested_date'] = $row['requested_date'];
            $temp['requested_date_text'] = $requested_date_text;
            $temp['day_name'] = $day_name;
            $temp['is_today'] = $is_today;
            $temp['is_past'] = $is_past;
            
            $temp['reason'] = $row['reason'];
            
            $temp['status'] = $row['status'];
            $temp['status_text'] = $status_text;
            $temp['admin_notes'] = $row['admin_notes'];
            
            $temp['created_at'] = $row['created_at'];
            $temp['created_at_text'] = $created_at_text;
            $temp['approved_at'] = $row['approved_at'];
            $temp['approved_at_text'] = $approved_at_text;
            
            $requests_list[] = $temp;
        }
        
        $returnArr = array(
            "HolidayRequestsList" => $requests_list,
            "total_requests" => count($requests_list),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Holiday requests retrieved successfully!"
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
