<?php
include dirname(__DIR__) . '/db.php';
header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $id = isset($_POST['id']) ? intval($_POST['id']) : 0;
    
    if ($id == 0) {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Invalid plan ID'
        ]);
        exit;
    }
    
    // Check if any users have active memberships with this plan
    $check = $mysqli->query("SELECT COUNT(*) as count FROM user_memberships WHERE plan_id = $id AND status = 'active'");
    $result = $check->fetch_assoc();
    
    if ($result['count'] > 0) {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Cannot delete plan with active memberships'
        ]);
        exit;
    }
    
    // Delete plan (benefits will be auto-deleted due to CASCADE)
    $delete = $mysqli->query("DELETE FROM membership_plans WHERE id = $id");
    
    if ($delete) {
        echo json_encode([
            'ResponseCode' => '200',
            'ResponseMsg' => 'Plan deleted successfully'
        ]);
    } else {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Failed to delete plan'
        ]);
    }
} else {
    echo json_encode([
        'ResponseCode' => '401',
        'ResponseMsg' => 'Invalid request method'
    ]);
}
?>
