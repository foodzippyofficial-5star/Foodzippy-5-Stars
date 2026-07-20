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
$category_name = isset($data['category_name']) ? $mysqli->real_escape_string($data['category_name']) : '';
$atype = isset($data['addon_type']) ? $mysqli->real_escape_string($data['addon_type']) : '';
$mtype = isset($data['main_type']) ? $mysqli->real_escape_string($data['main_type']) : '';
$limits = isset($data['limit']) ? $mysqli->real_escape_string($data['limit']) : '0';
$reqs = isset($data['required']) ? $mysqli->real_escape_string($data['required']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '';

// Validation
if($addon_cat_id == '' || $rest_id == '' || $category_name == '' || $atype === '' || $mtype === '' || $reqs === '' || $status === '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Please provide all required fields (addon_cat_id, rest_id, category_name, addon_type, main_type, required, status)!"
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
        // Validate addon_type (0 = multiple, 1 = single)
        if(!in_array($atype, ['0', '1']))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid addon type! Use 0 for Multiple Selection or 1 for Single Selection."
            );
        }
        // Validate main_type (0 = other, 1 = quantity, 2 = customize)
        else if(!in_array($mtype, ['0', '1', '2']))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid main type! Use 0 for Other Addon, 1 for Quantity Addon, or 2 for Customize Addon."
            );
        }
        // Validate required (0 = no, 1 = yes)
        else if(!in_array($reqs, ['0', '1']))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid required value! Use 0 for Optional or 1 for Required."
            );
        }
        // Validate status
        else if(!in_array($status, ['0', '1']))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid status! Use 0 for Unpublish or 1 for Publish."
            );
        }
        else
        {
            // Update addon category
            $update = $mysqli->prepare("UPDATE addon_cat SET title = ?, atype = ?, mtype = ?, limits = ?, reqs = ?, status = ? WHERE id = ? AND rid = ?");
            $update->bind_param("ssssssss", $category_name, $atype, $mtype, $limits, $reqs, $status, $addon_cat_id, $rest_id);
            
            if($update->execute())
            {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Addon category updated successfully!",
                    "addon_category_data" => array(
                        "id" => $addon_cat_id,
                        "category_name" => $category_name,
                        "addon_type" => $atype,
                        "addon_type_text" => $atype == 1 ? "Single Selection" : "Multiple Selection",
                        "main_type" => $mtype,
                        "main_type_text" => ($mtype == 2 ? "Customize Addon" : ($mtype == 1 ? "Quantity Addon" : "Other Addon")),
                        "limit" => $limits,
                        "required" => $reqs,
                        "required_text" => $reqs == 1 ? "Yes" : "No",
                        "status" => $status,
                        "status_text" => $status == 1 ? "Publish" : "Unpublish"
                    )
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to update addon category. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
