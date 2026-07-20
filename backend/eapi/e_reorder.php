<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';
require dirname( dirname(__FILE__) ).'/include/delivery_radius_helper.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';

header('Content-type: text/json');
$data = json_decode(file_get_contents('php://input'), true);

ini_set('display_errors', 1); 
ini_set('display_startup_errors', 1); 
error_reporting(E_ALL);

function siteURL() {
    $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
        $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
    $domainName = $_SERVER['HTTP_HOST'];
    return $protocol.$domainName;
}

// Validate Input
if(empty($data['uid']) || empty($data['order_id'])) {
    $returnArr = array(
        "ResponseCode"=>"401",
        "Result"=>"false",
        "ResponseMsg"=>"User ID and Order ID are required!"
    );
    echo json_encode($returnArr);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
} else {
    $uid = $data['uid'];
}
$old_order_id = $data['order_id'];

// Fetch Old Order Details
$old_order = $mysqli->query("SELECT * FROM tbl_order WHERE id=".$old_order_id." AND uid=".$uid."")->fetch_assoc();

if(!$old_order) {
    $returnArr = array(
        "ResponseCode"=>"404",
        "Result"=>"false",
        "ResponseMsg"=>"Order not found!"
    );
    echo json_encode($returnArr);
    exit;
}

// Fetch Old Order Products
$old_products = $mysqli->query("SELECT * FROM tbl_order_product WHERE oid=".$old_order_id."");

if($old_products->num_rows == 0) {
    $returnArr = array(
        "ResponseCode"=>"404",
        "Result"=>"false",
        "ResponseMsg"=>"Order products not found!"
    );
    echo json_encode($returnArr);
    exit;
}

// Get User Wallet Balance
$user = $mysqli->query("SELECT * FROM tbl_user WHERE id=".$uid."")->fetch_assoc();

// Get Payment Method from Request (or use old order's payment method)
$p_method_id = isset($data['p_method_id']) ? $data['p_method_id'] : $old_order['p_method_id'];

// Get Address from Request (or use old order's address)
$full_address = isset($data['full_address']) ? mysqli_real_escape_string($mysqli, $data['full_address']) : $old_order['address'];

// Get Order Type and Takeaway Time from Request (or use old order's values)
$order_type = isset($data['order_type']) ? mysqli_real_escape_string($mysqli, $data['order_type']) : $old_order['order_type'];
$takeaway_time = isset($data['takeaway_time']) ? mysqli_real_escape_string($mysqli, $data['takeaway_time']) : $old_order['takeaway_time'];

// Get other details from old order
$d_charge = number_format((float)$old_order['d_charge'], 2, '.', '');
$cou_id = $old_order['cou_id'];
$cou_amt = number_format((float)$old_order['cou_amt'], 2, '.', '');
$rest_id = $old_order['rest_id'];
$product_total = number_format((float)$old_order['o_total'], 2, '.', '');
$product_subtotal = number_format((float)$old_order['subtotal'], 2, '.', '');
$tax = $old_order['tax'];
$tip = $old_order['tip'];
$rest_charge = $old_order['rest_charge'];
$wall_amt = number_format((float)$old_order['wall_amt'], 2, '.', '');
$atype = isset($data['atype']) ? $data['atype'] : $old_order['atype'];
$lats = isset($data['lats']) ? $data['lats'] : $old_order['lats'];
$longs = isset($data['longs']) ? $data['longs'] : $old_order['longs'];
$a_note = isset($data['a_note']) ? mysqli_real_escape_string($mysqli, $data['a_note']) : $old_order['a_note'];

// Generate new transaction ID
$transaction_id = "REORDER_" . time() . "_" . rand(1000, 9999);
$timestamp = date("Y-m-d H:i:s");

// Check Wallet Balance
if($user['wallet'] < $wall_amt) {
    $returnArr = array(
        "ResponseCode"=>"402",
        "Result"=>"false",
        "ResponseMsg"=>"Insufficient wallet balance! Please add money to your wallet.",
        "wallet"=>$user['wallet'],
        "required_amount"=>$wall_amt
    );
    echo json_encode($returnArr);
    exit;
}

// Get Restaurant Commission
$vcomissions = $mysqli->query("SELECT * FROM rest_details WHERE id=".$rest_id."")->fetch_assoc();
$deliveryRadiusKm = !empty($vcomissions) ? zr_get_delivery_radius_km($vcomissions) : 0;

if(empty($vcomissions)) {
    $returnArr = array(
        "ResponseCode"=>"404",
        "Result"=>"false",
        "ResponseMsg"=>"Restaurant not found!"
    );
    echo json_encode($returnArr);
    exit;
}

$atypeLower = strtolower(trim((string)$atype));
$orderTypeLower = strtolower(trim((string)$order_type));
$isTakeawayOrder = in_array($atypeLower, array('takeaway', 'pickup')) || in_array($orderTypeLower, array('takeaway', 'pickup'));

if(!$isTakeawayOrder) {
    $coverage = zr_check_restaurant_delivery_coverage($vcomissions, $lats, $longs);

    if($coverage['distance_km'] === null) {
        $returnArr = array(
            "ResponseCode"=>"402",
            "Result"=>"false",
            "ResponseMsg"=>"Delivery location is required!"
        );
        echo json_encode($returnArr);
        exit;
    }

    if(!$coverage['allowed']) {
        $returnArr = array(
            "ResponseCode"=>"403",
            "Result"=>"false",
            "ResponseMsg"=>"Restaurant not available in your area",
            "delivery_radius_km"=>number_format((float)$coverage['radius_km'], 2, '.', ''),
            "your_distance_km"=>number_format((float)$coverage['distance_km'], 2, '.', '')
        );
        echo json_encode($returnArr);
        exit;
    }

    $deliveryRadiusKm = $coverage['radius_km'];
}

$vcomission = $vcomissions['commission'];

// Insert New Order
$table = "tbl_order";
$field_values = array(
    "uid","odate","p_method_id","address","d_charge","cou_id","cou_amt",
    "o_total","subtotal","trans_id","a_note","rest_id","vcommission",
    "wall_amt","tax","tip","rest_charge","lats","longs","atype",
    "order_type","takeaway_time"
);
$data_values = array(
    "$uid","$timestamp","$p_method_id","$full_address","$d_charge","$cou_id","$cou_amt",
    "$product_total","$product_subtotal","$transaction_id","$a_note","$rest_id","$vcomission",
    "$wall_amt","$tax","$tip","$rest_charge","$lats","$longs","$atype",
    "$order_type","$takeaway_time"
);

$h = new Resteggy();
$new_order_id = $h->restinsertdata_Api_Id($field_values, $data_values, $table);

// Insert Order Products from Old Order
while($product = $old_products->fetch_assoc()) {
    $table = "tbl_order_product";
    $field_values = array("oid","pquantity","ptitle","addon","is_veg","pprice","pid");
    $data_values = array(
        "$new_order_id",
        $product['pquantity'],
        mysqli_real_escape_string($mysqli, $product['ptitle']),
        mysqli_real_escape_string($mysqli, $product['addon']),
        $product['is_veg'],
        $product['pprice'],
        $product['pid']
    );
    
    $h = new Resteggy();
    $h->restinsertdata_Api($field_values, $data_values, $table);
}

// Wallet Deduction
if($wall_amt != 0) {
    $new_wallet = intval($user['wallet']) - intval($wall_amt);
    
    $table = "tbl_user";
    $field = array('wallet'=>"$new_wallet");
    $where = "where id=".$uid."";
    $h = new Resteggy();
    $h->RestupdateData_Api($field, $table, $where);
    
    // Wallet Report Entry
    $table = "wallet_report";
    $field_values = array("uid","message","status","amt","tdate");
    $data_values = array("$uid",'Wallet Used in Reorder #'.$new_order_id,'Debit',"$wall_amt","$timestamp");
    $h = new Resteggy();
    $h->restinsertdata_Api($field_values, $data_values, $table);
}

// Customer Push Notification — queued (was inline curl_exec)
$udata = $mysqli->query("SELECT * FROM tbl_user WHERE id=".$uid."")->fetch_assoc();
$name = $udata['name'];

sendOneSignalNotificationByTag(
    $set['one_key'],
    $set['one_hash'],
    'userid',
    $uid,
    "Reorder Received!!",
    $name.', Your Reorder #'.$new_order_id.' Has Been Received.',
    array("order_id" => $new_order_id, "type" => 'normal'),
    siteURL().'/eatggy/order_process_img/received.png'
);

// Restaurant Push Notification — queued (was inline curl_exec)
sendOneSignalNotificationByTag(
    $set['s_key'],
    $set['s_hash'],
    'storeid',
    $rest_id,
    "Reorder Received!!",
    'New Reorder #'.$new_order_id.' Has Been Received.',
    array("order_id" => $new_order_id, "type" => 'normal'),
    siteURL().'/multistore/order_process_img/received.png'
);

// Restaurant Notification Entry
$title_mains = "Reorder Received!!";
$descriptions = 'New Reorder #'.$new_order_id.' Has Been Received.';

$table = "tbl_snoti";
$field_values = array("sid","datetime","title","description");
$data_values = array("$rest_id","$timestamp","$title_mains","$descriptions");
$h = new Resteggy();
$h->restinsertdata_Api($field_values, $data_values, $table);

// Get Updated Wallet Balance
$updated_user = $mysqli->query("SELECT * FROM tbl_user WHERE id=".$uid."")->fetch_assoc();

// Success Response
$returnArr = array(
    "ResponseCode"=>"200",
    "Result"=>"true",
    "ResponseMsg"=>"Reorder Placed Successfully!!!",
    "wallet"=>$updated_user['wallet'],
    "old_order_id"=>$old_order_id,
    "new_order_id"=>$new_order_id,
    "order_type"=>$order_type,
    "takeaway_time"=>$takeaway_time,
    "transaction_id"=>$transaction_id,
    "delivery_radius_km"=>number_format((float)$deliveryRadiusKm, 2, '.', '')
);

echo json_encode($returnArr);
?>
