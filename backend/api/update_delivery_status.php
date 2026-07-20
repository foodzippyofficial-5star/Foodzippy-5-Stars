<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

if(empty($data['product_id']) || empty($data['status'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Product ID and Status are required!"
    ]);
    exit;
}

$product_id = $data['product_id'];
$status = $data['status'];
$notes = isset($data['notes']) ? $data['notes'] : '';

$update = $mysqli->prepare("UPDATE subscription_products SET status = ?, notes = ?, updated_at = NOW() WHERE id = ?");
$update->bind_param("ssi", $status, $notes, $product_id);

if($update->execute()) {
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Delivery status updated successfully!"
    ]);
} else {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to update status!"
    ]);
}
?>
