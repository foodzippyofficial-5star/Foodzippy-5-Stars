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
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '';

if($category_id == '' || $rest_id == '' || $status === '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Category ID, Restaurant ID and Status are required!"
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
        $category_data = $category_check->fetch_assoc();
        
        // Update status
        $update = $mysqli->query("UPDATE rest_cat SET status = '".$status."' WHERE id = ".$category_id." AND rid = ".$rest_id."");
        
        if($update)
        {
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Category status updated successfully!",
                "category_id" => $category_id,
                "category_name" => $category_data['title'],
                "status" => $status,
                "status_text" => $status == 1 ? "Published" : "Unpublished"
            );
        }
        else
        {
            $returnArr = array(
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Failed to update status. Please try again!"
            );
        }
    }
}

echo json_encode($returnArr);
?>
