<?php
/**
 * API: Get Auto Coupons for User
 * Path: eapi/e_auto_coupon.php
 * Method: POST
 *
 * Returns all auto-generated coupons for a specific user.
 * Auto coupons are created when an order is cancelled because
 * no delivery boy was assigned within 20 minutes.
 *
 * Request Body:
 * {
 *   "uid": 5
 * }
 *
 * Optional filters:
 * {
 *   "uid": 5,
 *   "filter": "active"   // "active" | "used" | "expired" | "all" (default: "all")
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);
if ($data === null || empty($data)) {
    $data = $_POST;
}

// Validate
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? intval($data['uid']) : 0;
}
if ($uid <= 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result"       => "false",
        "ResponseMsg"  => "User ID is required!"
    ]);
    exit;
}

$filter = isset($data['filter']) ? strtolower(trim($data['filter'])) : 'all';
$today  = date('Y-m-d');

// Build WHERE clause
$where = "ac.user_id = {$uid}";
if ($filter === 'active') {
    $where .= " AND ac.status = 1 AND ac.is_used = 0 AND ac.expiry_date >= '{$today}'";
} elseif ($filter === 'used') {
    $where .= " AND ac.is_used = 1";
} elseif ($filter === 'expired') {
    $where .= " AND ac.expiry_date < '{$today}' AND ac.is_used = 0";
}
// 'all' — no extra filter

$result = $mysqli->query("
    SELECT
        ac.id,
        ac.coupon_code,
        ac.discount_value,
        ac.min_order_amount,
        ac.expiry_date,
        ac.is_used,
        ac.status,
        ac.created_at,
        ac.order_id,
        ac.rest_id,
        rd.title  AS restaurant_name,
        rd.rimg   AS restaurant_image,
        rd.lats   AS restaurant_lats,
        rd.longs  AS restaurant_longs,
        rd.address AS restaurant_address,
        u.name    AS user_name,
        u.mobile  AS user_mobile
    FROM tbl_auto_coupon ac
    LEFT JOIN rest_details rd ON ac.rest_id = rd.id
    LEFT JOIN tbl_user     u  ON ac.user_id = u.id
    WHERE {$where}
    ORDER BY ac.id DESC
");

$coupons = [];

if ($result && $result->num_rows > 0) {
    while ($row = $result->fetch_assoc()) {
        $is_expired = ($row['expiry_date'] < $today);
        $is_active  = ($row['status'] == 1 && !$row['is_used'] && !$is_expired);

        $coupons[] = [
            "id"                => intval($row['id']),
            "coupon_code"       => $row['coupon_code'],
            "coupon_title"      => "Sorry Coupon",
            "coupon_subtitle"   => "We're sorry your order was cancelled!",
            "description"       => "Your order was auto-cancelled because no delivery boy was available within 20 minutes. Use this coupon on your next order as our apology.",
            "discount_value"    => floatval($row['discount_value']),
            "min_order_amount"  => floatval($row['min_order_amount']),
            "expiry_date"       => $row['expiry_date'],
            "expiry_display"    => date('d M Y', strtotime($row['expiry_date'])),
            "is_used"           => intval($row['is_used']),
            "is_expired"        => $is_expired ? 1 : 0,
            "is_active"         => $is_active  ? 1 : 0,
            "status"            => intval($row['status']),
            "created_at"        => $row['created_at'],
            "cancelled_order_id" => intval($row['order_id']),
            "restaurant"        => [
                "id"      => intval($row['rest_id']),
                "name"    => $row['restaurant_name']  ?? '',
                "image"   => $row['restaurant_image'] ?? '',
                "lats"    => $row['restaurant_lats']  ?? '',
                "longs"   => $row['restaurant_longs'] ?? '',
                "address" => $row['restaurant_address'] ?? ''
            ],
            "user"              => [
                "id"     => $uid,
                "name"   => $row['user_name']   ?? '',
                "mobile" => $row['user_mobile'] ?? ''
            ]
        ];
    }
}

if (empty($coupons)) {
    echo json_encode([
        "ResponseCode" => "200",
        "Result"       => "false",
        "ResponseMsg"  => "No auto coupons found!",
        "auto_coupons" => []
    ]);
} else {
    echo json_encode([
        "ResponseCode" => "200",
        "Result"       => "true",
        "ResponseMsg"  => "Auto coupons fetched successfully!",
        "total"        => count($coupons),
        "auto_coupons" => $coupons
    ]);
}
?>
