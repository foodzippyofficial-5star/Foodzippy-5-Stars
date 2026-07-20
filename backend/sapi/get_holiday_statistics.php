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
    try {
        // Total requests
        $total_requests = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_holiday_requests shr 
            LEFT JOIN subscription_orders so ON shr.order_id = so.id 
            WHERE so.rest_id = $rest_id
        ")->fetch_assoc()['total'];
        
        // Pending requests
        $pending_requests = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_holiday_requests shr 
            LEFT JOIN subscription_orders so ON shr.order_id = so.id 
            WHERE so.rest_id = $rest_id AND shr.status = 'pending'
        ")->fetch_assoc()['total'];
        
        // Approved requests
        $approved_requests = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_holiday_requests shr 
            LEFT JOIN subscription_orders so ON shr.order_id = so.id 
            WHERE so.rest_id = $rest_id AND shr.status = 'approved'
        ")->fetch_assoc()['total'];
        
        // Rejected requests
        $rejected_requests = $mysqli->query("
            SELECT COUNT(*) as total 
            FROM subscription_holiday_requests shr 
            LEFT JOIN subscription_orders so ON shr.order_id = so.id 
            WHERE so.rest_id = $rest_id AND shr.status = 'rejected'
        ")->fetch_assoc()['total'];
        
        // Total holiday days (approved only)
        $total_holiday_days = $mysqli->query("
            SELECT COUNT(DISTINCT shr.requested_date) as total 
            FROM subscription_holiday_requests shr 
            LEFT JOIN subscription_orders so ON shr.order_id = so.id 
            WHERE so.rest_id = $rest_id AND shr.status = 'approved'
        ")->fetch_assoc()['total'];
        
        // Recent requests (last 5)
        $recent_query = "
            SELECT shr.id as request_id, 
                u.name as customer_name,
                shr.requested_date,
                shr.status,
                shr.created_at
            FROM subscription_holiday_requests shr
            LEFT JOIN subscription_orders so ON shr.order_id = so.id
            LEFT JOIN tbl_user u ON shr.user_id = u.id
            WHERE so.rest_id = $rest_id
            ORDER BY shr.created_at DESC
            LIMIT 5
        ";
        
        $recent_result = $mysqli->query($recent_query);
        
        $recent_requests = array();
        while($row = $recent_result->fetch_assoc()) {
            $recent_requests[] = array(
                "request_id" => $row['request_id'],
                "customer_name" => $row['customer_name'],
                "requested_date" => $row['requested_date'],
                "status" => $row['status'],
                "created_at" => $row['created_at']
            );
        }
        
        $statistics = array(
            "total_requests" => (int)$total_requests,
            "pending_requests" => (int)$pending_requests,
            "approved_requests" => (int)$approved_requests,
            "rejected_requests" => (int)$rejected_requests,
            "total_holiday_days" => (int)$total_holiday_days,
            "recent_requests" => $recent_requests
        );
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Holiday statistics retrieved successfully!",
            "statistics" => $statistics
        );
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
