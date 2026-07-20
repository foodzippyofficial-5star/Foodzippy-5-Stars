<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$item_id = isset($data['item_id']) ? $mysqli->real_escape_string($data['item_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($item_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Menu Item ID and Restaurant ID are required!"
    );
}
else 
{
    // Verify menu item exists and belongs to this restaurant
    $item_check = $mysqli->query("SELECT id, item_img FROM menu_item WHERE id = ".$item_id." AND rid = ".$rest_id."");
    
    if($item_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid menu item ID or restaurant ID!"
        );
    }
    else
    {
        $item_data = $item_check->fetch_assoc();
        
        // Delete menu item image if exists
        if(!empty($item_data['item_img']) && file_exists('../' . $item_data['item_img']))
        {
            unlink('../' . $item_data['item_img']);
        }
        
        // Delete menu item
        $delete = $mysqli->query("DELETE FROM menu_item WHERE id = ".$item_id." AND rid = ".$rest_id."");
        
        if($delete)
        {
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Menu item deleted successfully!"
            );
        }
        else
        {
            $returnArr = array(
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Failed to delete menu item. Please try again!"
            );
        }
    }
}

echo json_encode($returnArr);
?>
