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
        // Get all addon categories for this restaurant
        $addon_categories_query = $mysqli->query("SELECT id, title, atype, mtype, limits, reqs, status FROM addon_cat WHERE rid = ".$rest_id." ORDER BY id DESC");
        
        $addon_categories_list = array();
        
        if($addon_categories_query->num_rows > 0)
        {
            while($addon_cat = $addon_categories_query->fetch_assoc())
            {
                $addon_categories_list[] = array(
                    "id" => $addon_cat['id'],
                    "category_name" => $addon_cat['title'],
                    "addon_type" => $addon_cat['atype'],
                    "addon_type_text" => $addon_cat['atype'] == 1 ? "Single Selection" : "Multiple Selection",
                    "main_type" => $addon_cat['mtype'],
                    "main_type_text" => ($addon_cat['mtype'] == 2 ? "Customize Addon" : ($addon_cat['mtype'] == 1 ? "Quantity Addon" : "Other Addon")),
                    "limit" => $addon_cat['limits'],
                    "required" => $addon_cat['reqs'],
                    "required_text" => $addon_cat['reqs'] == 1 ? "Yes" : "No",
                    "status" => $addon_cat['status'],
                    "status_text" => $addon_cat['status'] == 1 ? "Publish" : "Unpublish"
                );
            }
        }
        
        $returnArr = array(
            "AddonCategoryList" => $addon_categories_list,
            "total_addon_categories" => count($addon_categories_list),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Addon categories retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
