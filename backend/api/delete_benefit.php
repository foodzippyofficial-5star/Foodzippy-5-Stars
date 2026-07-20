<?php
include dirname(__DIR__) . '/db.php';
header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $id = isset($_POST['id']) ? intval($_POST['id']) : 0;
    
    if ($id == 0) {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Invalid benefit ID'
        ]);
        exit;
    }
    
    $delete = $mysqli->query("DELETE FROM membership_benefits WHERE id = $id");
    
    if ($delete) {
        echo json_encode([
            'ResponseCode' => '200',
            'ResponseMsg' => 'Benefit deleted successfully'
        ]);
    } else {
        echo json_encode([
            'ResponseCode' => '401',
            'ResponseMsg' => 'Failed to delete benefit'
        ]);
    }
} else {
    echo json_encode([
        'ResponseCode' => '401',
        'ResponseMsg' => 'Invalid request method'
    ]);
}
?>
