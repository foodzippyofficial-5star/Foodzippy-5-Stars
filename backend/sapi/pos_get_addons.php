<?php 
require 'db.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$product_id = isset($data['product_id']) ? $mysqli->real_escape_string($data['product_id']) : '';

if($product_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Product ID is required!"
    );
}
else 
{
    // Get menu item's addon column (comma-separated addon_cat IDs)
    $menu_item = $mysqli->query("SELECT addon FROM menu_item WHERE id = ".$product_id." AND status = 1")->fetch_assoc();
    
    $addon_categories = array();
    
    if($menu_item && !empty($menu_item['addon']) && $menu_item['addon'] != '')
    {
        // Get addon categories for this menu item
        $addon_cats_query = $mysqli->query("SELECT id, title, atype, limits, reqs FROM addon_cat WHERE id IN (".$menu_item['addon'].") AND status = 1 ORDER BY FIELD(id, ".$menu_item['addon'].")");
    
        if($addon_cats_query && $addon_cats_query->num_rows > 0)
        {
            while($addon_cat = $addon_cats_query->fetch_assoc())
        {
            // Get addon items for this category
            $addon_items_query = $mysqli->query("SELECT id, title, price FROM addon_item WHERE addid = ".$addon_cat['id']." AND status = 1 ORDER BY title ASC");
            
            $addon_items = array();
            
            while($addon_item = $addon_items_query->fetch_assoc())
            {
                $addon_items[] = array(
                    "addon_item_id" => $addon_item['id'],
                    "title" => $addon_item['title'],
                    "price" => $addon_item['price']
                );
            }
            
            $addon_categories[] = array(
                "addon_cat_id" => $addon_cat['id'],
                "title" => $addon_cat['title'],
                "type" => $addon_cat['atype'], // 0 = checkbox (multiple), 1 = radio (single)
                "limit" => $addon_cat['limits'], // Maximum selections allowed
                "required" => $addon_cat['reqs'], // 1 = required, 0 = optional
                "items" => $addon_items
            );
        }
        }
    }
    
    // Get currency
    $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
    $currency = $setting['currency'];
    
    $returnArr = array(
        "AddonCategories" => $addon_categories,
        "has_addons" => (count($addon_categories) > 0) ? 1 : 0,
        "currency" => $currency,
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Addon options retrieved successfully!"
    );
}

echo json_encode($returnArr);
?>
