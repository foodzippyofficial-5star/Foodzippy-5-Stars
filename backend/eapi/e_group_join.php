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

if (empty($token)) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'Group token required']);
    exit;
}
if ($uid <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'uid required']);
    exit;
}

// Validate group exists and is active
$group = $mysqli->query("
    SELECT g.*, r.title AS rest_name, r.rimg AS rest_img, r.full_address AS rest_address
    FROM tbl_group_order g
    LEFT JOIN rest_details r ON r.id = g.rest_id
    WHERE g.token='{$token}' AND g.status='active' AND g.expires_at > NOW()
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Group not found, already locked, or expired']);
    exit;
}

$user = $mysqli->query("SELECT * FROM tbl_user WHERE id={$uid} LIMIT 1")->fetch_assoc();
if (!$user) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'User not found']);
    exit;
}

// Add member if not already in the group
$user_name = $mysqli->real_escape_string($user['name'] ?? 'Guest');
$mysqli->query("
    INSERT IGNORE INTO tbl_group_member (group_token, uid, user_name, is_host)
    VALUES ('{$token}', {$uid}, '{$user_name}', 0)
");

// Get members list
$members_q = $mysqli->query("SELECT * FROM tbl_group_member WHERE group_token='{$token}' ORDER BY joined_at ASC");
$members   = [];
while ($m = $members_q->fetch_assoc()) {
    $members[] = [
        'uid'       => intval($m['uid']),
        'user_name' => $m['user_name'],
        'is_host'   => intval($m['is_host']),
        'joined_at' => $m['joined_at']
    ];
}

// Get shared cart
$cart_q  = $mysqli->query("SELECT * FROM tbl_group_cart WHERE group_token='{$token}' ORDER BY added_at ASC");
$cart    = [];
$total   = 0;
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

$is_host = ($group['host_uid'] == $uid) ? 1 : 0;

echo json_encode([
    'ResponseCode'  => '200',
    'Result'        => 'true',
    'ResponseMsg'   => 'Joined group successfully',
    'group_token'   => $token,
    'is_host'       => $is_host,
    'group_status'  => $group['status'],
    'expires_at'    => $group['expires_at'],
    'rest_id'       => intval($group['rest_id']),
    'rest_name'     => $group['rest_name'],
    'rest_img'      => $group['rest_img'],
    'rest_address'  => $group['rest_address'],
    'host_uid'      => intval($group['host_uid']),
    'member_count'  => count($members),
    'members'       => $members,
    'cart'          => $cart,
    'cart_total'    => number_format($total, 2),
    'currency'      => $set['currency'] ?? '₹'
]);
?>
