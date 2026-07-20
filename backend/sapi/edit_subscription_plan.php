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
$plan_title = isset($data['plan_title']) ? $mysqli->real_escape_string($data['plan_title']) : '';
$description = isset($data['description']) ? $mysqli->real_escape_string($data['description']) : '';
$days = isset($data['days']) ? $mysqli->real_escape_string($data['days']) : '';
$total_price = isset($data['total_price']) ? $mysqli->real_escape_string($data['total_price']) : '';
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '';
$plan_items = isset($data['plan_items']) ? $data['plan_items'] : array();

// Validation
if($plan_id == '' || $rest_id == '' || $plan_title == '' || $days == '' || $total_price == '' || $status === '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Please provide all required fields (plan_id, rest_id, plan_title, days, total_price, status)!"
    );
}
else 
{
    // Verify plan exists and belongs to this restaurant
    $plan_check = $mysqli->query("SELECT id FROM tiffin_subscription_plans WHERE id = ".$plan_id." AND restaurant_id = ".$rest_id."");
    
    if($plan_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid plan ID or restaurant ID!"
        );
    }
    // Validate days
    else if(!in_array($days, ['7', '15', '30']))
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid days value! Use 7, 15, or 30."
        );
    }
    // Validate status
    else if(!in_array($status, ['0', '1']))
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid status! Use 0 for Inactive or 1 for Active."
        );
    }
    // Validate total price
    else if(!is_numeric($total_price) || $total_price < 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid total price! Price must be a positive number."
        );
    }
    else
    {
        // Update subscription plan
        $update = $mysqli->prepare("UPDATE tiffin_subscription_plans SET title = ?, description = ?, days = ?, total_price = ?, status = ? WHERE id = ? AND restaurant_id = ?");
        $update->bind_param("sssssss", $plan_title, $description, $days, $total_price, $status, $plan_id, $rest_id);
        
        if($update->execute())
        {
            // Delete existing plan items
            $mysqli->query("DELETE FROM tiffin_subscription_plan_items WHERE plan_id = ".$plan_id."");
            
            $items_inserted = 0;
            $items_failed = 0;
            
            // Insert new plan items
            if(!empty($plan_items) && is_array($plan_items))
            {
                foreach($plan_items as $item)
                {
                    // Skip if required fields are missing
                    if(!isset($item['day_number']) || !isset($item['item_id']) || !isset($item['meal_type']) || !isset($item['price']))
                    {
                        $items_failed++;
                        continue;
                    }
                    
                    // Skip if item_id is empty (optional item)
                    if(empty($item['item_id']))
                    {
                        continue;
                    }
                    
                    $day_number = intval($item['day_number']);
                    $item_id = intval($item['item_id']);
                    $meal_type = $mysqli->real_escape_string($item['meal_type']);
                    $price = floatval($item['price']);
                    
                    // Validate day_number
                    if($day_number < 1 || $day_number > $days)
                    {
                        $items_failed++;
                        continue;
                    }
                    
                    // Validate meal_type
                    if(!in_array($meal_type, ['breakfast', 'lunch', 'dinner']))
                    {
                        $items_failed++;
                        continue;
                    }
                    
                    // Verify menu item exists, belongs to restaurant, and is subscription item
                    $item_check = $mysqli->query("SELECT id FROM menu_item WHERE id = ".$item_id." AND rid = ".$rest_id." AND is_subscription = 1 AND status = 1");
                    
                    if($item_check->num_rows == 0)
                    {
                        $items_failed++;
                        continue;
                    }
                    
                    // Insert plan item
                    $item_insert = $mysqli->prepare("INSERT INTO tiffin_subscription_plan_items (plan_id, day_number, item_id, meal_type, price) VALUES (?, ?, ?, ?, ?)");
                    $item_insert->bind_param("sssss", $plan_id, $day_number, $item_id, $meal_type, $price);
                    
                    if($item_insert->execute())
                    {
                        $items_inserted++;
                    }
                    else
                    {
                        $items_failed++;
                    }
                }
            }
            
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Subscription plan updated successfully!",
                "plan_data" => array(
                    "plan_id" => $plan_id,
                    "plan_title" => $plan_title,
                    "description" => $description,
                    "days" => $days,
                    "total_price" => $total_price,
                    "per_day_price" => round($total_price / $days, 2),
                    "status" => $status,
                    "status_text" => $status == 1 ? "Active" : "Inactive",
                    "total_items_added" => $items_inserted,
                    "items_failed" => $items_failed
                )
            );
        }
        else
        {
            $returnArr = array(
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Failed to update subscription plan. Please try again!"
            );
        }
    }
}

echo json_encode($returnArr);
?>
