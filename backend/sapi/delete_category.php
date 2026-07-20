<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$category_id = isset($data['category_id']) ? $mysqli->real_escape_string($data['category_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($category_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Category ID and Restaurant ID are required!"
    );
}
else 
{
    // Verify category exists and belongs to this restaurant
    $category_check = $mysqli->query("SELECT id, title FROM rest_cat WHERE id = ".$category_id." AND rid = ".$rest_id."");
    
    if($category_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Category not found or doesn't belong to this restaurant!"
        );
    }
    else
    {
        // Check if category has menu items
        $items_check = $mysqli->query("SELECT COUNT(*) as total FROM menu_item WHERE menuid = ".$category_id." AND rid = ".$rest_id."");
        $items_data = $items_check->fetch_assoc();
        
        if($items_data['total'] > 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Cannot delete! This category has ".$items_data['total']." menu items. Please delete or move the items first."
            );
        }
        else
        {
            // Delete category
            $delete = $mysqli->query("DELETE FROM rest_cat WHERE id = ".$category_id." AND rid = ".$rest_id."");
            
            if($delete)
            {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Menu Category deleted successfully!"
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to delete category. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
