<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['user_id'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}

// Optional filters
$status = isset($data['status']) ? $data['status'] : null;
$order_id = isset($data['order_id']) ? intval($data['order_id']) : null;

try {
    // Build WHERE clause
    $where_conditions = ["shr.user_id = $user_id"];
    
    if($order_id) {
        $where_conditions[] = "shr.order_id = $order_id";
    }
    
    if($status && in_array($status, ['pending', 'approved', 'rejected'])) {
        $where_conditions[] = "shr.status = '$status'";
    }
    
    $where_sql = "WHERE " . implode(" AND ", $where_conditions);
    
    // Get user details
    $user = $mysqli->query("SELECT id, name, mobile, ccode FROM tbl_user WHERE id = $user_id")->fetch_assoc();
    
    if(!$user) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "User not found!"
        ]);
        exit;
    }
    
    // Get holiday requests
    $requests_query = "
        SELECT shr.*, 
            so.start_date as subscription_start,
            so.end_date as subscription_end,
            so.amount as subscription_amount,
            so.status as subscription_status,
            tsp.title as plan_title,
            tsp.days as plan_days,
            rd.id as rest_id,
            rd.title as restaurant_name,
            rd.rimg as restaurant_img,
            rd.mobile as restaurant_mobile,
            rd.landmark as restaurant_address
        FROM subscription_holiday_requests shr
        LEFT JOIN subscription_orders so ON shr.order_id = so.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        LEFT JOIN rest_details rd ON so.rest_id = rd.id
        $where_sql
        ORDER BY shr.created_at DESC
    ";
    
    $requests_result = $mysqli->query($requests_query);
    
    if(!$requests_result) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    $holiday_requests = array();
    
    while($request = $requests_result->fetch_assoc()) {
        // Get meals for this date
        $meals_query = $mysqli->query("
            SELECT sp.meal_type, 
                mi.title as item_title,
                mi.item_img,
                mi.price as item_price,
                mi.is_veg,
                mi.is_egg
            FROM subscription_products sp
            LEFT JOIN menu_item mi ON sp.product_id = mi.id
            WHERE sp.order_id = " . $request['order_id'] . " 
            AND sp.delivery_date = '" . $request['requested_date'] . "'
            ORDER BY FIELD(sp.meal_type, 'breakfast', 'lunch', 'dinner') ASC
        ");
        
        $affected_meals = array();
        while($meal = $meals_query->fetch_assoc()) {
            $meal_icon = '';
            switch($meal['meal_type']) {
                case 'breakfast': $meal_icon = '☕'; break;
                case 'lunch': $meal_icon = '🍽️'; break;
                case 'dinner': $meal_icon = '🌙'; break;
            }
            
            $affected_meals[] = array(
                "meal_type" => $meal['meal_type'],
                "meal_icon" => $meal_icon,
                "item_title" => $meal['item_title'],
                "item_img" => $meal['item_img'],
                "item_price" => $meal['item_price'],
                "is_veg" => ($meal['is_veg'] == 1),
                "is_egg" => ($meal['is_egg'] == 1),
                "is_non_veg" => ($meal['is_veg'] == 0 && $meal['is_egg'] == 0)
            );
        }
        
        // Status badge color
        $status_color = '';
        $status_icon = '';
        switch($request['status']) {
            case 'pending': 
                $status_color = 'warning'; 
                $status_icon = '⏳';
                break;
            case 'approved': 
                $status_color = 'success'; 
                $status_icon = '✅';
                break;
            case 'rejected': 
                $status_color = 'danger'; 
                $status_icon = '❌';
                break;
        }
        
        // Check if date is past
        $is_past = ($request['requested_date'] < date('Y-m-d'));
        $is_today = ($request['requested_date'] == date('Y-m-d'));
        $is_future = ($request['requested_date'] > date('Y-m-d'));
        
        $holiday_requests[] = array(
            "request_id" => $request['id'],
            "order_id" => $request['order_id'],
            
            "restaurant" => array(
                "id" => $request['rest_id'],
                "name" => $request['restaurant_name'],
                "image" => $request['restaurant_img'],
                "mobile" => $request['restaurant_mobile'],
                "address" => $request['restaurant_address']
            ),
            
            "plan" => array(
                "title" => $request['plan_title'],
                "days" => (int)$request['plan_days']
            ),
            
            "subscription" => array(
                "start_date" => $request['subscription_start'],
                "start_date_formatted" => date('d M Y', strtotime($request['subscription_start'])),
                "end_date" => $request['subscription_end'],
                "end_date_formatted" => date('d M Y', strtotime($request['subscription_end'])),
                "amount" => number_format($request['subscription_amount'], 2),
                "status" => $request['subscription_status']
            ),
            
            "requested_date" => $request['requested_date'],
            "requested_date_formatted" => date('d M Y', strtotime($request['requested_date'])),
            "day_name" => date('l', strtotime($request['requested_date'])),
            "is_past_date" => $is_past,
            "is_today" => $is_today,
            "is_future" => $is_future,
            
            "reason" => $request['reason'],
            
            "status" => $request['status'],
            "status_text" => ucfirst($request['status']),
            "status_color" => $status_color,
            "status_icon" => $status_icon,
            
            "admin_notes" => $request['admin_notes'],
            
            "approved_at" => $request['approved_at'],
            "approved_at_formatted" => $request['approved_at'] ? date('d M Y, h:i A', strtotime($request['approved_at'])) : null,
            
            "created_at" => $request['created_at'],
            "created_at_formatted" => date('d M Y, h:i A', strtotime($request['created_at'])),
            
            "updated_at" => $request['updated_at'],
            
            "affected_meals" => $affected_meals,
            "total_meals_affected" => count($affected_meals),
            
            "can_cancel" => ($request['status'] == 'pending') // Only pending requests can be cancelled
        );
    }
    
    // Get statistics for this user
    $stats_query = "
        SELECT 
            COUNT(*) as total,
            SUM(CASE WHEN status = 'pending' THEN 1 ELSE 0 END) as pending,
            SUM(CASE WHEN status = 'approved' THEN 1 ELSE 0 END) as approved,
            SUM(CASE WHEN status = 'rejected' THEN 1 ELSE 0 END) as rejected
        FROM subscription_holiday_requests
        WHERE user_id = $user_id
    ";
    
    $stats = $mysqli->query($stats_query)->fetch_assoc();
    
    echo json_encode(array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Holiday requests retrieved successfully!",
        "user_info" => array(
            "id" => $user['id'],
            "name" => $user['name'],
            "mobile" => $user['ccode'] . ' ' . $user['mobile']
        ),
        "statistics" => array(
            "total" => (int)$stats['total'],
            "pending" => (int)$stats['pending'],
            "approved" => (int)$stats['approved'],
            "rejected" => (int)$stats['rejected']
        ),
        "total_requests" => count($holiday_requests),
        "holiday_requests" => $holiday_requests
    ));
    
} catch(Exception $e) {
    echo json_encode(array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ));
}
?>
