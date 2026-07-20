<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

// Validation
if(empty($data['coupon_code'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Coupon code is required!"
    ]);
    exit;
}

$coupon_code = strtoupper(mysqli_real_escape_string($mysqli, $data['coupon_code']));
$plan_id = isset($data['plan_id']) ? intval($data['plan_id']) : 0;

try {
    // Check coupon validity
    $coupon_query = $mysqli->query("
        SELECT * FROM membership_coupons 
        WHERE coupon_code = '$coupon_code' 
        AND status = 1 
        AND valid_from <= CURDATE() 
        AND valid_to >= CURDATE()
        AND (plan_id IS NULL OR plan_id = $plan_id)
    ");
    
    if(!$coupon_query) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    if ($coupon_query->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Invalid or expired coupon!"
        ]);
        exit;
    }
    
    $coupon = $coupon_query->fetch_assoc();
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Coupon is valid!",
        "coupon_details" => [
            "coupon_id" => (int)$coupon['id'],
            "coupon_code" => $coupon['coupon_code'],
            "discount_type" => $coupon['discount_type'],
            "discount_value" => (float)$coupon['discount_value'],
            "valid_to" => $coupon['valid_to'],
            "valid_to_formatted" => date('d M Y', strtotime($coupon['valid_to']))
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
