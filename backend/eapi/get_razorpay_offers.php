<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

header('Content-Type: application/json');

$result = $mysqli->query(
    "SELECT id, title, offer_id, description, discount, max_discount, payment_method
     FROM tbl_razorpay_offer
     WHERE status = 1
     ORDER BY id DESC"
);

$offers = [];
if ($result && $result->num_rows > 0) {
    while ($row = $result->fetch_assoc()) {
        $offers[] = [
            'id'             => intval($row['id']),
            'title'          => $row['title'],
            'offer_id'       => $row['offer_id'],
            'description'    => $row['description'] ? $row['description'] : '',
            'discount'       => $row['discount'] !== null ? floatval($row['discount']) : null,
            'max_discount'   => $row['max_discount'] !== null ? floatval($row['max_discount']) : null,
            'payment_method' => $row['payment_method'] ? $row['payment_method'] : '',
        ];
    }
}

echo json_encode([
    'status'  => true,
    'message' => 'Offers fetched successfully',
    'data'    => $offers,
]);
