<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$request_id = isset($data['request_id']) ? $mysqli->real_escape_string($data['request_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($request_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Request ID and Restaurant ID are required!"
    );
}
else 
{
    try {
        // Get holiday request details
        $query = "
            SELECT shr.*, 
                u.name as customer_name, 
                u.mobile as customer_mobile,
                u.ccode as customer_ccode,
                so.id as order_id,
                so.start_date,
                so.end_date,
                so.status as order_status,
                tsp.title as plan_title,
                tsp.days as plan_days
            FROM subscription_holiday_requests shr
            LEFT JOIN tbl_user u ON shr.user_id = u.id
            LEFT JOIN subscription_orders so ON shr.order_id = so.id
            LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
            WHERE shr.id = $request_id AND so.rest_id = $rest_id
        ";
        
        $result = $mysqli->query($query);
        
        if($result->num_rows == 0) {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid request ID or restaurant ID!"
            );
        }
        else {
            $request = $result->fetch_assoc();
            
            // Get affected meals
            $meals_query = "
                SELECT sp.meal_type, mi.price, mi.title as item_title
                FROM subscription_products sp
                LEFT JOIN menu_item mi ON sp.product_id = mi.id
                WHERE sp.order_id = " . $request['order_id'] . " 
                AND sp.delivery_date = '" . $request['requested_date'] . "'
                ORDER BY sp.meal_type ASC
            ";
            
            $meals_result = $mysqli->query($meals_query);
            
            $affected_meals = array();
            $total_amount = 0;
            
            while($meal = $meals_result->fetch_assoc()) {
                $meal_type_text = ucfirst($meal['meal_type']);
                
                $affected_meals[] = array(
                    "meal_type" => $meal['meal_type'],
                    "meal_type_text" => $meal_type_text,
                    "item_title" => $meal['item_title'],
                    "price" => $meal['price']
                );
                
                $total_amount += floatval($meal['price']);
            }
            
            // Check if date is today or past
            $today = date('Y-m-d');
            $is_today = (date('Y-m-d', strtotime($request['requested_date'])) == $today);
            $is_past = (strtotime($request['requested_date']) < strtotime($today));
            
            // Format dates
            $requested_date_text = date('d M Y', strtotime($request['requested_date']));
            $day_name = date('l', strtotime($request['requested_date']));
            $created_at_text = date('d M Y, h:i A', strtotime($request['created_at']));
            
            $approved_at_text = null;
            if($request['approved_at']) {
                $approved_at_text = date('d M Y, h:i A', strtotime($request['approved_at']));
            }
            
            // Order Info
            $order_info = array(
                "order_id" => $request['order_id'],
                "order_number" => "#" . $request['order_id'],
                "plan_title" => $request['plan_title'],
                "plan_days" => $request['plan_days'],
                "start_date" => $request['start_date'],
                "end_date" => $request['end_date'],
                "status" => $request['order_status']
            );
            
            // Customer Info
            $customer_info = array(
                "customer_id" => $request['user_id'],
                "name" => $request['customer_name'],
                "mobile" => $request['customer_mobile'],
                "ccode" => $request['customer_ccode']
            );
            
            // Holiday Info
            $holiday_info = array(
                "requested_date" => $request['requested_date'],
                "requested_date_text" => $requested_date_text,
                "day_name" => $day_name,
                "is_today" => $is_today,
                "is_past" => $is_past,
                "reason" => $request['reason'],
                "status" => $request['status'],
                "status_text" => ucfirst($request['status']),
                "admin_notes" => $request['admin_notes'],
                "created_at" => $request['created_at'],
                "created_at_text" => $created_at_text,
                "approved_at" => $request['approved_at'],
                "approved_at_text" => $approved_at_text
            );
            
            $request_details = array(
                "request_id" => $request['id'],
                "order_info" => $order_info,
                "customer_info" => $customer_info,
                "holiday_info" => $holiday_info,
                "affected_meals" => $affected_meals,
                "total_affected_meals" => count($affected_meals),
                "total_amount" => number_format($total_amount, 2)
            );
            
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Holiday request details retrieved successfully!",
                "request_details" => $request_details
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
