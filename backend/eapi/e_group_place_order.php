<?php
ini_set('display_errors', 0);
error_reporting(E_ALL);
header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/Resteggy.php';
require dirname(dirname(__FILE__)) . '/include/auto_assign_delivery.php';
require dirname(dirname(__FILE__)) . '/include/notification_events.php';
require dirname(dirname(__FILE__)) . '/include/delivery_radius_helper.php';

function siteURL() {
    $protocol = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
    return $protocol . '://' . $_SERVER['HTTP_HOST'];
}

$input = json_decode(file_get_contents('php://input'), true);

$token        = isset($input['token'])        ? $GLOBALS['mysqli']->real_escape_string(trim($input['token'])) : '';
$jwt_claims   = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($input['uid']) ? intval($input['uid']) : 0;
}
$p_method_id  = isset($input['p_method_id'])  ? intval($input['p_method_id'])  : 0;
$full_address = isset($input['full_address']) ? $GLOBALS['mysqli']->real_escape_string($input['full_address']) : '';
$d_charge     = number_format((float)($input['d_charge'] ?? 0), 2, '.', '');
$tax          = number_format((float)($input['tax'] ?? 0), 2, '.', '');
$tip          = number_format((float)($input['tip'] ?? 0), 2, '.', '');
$rest_charge  = number_format((float)($input['rest_charge'] ?? 0), 2, '.', '');
$wall_amt     = number_format((float)($input['wall_amt'] ?? 0), 2, '.', '');
$cou_id       = intval($input['cou_id'] ?? 0);
$cou_amt      = number_format((float)($input['cou_amt'] ?? 0), 2, '.', '');
$transaction_id = $GLOBALS['mysqli']->real_escape_string($input['transaction_id'] ?? '');
$atype        = $GLOBALS['mysqli']->real_escape_string($input['atype'] ?? 'Delivery');
$lats         = $GLOBALS['mysqli']->real_escape_string($input['lats'] ?? '');
$longs        = $GLOBALS['mysqli']->real_escape_string($input['longs'] ?? '');
$a_note       = $GLOBALS['mysqli']->real_escape_string($input['a_note'] ?? 'Group Order');

if (empty($token) || $uid <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'token and uid required']);
    exit;
}

// Validate group — must be locked or active, not expired
$group = $GLOBALS['mysqli']->query("
    SELECT * FROM tbl_group_order
    WHERE token='{$token}' AND status IN ('active','locked') AND expires_at > NOW()
    LIMIT 1
")->fetch_assoc();

if (!$group) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Group not found, already completed, or expired']);
    exit;
}

// Only host can place order
if ($group['host_uid'] != $uid) {
    echo json_encode(['ResponseCode' => '403', 'Result' => 'false', 'ResponseMsg' => 'Only the group host can place the final order']);
    exit;
}

$rest_id = intval($group['rest_id']);

// Get cart items
$cart_q = $GLOBALS['mysqli']->query("SELECT * FROM tbl_group_cart WHERE group_token='{$token}'");
if (!$cart_q || $cart_q->num_rows == 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'Cart is empty']);
    exit;
}

$cart_items = [];
while ($c = $cart_q->fetch_assoc()) {
    $cart_items[] = $c;
}

// Compute totals
$product_total = 0;
foreach ($cart_items as $c) {
    $product_total += floatval($c['pprice']) * intval($c['pquantity']);
}
$product_total = number_format($product_total, 2, '.', '');

// Validate user wallet for deduction
$vp = $GLOBALS['mysqli']->query("SELECT * FROM tbl_user WHERE id={$uid} LIMIT 1")->fetch_assoc();
if (!$vp) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Host user not found']);
    exit;
}

$vcomissions = $GLOBALS['mysqli']->query("SELECT * FROM rest_details WHERE id={$rest_id} LIMIT 1")->fetch_assoc();
if (!$vcomissions) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Restaurant not found']);
    exit;
}

$vcommission = $vcomissions['commission'];
$timestamp   = date('Y-m-d H:i:s');

// Determine order status (PreOrder check)
$o_status = 'Pending';
if (!empty($vcomissions['is_preorder']) && intval($vcomissions['is_preorder']) == 1) {
    $now = date('H:i');
    $open_time  = $vcomissions['open_time']  ?? '';
    $close_time = $vcomissions['close_time'] ?? '';
    if (!empty($open_time) && !empty($close_time)) {
        if ($close_time > $open_time) {
            $open_now = ($now >= $open_time && $now <= $close_time);
        } else {
            $open_now = ($now >= $open_time || $now <= $close_time);
        }
        if (!$open_now) {
            $o_status = 'PreOrder';
        }
    }
}

// Estimated delivery time
$max_prep = 0;
foreach ($cart_items as $c) {
    if ($c['pid'] > 0) {
        $pd = $GLOBALS['mysqli']->query("SELECT preparation_time FROM menu_item WHERE id=" . intval($c['pid']) . " LIMIT 1")->fetch_assoc();
        if ($pd && intval($pd['preparation_time']) > $max_prep) {
            $max_prep = intval($pd['preparation_time']);
        }
    }
}
$estimated_delivery_time = $max_prep + 30;
$order_end_time = date('Y-m-d H:i:s', strtotime("+{$estimated_delivery_time} minutes"));

// Insert order
$h = new Resteggy();
$order_note = $GLOBALS['mysqli']->real_escape_string('Group Order [Token:' . $token . '] - ' . $a_note);

$field_values = [
    "uid","odate","p_method_id","address","d_charge","cou_id","cou_amt",
    "o_total","subtotal","trans_id","a_note","rest_id","vcommission",
    "wall_amt","tax","tip","rest_charge","lats","longs","atype",
    "o_status","order_type","estimated_delivery_time","order_end_time"
];
$data_values = [
    "$uid","$timestamp","$p_method_id","$full_address","$d_charge","$cou_id","$cou_amt",
    "$product_total","$product_total","$transaction_id","$order_note","$rest_id","$vcommission",
    "$wall_amt","$tax","$tip","$rest_charge","$lats","$longs","$atype",
    "$o_status","delivery","$estimated_delivery_time","$order_end_time"
];

$oid = $h->restinsertdata_Api_Id($field_values, $data_values, 'tbl_order');

// Insert all cart items as order products
foreach ($cart_items as $c) {
    $ptitle = $GLOBALS['mysqli']->real_escape_string($c['ptitle']);
    $addon  = $GLOBALS['mysqli']->real_escape_string($c['addon']);
    $pprice = floatval($c['pprice']);
    $qty    = intval($c['pquantity']);
    $pid    = intval($c['pid']);
    $is_veg = intval($c['is_veg']);

    $h2 = new Resteggy();
    $h2->restinsertdata_Api(
        ["oid","pquantity","ptitle","addon","is_veg","pprice","pid"],
        [$oid, $qty, $ptitle, $addon, $is_veg, $pprice, $pid],
        "tbl_order_product"
    );
}

// Deduct wallet if used
if (floatval($wall_amt) > 0) {
    $new_wallet = floatval($vp['wallet']) - floatval($wall_amt);
    $GLOBALS['mysqli']->query("UPDATE tbl_user SET wallet={$new_wallet} WHERE id={$uid}");
    $h3 = new Resteggy();
    $h3->restinsertdata_Api(
        ["uid","message","status","amt","tdate"],
        [$uid, "Group Order Wallet Used #" . $oid, "Debit", $wall_amt, $timestamp],
        "wallet_report"
    );
}

// Mark group as completed
$GLOBALS['mysqli']->query("UPDATE tbl_group_order SET status='completed' WHERE token='{$token}'");

// Notify vendor
notifyVendorOrderPlaced($GLOBALS['mysqli'], 'regular', $oid, $rest_id, $uid);

// Auto-assign rider
$auto_assign_info = autoAssignRegularOrderRider($GLOBALS['mysqli'], $oid, $rest_id);
if (!empty($auto_assign_info['assigned'])) {
    notifyRiderOrderAssigned($GLOBALS['mysqli'], 'regular', $oid, $auto_assign_info['rider_id'], $rest_id);
}

// Push notification to customer — queued (was inline curl_exec)
$udata = $GLOBALS['mysqli']->query("SELECT * FROM tbl_user WHERE id={$uid} LIMIT 1")->fetch_assoc();
sendOneSignalNotificationByTag(
    $set['one_key'],
    $set['one_hash'],
    'userid',
    $uid,
    "Group Order Confirmed!",
    ($udata['name'] ?? 'User') . ", Your Group Order #" . $oid . " Has Been Placed!",
    ["order_id" => $oid, "type" => "group"]
);

$updated_wallet = $GLOBALS['mysqli']->query("SELECT wallet FROM tbl_user WHERE id={$uid} LIMIT 1")->fetch_assoc();

echo json_encode([
    'ResponseCode'           => '200',
    'Result'                 => 'true',
    'ResponseMsg'            => ($o_status === 'PreOrder') ? 'Group Pre-Order placed successfully!' : 'Group Order placed successfully!',
    'order_id'               => intval($oid),
    'group_token'            => $token,
    'o_status'               => $o_status,
    'is_preorder'            => ($o_status === 'PreOrder') ? 1 : 0,
    'wallet'                 => $updated_wallet['wallet'],
    'cart_total'             => $product_total,
    'estimated_delivery_time'=> intval($estimated_delivery_time),
    'order_end_time'         => $order_end_time,
    'currency'               => $set['currency'] ?? '₹',
    'auto_assignment'        => [
        'is_assigned' => $auto_assign_info['assigned'] ? 1 : 0,
        'rider_id'    => $auto_assign_info['assigned'] ? $auto_assign_info['rider_id'] : 0,
        'rider_name'  => $auto_assign_info['assigned'] ? $auto_assign_info['rider_name'] : ''
    ]
]);
?>
