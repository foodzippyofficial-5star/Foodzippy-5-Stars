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

try {
    // Check active membership
    $membership_query = $mysqli->query("
        SELECT um.*, 
            mp.plan_name, 
            mp.plan_subtitle,
            mp.discount_percentage, 
            mp.max_discount, 
            mp.free_delivery, 
            mp.min_order_amount, 
            mp.no_surge_fee,
            mp.color_start,
            mp.color_end,
            mp.icon
        FROM user_memberships um
        LEFT JOIN membership_plans mp ON um.plan_id = mp.id
        WHERE um.user_id = $user_id 
        AND um.status = 'active' 
        AND um.end_date >= CURDATE()
        ORDER BY um.end_date DESC
        LIMIT 1
    ");
    
    if(!$membership_query) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    if ($membership_query->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "No active membership found",
            "has_membership" => false
        ]);
        exit;
    }
    
    $membership = $membership_query->fetch_assoc();
    
    $days_remaining = ceil((strtotime($membership['end_date']) - time()) / 86400);
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Active membership found!",
        "has_membership" => true,
        "membership_details" => [
            "membership_id" => (int)$membership['id'],
            "plan_id" => (int)$membership['plan_id'],
            "plan_name" => $membership['plan_name'],
            "plan_subtitle" => $membership['plan_subtitle'],
            "start_date" => $membership['start_date'],
            "start_date_formatted" => date('d M Y', strtotime($membership['start_date'])),
            "end_date" => $membership['end_date'],
            "end_date_formatted" => date('d M Y', strtotime($membership['end_date'])),
            "paid_amount" => (float)$membership['paid_amount'],
            "discount_percentage" => $membership['discount_percentage'] ? (float)$membership['discount_percentage'] : null,
            "max_discount" => $membership['max_discount'] ? (float)$membership['max_discount'] : null,
            "free_delivery" => (bool)$membership['free_delivery'],
            "min_order_amount" => (float)$membership['min_order_amount'],
            "no_surge_fee" => (bool)$membership['no_surge_fee'],
            "color_start" => $membership['color_start'],
            "color_end" => $membership['color_end'],
            "icon" => $membership['icon'],
            "days_remaining" => $days_remaining,
            "status" => $membership['status']
        ]
    ]);
    
} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ]);
}
?>
