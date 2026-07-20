<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

if(empty($data['id']) || !isset($data['cashback_percentage'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "ID and cashback percentage are required!"
    ]);
    exit;
}

$id = intval($data['id']);
$percentage = floatval($data['cashback_percentage']);
$rest_id = isset($data['rest_id']) ? intval($data['rest_id']) : null;
$restaurant_name = isset($data['restaurant_name']) ? $mysqli->real_escape_string(trim($data['restaurant_name'])) : null;

if($percentage < 0 || $percentage > 100) {
    echo json_encode([
        "ResponseCode" => "402",
        "Result" => "false",
        "ResponseMsg" => "Cashback percentage must be between 0 and 100!"
    ]);
    exit;
}

try {
    if($rest_id && $restaurant_name) {
        // Update with restaurant selection
        $update_query = $mysqli->prepare("UPDATE tbl_cashback_config SET cashback_percentage = ?, rest_id = ?, restaurant_name = ? WHERE id = ?");
        $update_query->bind_param("disi", $percentage, $rest_id, $restaurant_name, $id);
    } else {
        // Update percentage only (for default row)
        $update_query = $mysqli->prepare("UPDATE tbl_cashback_config SET cashback_percentage = ? WHERE id = ?");
        $update_query->bind_param("di", $percentage, $id);
    }

    if($update_query->execute()) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Cashback configuration updated successfully!"
        ]);
    } else {
        throw new Exception("Failed to update cashback configuration");
    }
} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Error: " . $e->getMessage()
    ]);
}
?>
