<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$category_id = isset($data['category_id']) ? $mysqli->real_escape_string($data['category_id']) : '';

if($rest_id == '' || $category_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID and Category ID are required!"
    );
}
else 
{
    // Verify restaurant and category
    $category_check = $mysqli->query("SELECT id, title FROM rest_cat WHERE id = ".$category_id." AND rid = ".$rest_id." AND status = 1");
    
    if($category_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid category or category is inactive!"
        );
    }
    else
    {
        $category_data = $category_check->fetch_assoc();
        $category_name = $category_data['title'];
        
        // Get menu items for this category (POS shows all items regardless of published status)
        $items_query = $mysqli->query("SELECT id, title, price, preparation_time, is_veg, item_img, menuid, addon FROM menu_item WHERE rid = ".$rest_id." AND menuid = ".$category_id." ORDER BY title ASC");
        
        $items_list = array();
        
        if($items_query->num_rows > 0)
        {
            while($item = $items_query->fetch_assoc())
            {
                // Check if item has addons (addon column stores comma-separated addon_cat IDs)
                $has_addon = (!empty($item['addon']) && $item['addon'] != '') ? 1 : 0;
                
                $items_list[] = array(
                    "product_id" => $item['id'],
                    "menuid" => $item['menuid'],
                    "title" => $item['title'],
                    "price" => $item['price'],
                    "preparation_time" => intval($item['preparation_time'] ?? 0),
                    "is_veg" => $item['is_veg'],
                    "image" => $item['item_img'],
                    "has_addon" => $has_addon
                );
            }
        }
        
        // Get currency
        $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
        $currency = $setting['currency'];
        
        $returnArr = array(
            "category_id" => $category_id,
            "category_name" => $category_name,
            "MenuItems" => $items_list,
            "total_items" => count($items_list),
            "currency" => $currency,
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Menu items retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
