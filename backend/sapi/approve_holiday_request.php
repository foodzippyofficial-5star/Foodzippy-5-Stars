<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$request_id = isset($data['request_id']) ? intval($data['request_id']) : 0;
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = intval($jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? intval($data['rest_id']) : 0;
}
$admin_notes = isset($data['admin_notes']) ? $mysqli->real_escape_string($data['admin_notes']) : '';

if($request_id == 0 || $rest_id == 0)
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Request ID and Restaurant ID are required!"
    );
}
else 
{
    try {
        // Get holiday request details
        $request_query = "
            SELECT shr.*, so.rest_id, so.end_date as current_end_date
            FROM subscription_holiday_requests shr
            LEFT JOIN subscription_orders so ON shr.order_id = so.id
            WHERE shr.id = $request_id AND so.rest_id = $rest_id
        ";
        
        $request_result = $mysqli->query($request_query);
        
        if($request_result->num_rows == 0) {
            $returnArr = array(
                "ResponseCode" => "404",
                "Result" => "false",
                "ResponseMsg" => "Holiday request not found!"
            );
        }
        else {
            $request = $request_result->fetch_assoc();
            
            // Check if already processed
            if($request['status'] != 'pending') {
                $returnArr = array(
                    "ResponseCode" => "401",
                    "Result" => "false",
                    "ResponseMsg" => "This request has already been " . $request['status'] . "!"
                );
            }
            else {
                // Start transaction
                $mysqli->begin_transaction();
                
                // Update holiday request status to approved
                $status = 'approved';
                $update_request = $mysqli->prepare("
                    UPDATE subscription_holiday_requests 
                    SET status = ?, admin_notes = ?, approved_at = NOW(), updated_at = NOW() 
                    WHERE id = ?
                ");
                $update_request->bind_param("ssi", $status, $admin_notes, $request_id);
                
                if(!$update_request->execute()) {
                    throw new Exception("Failed to update holiday request");
                }
                
                // Mark all meals of the requested date as holiday
                $holiday_note = "Holiday approved";
                if($admin_notes) {
                    $holiday_note .= " - " . $admin_notes;
                }
                
                $update_products = $mysqli->prepare("
                    UPDATE subscription_products 
                    SET is_holiday = 1, status = 'holiday', notes = ?, updated_at = NOW() 
                    WHERE order_id = ? AND delivery_date = ?
                ");
                $update_products->bind_param("sis", $holiday_note, $request['order_id'], $request['requested_date']);
                
                if(!$update_products->execute()) {
                    throw new Exception("Failed to update delivery schedule");
                }
                
                $affected_meals = $update_products->affected_rows;
                
                // Get all meals from holiday date
                $holiday_products_query = "
                    SELECT sp.*, mi.title as item_title
                    FROM subscription_products sp
                    LEFT JOIN menu_item mi ON sp.product_id = mi.id
                    WHERE sp.order_id = " . $request['order_id'] . "
                    AND sp.delivery_date = '" . $request['requested_date'] . "'
                ";
                
                $holiday_products = $mysqli->query($holiday_products_query);
                
                // Calculate new end date (extend by 1 day)
                $current_end_date = $request['current_end_date'];
                $new_end_date = date('Y-m-d', strtotime($current_end_date . ' +1 day'));
                
                // Update subscription end date
                $update_order = $mysqli->prepare("
                    UPDATE subscription_orders 
                    SET end_date = ?, updated_at = NOW() 
                    WHERE id = ?
                ");
                $update_order->bind_param("si", $new_end_date, $request['order_id']);
                
                if(!$update_order->execute()) {
                    throw new Exception("Failed to update subscription end date");
                }
                
                // Add new deliveries at the end to compensate
                $insert_product = $mysqli->prepare("
                    INSERT INTO subscription_products 
                    (order_id, product_id, delivery_date, meal_type, status, created_at) 
                    VALUES (?, ?, ?, ?, 'pending', NOW())
                ");
                
                $rescheduled_count = 0;
                while($product = $holiday_products->fetch_assoc()) {
                    $insert_product->bind_param(
                        "iiss",
                        $request['order_id'],
                        $product['product_id'],
                        $new_end_date,
                        $product['meal_type']
                    );
                    
                    if($insert_product->execute()) {
                        $rescheduled_count++;
                    }
                }
                
                // Commit transaction
                $mysqli->commit();
                
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Holiday request approved successfully!",
                    "request_data" => array(
                        "request_id" => $request_id,
                        "status" => "approved",
                        "status_text" => "Approved",
                        "affected_meals" => $affected_meals,
                        "holiday_date" => $request['requested_date'],
                        "holiday_date_text" => date('d M Y', strtotime($request['requested_date'])),
                        "previous_end_date" => $current_end_date,
                        "new_end_date" => $new_end_date,
                        "new_end_date_text" => date('d M Y', strtotime($new_end_date)),
                        "extension_days" => 1,
                        "admin_notes" => $admin_notes,
                        "approved_at" => date('Y-m-d H:i:s')
                    )
                );
            }
        }
    }
    catch(Exception $e) {
        $mysqli->rollback();
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server error: " . $e->getMessage()
        );
    }
}

echo json_encode($returnArr);
?>
