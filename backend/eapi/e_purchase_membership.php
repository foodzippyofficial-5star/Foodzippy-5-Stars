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

if(empty($data['plan_id'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Plan ID is required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}
$plan_id = intval($data['plan_id']);
$payment_method = isset($data['payment_method']) ? mysqli_real_escape_string($mysqli, $data['payment_method']) : 'online';
$transaction_no = isset($data['transaction_no']) ? mysqli_real_escape_string($mysqli, $data['transaction_no']) : '';
$coupon_code = isset($data['coupon_code']) ? strtoupper(mysqli_real_escape_string($mysqli, $data['coupon_code'])) : '';

try {
    // Check if user already has active membership
    $existing = $mysqli->query("
        SELECT * FROM user_memberships 
        WHERE user_id = $user_id 
        AND status = 'active' 
        AND end_date >= CURDATE()
    ");
    
    if($existing && $existing->num_rows > 0) {
        echo json_encode([
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "You already have an active membership!"
        ]);
        exit;
    }
    
    // Get plan details
    $plan = $mysqli->query("SELECT * FROM membership_plans WHERE id = $plan_id AND status = 1")->fetch_assoc();
    
    if (!$plan) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Plan not found or inactive!"
        ]);
        exit;
    }
    
    $paid_amount = $plan['offer_price'];
    $discount_applied = 0;
    
    // Apply coupon if provided
    if (!empty($coupon_code)) {
        $coupon_query = $mysqli->query("
            SELECT * FROM membership_coupons 
            WHERE coupon_code = '$coupon_code' 
            AND status = 1 
            AND valid_from <= CURDATE() 
            AND valid_to >= CURDATE()
            AND (plan_id IS NULL OR plan_id = $plan_id)
        ");
        
        if ($coupon_query && $coupon_query->num_rows > 0) {
            $coupon = $coupon_query->fetch_assoc();
            
            if ($coupon['discount_type'] == 'fixed') {
                $discount_applied = $coupon['discount_value'];
                $paid_amount -= $discount_applied;
            } else {
                $discount_applied = ($paid_amount * $coupon['discount_value']) / 100;
                $paid_amount -= $discount_applied;
            }
            
            $paid_amount = max(0, $paid_amount);
        }
    }
    
    // Calculate dates
    $start_date = date('Y-m-d');
    $end_date = date('Y-m-d', strtotime("+{$plan['duration_months']} months"));
    
    // Insert membership
    $insert = $mysqli->prepare("
        INSERT INTO user_memberships 
        (user_id, plan_id, start_date, end_date, paid_amount, payment_method, transaction_no, status) 
        VALUES (?, ?, ?, ?, ?, ?, ?, 'active')
    ");
    
    $insert->bind_param("iissdss", $user_id, $plan_id, $start_date, $end_date, $paid_amount, $payment_method, $transaction_no);
    
    if (!$insert->execute()) {
        throw new Exception("Failed to insert membership: " . $mysqli->error);
    }
    
    $membership_id = $insert->insert_id;
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Membership purchased successfully!",
        "membership_details" => [
            "membership_id" => $membership_id,
            "plan_name" => $plan['plan_name'],
            "start_date" => $start_date,
            "start_date_formatted" => date('d M Y', strtotime($start_date)),
            "end_date" => $end_date,
            "end_date_formatted" => date('d M Y', strtotime($end_date)),
            "original_price" => (float)$plan['offer_price'],
            "discount_applied" => (float)$discount_applied,
            "paid_amount" => (float)$paid_amount,
            "savings_total" => (float)$plan['savings'],
            "transaction_no" => $transaction_no,
            "payment_method" => $payment_method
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
