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

// Get group info
$group = $mysqli->query("
    SELECT g.*, r.title AS rest_name, r.rimg AS rest_img
    FROM tbl_group_order g
    LEFT JOIN rest_details r ON r.id = g.rest_id
    WHERE g.token='{$token}'
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Group not found']);
    exit;
}

// Validate membership
$member = $mysqli->query("
    SELECT * FROM tbl_group_member
    WHERE group_token='{$token}' AND uid={$uid}
    LIMIT 1
")->fetch_assoc();

if (!$member) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'You are not a member of this group']);
    exit;
}

// Members list
$members_q = $mysqli->query("SELECT * FROM tbl_group_member WHERE group_token='{$token}' ORDER BY is_host DESC, joined_at ASC");
$members   = [];
while ($m = $members_q->fetch_assoc()) {
    $members[] = [
        'uid'       => intval($m['uid']),
        'user_name' => $m['user_name'],
        'is_host'   => intval($m['is_host']),
        'joined_at' => $m['joined_at']
    ];
}

// Cart grouped by member
$cart_q     = $mysqli->query("SELECT * FROM tbl_group_cart WHERE group_token='{$token}' ORDER BY uid ASC, added_at ASC");
$cart       = [];
$cart_by_user = [];
$total      = 0;

while ($c = $cart_q->fetch_assoc()) {
    $item_total = floatval($c['pprice']) * intval($c['pquantity']);
    $total += $item_total;
    $entry = [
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
    $cart[] = $entry;
    $cart_by_user[intval($c['uid'])]['user_name'] = $c['user_name'];
    $cart_by_user[intval($c['uid'])]['items'][]   = $entry;
}

// Format cart_by_user as array
$cart_by_user_arr = [];
foreach ($cart_by_user as $muid => $udata) {
    $user_total = array_sum(array_column($udata['items'], 'item_total'));
    $cart_by_user_arr[] = [
        'uid'        => $muid,
        'user_name'  => $udata['user_name'],
        'items'      => $udata['items'],
        'user_total' => number_format($user_total, 2)
    ];
}

$is_expired = strtotime($group['expires_at']) < time();

echo json_encode([
    'ResponseCode'   => '200',
    'Result'         => 'true',
    'ResponseMsg'    => 'Group cart retrieved',
    'group_token'    => $token,
    'group_status'   => $group['status'],
    'is_expired'     => $is_expired ? 1 : 0,
    'expires_at'     => $group['expires_at'],
    'is_host'        => ($group['host_uid'] == $uid) ? 1 : 0,
    'host_uid'       => intval($group['host_uid']),
    'rest_id'        => intval($group['rest_id']),
    'rest_name'      => $group['rest_name'],
    'rest_img'       => $group['rest_img'],
    'member_count'   => count($members),
    'members'        => $members,
    'cart'           => $cart,
    'cart_by_member' => $cart_by_user_arr,
    'total_items'    => count($cart),
    'cart_total'     => number_format($total, 2),
    'currency'       => $set['currency'] ?? '₹',
    'server_time'    => date('Y-m-d H:i:s')
]);
?>
