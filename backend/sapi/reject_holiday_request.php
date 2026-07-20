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
            SELECT shr.*, so.rest_id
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
                // Update holiday request status to rejected
                $status = 'rejected';
                $update_request = $mysqli->prepare("
                    UPDATE subscription_holiday_requests 
                    SET status = ?, admin_notes = ?, updated_at = NOW() 
                    WHERE id = ?
                ");
                $update_request->bind_param("ssi", $status, $admin_notes, $request_id);
                
                if($update_request->execute()) {
                    $returnArr = array(
                        "ResponseCode" => "200",
                        "Result" => "true",
                        "ResponseMsg" => "Holiday request rejected!",
                        "request_data" => array(
                            "request_id" => $request_id,
                            "status" => "rejected",
                            "status_text" => "Rejected",
                            "holiday_date" => $request['requested_date'],
                            "holiday_date_text" => date('d M Y', strtotime($request['requested_date'])),
                            "admin_notes" => $admin_notes,
                            "rejected_at" => date('Y-m-d H:i:s')
                        )
                    );
                }
                else {
                    throw new Exception("Failed to update holiday request");
                }
            }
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
