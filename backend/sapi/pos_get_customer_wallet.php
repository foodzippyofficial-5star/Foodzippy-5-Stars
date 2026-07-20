<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$customer_id = isset($data['customer_id']) ? $mysqli->real_escape_string($data['customer_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($customer_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Customer ID is required!"
    );
}
else 
{
    try {
        // Get customer wallet balance
        $customer_query = $mysqli->query("SELECT id, name, mobile, email, wallet FROM tbl_customer WHERE id = ".$customer_id);
        
        if($customer_query && $customer_query->num_rows > 0)
        {
            $customer_data = $customer_query->fetch_assoc();
            
            // Get currency from settings
            $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
            $currency = $setting['currency'] ?? '$';
            
            $wallet_balance = $customer_data['wallet'] ? floatval($customer_data['wallet']) : 0.00;
            
            $returnArr = array(
                "customer_id" => $customer_data['id'],
                "customer_name" => $customer_data['name'],
                "customer_mobile" => $customer_data['mobile'],
                "customer_email" => $customer_data['email'],
                "wallet_balance" => number_format($wallet_balance, 2, '.', ''),
                "currency" => $currency,
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Customer wallet retrieved successfully!"
            );
        }
        else
        {
            $returnArr = array(
                "ResponseCode" => "404",
                "Result" => "false",
                "ResponseMsg" => "Customer not found!"
            );
        }
    } catch(Exception $e) {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server error: " . $e->getMessage()
        );
    }
}

echo json_encode($returnArr);
?>
