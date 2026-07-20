<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

if(empty($data['user_id'])) {
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!"
    );
    echo json_encode($returnArr);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = $jwt_claims['uid'];
} else {
    $user_id = $data['user_id'];
}

// Get all orders
$query = $mysqli->query("SELECT so.*, 
    rd.title as rest_name, rd.rimg as rest_img, rd.landmark as rest_address,
    tsp.title as plan_name, tsp.days as plan_days
    FROM subscription_orders so
    LEFT JOIN rest_details rd ON so.rest_id = rd.id
    LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
    WHERE so.user_id = ".$user_id." 
    ORDER BY so.created_at DESC");

$orders = array();

while($row = $query->fetch_assoc()) {
    // Count deliveries
    $stats = $mysqli->query("SELECT 
        COUNT(*) as total,
        SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed,
        SUM(CASE WHEN status = 'scheduled' THEN 1 ELSE 0 END) as upcoming,
        SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as holidays
        FROM subscription_products WHERE order_id = ".$row['id'])->fetch_assoc();
    
    $orders[] = array(
        "order_id" => $row['id'],
        "plan_id" => $row['sid'],
        "plan_name" => $row['plan_name'],
        "plan_days" => $row['plan_days'],
        "rest_id" => $row['rest_id'],
        "rest_name" => $row['rest_name'],
        "rest_img" => $row['rest_img'],
        "rest_address" => $row['rest_address'],
        "start_date" => $row['start_date'],
        "end_date" => $row['end_date'],
        "amount" => number_format($row['amount'], 2),
        "status" => $row['status'],
        "method" => $row['method'],
        "txn_no" => $row['txn_no'],
        "total_deliveries" => $stats['total'],
        "completed_deliveries" => $stats['completed'],
        "upcoming_deliveries" => $stats['upcoming'],
        "holidays" => $stats['holidays'],
        "created_at" => $row['created_at']
    );
}

$returnArr = array(
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "Orders retrieved successfully!",
    "total_orders" => count($orders),
    "orders" => $orders
);

echo json_encode($returnArr);
?>
