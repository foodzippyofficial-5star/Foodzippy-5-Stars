<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/auto_assign_delivery.php';
require dirname(dirname(__FILE__)) . '/include/notification_events.php';

date_default_timezone_set('Asia/Kolkata');
$now_ist = date('Y-m-d H:i:s');

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation - required order fields
if(empty($data['user_id']) || empty($data['plan_id']) || empty($data['rest_id']) || empty($data['txn_no']) || empty($data['start_date']) || empty($data['delivery_lats']) || empty($data['delivery_longs']) || empty($data['delivery_address'])) {
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID, Plan ID, Restaurant ID, Transaction Number, Start Date, Delivery Latitude, Delivery Longitude and Delivery Address are required!"
    );
    echo json_encode($returnArr);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = $jwt_claims['uid'];
} else {
    $user_id = $data['user_id'];
}
$plan_id = $data['plan_id'];
$rest_id = $data['rest_id'];
$txn_no = $data['txn_no'];
$start_date = $data['start_date']; // ✅ NEW: From user
$method = isset($data['method']) ? $data['method'] : 'online';
$aid = isset($data['aid']) ? intval($data['aid']) : 0; // optional saved address ID

// ✅ NEW: Accept delivery location directly in request body
$has_direct_location = !empty($data['delivery_lats']) && !empty($data['delivery_longs']) && !empty($data['delivery_address']);
$direct_delivery_lats = isset($data['delivery_lats']) ? trim($data['delivery_lats']) : '';
$direct_delivery_longs = isset($data['delivery_longs']) ? trim($data['delivery_longs']) : '';
$direct_delivery_address = isset($data['delivery_address']) ? trim($data['delivery_address']) : '';

try {
    // ✅ Validate start_date format (YYYY-MM-DD)
    $date_obj = DateTime::createFromFormat('Y-m-d', $start_date);
    if(!$date_obj || $date_obj->format('Y-m-d') !== $start_date) {
        $returnArr = array(
            "ResponseCode" => "402",
            "Result" => "false",
            "ResponseMsg" => "Invalid start date format! Use YYYY-MM-DD (e.g., 2025-12-30)"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // ✅ Check if start_date is not in the past
    $today = date('Y-m-d');
    if($start_date < $today) {
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Start date cannot be in the past! Please select today or a future date."
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // ✅ Use delivery location from request body (now required)
    $delivery_lats = $direct_delivery_lats;
    $delivery_longs = $direct_delivery_longs;
    $delivery_address = $direct_delivery_address;
    $delivery_landmark = '';
    $delivery_type = '';
    $delivery_city = '';
    $delivery_state = '';
    $delivery_pincode = '';

    // Validate restaurant for subscription orders.
    $restaurant = $mysqli->query("SELECT * FROM rest_details WHERE id = ".intval($rest_id)." LIMIT 1")->fetch_assoc();
    if(empty($restaurant)) {
        $returnArr = array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Restaurant not found!"
        );
        echo json_encode($returnArr);
        exit;
    }

    // Get subscription plan details
    $plan_query = $mysqli->query("SELECT * FROM tiffin_subscription_plans WHERE id = ".$plan_id." AND restaurant_id = ".$rest_id." AND status = 1");
    
    if($plan_query->num_rows == 0) {
        $returnArr = array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Subscription plan not found or inactive!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    $plan = $plan_query->fetch_assoc();
    
    // Get plan details
    $days = $plan['days'];
    $amount = $plan['total_price'];
    
    // ✅ Calculate end_date from user's start_date
    $end_date = date('Y-m-d', strtotime($start_date . ' +'.($days - 1).' days'));
    
    // Check if user already has active subscription for this restaurant
    $check_active = $mysqli->query("SELECT * FROM subscription_orders 
        WHERE user_id = ".$user_id." 
        AND rest_id = ".$rest_id." 
        AND status = 'active' 
        AND end_date >= CURDATE()");
    
    if($check_active->num_rows > 0) {
        $active_sub = $check_active->fetch_assoc();
        $returnArr = array(
            "ResponseCode" => "405",
            "Result" => "false",
            "ResponseMsg" => "You already have an active subscription for this restaurant!",
            "existing_subscription" => array(
                "order_id" => $active_sub['id'],
                "start_date" => $active_sub['start_date'],
                "end_date" => $active_sub['end_date'],
                "end_date_formatted" => date('d M Y', strtotime($active_sub['end_date']))
            )
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // Ensure subscription_orders has delivery location columns
    $required_location_columns = array(
        'delivery_lats',
        'delivery_longs',
        'delivery_address',
        'delivery_landmark',
        'delivery_city',
        'delivery_state',
        'delivery_pincode',
        'delivery_type'
    );
    $missing_columns = array();
    foreach($required_location_columns as $col_name) {
        $col_check = $mysqli->query("SHOW COLUMNS FROM subscription_orders LIKE '".$col_name."'");
        if(!$col_check || $col_check->num_rows == 0) {
            $missing_columns[] = $col_name;
        }
    }
    if(!empty($missing_columns)) {
        $returnArr = array(
            "ResponseCode" => "406",
            "Result" => "false",
            "ResponseMsg" => "Database migration required. Missing columns: " . implode(', ', $missing_columns)
        );
        echo json_encode($returnArr);
        exit;
    }

    // Start transaction
    $mysqli->begin_transaction();
    
    // Insert subscription order
    $insert_order = $mysqli->prepare("INSERT INTO subscription_orders
        (user_id, sid, rest_id, start_date, end_date, amount, txn_no, method, delivery_lats, delivery_longs, delivery_address, delivery_landmark, delivery_city, delivery_state, delivery_pincode, delivery_type, status, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'active', '$now_ist', '$now_ist')");
    
    $insert_order->bind_param("iiissdssssssssss", 
        $user_id, $plan_id, $rest_id, $start_date, $end_date, $amount, $txn_no, $method,
        $delivery_lats, $delivery_longs, $delivery_address, $delivery_landmark, $delivery_city, $delivery_state, $delivery_pincode, $delivery_type
    );
    
    if(!$insert_order->execute()) {
        throw new Exception("Failed to create subscription order");
    }
    
    $order_id = $mysqli->insert_id;
    
    // Get all plan items with meal types
    $plan_items_query = $mysqli->query("
        SELECT * FROM tiffin_subscription_plan_items 
        WHERE plan_id = ".$plan_id." 
        ORDER BY day_number ASC, 
        FIELD(meal_type, 'breakfast', 'lunch', 'dinner') ASC
    ");
    
    // Group items by day_number
    $plan_items_by_day = array();
    while($item = $plan_items_query->fetch_assoc()) {
        $day_num = $item['day_number'];
        if(!isset($plan_items_by_day[$day_num])) {
            $plan_items_by_day[$day_num] = array();
        }
        $plan_items_by_day[$day_num][] = $item;
    }
    
    // Insert daily products/deliveries with meal types
    $products_inserted = 0;
    $current_date = new DateTime($start_date); // ✅ Start from user's date
    $end_date_obj = new DateTime($end_date);
    
    $day_counter = 1;
    while($current_date <= $end_date_obj) {
        $delivery_date = $current_date->format('Y-m-d');
        
        // Get plan day number (cycle through plan days)
        $plan_day_number = (($day_counter - 1) % $days) + 1;
        
        // Get all meals for this day from plan
        if(isset($plan_items_by_day[$plan_day_number])) {
            $day_meals = $plan_items_by_day[$plan_day_number];
            
            // Insert each meal (breakfast, lunch, dinner) separately
            foreach($day_meals as $meal) {
                $product_id = $meal['item_id'];
                $meal_type = $meal['meal_type'];
                
                $insert_product = $mysqli->prepare("INSERT INTO subscription_products
                    (order_id, product_id, meal_type, delivery_date, is_holiday, status, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 0, 'pending', '$now_ist', '$now_ist')");
                
                $insert_product->bind_param("iiss", $order_id, $product_id, $meal_type, $delivery_date);
                
                if($insert_product->execute()) {
                    $products_inserted++;
                }
            }
        } else {
            // Fallback: If no items for this day, use day 1 items
            if(isset($plan_items_by_day[1])) {
                foreach($plan_items_by_day[1] as $meal) {
                    $product_id = $meal['item_id'];
                    $meal_type = $meal['meal_type'];
                    
                    $insert_product = $mysqli->prepare("INSERT INTO subscription_products 
                        (order_id, product_id, meal_type, delivery_date, is_holiday, status, created_at, updated_at) 
                        VALUES (?, ?, ?, ?, 0, 'pending', NOW(), NOW())");
                    
                    $insert_product->bind_param("iiss", $order_id, $product_id, $meal_type, $delivery_date);
                    
                    if($insert_product->execute()) {
                        $products_inserted++;
                    }
                }
            }
        }
        
        $current_date->modify('+1 day');
        $day_counter++;
    }
    
    // Commit transaction
    $mysqli->commit();

    $assignment_info = autoAssignSubscriptionOrderRider(
        $mysqli,
        intval($order_id),
        intval($rest_id),
        5
    );

    if(!empty($assignment_info['assigned'])) {
        notifyRiderOrderAssigned(
            $mysqli,
            'subscription',
            intval($order_id),
            intval($assignment_info['rider_id'] ?? 0),
            intval($rest_id)
        );
    }

    // FCM: subscription order placed -> notify vendor.
    notifyVendorOrderPlaced($mysqli, 'subscription', $order_id, $rest_id, $user_id);
    
    // Get restaurant details
    $restaurant = $mysqli->query("SELECT * FROM rest_details WHERE id = ".$rest_id."")->fetch_assoc();
    
    // Get order summary with meal breakdown
    $meals_breakdown = $mysqli->query("
        SELECT 
            meal_type,
            COUNT(*) as count
        FROM subscription_products 
        WHERE order_id = $order_id 
        GROUP BY meal_type
        ORDER BY FIELD(meal_type, 'breakfast', 'lunch', 'dinner')
    ");
    
    $meals_summary = array();
    while($meal = $meals_breakdown->fetch_assoc()) {
        $meal_icon = '';
        switch($meal['meal_type']) {
            case 'breakfast': $meal_icon = '☕'; break;
            case 'lunch': $meal_icon = '🍽️'; break;
            case 'dinner': $meal_icon = '🌙'; break;
        }
        
        $meals_summary[] = array(
            "meal_type" => $meal['meal_type'],
            "meal_icon" => $meal_icon,
            "total_deliveries" => (int)$meal['count']
        );
    }
    
    // ✅ Check if subscription starts today
    $starts_today = ($start_date == date('Y-m-d'));
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Subscription order created successfully!",
        "order_id" => $order_id,
        "starts_today" => $starts_today,
        "rider_assignment" => array(
            "assigned" => !empty($assignment_info['assigned']),
            "rider_id" => intval($assignment_info['rider_id'] ?? 0),
            "delivery_entry_id" => intval($assignment_info['delivery_entry_id'] ?? 0),
            "meal_type" => (string)($assignment_info['meal_type'] ?? ''),
            "delivery_date" => (string)($assignment_info['delivery_date'] ?? ''),
            "distance_km" => isset($assignment_info['distance_km']) ? $assignment_info['distance_km'] : null,
            "source" => isset($assignment_info['source']) ? $assignment_info['source'] : '',
            "wait_message" => !empty($assignment_info['assigned']) ? '' : 'No delivery boy is currently available. Auto assignment will happen as soon as rider is available.'
        ),
        "order_data" => array(
            "id" => $order_id,
            "user_id" => $user_id,
            "plan_id" => $plan_id,
            "plan_name" => $plan['title'],
            "plan_description" => $plan['description'],
            "rest_id" => $rest_id,
            "rest_name" => $restaurant['title'],
            "rest_mobile" => $restaurant['mobile'],
            "rest_address" => $restaurant['landmark'],
            "start_date" => $start_date,
            "start_date_formatted" => date('d M Y', strtotime($start_date)),
            "start_day_name" => date('l', strtotime($start_date)),
            "end_date" => $end_date,
            "end_date_formatted" => date('d M Y', strtotime($end_date)),
            "total_days" => $days,
            "amount" => number_format($amount, 2),
            "per_day_price" => number_format($amount / $days, 2),
            "status" => "active",
            "method" => $method,
            "txn_no" => $txn_no,
            "delivery_location" => array(
                "lats" => $delivery_lats,
                "longs" => $delivery_longs,
                "address" => $delivery_address,
                "landmark" => $delivery_landmark,
                "city" => $delivery_city,
                "state" => $delivery_state,
                "pincode" => $delivery_pincode,
                "atype" => $delivery_type
            ),
            "total_meals" => $products_inserted,
            "meals_breakdown" => $meals_summary
        ),
        "auto_assignment" => array(
            "is_assigned" => $assignment_info['assigned'] ? 1 : 0,
            "rider_id" => $assignment_info['assigned'] ? $assignment_info['rider_id'] : 0,
            "rider_name" => $assignment_info['assigned'] ? $assignment_info['rider_name'] : '',
            "distance_km" => $assignment_info['assigned'] ? $assignment_info['distance_km'] : 0,
            "reason" => $assignment_info['assigned'] ? "assigned" : ($assignment_info['reason'] ?? 'not_assigned')
        )
    );
    
} catch(Exception $e) {
    $mysqli->rollback();
    
    $returnArr = array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to create order: " . $e->getMessage()
    );
}

echo json_encode($returnArr);
?>
