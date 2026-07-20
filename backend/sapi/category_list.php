<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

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
    $rest_check = $mysqli->query("SELECT id, title FROM rest_details WHERE id = ".$rest_id."");
    
    if($rest_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid restaurant ID!"
        );
    }
    else
    {
        // Get all categories for this restaurant
        $categories_query = $mysqli->query("SELECT id, title, status FROM rest_cat WHERE rid = ".$rest_id." ORDER BY id DESC");
        
        $categories_list = array();
        
        if($categories_query->num_rows > 0)
        {
            while($category = $categories_query->fetch_assoc())
            {
                $categories_list[] = array(
                    "id" => $category['id'],
                    "category_name" => $category['title'],
                    "status" => $category['status'],
                    "status_text" => $category['status'] == 1 ? "Publish" : "Unpublish"
                );
            }
        }
        
        $returnArr = array(
            "CategoryList" => $categories_list,
            "total_categories" => count($categories_list),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Categories retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
