<?php 
require 'db.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$item_id = isset($data['item_id']) ? $mysqli->real_escape_string($data['item_id']) : '';
$rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
$item_name = isset($data['item_name']) ? $mysqli->real_escape_string($data['item_name']) : '';
$price = isset($data['price']) ? $mysqli->real_escape_string($data['price']) : '';
$preparation_time = isset($data['preparation_time']) ? intval($data['preparation_time']) : 0;
$menu_category_id = isset($data['menu_category_id']) ? $mysqli->real_escape_string($data['menu_category_id']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '';
$is_veg = isset($data['is_veg']) ? $mysqli->real_escape_string($data['is_veg']) : '';
$is_customize = isset($data['is_customize']) ? $mysqli->real_escape_string($data['is_customize']) : '';
$is_egg = isset($data['is_egg']) ? $mysqli->real_escape_string($data['is_egg']) : '';
$is_subscription = isset($data['is_subscription']) ? $mysqli->real_escape_string($data['is_subscription']) : '';

// An egg-containing item is never shown as Veg — keeps is_veg the single
// source of truth for the app's badge, with no separate egg-category logic
// needed anywhere downstream.
if ($is_egg == '1') {
    $is_veg = '0';
}

$description = isset($data['description']) ? $mysqli->real_escape_string($data['description']) : '';
$addon_categories = isset($data['addon_categories']) ? $data['addon_categories'] : array();
$item_image_base64 = isset($data['item_image']) ? $data['item_image'] : '';

// Validation
if($item_id == '' || $rest_id == '' || $item_name == '' || $price == '' || $menu_category_id == '' || $status === '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Please provide all required fields (item_id, rest_id, item_name, price, menu_category_id, status)!"
    );
}
else 
{
    // Ensure preparation_time column exists for older databases.
    $prep_col_check = $mysqli->query("SHOW COLUMNS FROM menu_item LIKE 'preparation_time'");
    if(!$prep_col_check || $prep_col_check->num_rows == 0) {
        $mysqli->query("ALTER TABLE menu_item ADD COLUMN preparation_time INT(11) NOT NULL DEFAULT 0 AFTER price");
    }

    // Verify menu item exists and belongs to this restaurant
    $item_check = $mysqli->query("SELECT id, item_img FROM menu_item WHERE id = ".$item_id." AND rid = ".$rest_id."");
    
    if($item_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid menu item ID or restaurant ID!"
        );
    }
    else
    {
        $existing_item = $item_check->fetch_assoc();
        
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
        else if(!in_array($status, ['0', '1']) || !in_array($is_veg, ['0', '1']) || 
                !in_array($is_customize, ['0', '1']) || !in_array($is_egg, ['0', '1']) || 
                !in_array($is_subscription, ['0', '1']))
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid values! Use 0 or 1 for status, is_veg, is_customize, is_egg, is_subscription."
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
            // Process addon categories
            $addon_string = '';
            if(!empty($addon_categories) && is_array($addon_categories))
            {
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
            $image_path = $existing_item['item_img']; // Keep existing image by default
            
            if(!empty($item_image_base64))
            {
                if(preg_match('/^data:image\/(\w+);base64,/', $item_image_base64, $type))
                {
                    $item_image_base64 = substr($item_image_base64, strpos($item_image_base64, ',') + 1);
                    $type = strtolower($type[1]);
                    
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
                    
                    $target_dir = "../images/mitem/";
                    if(!file_exists($target_dir))
                    {
                        mkdir($target_dir, 0777, true);
                    }
                    
                    $filename = 'mitem_' . time() . '_' . uniqid() . '.' . $type;
                    $filepath = $target_dir . $filename;
                    
                    if(file_put_contents($filepath, $item_image_base64))
                    {
                        // Delete old image if exists
                        if(!empty($existing_item['item_img']) && file_exists('../' . $existing_item['item_img']))
                        {
                            unlink('../' . $existing_item['item_img']);
                        }
                        
                        $image_path = 'images/mitem/' . $filename;
                    }
                }
            }
            
            // Update menu item
            $update = $mysqli->prepare("UPDATE menu_item SET title = ?, price = ?, preparation_time = ?, menuid = ?, status = ?, is_veg = ?, is_customize = ?, is_egg = ?, is_subscription = ?, cdesc = ?, addon = ?, item_img = ? WHERE id = ? AND rid = ?");
            $update->bind_param("ssisssssssssss", $item_name, $price, $preparation_time, $menu_category_id, $status, $is_veg, $is_customize, $is_egg, $is_subscription, $description, $addon_string, $image_path, $item_id, $rest_id);
            
            if($update->execute())
            {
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
                    "ResponseMsg" => "Menu item updated successfully!",
                    "menu_item_data" => array(
                        "id" => $item_id,
                        "item_name" => $item_name,
                        "price" => $price,
                        "preparation_time" => intval($preparation_time),
                        "menu_category_id" => $menu_category_id,
                        "description" => $description,
                        "item_image" => $image_path,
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
                    "ResponseMsg" => "Failed to update menu item. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
