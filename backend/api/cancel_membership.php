<?php
include dirname(__DIR__) . '/db.php';
header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $id = isset($_POST['id']) ? intval($_POST['id']) : 0;
    
    if ($id == 0) {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Invalid membership ID'
        ]);
        exit;
    }
    
    // Update membership status
    $update = $mysqli->prepare("UPDATE user_memberships SET status = 'cancelled' WHERE id = ?");
    $update->bind_param("i", $id);
    
    if ($update->execute()) {
        echo json_encode([
            'ResponseCode' => '200',
            'ResponseMsg' => 'Membership cancelled successfully'
        ]);
    } else {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Failed to cancel membership'
        ]);
    }
} else {
    echo json_encode([
        'ResponseCode' => '401',
        'ResponseMsg' => 'Invalid request method'
    ]);
}
?>
