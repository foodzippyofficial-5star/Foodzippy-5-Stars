<?php 
header('Content-Type: application/json');
include '../include/restconfig.php';
require '../include/jwt_helper.php';

/**
 * API: r_dboy_payout_requests_list.php
 * Purpose: Get list of payout requests for a delivery boy
 * 
 * Request: POST
 * Body: {
 *   "rider_id": 5,
 *   "status": "all|pending|completed|rejected", // Optional
 *   "limit": 10,
 *   "offset": 0
 * }
 */

$input = json_decode(file_get_contents('php://input'), true);

if(!isset($input['rider_id']) || empty($input['rider_id'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Rider ID required'
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($input['rider_id']);
}
$status = isset($input['status']) && !empty($input['status']) ? mysqli_real_escape_string($mysqli, $input['status']) : 'all';
$limit = isset($input['limit']) ? intval($input['limit']) : 10;
$offset = isset($input['offset']) ? intval($input['offset']) : 0;

// Verify rider exists
$rider = $mysqli->query("SELECT * FROM tbl_rider WHERE id={$rider_id}")->fetch_assoc();
if(!$rider) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'Rider not found'
    ]);
    exit;
}

// Build status filter
$status_filter = '';
if($status !== 'all') {
    $status_filter = " AND status='{$status}'";
}

// Get total count
$count_query = $mysqli->query("
    SELECT COUNT(*) as total 
    FROM payout_ride_setting 
    WHERE rid={$rider_id}{$status_filter}
");
$count = $count_query->fetch_assoc()['total'];

// Get payout requests
$payouts_query = $mysqli->query("
    SELECT * FROM payout_ride_setting 
    WHERE rid={$rider_id}{$status_filter}
    ORDER BY r_date DESC
    LIMIT {$limit} OFFSET {$offset}
");

$payouts = [];
while($payout = $payouts_query->fetch_assoc()) {
    $payouts[] = [
        'id' => isset($payout['id']) ? $payout['id'] : null,
        'request_id' => isset($payout['rid_request_id']) ? $payout['rid_request_id'] : null,
        'amount' => isset($payout['amt']) ? number_format(floatval($payout['amt']), 2) : null,
        'payment_method' => !empty($payout['payment_method']) ? $payout['payment_method'] : (!empty($payout['p_by']) ? $payout['p_by'] : null),
        'status' => isset($payout['status']) ? $payout['status'] : null,
        'status_badge' => (isset($payout['status']) && $payout['status'] === 'pending') ? '⏳ Pending' : ((isset($payout['status']) && $payout['status'] === 'completed') ? '✓ Completed' : '✗ Rejected'),
        'requested_on' => isset($payout['r_date']) ? date('M d, Y h:i A', strtotime($payout['r_date'])) : null,
        'approved_on' => !empty($payout['p_date']) ? date('M d, Y h:i A', strtotime($payout['p_date'])) : null,
        'approved_by' => !empty($payout['p_by']) ? $payout['p_by'] : null,
        'rejection_reason' => isset($payout['reject_reason']) ? $payout['reject_reason'] : null
    ];
}

// Calculate summary
$summary_query = $mysqli->query("
    SELECT 
        COALESCE(SUM(CASE WHEN status='pending' THEN amt ELSE 0 END), 0) as pending_total,
        COALESCE(SUM(CASE WHEN status='completed' THEN amt ELSE 0 END), 0) as completed_total,
        COALESCE(SUM(CASE WHEN status='rejected' THEN amt ELSE 0 END), 0) as rejected_total
    FROM payout_ride_setting 
    WHERE rid={$rider_id}
");
$summary = $summary_query->fetch_assoc();

echo json_encode([
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Payout requests retrieved successfully',
    'rider_info' => [
        'rider_id' => $rider_id,
        'rider_name' => $rider['title']
    ],
    'summary' => [
        'pending_amount' => number_format(floatval($summary['pending_total']), 2),
        'completed_amount' => number_format(floatval($summary['completed_total']), 2),
        'rejected_amount' => number_format(floatval($summary['rejected_total']), 2),
        'currency' => $set['currency']
    ],
    'payout_requests' => $payouts,
    'pagination' => [
        'total' => intval($count),
        'limit' => $limit,
        'offset' => $offset,
        'has_more' => ($offset + $limit) < $count
    ],
    'filter' => [
        'status' => $status
    ]
]);
?>
