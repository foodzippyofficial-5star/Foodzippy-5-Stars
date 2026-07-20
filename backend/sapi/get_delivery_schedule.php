<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$order_id = isset($data['order_id']) ? $mysqli->real_escape_string($data['order_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$date_filter = isset($data['date_filter']) ? $mysqli->real_escape_string($data['date_filter']) : 'all';

if($order_id == '' || $rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Order ID and Restaurant ID are required!"
    );
}
else 
{
    try {
        // Verify order belongs to this restaurant
        $order_check = $mysqli->query("
            SELECT id FROM subscription_orders 
            WHERE id = $order_id AND rest_id = $rest_id
        ");
        
        if($order_check->num_rows == 0) {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid order ID or restaurant ID!"
            );
        }
        else {
            // Build date filter
            $filter = '';
            $today = date('Y-m-d');
            
            switch($date_filter) {
                case 'today':
                    $filter = " AND sp.delivery_date = '$today'";
                    break;
                case 'upcoming':
                    $filter = " AND sp.delivery_date > '$today' AND sp.status != 'delivered'";
                    break;
                case 'past':
                    $filter = " AND sp.delivery_date < '$today'";
                    break;
                case 'delivered':
                    $filter = " AND sp.status = 'delivered'";
                    break;
                case 'pending':
                    $filter = " AND sp.status = 'pending'";
                    break;
                case 'holiday':
                    $filter = " AND sp.is_holiday = 1";
                    break;
            }
            
            // Get delivery schedule
            $query = "
                SELECT 
                    sp.id as product_id,
                    sp.delivery_date,
                    sp.meal_type,
                    sp.status,
                    sp.is_holiday,
                    sp.notes,
                    mi.title as item_title,
                    mi.item_img as item_image,
                    mi.price,
                    mi.is_veg,
                    mi.is_egg
                FROM subscription_products sp
                LEFT JOIN menu_item mi ON sp.product_id = mi.id
                WHERE sp.order_id = $order_id $filter
                ORDER BY sp.delivery_date ASC, sp.meal_type ASC
            ";
            
            $result = $mysqli->query($query);
            
            // Group by delivery date
            $schedule_data = array();
            $current_date = '';
            $day_number = 0;
            
            while($row = $result->fetch_assoc()) {
                if($current_date != $row['delivery_date']) {
                    $current_date = $row['delivery_date'];
                    $day_number++;
                    
                    if(!isset($schedule_data[$current_date])) {
                        $schedule_data[$current_date] = array(
                            "delivery_date" => $row['delivery_date'],
                            "delivery_date_text" => date('d M Y', strtotime($row['delivery_date'])),
                            "day_name" => date('l', strtotime($row['delivery_date'])),
                            "day_number" => $day_number,
                            "is_today" => ($row['delivery_date'] == $today),
                            "is_past" => ($row['delivery_date'] < $today),
                            "is_holiday" => false,
                            "holiday_reason" => null,
                            "meals" => array(),
                            "total_meals" => 0,
                            "day_total" => 0
                        );
                    }
                }
                
                // Check if this day has holiday
                if($row['is_holiday'] == 1) {
                    $schedule_data[$current_date]['is_holiday'] = true;
                    $schedule_data[$current_date]['holiday_reason'] = $row['notes'];
                }
                
                // Meal type text
                $meal_type_text = ucfirst($row['meal_type']);
                
                // Status text
                $status_text = ucfirst($row['status']);
                
                // Add meal
                $meal = array(
                    "product_id" => $row['product_id'],
                    "meal_type" => $row['meal_type'],
                    "meal_type_text" => $meal_type_text,
                    "item_id" => $row['item_title'] ? $row['product_id'] : null,
                    "item_title" => $row['item_title'],
                    "item_image" => $row['item_image'],
                    "price" => $row['price'],
                    "status" => $row['status'],
                    "status_text" => $status_text,
                    "is_veg" => $row['is_veg'],
                    "is_egg" => $row['is_egg'],
                    "notes" => $row['notes']
                );
                
                $schedule_data[$current_date]['meals'][] = $meal;
                $schedule_data[$current_date]['total_meals']++;
                $schedule_data[$current_date]['day_total'] += floatval($row['price']);
            }
            
            // Convert to indexed array and format day_total
            $schedule = array();
            foreach($schedule_data as $date => $day) {
                $day['day_total'] = number_format($day['day_total'], 2);
                $schedule[] = $day;
            }
            
            // Get summary statistics
            $summary_query = "
                SELECT 
                    COUNT(DISTINCT delivery_date) as total_days,
                    COUNT(*) as total_meals,
                    SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as delivered_meals,
                    SUM(CASE WHEN status = 'pending' THEN 1 ELSE 0 END) as pending_meals,
                    SUM(CASE WHEN status = 'cancelled' THEN 1 ELSE 0 END) as cancelled_meals,
                    SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as holiday_meals,
                    COUNT(DISTINCT CASE WHEN is_holiday = 1 THEN delivery_date END) as total_holidays
                FROM subscription_products 
                WHERE order_id = $order_id
            ";
            $summary = $mysqli->query($summary_query)->fetch_assoc();
            
            $summary_data = array(
                "total_days" => (int)$summary['total_days'],
                "total_meals" => (int)$summary['total_meals'],
                "delivered_meals" => (int)$summary['delivered_meals'],
                "pending_meals" => (int)$summary['pending_meals'],
                "cancelled_meals" => (int)$summary['cancelled_meals'],
                "holiday_meals" => (int)$summary['holiday_meals'],
                "total_holidays" => (int)$summary['total_holidays']
            );
            
            $returnArr = array(
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Delivery schedule retrieved successfully!",
                "schedule" => $schedule,
                "summary" => $summary_data
            );
        }
    }
    catch(Exception $e) {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server error: " . $e->getMessage()
        );
    }
}

echo json_encode($returnArr);
?>
