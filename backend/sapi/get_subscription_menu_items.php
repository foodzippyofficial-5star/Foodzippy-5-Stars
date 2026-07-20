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
        // Get all subscription menu items (is_subscription = 1)
        $items_query = $mysqli->query("SELECT id, title, price, preparation_time, item_img, is_veg, is_egg FROM menu_item WHERE rid = ".$rest_id." AND is_subscription = 1 AND status = 1 ORDER BY title ASC");
        
        $menu_items = array();
        
        while($item = $items_query->fetch_assoc())
        {
            $menu_items[] = array(
                "item_id" => $item['id'],
                "item_title" => $item['title'],
                "item_price" => $item['price'],
                "preparation_time" => intval($item['preparation_time'] ?? 0),
                "item_image" => $item['item_img'],
                "is_veg" => $item['is_veg'],
                "is_veg_text" => $item['is_veg'] == 1 ? "Veg" : "Non-Veg",
                "is_egg" => $item['is_egg'],
                "is_egg_text" => $item['is_egg'] == 1 ? "Contains Egg" : "No Egg"
            );
        }
        
        $returnArr = array(
            "SubscriptionMenuItems" => $menu_items,
            "total_items" => count($menu_items),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Subscription menu items retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
