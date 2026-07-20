<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['user_id'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}

try {
    // Get user details
    $user = $mysqli->query("SELECT id, name, mobile, ccode, status FROM tbl_user WHERE id = $user_id")->fetch_assoc();
    
    if(!$user) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "User not found!"
        ]);
        exit;
    }
    
    // Get active subscription orders
    $orders_query = $mysqli->query("
        SELECT so.*, 
            rd.title as rest_name, 
            rd.rimg as rest_img, 
            rd.landmark as rest_address,
            rd.mobile as rest_mobile,
            rd.lats as rest_lats,
            rd.longs as rest_longs,
            tsp.title as plan_title,
            tsp.description as plan_description,
            tsp.days as plan_days
        FROM subscription_orders so
        LEFT JOIN rest_details rd ON so.rest_id = rd.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        WHERE so.user_id = $user_id 
        AND so.status = 'active'
        AND so.end_date >= CURDATE()
        ORDER BY so.created_at DESC
    ");
    
    if($orders_query->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "No active subscription found!",
            "has_active_subscription" => false,
            "active_orders" => []
        ]);
        exit;
    }
    
    $active_orders = [];
    
    while($order = $orders_query->fetch_assoc()) {
        // Get delivery statistics with meal_type breakdown
        $stats = $mysqli->query("SELECT 
            COUNT(*) as total,
            SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed,
            SUM(CASE WHEN status = 'scheduled' THEN 1 ELSE 0 END) as upcoming,
            SUM(CASE WHEN status = 'holiday' THEN 1 ELSE 0 END) as holidays,
            SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as total_holidays,
            SUM(CASE WHEN meal_type = 'breakfast' THEN 1 ELSE 0 END) as breakfast_count,
            SUM(CASE WHEN meal_type = 'lunch' THEN 1 ELSE 0 END) as lunch_count,
            SUM(CASE WHEN meal_type = 'dinner' THEN 1 ELSE 0 END) as dinner_count
            FROM subscription_products 
            WHERE order_id = " . $order['id'])->fetch_assoc();
        
        // ✅ NEW: Get full daily schedule with meal_type
        $schedule_query = $mysqli->query("
            SELECT sp.*, 
                mi.title as item_title,
                mi.item_img,
                mi.price as item_price,
                mi.is_veg,
                mi.is_egg
            FROM subscription_products sp
            LEFT JOIN menu_item mi ON sp.product_id = mi.id
            WHERE sp.order_id = " . $order['id'] . "
            ORDER BY sp.delivery_date ASC, 
            FIELD(sp.meal_type, 'breakfast', 'lunch', 'dinner') ASC
        ");
        
        $daily_schedule = [];
        $grouped_schedule = [];
        $today = date('Y-m-d');
        $today_meals = [];
        $next_delivery_date = null;
        
        while($day = $schedule_query->fetch_assoc()) {
            $delivery_date = $day['delivery_date'];
            $is_today = ($delivery_date == $today);
            $is_future = ($delivery_date > $today);
            $is_past = ($delivery_date < $today);
            
            // ✅ NEW: Meal type icons
            $meal_icon = '';
            switch($day['meal_type']) {
                case 'breakfast': $meal_icon = '☕'; break;
                case 'lunch': $meal_icon = '🍽️'; break;
                case 'dinner': $meal_icon = '🌙'; break;
            }
            
            $meal_item = [
                "meal_id" => $day['id'],
                "meal_type" => $day['meal_type'],
                "meal_icon" => $meal_icon,
                "item_id" => $day['product_id'],
                "item_title" => $day['item_title'],
                "item_img" => $day['item_img'],
                "item_price" => $day['item_price'],
                "is_veg" => ($day['is_veg'] == 1),
                "is_egg" => ($day['is_egg'] == 1),
                "is_non_veg" => ($day['is_veg'] == 0 && $day['is_egg'] == 0),
                "is_holiday" => ($day['is_holiday'] == 1),
                "status" => $day['status'],
                "notes" => $day['notes']
            ];
            
            // ✅ NEW: Collect today's all meals
            if($is_today) {
                $today_meals[] = $meal_item;
            }
            
            // Set next delivery date (first future date)
            if($is_future && $day['status'] == 'scheduled' && !$next_delivery_date) {
                $next_delivery_date = $delivery_date;
            }
            
            // ✅ NEW: Group meals by date
            if(!isset($grouped_schedule[$delivery_date])) {
                $grouped_schedule[$delivery_date] = [
                    "delivery_date" => $delivery_date,
                    "day_name" => date('l', strtotime($delivery_date)),
                    "date_formatted" => date('d M Y', strtotime($delivery_date)),
                    "is_today" => $is_today,
                    "is_past" => $is_past,
                    "is_future" => $is_future,
                    "meals" => []
                ];
            }
            
            // Add meal to this date
            $grouped_schedule[$delivery_date]['meals'][] = $meal_item;
            
            // Also keep flat schedule for backward compatibility
            $schedule_item = array_merge($meal_item, [
                "delivery_date" => $delivery_date,
                "day_name" => date('l', strtotime($delivery_date)),
                "date_formatted" => date('d M Y', strtotime($delivery_date)),
                "is_today" => $is_today,
                "is_past" => $is_past,
                "is_future" => $is_future
            ]);
            $daily_schedule[] = $schedule_item;
        }
        
        // Convert grouped_schedule to indexed array
        $grouped_schedule_array = array_values($grouped_schedule);
        
        // ✅ NEW: Get next delivery with all meals
        $next_delivery = null;
        if($next_delivery_date && isset($grouped_schedule[$next_delivery_date])) {
            $next_delivery = $grouped_schedule[$next_delivery_date];
        }
        
        // Calculate days remaining
        $end_date = new DateTime($order['end_date']);
        $current_date = new DateTime();
        $days_remaining = $current_date->diff($end_date)->days;
        if($end_date < $current_date) {
            $days_remaining = 0;
        }
        
        // Calculate progress percentage
        $progress_percentage = ($stats['total'] > 0) ? round(($stats['completed'] / $stats['total']) * 100) : 0;
        
        // Get pending holiday requests
        $pending_holidays_query = $mysqli->query("
            SELECT * FROM subscription_holiday_requests 
            WHERE order_id = " . $order['id'] . " 
            AND status = 'pending'
            ORDER BY requested_date ASC
        ");
        
        $pending_holidays = [];
        while($holiday = $pending_holidays_query->fetch_assoc()) {
            $pending_holidays[] = [
                "request_id" => $holiday['id'],
                "requested_date" => $holiday['requested_date'],
                "date_formatted" => date('d M Y', strtotime($holiday['requested_date'])),
                "reason" => $holiday['reason'],
                "status" => $holiday['status'],
                "created_at" => $holiday['created_at']
            ];
        }
        
        // Get approved holiday requests
        $approved_holidays_query = $mysqli->query("
            SELECT * FROM subscription_holiday_requests 
            WHERE order_id = " . $order['id'] . " 
            AND status = 'approved'
            ORDER BY requested_date ASC
        ");
        
        $approved_holidays = [];
        while($holiday = $approved_holidays_query->fetch_assoc()) {
            $approved_holidays[] = [
                "request_id" => $holiday['id'],
                "requested_date" => $holiday['requested_date'],
                "date_formatted" => date('d M Y', strtotime($holiday['requested_date'])),
                "reason" => $holiday['reason'],
                "admin_notes" => $holiday['admin_notes'],
                "approved_at" => $holiday['approved_at']
            ];
        }
        
        $active_orders[] = [
            "order_id" => $order['id'],
            "subscription_id" => $order['sid'],
            "plan_title" => $order['plan_title'],
            "plan_description" => $order['plan_description'],
            "plan_days" => (int)$order['plan_days'],
            
            // Restaurant Details
            "restaurant" => [
                "id" => $order['rest_id'],
                "name" => $order['rest_name'],
                "image" => $order['rest_img'],
                "address" => $order['rest_address'],
                "mobile" => $order['rest_mobile'],
                "latitude" => $order['rest_lats'],
                "longitude" => $order['rest_longs']
            ],
            
            // Order Details
            "start_date" => $order['start_date'],
            "start_date_formatted" => date('d M Y', strtotime($order['start_date'])),
            "end_date" => $order['end_date'],
            "end_date_formatted" => date('d M Y', strtotime($order['end_date'])),
            "days_remaining" => $days_remaining,
            "amount" => number_format($order['amount'], 2),
            "per_day_price" => number_format($order['amount'] / $order['plan_days'], 2),
            "payment_method" => $order['method'],
            "transaction_no" => $order['txn_no'],
            "status" => $order['status'],
            "created_at" => $order['created_at'],

            // Delivery location captured when user purchased the subscription
            "delivery_location" => [
                "lats" => $order['delivery_lats'] ?? '',
                "longs" => $order['delivery_longs'] ?? '',
                "address" => $order['delivery_address'] ?? '',
                "landmark" => $order['delivery_landmark'] ?? '',
                "city" => $order['delivery_city'] ?? '',
                "state" => $order['delivery_state'] ?? '',
                "pincode" => $order['delivery_pincode'] ?? '',
                "atype" => $order['delivery_type'] ?? ''
            ],
            
            // Statistics
            "statistics" => [
                "total_meals" => (int)$stats['total'],
                "completed_deliveries" => (int)$stats['completed'],
                "upcoming_deliveries" => (int)$stats['upcoming'],
                "holiday_deliveries" => (int)$stats['holidays'],
                "total_holidays" => (int)$stats['total_holidays'],
                "progress_percentage" => $progress_percentage,
                "meal_breakdown" => [
                    "breakfast_count" => (int)$stats['breakfast_count'],
                    "lunch_count" => (int)$stats['lunch_count'],
                    "dinner_count" => (int)$stats['dinner_count']
                ]
            ],
            
            // ✅ NEW: Today's All Meals (breakfast, lunch, dinner)
            "today_meals" => $today_meals,
            "has_today_meals" => (count($today_meals) > 0),
            "total_today_meals" => count($today_meals),
            
            // ✅ NEW: Next Delivery (all meals of next date)
            "next_delivery" => $next_delivery,
            
            // Holiday Requests
            "pending_holiday_requests" => $pending_holidays,
            "total_pending_holidays" => count($pending_holidays),
            "approved_holidays" => $approved_holidays,
            "total_approved_holidays" => count($approved_holidays),
            
            // ✅ NEW: Grouped by Date (each date has multiple meals)
            "daily_schedule_grouped" => $grouped_schedule_array,
            
            // Original Flat Schedule (for backward compatibility)
            "daily_schedule" => $daily_schedule
        ];
    }
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Active subscription retrieved successfully!",
        "has_active_subscription" => true,
        "user_info" => [
            "id" => $user['id'],
            "name" => $user['name'],
            "mobile" => $user['ccode'] . ' ' . $user['mobile']
        ],
        "total_active_orders" => count($active_orders),
        "active_orders" => $active_orders
    ]);
    
} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ]);
}
?>
