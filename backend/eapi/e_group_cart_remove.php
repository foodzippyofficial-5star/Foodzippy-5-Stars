<?php
header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$input = json_decode(file_get_contents('php://input'), true);

$token   = isset($input['token'])   ? $mysqli->real_escape_string(trim($input['token'])) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($input['uid']) ? intval($input['uid']) : 0;
}
$cart_id = isset($input['cart_id']) ? intval($input['cart_id']) : 0;

if (empty($token) || $uid <= 0 || $cart_id <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'token, uid and cart_id required']);
    exit;
}

// Validate group is active
$group = $mysqli->query("
    SELECT host_uid FROM tbl_group_order
    WHERE token='{$token}' AND status='active' AND expires_at > NOW()
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'Group is not active or has expired']);
    exit;
}

// Find the cart item
$item = $mysqli->query("
    SELECT * FROM tbl_group_cart
    WHERE id={$cart_id} AND group_token='{$token}'
    LIMIT 1
")->fetch_assoc();

if (!$item) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Cart item not found']);
    exit;
}

// Only the item owner or the host can remove it
$is_host = ($group['host_uid'] == $uid);
if ($item['uid'] != $uid && !$is_host) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'You can only remove your own items']);
    exit;
}

$mysqli->query("DELETE FROM tbl_group_cart WHERE id={$cart_id}");

// Return updated cart
$cart_q = $mysqli->query("SELECT * FROM tbl_group_cart WHERE group_token='{$token}' ORDER BY added_at ASC");
$cart   = [];
$total  = 0;
while ($c = $cart_q->fetch_assoc()) {
    $item_total = floatval($c['pprice']) * intval($c['pquantity']);
    $total += $item_total;
    $cart[] = [
        'cart_id'    => intval($c['id']),
        'uid'        => intval($c['uid']),
        'user_name'  => $c['user_name'],
        'pid'        => intval($c['pid']),
        'ptitle'     => $c['ptitle'],
        'pprice'     => floatval($c['pprice']),
        'pquantity'  => intval($c['pquantity']),
        'item_total' => $item_total,
        'addon'      => $c['addon'],
        'is_veg'     => intval($c['is_veg']),
        'added_at'   => $c['added_at']
    ];
}

echo json_encode([
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Item removed from group cart',
    'cart'         => $cart,
    'cart_total'   => number_format($total, 2),
    'currency'     => $set['currency'] ?? '₹'
]);
?>
