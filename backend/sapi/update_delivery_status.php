<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$product_id = isset($data['product_id']) ? $mysqli->real_escape_string($data['product_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$status = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : '';
$notes = isset($data['notes']) ? $mysqli->real_escape_string($data['notes']) : '';

if($product_id == '' || $rest_id == '' || $status == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Product ID, Restaurant ID and Status are required!"
    );
}
else 
{
    // Validate status
    $allowed_statuses = ['delivered', 'pending', 'cancelled'];
    if(!in_array($status, $allowed_statuses)) {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid status! Allowed: delivered, pending, cancelled"
        );
    }
    else {
        try {
            // Verify product belongs to this restaurant
            $product_check = $mysqli->query("
                SELECT sp.id, sp.order_id, so.rest_id 
                FROM subscription_products sp
                LEFT JOIN subscription_orders so ON sp.order_id = so.id
                WHERE sp.id = $product_id AND so.rest_id = $rest_id
            ");
            
            if($product_check->num_rows == 0) {
                $returnArr = array(
                    "ResponseCode" => "401",
                    "Result" => "false",
                    "ResponseMsg" => "Invalid product ID or restaurant ID!"
                );
            }
            else {
                // Update delivery status
                $update_product = $mysqli->prepare("
                    UPDATE subscription_products 
                    SET status = ?, notes = ?, updated_at = NOW() 
                    WHERE id = ?
                ");
                $update_product->bind_param("sss", $status, $notes, $product_id);
                
                if($update_product->execute()) {
                    $returnArr = array(
                        "ResponseCode" => "200",
                        "Result" => "true",
                        "ResponseMsg" => "Delivery status updated successfully!",
                        "delivery_data" => array(
                            "product_id" => $product_id,
                            "new_status" => $status,
                            "status_text" => ucfirst($status),
                            "updated_at" => date('Y-m-d H:i:s')
                        )
                    );
                }
                else {
                    throw new Exception("Failed to update delivery status");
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
}

echo json_encode($returnArr);
?>
