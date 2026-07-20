<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

if(empty($data['order_id']) || empty($data['user_id']) || empty($data['requested_date'])) {
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Order ID, User ID and Requested Date are required!"
    );
    echo json_encode($returnArr);
    exit;
}

$order_id = $data['order_id'];
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = $jwt_claims['uid'];
} else {
    $user_id = $data['user_id'];
}
$requested_date = $data['requested_date'];
$reason = isset($data['reason']) ? $data['reason'] : '';

// ✅ Validate date format
$date_obj = DateTime::createFromFormat('Y-m-d', $requested_date);
if(!$date_obj || $date_obj->format('Y-m-d') !== $requested_date) {
    $returnArr = array(
        "ResponseCode" => "402",
        "Result" => "false",
        "ResponseMsg" => "Invalid date format! Use YYYY-MM-DD (e.g., 2025-12-30)"
    );
    echo json_encode($returnArr);
    exit;
}

// Validate order
$order = $mysqli->query("SELECT * FROM subscription_orders 
    WHERE id = ".$order_id." AND user_id = ".$user_id." AND status = 'active'")->fetch_assoc();

if(!$order) {
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "Active order not found!"
    );
    echo json_encode($returnArr);
    exit;
}

// ✅ Check if date is within subscription period
if($requested_date < $order['start_date'] || $requested_date > $order['end_date']) {
    $returnArr = array(
        "ResponseCode" => "403",
        "Result" => "false",
        "ResponseMsg" => "Invalid date! Date must be between " . date('d M Y', strtotime($order['start_date'])) . " and " . date('d M Y', strtotime($order['end_date'])),
        "subscription_period" => array(
            "start_date" => $order['start_date'],
            "start_date_formatted" => date('d M Y', strtotime($order['start_date'])),
            "end_date" => $order['end_date'],
            "end_date_formatted" => date('d M Y', strtotime($order['end_date']))
        )
    );
    echo json_encode($returnArr);
    exit;
}

// ✅ Check if date is in the past
if($requested_date < date('Y-m-d')) {
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "Cannot request holiday for past dates! Please select today or a future date."
    );
    echo json_encode($returnArr);
    exit;
}

// ✅ NEW: Check if the requested date exists in subscription_products
$date_exists = $mysqli->query("SELECT COUNT(*) as total FROM subscription_products 
    WHERE order_id = ".$order_id." 
    AND delivery_date = '".$requested_date."'")->fetch_assoc();

if($date_exists['total'] == 0) {
    $returnArr = array(
        "ResponseCode" => "405",
        "Result" => "false",
        "ResponseMsg" => "No deliveries scheduled for " . date('d M Y', strtotime($requested_date)) . "! Please select a valid delivery date.",
        "requested_date" => $requested_date,
        "requested_date_formatted" => date('d M Y', strtotime($requested_date))
    );
    echo json_encode($returnArr);
    exit;
}

// ✅ NEW: Check if any delivery on this date is already delivered
$delivered_check = $mysqli->query("SELECT COUNT(*) as delivered FROM subscription_products 
    WHERE order_id = ".$order_id." 
    AND delivery_date = '".$requested_date."' 
    AND status = 'delivered'")->fetch_assoc();

if($delivered_check['delivered'] > 0) {
    $returnArr = array(
        "ResponseCode" => "406",
        "Result" => "false",
        "ResponseMsg" => "Cannot request holiday! Some meals for " . date('d M Y', strtotime($requested_date)) . " have already been delivered.",
        "delivered_meals" => (int)$delivered_check['delivered']
    );
    echo json_encode($returnArr);
    exit;
}

// ✅ NEW: Check if already marked as holiday
$already_holiday = $mysqli->query("SELECT COUNT(*) as holidays FROM subscription_products 
    WHERE order_id = ".$order_id." 
    AND delivery_date = '".$requested_date."' 
    AND is_holiday = 1")->fetch_assoc();

if($already_holiday['holidays'] > 0) {
    $returnArr = array(
        "ResponseCode" => "407",
        "Result" => "false",
        "ResponseMsg" => "This date is already marked as holiday!"
    );
    echo json_encode($returnArr);
    exit;
}

// Check if already requested
$existing = $mysqli->query("SELECT * FROM subscription_holiday_requests 
    WHERE order_id = ".$order_id." 
    AND requested_date = '".$requested_date."' 
    AND status IN ('pending', 'approved')")->fetch_assoc();

if($existing) {
    $status_text = ucfirst($existing['status']);
    $returnArr = array(
        "ResponseCode" => "408",
        "Result" => "false",
        "ResponseMsg" => "Holiday request already submitted for this date! Status: " . $status_text,
        "existing_request" => array(
            "request_id" => $existing['id'],
            "status" => $existing['status'],
            "reason" => $existing['reason'],
            "created_at" => $existing['created_at'],
            "admin_notes" => $existing['admin_notes']
        )
    );
    echo json_encode($returnArr);
    exit;
}

// ✅ NEW: Get meal details for this date
$meals_query = $mysqli->query("
    SELECT sp.*, 
        mi.title as item_title,
        mi.item_img,
        mi.price as item_price
    FROM subscription_products sp
    LEFT JOIN menu_item mi ON sp.product_id = mi.id
    WHERE sp.order_id = ".$order_id." 
    AND sp.delivery_date = '".$requested_date."'
    ORDER BY FIELD(sp.meal_type, 'breakfast', 'lunch', 'dinner') ASC
");

$meals_to_cancel = array();
while($meal = $meals_query->fetch_assoc()) {
    $meal_icon = '';
    switch($meal['meal_type']) {
        case 'breakfast': $meal_icon = '☕'; break;
        case 'lunch': $meal_icon = '🍽️'; break;
        case 'dinner': $meal_icon = '🌙'; break;
    }
    
    $meals_to_cancel[] = array(
        "meal_type" => $meal['meal_type'],
        "meal_icon" => $meal_icon,
        "item_title" => $meal['item_title'],
        "item_img" => $meal['item_img'],
        "item_price" => $meal['item_price']
    );
}

// Insert request
$insert = $mysqli->prepare("INSERT INTO subscription_holiday_requests 
    (order_id, user_id, requested_date, reason, status, created_at, updated_at) 
    VALUES (?, ?, ?, ?, 'pending', NOW(), NOW())");

$insert->bind_param("iiss", $order_id, $user_id, $requested_date, $reason);

if($insert->execute()) {
    $request_id = $mysqli->insert_id;
    
    // Get restaurant details
    $restaurant = $mysqli->query("SELECT rd.title, rd.mobile FROM subscription_orders so 
        LEFT JOIN rest_details rd ON so.rest_id = rd.id 
        WHERE so.id = ".$order_id)->fetch_assoc();
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Holiday request submitted successfully! Waiting for admin approval.",
        "request_id" => $request_id,
        "request_details" => array(
            "order_id" => $order_id,
            "requested_date" => $requested_date,
            "requested_date_formatted" => date('d M Y', strtotime($requested_date)),
            "day_name" => date('l', strtotime($requested_date)),
            "reason" => $reason,
            "status" => "pending",
            "restaurant_name" => $restaurant['title'],
            "restaurant_mobile" => $restaurant['mobile'],
            "total_meals_to_cancel" => count($meals_to_cancel),
            "meals_to_cancel" => $meals_to_cancel
        )
    );
} else {
    $returnArr = array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to submit holiday request!"
    );
}

echo json_encode($returnArr);
?>
