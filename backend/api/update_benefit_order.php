<?php
include dirname(__DIR__) . '/db.php';
header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $id = isset($_POST['id']) ? intval($_POST['id']) : 0;
    $sort_order = isset($_POST['sort_order']) ? intval($_POST['sort_order']) : 0;
    
    if ($id == 0) {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Invalid benefit ID'
        ]);
        exit;
    }
    
    $update = $mysqli->prepare("UPDATE membership_benefits SET sort_order = ? WHERE id = ?");
    $update->bind_param("ii", $sort_order, $id);
    
    if ($update->execute()) {
        echo json_encode([
            'ResponseCode' => '200',
            'ResponseMsg' => 'Order updated successfully'
        ]);
    } else {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Failed to update order'
        ]);
    }
} else {
    echo json_encode([
        'ResponseCode' => '401',
        'ResponseMsg' => 'Invalid request method'
    ]);
}
?>
