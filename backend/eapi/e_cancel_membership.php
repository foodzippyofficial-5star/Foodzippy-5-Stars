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

if(empty($data['membership_id'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Membership ID is required!"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}
$membership_id = intval($data['membership_id']);
$reason = isset($data['reason']) ? mysqli_real_escape_string($mysqli, $data['reason']) : 'User requested cancellation';

try {
    // Verify ownership
    $check = $mysqli->query("
        SELECT * FROM user_memberships 
        WHERE id = $membership_id 
        AND user_id = $user_id 
        AND status = 'active'
    ");
    
    if(!$check) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    if($check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Membership not found or already cancelled!"
        ]);
        exit;
    }
    
    // Update membership status
    $update = $mysqli->prepare("
        UPDATE user_memberships 
        SET status = 'cancelled' 
        WHERE id = ? AND user_id = ?
    ");
    
    $update->bind_param("ii", $membership_id, $user_id);
    
    if (!$update->execute()) {
        throw new Exception("Failed to cancel membership: " . $mysqli->error);
    }
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Membership cancelled successfully!"
    ]);
    
} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ]);
}
?>
