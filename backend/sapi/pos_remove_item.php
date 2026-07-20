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
$cart_id = isset($data['cart_id']) ? $mysqli->real_escape_string($data['cart_id']) : '';

if($rest_id == '' || $cart_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID and Cart ID are required!"
    );
}
else 
{
    // Verify item exists in cart for this restaurant
    $cart_check = $mysqli->query("SELECT id FROM tbl_pos_order WHERE id = ".$cart_id." AND rest_id = ".$rest_id);
    
    if($cart_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Cart item not found!"
        );
    }
    else
    {
        // Remove item from cart
        $table = "tbl_pos_order";
        $where = "where id = ".$cart_id." AND rest_id = ".$rest_id;
        $h = new Resteggy();
        $check = $h->RestDeleteData($where, $table);
        
        if($check == 1)
        {
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Item removed from cart successfully!"
            );
        }
        else
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Failed to remove item from cart!"
            );
        }
    }
}

echo json_encode($returnArr);
?>
