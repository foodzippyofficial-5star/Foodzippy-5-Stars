<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$name = isset($data['name']) ? $mysqli->real_escape_string($data['name']) : '';
$mobile = isset($data['mobile']) ? $mysqli->real_escape_string($data['mobile']) : '';
$email = isset($data['email']) ? $mysqli->real_escape_string($data['email']) : '';
$address = isset($data['address']) ? $mysqli->real_escape_string($data['address']) : '';

if($rest_id == '' || $name == '' || $mobile == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID, Name and Mobile are required!"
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
            "ResponseMsg" => "Mobile number must be exactly 10 digits!"
        );
        echo json_encode($returnArr);
        exit;
    }

    // Verify restaurant exists
    $rest_check = $mysqli->query("SELECT id FROM rest_details WHERE id = ".$rest_id." AND status = 1");
    
    if($rest_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid restaurant or restaurant is inactive!"
        );
    }
    else
    {
        // Check if customer already exists with same mobile
        $existing_check = $mysqli->query("SELECT id, name FROM tbl_customer WHERE rest_id = ".$rest_id." AND mobile = '".$mobile."'");
        
        if($existing_check->num_rows > 0)
        {
            $existing = $existing_check->fetch_assoc();
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Customer with this mobile number already exists!",
                "existing_customer_id" => $existing['id'],
                "existing_customer_name" => $existing['name']
            );
        }
        else
        {
            // Add new customer
            $table = "tbl_customer";
            $field_values = array("rest_id", "name", "mobile", "email", "address");
            $data_values = array("$rest_id", "$name", "$mobile", "$email", "$address");
            
            $h = new Resteggy();
            $customer_id = $h->restinsertdata_id($field_values, $data_values, $table);
            
            if($customer_id)
            {
                $returnArr = array(
                    "customer_id" => $customer_id,
                    "name" => $name,
                    "mobile" => $mobile,
                    "email" => $email,
                    "address" => $address,
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Customer added successfully!"
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "401",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to add customer!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
