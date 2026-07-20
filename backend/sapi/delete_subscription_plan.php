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
    $plan_check = $mysqli->query("SELECT id FROM tiffin_subscription_plans WHERE id = ".$plan_id." AND restaurant_id = ".$rest_id."");
    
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
        // Check if plan is being used in any active subscriptions
        $usage_check = $mysqli->query("SELECT COUNT(*) as total FROM subscription_orders WHERE sid = ".$plan_id." AND status IN ('active', 'pending')"); // Active statuses
        $usage_data = $usage_check->fetch_assoc();
        
        if($usage_data['total'] > 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Cannot delete! This plan has ".$usage_data['total']." active subscription(s). Please wait for subscriptions to expire or cancel them first."
            );
        }
        else
        {
            // Delete plan items first
            $delete_items = $mysqli->query("DELETE FROM tiffin_subscription_plan_items WHERE plan_id = ".$plan_id."");
            
            // Delete plan
            $delete_plan = $mysqli->query("DELETE FROM tiffin_subscription_plans WHERE id = ".$plan_id." AND restaurant_id = ".$rest_id."");
            
            if($delete_plan)
            {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Subscription plan deleted successfully!"
                );
            }
            else
            {
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to delete subscription plan. Please try again!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
