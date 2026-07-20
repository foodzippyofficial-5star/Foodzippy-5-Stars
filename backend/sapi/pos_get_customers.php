<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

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

if($rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
}
else 
{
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
        // Get customers list
        $customers_query = $mysqli->query("SELECT id, name, mobile, email, address FROM tbl_customer WHERE rest_id = ".$rest_id." ORDER BY name ASC");
        
        $customers_list = array();
        
        if($customers_query->num_rows > 0)
        {
            while($customer = $customers_query->fetch_assoc())
            {
                $customers_list[] = array(
                    "customer_id" => $customer['id'],
                    "name" => $customer['name'],
                    "mobile" => $customer['mobile'],
                    "email" => $customer['email'],
                    "address" => $customer['address']
                );
            }
        }
        
        $returnArr = array(
            "CustomerList" => $customers_list,
            "total_customers" => count($customers_list),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Customers list retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
