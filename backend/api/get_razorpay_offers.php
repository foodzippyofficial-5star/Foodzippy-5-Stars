<?php
/**
 * GET /api/get_razorpay_offers.php
 *
 * Returns all active Razorpay offers.
 * Used by the mobile app on the payment/checkout screen.
 *
 * Method : GET
 * Auth   : None (public)
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
header('Content-Type: application/json');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit;
}

try {
    $result = $mysqli->query(
        "SELECT id, title, offer_id, description
         FROM tbl_razorpay_offer
         WHERE status = 1
         ORDER BY id DESC"
    );

    if (!$result) {
        throw new Exception('Query failed: ' . $mysqli->error);
    }

    $offers = [];
    while ($row = $result->fetch_assoc()) {
        $offers[] = [
            'id'          => intval($row['id']),
            'title'       => $row['title'],
            'offer_id'    => $row['offer_id'],
            'description' => $row['description'] ?? '',
        ];
    }

    echo json_encode([
        'status'  => true,
        'message' => 'Offers fetched successfully',
        'data'    => $offers,
    ]);

} catch (Exception $e) {
    http_response_code(500);
    echo json_encode([
        'status'  => false,
        'message' => 'Failed to fetch offers',
        'data'    => [],
    ]);
}
