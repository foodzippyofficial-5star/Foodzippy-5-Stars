<?php
header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$input = json_decode(file_get_contents('php://input'), true);

$token     = isset($input['token'])    ? $mysqli->real_escape_string(trim($input['token'])) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($input['uid']) ? intval($input['uid']) : 0;
}
$pid       = isset($input['pid'])      ? intval($input['pid'])      : 0;
$ptitle    = isset($input['ptitle'])   ? $mysqli->real_escape_string($input['ptitle'])  : '';
$pprice    = isset($input['pprice'])   ? floatval($input['pprice'])  : 0;
$pquantity = isset($input['qty'])      ? intval($input['qty'])       : 1;
$addon     = isset($input['addon'])    ? $mysqli->real_escape_string($input['addon'])   : '';
$is_veg    = isset($input['is_veg'])   ? intval($input['is_veg'])    : 0;

if (empty($token) || $uid <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'token and uid required']);
    exit;
}
if (empty($ptitle) || $pprice <= 0 || $pquantity <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'ptitle, pprice and qty required']);
    exit;
}

// Validate group is active
$group = $mysqli->query("
    SELECT * FROM tbl_group_order
    WHERE token='{$token}' AND status='active' AND expires_at > NOW()
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'Group is not active or has expired']);
    exit;
}

// Validate user is a member of this group
$member = $mysqli->query("
    SELECT * FROM tbl_group_member
    WHERE group_token='{$token}' AND uid={$uid}
    LIMIT 1
")->fetch_assoc();

if (!$member) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'You are not a member of this group. Join first.']);
    exit;
}

$user_name = $mysqli->real_escape_string($member['user_name']);

// Insert cart item
$mysqli->query("
    INSERT INTO tbl_group_cart (group_token, uid, user_name, pid, ptitle, pprice, pquantity, addon, is_veg)
    VALUES ('{$token}', {$uid}, '{$user_name}', {$pid}, '{$ptitle}', {$pprice}, {$pquantity}, '{$addon}', {$is_veg})
");

$new_cart_id = $mysqli->insert_id;

// Return full cart state for immediate UI update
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
    'ResponseMsg'  => 'Item added to group cart',
    'new_cart_id'  => intval($new_cart_id),
    'cart'         => $cart,
    'cart_total'   => number_format($total, 2),
    'currency'     => $set['currency'] ?? '₹'
]);
?>
