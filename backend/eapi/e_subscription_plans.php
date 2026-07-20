<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

// Get JSON input
$data = json_decode(file_get_contents('php://input'), true);

// Get request parameters
$rid = isset($data['rid']) ? $data['rid'] : ''; // restaurant_id
$lats = isset($data['lats']) ? $data['lats'] : '';
$longs = isset($data['longs']) ? $data['longs'] : '';

// Validate required parameters
if($rid == '') {
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
} else {
    $rest_query = "SELECT id, lats, longs FROM rest_details WHERE id = " . intval($rid) . " LIMIT 1";
    $rest_data = $mysqli->query($rest_query)->fetch_assoc();

    
    // Distance calculation function
    function distance($lat1, $lon1, $lat2, $lon2, $unit) {
        $theta = $lon1 - $lon2;
        $dist = sin(deg2rad($lat1)) * sin(deg2rad($lat2)) + cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * cos(deg2rad($theta));
        $dist = acos($dist);
        $dist = rad2deg($dist);
        $miles = $dist * 60 * 1.1515;
        $unit = strtoupper($unit);

        if ($unit == "K") {
            return ($miles * 1.609344);
        } else if ($unit == "N") {
            return ($miles * 0.8684);
        } else {
            return $miles;
        }
    }

    // Get subscription plans for the restaurant
    $query = "SELECT * FROM tiffin_subscription_plans WHERE restaurant_id = $rid AND status = 1 ORDER BY days ASC";
    $result = $mysqli->query($query);

    $plans = array();

    if($result && $result->num_rows > 0) {
        while($plan = $result->fetch_assoc()) {
            
            // Get plan items
            $items_query = "SELECT tspi.*, mi.title as item_title, mi.item_img, mi.is_veg, mi.is_egg 
                           FROM tiffin_subscription_plan_items tspi 
                           LEFT JOIN menu_item mi ON tspi.item_id = mi.id 
                           WHERE tspi.plan_id = ".$plan['id']." 
                           ORDER BY tspi.day_number ASC";
            
            $items_result = $mysqli->query($items_query);
            
            $plan_items = array();
            while($item = $items_result->fetch_assoc()) {
                $plan_items[] = array(
                    'day_number' => $item['day_number'],
                    'item_id' => $item['item_id'],
                    'item_title' => $item['item_title'],
                    'item_img' => $item['item_img'],
                    'meal_type' => $item['meal_type'],
                    'price' => $item['price'],
                    'is_veg' => $item['is_veg'],
                    'is_egg' => $item['is_egg']
                );
            }

            // Calculate distance if location provided
            $distance_text = '';
            if($lats != '' && $longs != '' && $rest_data) {
                $distance_km = distance($rest_data['lats'], $rest_data['longs'], $lats, $longs, "K");
                $distance_text = number_format((float)$distance_km, 2, '.', '') . ' Kms';
            }

            $plans[] = array(
                'plan_id' => $plan['id'],
                'plan_title' => $plan['title'],
                'plan_description' => $plan['description'],
                'plan_days' => $plan['days'],
                'plan_total_price' => $plan['total_price'],
                'plan_per_day_price' => round($plan['total_price'] / $plan['days'], 2),
                'plan_status' => $plan['status'],
                'restaurant_id' => $rid,
                'restaurant_lats' => $rest_data ? $rest_data['lats'] : '',
                'restaurant_longs' => $rest_data ? $rest_data['longs'] : '',
                'restaurant_distance' => $distance_text,
                'plan_items' => $plan_items,
                'created_at' => $plan['created_at']
            );
        }

        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Subscription Plans Retrieved Successfully!",
            "restaurant_lats" => $rest_data ? $rest_data['lats'] : '',
            "restaurant_longs" => $rest_data ? $rest_data['longs'] : '',
            "subscription_plans" => $plans
        );
    } else {
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "No subscription plans available!",
            "restaurant_lats" => $rest_data ? $rest_data['lats'] : '',
            "restaurant_longs" => $rest_data ? $rest_data['longs'] : '',
            "subscription_plans" => array()
        );
    }
}

echo json_encode($returnArr);
?>
