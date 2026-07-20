<?php 
/**
 * API: Check if customer exists by mobile number
 * Method: POST
 * Purpose: Check if customer already exists before adding new customer
 * 
 * Request:
 * {
 *   "rest_id": "14",
 *   "mobile": "9876543210"
 * }
 * 
 * Response (Customer Exists):
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "ResponseMsg": "Customer exists",
 *   "customer_id": "419",
 *   "customer_name": "John Doe",
 *   "customer_mobile": "9876543210",
 *   "customer_email": "john@example.com",
 *   "wallet_balance": "500.00",
 *   "currency": "₹",
 *   "exists": true
 * }
 * 
 * Response (Customer Not Found):
 * {
 *   "ResponseCode": "404",
 *   "Result": "true",
 *   "ResponseMsg": "Customer not found",
 *   "exists": false
 * }
 */

require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$mobile = isset($data['mobile']) ? trim($data['mobile']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($mobile == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Mobile number and restaurant ID are required!",
        "exists" => false
    );
}
else 
{
    $mobile = preg_replace('/\D/', '', (string)$mobile);
    if(!preg_match('/^\d{10}$/', $mobile))
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Mobile number must be exactly 10 digits!",
            "exists" => false
        );
        echo json_encode($returnArr);
        exit;
    }

    try {
        // Check if customer exists with this mobile in this restaurant
        $customer_query = $mysqli->query("SELECT id, name, mobile, email, wallet FROM tbl_customer WHERE mobile = '".$mysqli->real_escape_string($mobile)."' AND rest_id = ".$rest_id);
        
        if($customer_query && $customer_query->num_rows > 0)
        {
            $customer_data = $customer_query->fetch_assoc();
            
            // Get currency from settings
            $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
            $currency = $setting['currency'] ?? '$';
            
            $wallet_balance = $customer_data['wallet'] ? floatval($customer_data['wallet']) : 0.00;
            
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Customer exists",
                "exists" => true,
                "customer_id" => $customer_data['id'],
                "customer_name" => $customer_data['name'],
                "customer_mobile" => $customer_data['mobile'],
                "customer_email" => $customer_data['email'],
                "wallet_balance" => number_format($wallet_balance, 2, '.', ''),
                "currency" => $currency
            );
        }
        else
        {
            $returnArr = array(
                "ResponseCode" => "404",
                "Result" => "true",
                "ResponseMsg" => "Customer not found",
                "exists" => false
            );
        }
    } catch(Exception $e) {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server error: " . $e->getMessage(),
            "exists" => false
        );
    }
}

echo json_encode($returnArr);
?>
