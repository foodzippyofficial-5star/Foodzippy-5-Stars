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
$category_name = isset($data['category_name']) ? $mysqli->real_escape_string($data['category_name']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '1';

if($rest_id == '' || $category_name == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID and Category Name are required!"
    );
}
else 
{
    // Verify restaurant exists
    $rest_check = $mysqli->query("SELECT id FROM rest_details WHERE id = ".$rest_id."");
    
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
        // Check if category name already exists for this restaurant
        $check_duplicate = $mysqli->query("SELECT id FROM rest_cat WHERE rid = ".$rest_id." AND title = '".$category_name."'");
        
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
            // Insert new category
            $insert = $mysqli->prepare("INSERT INTO rest_cat (title, status, rid) VALUES (?, ?, ?)");
            $insert->bind_param("sss", $category_name, $status, $rest_id);
            
            if($insert->execute())
            {
                $new_category_id = $insert->insert_id;
                
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Menu Category added successfully!",
                    "category_id" => $new_category_id,
                    "category_name" => $category_name,
                    "status" => $status
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to add category. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
