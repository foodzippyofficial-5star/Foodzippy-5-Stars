<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$plan_id = isset($data['plan_id']) ? $mysqli->real_escape_string($data['plan_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($plan_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Plan ID and Restaurant ID are required!"
    );
}
else 
{
    // Verify plan exists and belongs to this restaurant
    $plan_check = $mysqli->query("SELECT * FROM tiffin_subscription_plans WHERE id = ".$plan_id." AND restaurant_id = ".$rest_id."");
    
    if($plan_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid plan ID or restaurant ID!"
        );
    }
    else
    {
        $plan_data = $plan_check->fetch_assoc();
        
        // Get plan items with menu item details
        $items_query = $mysqli->query("
            SELECT tspi.*, mi.title as item_title, mi.item_img, mi.is_veg, mi.is_egg, mi.price as item_price
            FROM tiffin_subscription_plan_items tspi
            LEFT JOIN menu_item mi ON tspi.item_id = mi.id
            WHERE tspi.plan_id = ".$plan_id."
            ORDER BY tspi.day_number ASC, 
                     FIELD(tspi.meal_type, 'breakfast', 'lunch', 'dinner')
        ");
        
        $plan_items = array();
        
        while($item = $items_query->fetch_assoc())
        {
            $plan_items[] = array(
                "item_detail_id" => $item['id'],
                "day_number" => $item['day_number'],
                "item_id" => $item['item_id'],
                "item_title" => $item['item_title'],
                "item_image" => $item['item_img'],
                "meal_type" => $item['meal_type'],
                "meal_type_text" => ucfirst($item['meal_type']),
                "price" => $item['price'],
                "is_veg" => $item['is_veg'],
                "is_veg_text" => $item['is_veg'] == 1 ? "Yes" : "No",
                "is_egg" => $item['is_egg'],
                "is_egg_text" => $item['is_egg'] == 1 ? "Yes" : "No"
            );
        }
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Plan details retrieved successfully!",
            "plan_details" => array(
                "plan_id" => $plan_data['id'],
                "plan_title" => $plan_data['title'],
                "description" => $plan_data['description'],
                "days" => $plan_data['days'],
                "days_text" => $plan_data['days'] . " Days",
                "total_price" => $plan_data['total_price'],
                "per_day_price" => round($plan_data['total_price'] / $plan_data['days'], 2),
                "status" => $plan_data['status'],
                "status_text" => $plan_data['status'] == 1 ? "Active" : "Inactive",
                "created_at" => $plan_data['created_at'],
                "total_items" => count($plan_items),
                "plan_items" => $plan_items
            )
        );
    }
}

echo json_encode($returnArr);
?>
