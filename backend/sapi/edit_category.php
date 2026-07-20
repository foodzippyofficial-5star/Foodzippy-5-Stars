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
$category_name = isset($data['category_name']) ? $mysqli->real_escape_string($data['category_name']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '1';

if($category_id == '' || $rest_id == '' || $category_name == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Category ID, Restaurant ID and Category Name are required!"
    );
}
else 
{
    // Verify category exists and belongs to this restaurant
    $category_check = $mysqli->query("SELECT id FROM rest_cat WHERE id = ".$category_id." AND rid = ".$rest_id."");
    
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
        // Check if new category name already exists (excluding current category)
        $check_duplicate = $mysqli->query("SELECT id FROM rest_cat WHERE rid = ".$rest_id." AND title = '".$category_name."' AND id != ".$category_id."");
        
        if($check_duplicate->num_rows > 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Category name already exists!"
            );
        }
        else
        {
            // Update category
            $update = $mysqli->prepare("UPDATE rest_cat SET title = ?, status = ? WHERE id = ? AND rid = ?");
            $update->bind_param("ssss", $category_name, $status, $category_id, $rest_id);
            
            if($update->execute())
            {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Menu Category updated successfully!",
                    "category_id" => $category_id,
                    "category_name" => $category_name,
                    "status" => $status
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to update category. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
