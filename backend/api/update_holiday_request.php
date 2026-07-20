<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['request_id']) || empty($data['status'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Request ID and Status are required!"
    ]);
    exit;
}

$request_id = intval($data['request_id']);
$status = $data['status'];
$admin_notes = isset($data['admin_notes']) ? $data['admin_notes'] : '';

// Validate status
$allowed_statuses = ['approved', 'rejected'];
if(!in_array($status, $allowed_statuses)) {
    echo json_encode([
        "ResponseCode" => "402",
        "Result" => "false",
        "ResponseMsg" => "Invalid status! Allowed: approved, rejected"
    ]);
    exit;
}

try {
    // Get holiday request details
    $request = $mysqli->query("SELECT * FROM subscription_holiday_requests WHERE id = $request_id")->fetch_assoc();
    
    if(!$request) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Holiday request not found!"
        ]);
        exit;
    }
    
    // Check if already processed
    if($request['status'] != 'pending') {
        echo json_encode([
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "This request has already been " . $request['status'] . "!"
        ]);
        exit;
    }
    
    // Start transaction
    $mysqli->begin_transaction();
    
    // Update holiday request
    $update_request = $mysqli->prepare("UPDATE subscription_holiday_requests 
        SET status = ?, admin_notes = ?, approved_at = NOW(), updated_at = NOW() 
        WHERE id = ?");
    $update_request->bind_param("ssi", $status, $admin_notes, $request_id);
    
    if(!$update_request->execute()) {
        throw new Exception("Failed to update holiday request");
    }
    
    // Initialize variables for response
    $new_end_date = null;
    $rescheduled_meals = [];
    
    // If approved, update subscription_products and add new deliveries
    if($status == 'approved') {
        $holiday_note = "Holiday approved";
        if($admin_notes) {
            $holiday_note .= " - " . $admin_notes;
        }
        
        // ✅ NEW: Mark ALL meals of the requested date as holiday
        $update_products = $mysqli->prepare("UPDATE subscription_products 
            SET is_holiday = 1, status = 'holiday', notes = ?, updated_at = NOW() 
            WHERE order_id = ? AND delivery_date = ?");
        $update_products->bind_param("sis", $holiday_note, $request['order_id'], $request['requested_date']);
        
        if(!$update_products->execute()) {
            throw new Exception("Failed to update delivery schedule");
        }
        
        $affected_meals = $update_products->affected_rows;
        
        // Get current end date
        $order_details = $mysqli->query("SELECT end_date FROM subscription_orders WHERE id = " . $request['order_id'])->fetch_assoc();
        
        if(!$order_details) {
            throw new Exception("Subscription order not found");
        }
        
        // ✅ NEW: Get ALL meals (breakfast, lunch, dinner) from holiday date
        $holiday_products_query = $mysqli->query("
            SELECT product_id, meal_type 
            FROM subscription_products 
            WHERE order_id = " . $request['order_id'] . " 
            AND delivery_date = '" . $request['requested_date'] . "'
            ORDER BY FIELD(meal_type, 'breakfast', 'lunch', 'dinner') ASC
        ");
        
        if($holiday_products_query->num_rows == 0) {
            throw new Exception("No meals found for the holiday date");
        }
        
        // Calculate new end date (1 day after current end date)
        $new_end_date = date('Y-m-d', strtotime($order_details['end_date'] . ' +1 day'));
        
        // Update subscription end date in subscription_orders table
        $update_end_date = $mysqli->query("UPDATE subscription_orders 
            SET end_date = '$new_end_date', updated_at = NOW() 
            WHERE id = " . $request['order_id']);
        
        if(!$update_end_date) {
            throw new Exception("Failed to update subscription end date");
        }
        
        // ✅ NEW: Reschedule ALL meals to new end date
        while($holiday_meal = $holiday_products_query->fetch_assoc()) {
            $product_id = $holiday_meal['product_id'];
            $meal_type = $holiday_meal['meal_type'];
            
            $insert_new_delivery = $mysqli->prepare("INSERT INTO subscription_products 
                (order_id, product_id, meal_type, delivery_date, is_holiday, status, notes, created_at, updated_at) 
                VALUES (?, ?, ?, ?, 0, 'scheduled', 'Rescheduled from holiday', NOW(), NOW())");
            $insert_new_delivery->bind_param("iiss", $request['order_id'], $product_id, $meal_type, $new_end_date);
            
            if(!$insert_new_delivery->execute()) {
                throw new Exception("Failed to add rescheduled delivery for " . $meal_type);
            }
            
            $rescheduled_meals[] = [
                "meal_id" => $mysqli->insert_id,
                "meal_type" => $meal_type,
                "product_id" => $product_id,
                "new_delivery_date" => $new_end_date
            ];
        }
    }
    
    // Commit transaction
    $mysqli->commit();
    
    // Get updated request details with user info
    $updated_request = $mysqli->query("SELECT shr.*, 
        u.name as user_name,
        u.mobile as user_mobile,
        u.ccode as user_ccode,
        so.id as order_id,
        so.start_date,
        so.end_date,
        so.amount,
        tsp.title as plan_title
        FROM subscription_holiday_requests shr
        LEFT JOIN tbl_user u ON shr.user_id = u.id
        LEFT JOIN subscription_orders so ON shr.order_id = so.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        WHERE shr.id = $request_id")->fetch_assoc();
    
    // Build response data
    $response_data = [
        "request_id" => $updated_request['id'],
        "order_id" => $updated_request['order_id'],
        "plan_title" => $updated_request['plan_title'],
        "user_name" => $updated_request['user_name'],
        "user_mobile" => $updated_request['user_ccode'] . ' ' . $updated_request['user_mobile'],
        "requested_date" => $updated_request['requested_date'],
        "requested_date_formatted" => date('d M Y', strtotime($updated_request['requested_date'])),
        "reason" => $updated_request['reason'],
        "status" => $updated_request['status'],
        "admin_notes" => $updated_request['admin_notes'],
        "approved_at" => $updated_request['approved_at'],
        "subscription_start_date" => $updated_request['start_date'],
        "subscription_end_date" => $updated_request['end_date'],
        "subscription_amount" => number_format($updated_request['amount'], 2)
    ];
    
    // If approved, add rescheduling info
    if($status == 'approved') {
        $response_data['affected_meals_count'] = $affected_meals;
        $response_data['new_end_date'] = $new_end_date;
        $response_data['new_end_date_formatted'] = date('d M Y', strtotime($new_end_date));
        $response_data['rescheduled_meals'] = $rescheduled_meals;
        
        // Get total deliveries count
        $delivery_stats = $mysqli->query("
            SELECT 
                COUNT(*) as total,
                SUM(CASE WHEN meal_type = 'breakfast' THEN 1 ELSE 0 END) as breakfast,
                SUM(CASE WHEN meal_type = 'lunch' THEN 1 ELSE 0 END) as lunch,
                SUM(CASE WHEN meal_type = 'dinner' THEN 1 ELSE 0 END) as dinner
            FROM subscription_products 
            WHERE order_id = " . $updated_request['order_id']
        )->fetch_assoc();
        
        $response_data['delivery_statistics'] = [
            "total_meals" => (int)$delivery_stats['total'],
            "breakfast_count" => (int)$delivery_stats['breakfast'],
            "lunch_count" => (int)$delivery_stats['lunch'],
            "dinner_count" => (int)$delivery_stats['dinner']
        ];
    }
    
    // Build response message
    $message = "Holiday request " . $status . " successfully!";
    if($status == 'approved') {
        $meal_count = count($rescheduled_meals);
        $message .= " " . $meal_count . " meal(s) rescheduled to " . date('d M Y', strtotime($new_end_date)) . ".";
    }
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => $message,
        "request_data" => $response_data
    ]);
    
} catch(Exception $e) {
    // Rollback on error
    $mysqli->rollback();
    
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to update request: " . $e->getMessage()
    ]);
}
?>
