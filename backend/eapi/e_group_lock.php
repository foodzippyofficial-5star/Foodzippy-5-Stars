<?php
header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$input = json_decode(file_get_contents('php://input'), true);

$token = isset($input['token']) ? $mysqli->real_escape_string(trim($input['token'])) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($input['uid']) ? intval($input['uid']) : 0;
}

if (empty($token) || $uid <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'token and uid required']);
    exit;
}

$group = $mysqli->query("
    SELECT * FROM tbl_group_order
    WHERE token='{$token}' AND status='active' AND expires_at > NOW()
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Group not found or already expired']);
    exit;
}

// Only host can lock
if ($group['host_uid'] != $uid) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'Only the group host can lock the cart']);
    exit;
}

// Check cart is not empty
$cart_count = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_group_cart WHERE group_token='{$token}'")->fetch_assoc()['cnt'];
if ($cart_count == 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'Cart is empty. Add items before locking.']);
    exit;
}

$mysqli->query("UPDATE tbl_group_order SET status='locked' WHERE token='{$token}'");

// Get cart summary for host to proceed to checkout
$cart_q = $mysqli->query("SELECT * FROM tbl_group_cart WHERE group_token='{$token}' ORDER BY added_at ASC");
$items  = [];
$total  = 0;
while ($c = $cart_q->fetch_assoc()) {
    $item_total = floatval($c['pprice']) * intval($c['pquantity']);
    $total += $item_total;
    $items[] = [
        'cart_id'    => intval($c['id']),
        'uid'        => intval($c['uid']),
        'user_name'  => $c['user_name'],
        'pid'        => intval($c['pid']),
        'ptitle'     => $c['ptitle'],
        'pprice'     => floatval($c['pprice']),
        'pquantity'  => intval($c['pquantity']),
        'item_total' => $item_total,
        'addon'      => $c['addon'],
        'is_veg'     => intval($c['is_veg'])
    ];
}

echo json_encode([
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Cart locked. Proceed to checkout.',
    'group_token'  => $token,
    'status'       => 'locked',
    'cart'         => $items,
    'cart_total'   => number_format($total, 2),
    'currency'     => $set['currency'] ?? '₹'
]);
?>
