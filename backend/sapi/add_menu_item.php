<?php 
require 'db.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
$item_name = isset($data['item_name']) ? $mysqli->real_escape_string($data['item_name']) : '';
$price = isset($data['price']) ? $mysqli->real_escape_string($data['price']) : '';
$preparation_time = isset($data['preparation_time']) ? intval($data['preparation_time']) : 0;
$menu_category_id = isset($data['menu_category_id']) ? $mysqli->real_escape_string($data['menu_category_id']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '1';
$is_veg = isset($data['is_veg']) ? $mysqli->real_escape_string($data['is_veg']) : '0';
$is_customize = isset($data['is_customize']) ? $mysqli->real_escape_string($data['is_customize']) : '0';
$is_egg = isset($data['is_egg']) ? $mysqli->real_escape_string($data['is_egg']) : '0';
$is_subscription = isset($data['is_subscription']) ? $mysqli->real_escape_string($data['is_subscription']) : '0';

// An egg-containing item is never shown as Veg — keeps is_veg the single
// source of truth for the app's badge, with no separate egg-category logic
// needed anywhere downstream.
if ($is_egg == '1') {
    $is_veg = '0';
}
$description = isset($data['description']) ? $mysqli->real_escape_string($data['description']) : '';
$addon_categories = isset($data['addon_categories']) ? $data['addon_categories'] : array(); // Array of addon category IDs
$item_image_base64 = isset($data['item_image']) ? $data['item_image'] : ''; // Base64 encoded image

// Validation
if($rest_id == '' || $item_name == '' || $price == '' || $menu_category_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Please provide all required fields (rest_id, item_name, price, menu_category_id)!"
    );
}
else 
{
    // Ensure preparation_time column exists for older databases.
    $prep_col_check = $mysqli->query("SHOW COLUMNS FROM menu_item LIKE 'preparation_time'");
    if(!$prep_col_check || $prep_col_check->num_rows == 0) {
        $mysqli->query("ALTER TABLE menu_item ADD COLUMN preparation_time INT(11) NOT NULL DEFAULT 0 AFTER price");
    }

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
        // Verify menu category exists and belongs to this restaurant
        $menu_cat_check = $mysqli->query("SELECT id FROM rest_cat WHERE id = ".$menu_category_id." AND rid = ".$rest_id."");
        
        if($menu_cat_check->num_rows == 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid menu category ID or it doesn't belong to this restaurant!"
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
        // Validate price
        else if(!is_numeric($price) || $price < 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid price! Price must be a positive number."
            );
        }
        else if($preparation_time <= 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid preparation_time! It must be a required integer greater than 0 (minutes)."
            );
        }
        // Validate boolean fields
        else if(!in_array($is_veg, ['0', '1']) || !in_array($is_customize, ['0', '1']) || 
                !in_array($is_egg, ['0', '1']) || !in_array($is_subscription, ['0', '1']))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid boolean values! Use 0 or 1 for is_veg, is_customize, is_egg, is_subscription."
            );
        }
        // Validate if customize is enabled, at least one addon category must be selected
        else if($is_customize == '1' && empty($addon_categories))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "If item is customizable, you must select at least one addon category!"
            );
        }
        else
        {
            // Process addon categories (convert array to comma-separated string)
            $addon_string = '';
            if(!empty($addon_categories) && is_array($addon_categories))
            {
                // Verify all addon categories exist and belong to this restaurant
                $addon_ids = implode(',', array_map('intval', $addon_categories));
                $addon_check = $mysqli->query("SELECT COUNT(*) as total FROM addon_cat WHERE id IN (".$addon_ids.") AND rid = ".$rest_id."");
                $addon_data = $addon_check->fetch_assoc();
                
                if($addon_data['total'] != count($addon_categories))
                {
                    $returnArr = array(
                        "ResponseCode" => "401",
                        "Result" => "false",
                        "ResponseMsg" => "Some addon categories are invalid or don't belong to this restaurant!"
                    );
                    echo json_encode($returnArr);
                    exit;
                }
                
                $addon_string = $addon_ids;
            }
            
            // Handle image upload (base64)
            $image_path = '';
            if(!empty($item_image_base64))
            {
                // Check if it's a valid base64 image
                if(preg_match('/^data:image\/(\w+);base64,/', $item_image_base64, $type))
                {
                    $item_image_base64 = substr($item_image_base64, strpos($item_image_base64, ',') + 1);
                    $type = strtolower($type[1]); // jpg, png, gif
                    
                    if(!in_array($type, ['jpg', 'jpeg', 'png', 'gif']))
                    {
                        $returnArr = array(
                            "ResponseCode" => "401",
                            "Result" => "false",
                            "ResponseMsg" => "Invalid image format! Only JPG, PNG, and GIF are allowed."
                        );
                        echo json_encode($returnArr);
                        exit;
                    }
                    
                    $item_image_base64 = base64_decode($item_image_base64);
                    
                    if($item_image_base64 === false)
                    {
                        $returnArr = array(
                            "ResponseCode" => "401",
                            "Result" => "false",
                            "ResponseMsg" => "Base64 decode failed!"
                        );
                        echo json_encode($returnArr);
                        exit;
                    }
                    
                    // Create directory if it doesn't exist
                    $target_dir = "../images/mitem/";
                    if(!file_exists($target_dir))
                    {
                        mkdir($target_dir, 0777, true);
                    }
                    
                    // Generate unique filename
                    $filename = 'mitem_' . time() . '_' . uniqid() . '.' . $type;
                    $filepath = $target_dir . $filename;
                    
                    if(file_put_contents($filepath, $item_image_base64))
                    {
                        $image_path = 'images/mitem/' . $filename;
                    }
                }
            }
            
            // Insert menu item
            if(!empty($image_path))
            {
                $insert = $mysqli->prepare("INSERT INTO menu_item (title, price, preparation_time, menuid, rid, status, is_veg, is_customize, is_egg, is_subscription, cdesc, addon, item_img) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
                $insert->bind_param("ssissssssssss", $item_name, $price, $preparation_time, $menu_category_id, $rest_id, $status, $is_veg, $is_customize, $is_egg, $is_subscription, $description, $addon_string, $image_path);
            }
            else
            {
                $insert = $mysqli->prepare("INSERT INTO menu_item (title, price, preparation_time, menuid, rid, status, is_veg, is_customize, is_egg, is_subscription, cdesc, addon) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
                $insert->bind_param("ssisssssssss", $item_name, $price, $preparation_time, $menu_category_id, $rest_id, $status, $is_veg, $is_customize, $is_egg, $is_subscription, $description, $addon_string);
            }
            
            if($insert->execute())
            {
                $new_item_id = $insert->insert_id;
                
                // Get addon category names
                $addon_names = array();
                if(!empty($addon_string))
                {
                    $addon_query = $mysqli->query("SELECT id, title FROM addon_cat WHERE id IN (".$addon_string.")");
                    while($addon = $addon_query->fetch_assoc())
                    {
                        $addon_names[] = array(
                            "id" => $addon['id'],
                            "name" => $addon['title']
                        );
                    }
                }
                
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Menu item added successfully!",
                    "menu_item_data" => array(
                        "id" => $new_item_id,
                        "item_name" => $item_name,
                        "price" => $price,
                        "preparation_time" => intval($preparation_time),
                        "menu_category_id" => $menu_category_id,
                        "description" => $description,
                        "item_image" => !empty($image_path) ? $image_path : "",
                        "is_veg" => $is_veg,
                        "is_veg_text" => $is_veg == 1 ? "Yes" : "No",
                        "is_customize" => $is_customize,
                        "is_customize_text" => $is_customize == 1 ? "Yes" : "No",
                        "is_egg" => $is_egg,
                        "is_egg_text" => $is_egg == 1 ? "Yes" : "No",
                        "is_subscription" => $is_subscription,
                        "is_subscription_text" => $is_subscription == 1 ? "Yes" : "No",
                        "status" => $status,
                        "status_text" => $status == 1 ? "Publish" : "Unpublish",
                        "addon_categories" => $addon_names
                    )
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to add menu item. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
