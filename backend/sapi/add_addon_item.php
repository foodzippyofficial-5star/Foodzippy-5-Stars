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
$addon_cat_id = isset($data['addon_cat_id']) ? $mysqli->real_escape_string($data['addon_cat_id']) : '';
$addon_item_name = isset($data['addon_item_name']) ? $mysqli->real_escape_string(trim($data['addon_item_name'])) : '';
$price = isset($data['price']) ? $mysqli->real_escape_string($data['price']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '1';

if($rest_id == '' || $addon_cat_id == '' || $addon_item_name == '' || $price === '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Please provide all required fields (rest_id, addon_cat_id, addon_item_name, price)!"
    );
}
else
{
    // Verify restaurant exists
    $rest_check = $mysqli->query("SELECT id FROM rest_details WHERE id = " . $rest_id);

    if(!$rest_check || $rest_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid restaurant ID!"
        );
    }
    else if(!is_numeric($price) || (float)$price < 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid price! Price must be a non-negative number."
        );
    }
    else if(!in_array($status, array('0', '1')))
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid status! Use 0 for Unpublish or 1 for Publish."
        );
    }
    else
    {
        // Verify addon category exists and belongs to this restaurant.
        $cat_check = $mysqli->query("SELECT id, title, mtype FROM addon_cat WHERE id = " . $addon_cat_id . " AND rid = " . $rest_id . " LIMIT 1");

        if(!$cat_check || $cat_check->num_rows == 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid addon category ID or it doesn't belong to this restaurant!"
            );
        }
        else
        {
            $cat = $cat_check->fetch_assoc();
            $is_customize = ($cat['mtype'] == '2') ? '1' : '0';

            $insert = $mysqli->prepare("INSERT INTO addon_item (title, status, price, addid, rid, is_customize) VALUES (?, ?, ?, ?, ?, ?)");
            $insert->bind_param("ssssss", $addon_item_name, $status, $price, $addon_cat_id, $rest_id, $is_customize);

            if($insert->execute())
            {
                $new_item_id = $insert->insert_id;

                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Addon item added successfully!",
                    "addon_item_data" => array(
                        "id" => $new_item_id,
                        "rest_id" => $rest_id,
                        "addon_cat_id" => $addon_cat_id,
                        "addon_category_name" => $cat['title'],
                        "addon_item_name" => $addon_item_name,
                        "price" => (float)$price,
                        "status" => $status,
                        "status_text" => $status == '1' ? "Publish" : "Unpublish",
                        "is_customize" => $is_customize
                    )
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to add addon item. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
