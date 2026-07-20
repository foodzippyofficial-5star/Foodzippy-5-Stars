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

if(empty($data['order_amount'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Order amount is required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}
$order_amount = floatval($data['order_amount']);
$delivery_charge = isset($data['delivery_charge']) ? floatval($data['delivery_charge']) : 0;

try {
    // Check active membership
    $membership_query = $mysqli->query("
        SELECT um.*, mp.discount_percentage, mp.max_discount, mp.free_delivery, mp.min_order_amount, mp.no_surge_fee
        FROM user_memberships um
        LEFT JOIN membership_plans mp ON um.plan_id = mp.id
        WHERE um.user_id = $user_id 
        AND um.status = 'active' 
        AND um.end_date >= CURDATE()
        LIMIT 1
    ");
    
    if(!$membership_query) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    if ($membership_query->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "No active membership",
            "has_membership" => false,
            "discount_amount" => 0,
            "free_delivery" => false,
            "delivery_charge" => (float)$delivery_charge,
            "final_amount" => (float)($order_amount + $delivery_charge)
        ]);
        exit;
    }
    
    $membership = $membership_query->fetch_assoc();
    
    // Calculate discount on order
    $discount_amount = 0;
    if ($membership['discount_percentage']) {
        $discount_amount = ($order_amount * $membership['discount_percentage']) / 100;
        
        // Apply max discount cap
        if ($membership['max_discount'] && $discount_amount > $membership['max_discount']) {
            $discount_amount = $membership['max_discount'];
        }
    }
    
    // Check free delivery eligibility
    $free_delivery = false;
    $final_delivery_charge = $delivery_charge;
    
    if ($membership['free_delivery'] == 1 && $order_amount >= $membership['min_order_amount']) {
        $free_delivery = true;
        $final_delivery_charge = 0;
    }
    
    $final_amount = $order_amount - $discount_amount + $final_delivery_charge;
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Membership discount applied successfully!",
        "has_membership" => true,
        "discount_details" => [
            "order_amount" => (float)$order_amount,
            "discount_amount" => round($discount_amount, 2),
            "discount_percentage" => (float)$membership['discount_percentage'],
            "free_delivery" => $free_delivery,
            "delivery_charge" => round($final_delivery_charge, 2),
            "original_delivery_charge" => (float)$delivery_charge,
            "delivery_savings" => round($delivery_charge - $final_delivery_charge, 2),
            "final_amount" => round($final_amount, 2),
            "total_savings" => round($discount_amount + ($delivery_charge - $final_delivery_charge), 2)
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
