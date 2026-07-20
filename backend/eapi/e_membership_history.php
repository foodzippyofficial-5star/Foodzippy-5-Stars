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
    // Get all memberships
    $memberships = $mysqli->query("
        SELECT um.*, mp.plan_name, mp.plan_subtitle, mp.color_start, mp.color_end, mp.icon
        FROM user_memberships um
        LEFT JOIN membership_plans mp ON um.plan_id = mp.id
        WHERE um.user_id = $user_id
        ORDER BY um.created_at DESC
    ");
    
    if(!$memberships) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    $result = [];
    
    while($membership = $memberships->fetch_assoc()) {
        $is_active = ($membership['status'] == 'active' && strtotime($membership['end_date']) >= time());
        $days_remaining = $is_active ? ceil((strtotime($membership['end_date']) - time()) / 86400) : 0;
        
        $status_icon = '';
        switch($membership['status']) {
            case 'active': $status_icon = '✅'; break;
            case 'expired': $status_icon = '⏰'; break;
            case 'cancelled': $status_icon = '❌'; break;
        }
        
        $result[] = [
            "membership_id" => (int)$membership['id'],
            "plan_name" => $membership['plan_name'],
            "plan_subtitle" => $membership['plan_subtitle'],
            "start_date" => $membership['start_date'],
            "start_date_formatted" => date('d M Y', strtotime($membership['start_date'])),
            "end_date" => $membership['end_date'],
            "end_date_formatted" => date('d M Y', strtotime($membership['end_date'])),
            "paid_amount" => (float)$membership['paid_amount'],
            "payment_method" => $membership['payment_method'],
            "transaction_no" => $membership['transaction_no'],
            "status" => $membership['status'],
            "status_text" => ucfirst($membership['status']),
            "status_icon" => $status_icon,
            "is_active" => $is_active,
            "days_remaining" => $days_remaining,
            "color_start" => $membership['color_start'],
            "color_end" => $membership['color_end'],
            "icon" => $membership['icon'],
            "purchased_at" => $membership['created_at'],
            "purchased_at_formatted" => date('Y-m-d H:i:s', strtotime($membership['created_at']))
        ];
    }
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Membership history fetched successfully!",
        "total_memberships" => count($result),
        "membership_history" => $result
    ]);
    
} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ]);
}
?>
