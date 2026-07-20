<?php
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Support both POST body and GET query params
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = intval($jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? intval($data['rest_id']) : (isset($_GET['rest_id']) ? intval($_GET['rest_id']) : 0);
}

if ($rest_id <= 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result"       => "false",
        "ResponseMsg"  => "rest_id is required"
    ]);
    exit;
}

// Check restaurant exists
$rest_check = $mysqli->query("SELECT id FROM rest_details WHERE id = {$rest_id} LIMIT 1");
if (!$rest_check || $rest_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result"       => "false",
        "ResponseMsg"  => "Invalid restaurant ID"
    ]);
    exit;
}

$offers_q = $mysqli->query("SELECT id, rest_id, title, description, offer_percentage, status, start_date, end_date, image FROM tbl_offers WHERE rest_id = {$rest_id} ORDER BY id DESC");

$offers = [];
if ($offers_q) {
    while ($row = $offers_q->fetch_assoc()) {
        $offers[] = [
            "id"               => intval($row['id']),
            "rest_id"          => intval($row['rest_id']),
            "title"            => $row['title'],
            "description"      => $row['description'],
            "offer_percentage" => floatval($row['offer_percentage']),
            "status"           => intval($row['status']),
            "status_text"      => intval($row['status']) === 1 ? "Active" : "Inactive",
            "start_date"       => $row['start_date'],
            "end_date"         => $row['end_date'],
            "image"            => $row['image']
        ];
    }
}

echo json_encode([
    "ResponseCode" => "200",
    "Result"       => "true",
    "ResponseMsg"  => "Offers fetched successfully",
    "total"        => count($offers),
    "offer_data"   => $offers
]);
?>
