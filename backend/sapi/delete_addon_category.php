<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$addon_cat_id = isset($data['addon_cat_id']) ? $mysqli->real_escape_string($data['addon_cat_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($addon_cat_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Addon Category ID and Restaurant ID are required!"
    );
}
else 
{
    // Verify addon category exists and belongs to this restaurant
    $cat_check = $mysqli->query("SELECT id FROM addon_cat WHERE id = ".$addon_cat_id." AND rid = ".$rest_id."");
    
    if($cat_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid addon category ID or restaurant ID!"
        );
    }
    else
    {
        // Check if this addon category is being used in any menu items
        $usage_check = $mysqli->query("SELECT id FROM menu_item WHERE rid = ".$rest_id." AND addon LIKE '%,".$addon_cat_id.",%' OR addon LIKE '".$addon_cat_id.",%' OR addon LIKE '%,".$addon_cat_id."' OR addon = '".$addon_cat_id."'");
        
        if($usage_check->num_rows > 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Cannot delete! This addon category is being used in ".$usage_check->num_rows." menu item(s). Please remove it from all menu items first."
            );
        }
        else
        {
            // Also delete all addon items linked to this category
            $delete_items = $mysqli->query("DELETE FROM addon_item WHERE addid = ".$addon_cat_id."");
            
            // Delete addon category
            $delete = $mysqli->query("DELETE FROM addon_cat WHERE id = ".$addon_cat_id." AND rid = ".$rest_id."");
            
            if($delete)
            {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Addon category deleted successfully!"
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to delete addon category. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
