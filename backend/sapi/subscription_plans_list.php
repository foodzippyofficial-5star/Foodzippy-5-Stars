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
        // Get all subscription plans for this restaurant with item count
        $plans_query = $mysqli->query("
            SELECT tsp.*, COUNT(tspi.id) AS total_items
            FROM tiffin_subscription_plans tsp
            LEFT JOIN tiffin_subscription_plan_items tspi ON tsp.id = tspi.plan_id
            WHERE tsp.restaurant_id = ".$rest_id."
            GROUP BY tsp.id
            ORDER BY tsp.id DESC
        ");
        
        $plans_list = array();
        
        if($plans_query->num_rows > 0)
        {
            while($plan = $plans_query->fetch_assoc())
            {
                $plans_list[] = array(
                    "plan_id" => $plan['id'],
                    "plan_title" => $plan['title'],
                    "description" => $plan['description'],
                    "days" => $plan['days'],
                    "days_text" => $plan['days'] . " Days",
                    "total_price" => $plan['total_price'],
                    "per_day_price" => round($plan['total_price'] / $plan['days'], 2),
                    "total_items" => $plan['total_items'],
                    "status" => $plan['status'],
                    "status_text" => $plan['status'] == 1 ? "Active" : "Inactive",
                    "created_at" => $plan['created_at']
                );
            }
        }
        
        $returnArr = array(
            "SubscriptionPlansList" => $plans_list,
            "total_plans" => count($plans_list),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Subscription plans retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
