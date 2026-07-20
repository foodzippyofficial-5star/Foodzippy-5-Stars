<?php
ini_set('display_errors', 0);
ini_set('display_startup_errors', 0);
error_reporting(E_ALL);

require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/delivery_radius_helper.php';

header('Content-type: application/json');

$raw_input = file_get_contents('php://input');
$data = json_decode($raw_input, true);

if(!is_array($data)) {
    if(!empty(trim((string)$raw_input)) && json_last_error() !== JSON_ERROR_NONE) {
        echo json_encode(array("ResponseCode"=>"400","Result"=>"false","ResponseMsg"=>"Invalid JSON body: ".json_last_error_msg()));
        exit;
    }
    $data = $_POST;
}

function siteURL() {
    $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
        $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
    $domainName = $_SERVER['HTTP_HOST'];
    return $protocol.$domainName;
}

function ensureOrderTimingColumns($mysqli)
{
    $orderTargets = array(
        'estimated_delivery_time' => "ALTER TABLE tbl_order ADD COLUMN estimated_delivery_time INT(11) NOT NULL DEFAULT 0 AFTER schedule_display_time",
        'order_end_time' => "ALTER TABLE tbl_order ADD COLUMN order_end_time DATETIME NULL DEFAULT NULL AFTER estimated_delivery_time",
        'cutlery_needed' => "ALTER TABLE tbl_order ADD COLUMN cutlery_needed TINYINT(1) NOT NULL DEFAULT 0 AFTER order_end_time",
        'doorbell' => "ALTER TABLE tbl_order ADD COLUMN doorbell TINYINT(1) NOT NULL DEFAULT 0 AFTER cutlery_needed",
        'delivery_boy_note' => "ALTER TABLE tbl_order ADD COLUMN delivery_boy_note TEXT NULL DEFAULT NULL AFTER doorbell",
        // Train order fields
        'is_train_order'  => "ALTER TABLE tbl_order ADD COLUMN is_train_order TINYINT(1) NOT NULL DEFAULT 0 AFTER delivery_boy_note",
        'pnr_number'      => "ALTER TABLE tbl_order ADD COLUMN pnr_number VARCHAR(20) NULL DEFAULT NULL AFTER is_train_order",
        'train_number'    => "ALTER TABLE tbl_order ADD COLUMN train_number VARCHAR(20) NULL DEFAULT NULL AFTER pnr_number",
        'train_name'      => "ALTER TABLE tbl_order ADD COLUMN train_name VARCHAR(150) NULL DEFAULT NULL AFTER train_number",
        'train_coach'     => "ALTER TABLE tbl_order ADD COLUMN train_coach VARCHAR(20) NULL DEFAULT NULL AFTER train_name",
        'train_seat_no'   => "ALTER TABLE tbl_order ADD COLUMN train_seat_no VARCHAR(20) NULL DEFAULT NULL AFTER train_coach",
        'platform_no'     => "ALTER TABLE tbl_order ADD COLUMN platform_no VARCHAR(10) NULL DEFAULT NULL AFTER train_seat_no",
        'station_name'      => "ALTER TABLE tbl_order ADD COLUMN station_name VARCHAR(150) NULL DEFAULT NULL AFTER platform_no",
        'razorpay_offer_id' => "ALTER TABLE tbl_order ADD COLUMN razorpay_offer_id VARCHAR(255) NULL DEFAULT NULL AFTER station_name"
    );

    foreach($orderTargets as $column => $alterSql) {
        $check = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE '{$column}'");
        if(!$check || $check->num_rows == 0) {
            $mysqli->query($alterSql);
        }
    }

    $prepCheck = $mysqli->query("SHOW COLUMNS FROM menu_item LIKE 'preparation_time'");
    if(!$prepCheck || $prepCheck->num_rows == 0) {
        $mysqli->query("ALTER TABLE menu_item ADD COLUMN preparation_time INT(11) NOT NULL DEFAULT 0 AFTER price");
    }
}

/**
 * Verify actual charged amount from Razorpay.
 * Returns float (rupees) on success, null on failure or uncaptured payment.
 */
function getRazorpayPaymentAmount($paymentId, $mysqli) {
    $gw = $mysqli->query(
        "SELECT attributes FROM tbl_payment_list WHERE title='Razorpay' AND status=1 LIMIT 1"
    );
    if (!$gw || $gw->num_rows == 0) return null;

    $attributes = $gw->fetch_assoc()['attributes'];
    preg_match('/RaZorpay_key=([^,]+),RaZorpay_secret=(.+)/', $attributes, $m);
    if (count($m) < 3) return null;

    $ch = curl_init('https://api.razorpay.com/v1/payments/' . $paymentId);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_USERPWD        => trim($m[1]) . ':' . trim($m[2]),
        CURLOPT_HTTPHEADER     => ['Content-Type: application/json'],
        CURLOPT_SSL_VERIFYPEER => false,
        CURLOPT_TIMEOUT        => 15,
    ]);
    $response = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    if ($httpCode !== 200) return null;

    $result = json_decode($response, true);
    if (!isset($result['amount']) || $result['status'] !== 'captured') return null;

    return round($result['amount'] / 100, 2); // paise → rupees
}

// Accept both legacy `uid` and new `customer_id` keys.
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = intval($data['uid'] ?? ($data['customer_id'] ?? 0));
}

$auto_assign_info = array('assigned' => false, 'reason' => 'not_attempted');

if($uid <= 0) {
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went Wrong!");
} else {
    ensureOrderTimingColumns($mysqli);

    $vp = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();

    if(empty($vp)) {
        $returnArr = array("ResponseCode"=>"404","Result"=>"false","ResponseMsg"=>"User not found!");
        echo json_encode($returnArr);
        exit;
    }
    
    $wall_amt = number_format((float)($data['wall_amt'] ?? ($data['wallet_amount'] ?? 0)), 2, '.', '');
    $cashback_amount = number_format((float)($data['cashback_amount'] ?? 0), 2, '.', '');
    $total_wallet_deduction = floatval($wall_amt) + floatval($cashback_amount);

    if(floatval($vp['wallet']) >= $total_wallet_deduction) {
        // Existing fields
        $p_method_id = intval($data['p_method_id'] ?? 0);
        $full_address = mysqli_real_escape_string($mysqli, $data['full_address'] ?? ($data['delivery_address'] ?? ''));
        $d_charge = number_format((float)($data['d_charge'] ?? 0), 2, '.', '');
        $cou_id = intval($data['cou_id'] ?? 0);
        $rest_id = intval($data['rest_id'] ?? ($data['restaurant_id'] ?? 0));
        $total_discount_input = $data['Total Discount'] ?? ($data['total_discount'] ?? ($data['totalDiscount'] ?? ($data['cou_amt'] ?? 0)));
        $cou_amt = number_format((float)$total_discount_input, 2, '.', '');  
        $timestamp = date("Y-m-d H:i:s");
        $transaction_id = mysqli_real_escape_string($mysqli, $data['transaction_id'] ?? '');
        $product_total = number_format((float)($data['product_total'] ?? 0), 2, '.', '');
        $product_subtotal = number_format((float)($data['product_subtotal'] ?? ($data['product_total'] ?? 0)), 2, '.', '');
        $a_note = mysqli_real_escape_string($mysqli,$data['a_note'] ?? '');
        
        // NEW FIELDS - Order Type & Takeaway Time
        $order_type = mysqli_real_escape_string($mysqli, $data['order_type'] ?? 'takeaway');
        $takeaway_time = mysqli_real_escape_string($mysqli, $data['takeaway_time'] ?? '');
        
        // SCHEDULING FIELDS
        $is_scheduled = intval($data['is_scheduled'] ?? 0);
        $schedule_date = mysqli_real_escape_string($mysqli, $data['schedule_date'] ?? '');
        $schedule_time = mysqli_real_escape_string($mysqli, $data['schedule_time'] ?? '');
        $schedule_display_date = mysqli_real_escape_string($mysqli, $data['schedule_display_date'] ?? '');
        $schedule_display_time = mysqli_real_escape_string($mysqli, $data['schedule_display_time'] ?? '');

        // DELIVERY PREFERENCE FIELDS
        $cutlery_needed = intval($data['cutlery_needed'] ?? 0) ? 1 : 0;
        $doorbell = intval($data['doorbell'] ?? 0) ? 1 : 0;
        $delivery_boy_note = mysqli_real_escape_string($mysqli, $data['delivery_boy_note'] ?? '');

        // TRAIN ORDER FIELDS
        $is_train_order = (isset($data['is_train_order']) && ($data['is_train_order'] === true || $data['is_train_order'] === 'true' || intval($data['is_train_order']) === 1)) ? 1 : 0;
        $pnr_number   = mysqli_real_escape_string($mysqli, $data['pnr_number']   ?? '');
        $train_number = mysqli_real_escape_string($mysqli, $data['train_number'] ?? '');
        $train_name   = mysqli_real_escape_string($mysqli, $data['train_name']   ?? '');
        $train_coach  = mysqli_real_escape_string($mysqli, $data['train_coach']  ?? ($data['class_coach'] ?? ''));
        $train_seat_no = mysqli_real_escape_string($mysqli, $data['train_seat_no'] ?? ($data['seat_no'] ?? ''));
        $platform_no  = mysqli_real_escape_string($mysqli, $data['platform_no']  ?? '');
        $station_name       = mysqli_real_escape_string($mysqli, $data['station_name'] ?? '');

        // RAZORPAY OFFER FIELD
        $razorpay_offer_id  = mysqli_real_escape_string($mysqli, $data['offer_id'] ?? '');
        
        $vcomissions = $mysqli->query("select * from rest_details where id=".$rest_id."")->fetch_assoc();
        $vcomission = $vcomissions['commission'];
        $tax = number_format((float)($data['tax'] ?? 0), 2, '.', '');
        $tip = number_format((float)($data['tip'] ?? 0), 2, '.', '');
        $rest_charge = number_format((float)($data['rest_charge'] ?? 0), 2, '.', '');
        $atype = mysqli_real_escape_string($mysqli, $data['atype'] ?? 'Delivery');
        $lats = mysqli_real_escape_string($mysqli, $data['lats'] ?? ($data['delivery_lats'] ?? ''));
        $longs = mysqli_real_escape_string($mysqli, $data['longs'] ?? ($data['delivery_longs'] ?? ''));

        if($rest_id <= 0) {
            $returnArr = array("ResponseCode"=>"402","Result"=>"false","ResponseMsg"=>"Restaurant id is required!");
            echo json_encode($returnArr);
            exit;
        }

        if(empty($vcomissions)) {
            $returnArr = array("ResponseCode"=>"404","Result"=>"false","ResponseMsg"=>"Restaurant not found!");
            echo json_encode($returnArr);
            exit;
        }

        $atypeLower = strtolower(trim((string)$atype));
        $orderTypeLower = strtolower(trim((string)$order_type));
        $isTakeawayOrder = in_array($atypeLower, array('takeaway', 'pickup')) || in_array($orderTypeLower, array('takeaway', 'pickup'));

        // Train orders bypass the delivery radius check (delivered to station)
        if(!$isTakeawayOrder && !$is_train_order) {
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
        }

        $ProductData = $data['ProductData'] ?? ($data['items'] ?? array());

        if(!is_array($ProductData) || count($ProductData) == 0) {
            $returnArr = array(
                "ResponseCode"=>"403",
                "Result"=>"false",
                "ResponseMsg"=>"ProductData/items is required!"
            );
            echo json_encode($returnArr);
            exit;
        }

        $delivery_buffer_minutes = 30;
        $max_preparation_time = 0;
        for($i=0;$i<count($ProductData);$i++) {
            $pid = intval($ProductData[$i]['pid'] ?? ($ProductData[$i]['item_id'] ?? 0));
            $item_preparation_time = intval($ProductData[$i]['preparation_time'] ?? 0);

            if($pid > 0) {
                $prepData = $mysqli->query("SELECT preparation_time FROM menu_item WHERE id=".$pid." LIMIT 1")->fetch_assoc();
                if($prepData && isset($prepData['preparation_time'])) {
                    $item_preparation_time = intval($prepData['preparation_time']);
                }
            }

            if($item_preparation_time > $max_preparation_time) {
                $max_preparation_time = $item_preparation_time;
            }
        }

        $estimated_delivery_time = $max_preparation_time + $delivery_buffer_minutes;
        $order_end_time = date("Y-m-d H:i:s", strtotime("+".$estimated_delivery_time." minutes"));

        // ✅ PRE-ORDER: Determine order status based on restaurant hours
        $o_status = 'Pending'; // default
        $is_preorder_allowed = intval($vcomissions['is_preorder'] ?? 0);
        $rest_open_time  = $vcomissions['open_time'] ?? '';
        $rest_close_time = $vcomissions['close_time'] ?? '';

        if($is_preorder_allowed == 1 && !empty($rest_open_time) && !empty($rest_close_time)) {
            $now = date('H:i');
            if($rest_close_time > $rest_open_time) {
                $currently_open = ($now >= $rest_open_time && $now <= $rest_close_time);
            } else {
                // Overnight (e.g. 22:00 – 02:00)
                $currently_open = ($now >= $rest_open_time || $now <= $rest_close_time);
            }
            if(!$currently_open) {
                $o_status = 'PreOrder';
            }
        }

        $table="tbl_order";
        $field_values=array(
            "uid","odate","p_method_id","address","d_charge","cou_id","cou_amt",
            "o_total","subtotal","trans_id","a_note","rest_id","vcommission",
            "wall_amt","tax","tip","rest_charge","lats","longs","atype",
            "o_status","order_type","takeaway_time","is_scheduled","schedule_date","schedule_time",
            "schedule_display_date","schedule_display_time","estimated_delivery_time","order_end_time",
            "cutlery_needed","doorbell","delivery_boy_note",
            "is_train_order","pnr_number","train_number","train_name","train_coach","train_seat_no","platform_no","station_name",
            "razorpay_offer_id"
        );
        // ✅ Calculate o_total server-side (don't trust frontend)
        $o_total = floatval($product_subtotal) - floatval($cou_amt) - floatval($wall_amt) + floatval($tax) + floatval($rest_charge) + floatval($d_charge) + floatval($tip);
        $o_total = number_format($o_total, 2, '.', '');

        // ✅ Razorpay offer verification: if this is a Razorpay payment (pay_...),
        // fetch the actual charged amount from Razorpay and use it as o_total.
        // This ensures the DB reflects the real discounted amount, and prevents fraud.
        $is_verified_razorpay_payment = (!empty($transaction_id) && strpos($transaction_id, 'pay_') === 0);
        if ($is_verified_razorpay_payment) {
            $verified_amount = getRazorpayPaymentAmount($transaction_id, $mysqli);
            if ($verified_amount !== null && $verified_amount > 0) {
                $o_total = number_format($verified_amount, 2, '.', '');
            }
        }

        // ✅ Only persist the Razorpay offer if this order was actually paid via
        // a verified Razorpay transaction. Prevents COD/Wallet orders from carrying
        // a stray offer_id (sent by the app regardless of final payment method)
        // and later showing a bogus "Razorpay discount" on the order details screen.
        if (!$is_verified_razorpay_payment) {
            $razorpay_offer_id = '';
        }

        $data_values=array(
            "$uid","$timestamp","$p_method_id","$full_address","$d_charge","$cou_id","$cou_amt",
            "$o_total","$product_subtotal","$transaction_id","$a_note","$rest_id","$vcomission",
            "$wall_amt","$tax","$tip","$rest_charge","$lats","$longs","$atype",
            "$o_status","$order_type","$takeaway_time","$is_scheduled","$schedule_date","$schedule_time",
            "$schedule_display_date","$schedule_display_time","$estimated_delivery_time","$order_end_time",
            "$cutlery_needed","$doorbell","$delivery_boy_note",
            "$is_train_order","$pnr_number","$train_number","$train_name","$train_coach","$train_seat_no","$platform_no","$station_name",
            "$razorpay_offer_id"
        );
        
        $h = new Resteggy();
        $oid = $h->restinsertdata_Api_Id($field_values,$data_values,$table);

        // FCM: regular order placed -> notify vendor.
        notifyVendorOrderPlaced($mysqli, 'regular', $oid, $rest_id, $uid);

        // Auto-assign nearest available rider
        $auto_assign_info = autoAssignRegularOrderRider($mysqli, $oid, $rest_id);
        if(!empty($auto_assign_info['assigned'])) {
            notifyRiderOrderAssigned($mysqli, 'regular', $oid, $auto_assign_info['rider_id'], $rest_id);
        }

        // Order Products Loop (unchanged)

        for($i=0;$i<count($ProductData);$i++) {
            $title = mysqli_real_escape_string($mysqli,$ProductData[$i]['title'] ?? ($ProductData[$i]['item_name'] ?? 'Item'));
            $cost = number_format((float)($ProductData[$i]['cost'] ?? ($ProductData[$i]['price'] ?? 0)), 2, '.', '');
            $qty = intval($ProductData[$i]['qty'] ?? ($ProductData[$i]['quantity'] ?? 1));

            if(array_key_exists('addon', $ProductData[$i])) {
                $addon = $ProductData[$i]['addon'];
            } else {
                $addon = '';
            }
            $is_veg = $ProductData[$i]['type'] ?? ($ProductData[$i]['is_veg'] ?? 0);
            $pid = intval($ProductData[$i]['pid'] ?? ($ProductData[$i]['item_id'] ?? 0));

            $table="tbl_order_product";
            $field_values=array("oid","pquantity","ptitle","addon","is_veg","pprice","pid");
            $data_values=array("$oid","$qty","$title","$addon","$is_veg","$cost","$pid");
            
            $h = new Resteggy();
            $h->restinsertdata_Api($field_values,$data_values,$table);
        }

        // Wallet Deduction (wallet + cashback usage)
        $wallet_after_deduct = floatval($vp['wallet']);
        if($total_wallet_deduction > 0) {
            $wallet_after_deduct = floatval($vp['wallet']) - $total_wallet_deduction;
            $table="tbl_user";
            $field = array('wallet'=>"$wallet_after_deduct");
            $where = "where id=".$uid."";
            $h = new Resteggy();
            $check = $h->RestupdateData_Api($field,$table,$where);

            $table="wallet_report";
            $field_values=array("uid","message","status","amt","tdate");

            if(floatval($wall_amt) > 0) {
                $data_values=array("$uid",'Wallet Used in Order Id#'.$oid,'Debit',"$wall_amt","$timestamp");
                $h = new Resteggy();
                $checks = $h->restinsertdata_Api($field_values,$data_values,$table);
            }

            if(floatval($cashback_amount) > 0) {
                $data_values=array("$uid",'Cashback Used in Order Id#'.$oid,'Debit',"$cashback_amount","$timestamp");
                $h = new Resteggy();
                $checks = $h->restinsertdata_Api($field_values,$data_values,$table);
            }
        }

        // ✅ Cashback Earning: Calculate and credit cashback for this order
        $cashback_earned = 0;
        $cashback_percentage = 0;
        $cashback_type_label = '';

        $cb_config = $mysqli->query("SELECT cashback_percentage FROM tbl_cashback_config WHERE rest_id = " . $rest_id . " AND is_default = 0 LIMIT 1");
        if($cb_config && $cb_config->num_rows > 0) {
            $cashback_percentage = floatval($cb_config->fetch_assoc()['cashback_percentage']);
            $cashback_type_label = 'Restaurant Cashback';
        } else {
            $cb_default = $mysqli->query("SELECT cashback_percentage FROM tbl_cashback_config WHERE is_default = 1 LIMIT 1");
            if($cb_default && $cb_default->num_rows > 0) {
                $cashback_percentage = floatval($cb_default->fetch_assoc()['cashback_percentage']);
                $cashback_type_label = 'Order Cashback';
            }
        }

        if($cashback_percentage > 0 && floatval($product_total) > 0) {
            $cashback_earned = round(floatval($product_total) * ($cashback_percentage / 100), 2);

            // Credit cashback to user wallet
            $new_wallet = $wallet_after_deduct + $cashback_earned;
            $mysqli->query("UPDATE tbl_user SET wallet = " . $new_wallet . " WHERE id = " . $uid);

            // Record in wallet_report
            $cb_timestamp = date("Y-m-d H:i:s");
            $cb_message = $mysqli->real_escape_string($cashback_type_label . ' - Order #' . $oid . ' (' . $cashback_percentage . '%)');
            $mysqli->query("INSERT INTO wallet_report (uid, message, status, amt, tdate) VALUES (" . $uid . ", '" . $cb_message . "', 'Credit', " . $cashback_earned . ", '" . $cb_timestamp . "')");
        }

        // Customer Push Notification — queued (was inline curl_exec)
        $udata = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
        $name = $udata['name'];

        sendOneSignalNotificationByTag(
            $set['one_key'],
            $set['one_hash'],
            'userid',
            $uid,
            "Order Received!!",
            $name.', Your Order #'.$oid.' Has Been Received.',
            array("order_id" => $oid, "type" => 'normal'),
            siteURL().'/eatggy/order_process_img/received.png'
        );

        // Restaurant Push Notification — queued (was inline curl_exec)
        sendOneSignalNotificationByTag(
            $set['s_key'],
            $set['s_hash'],
            'storeid',
            $rest_id,
            "Order Received!!",
            'New Order #'.$oid.' Has Been Received.',
            array("order_id" => $oid, "type" => 'normal'),
            siteURL().'/multistore/order_process_img/received.png'
        );

        // Restaurant Notification (unchanged)
        $timestamp = date("Y-m-d H:i:s");
        $title_mains = "Order Received!!";
        $descriptions = 'New Order #'.$oid.' Has Been Received.';

        $table="tbl_snoti";
        $field_values=array("sid","datetime","title","description");
        $data_values=array("$rest_id","$timestamp","$title_mains","$descriptions");
        $h = new Resteggy();
        $h->restinsertdata_Api($field_values,$data_values,$table);

        // Current cashback balance = cashback credits - cashback debits
        $cashback_balance = 0;
        $cb_balance_query = $mysqli->query("SELECT
            SUM(CASE WHEN status='Credit' THEN amt ELSE 0 END) AS credit_total,
            SUM(CASE WHEN status='Debit' THEN amt ELSE 0 END) AS debit_total
            FROM wallet_report
            WHERE uid = " . $uid . "
            AND (
                message LIKE '%Cashback%'
                OR message LIKE '%cashback%'
            )
        ");
        if($cb_balance_query && $cb_balance_query->num_rows > 0) {
            $cb_row = $cb_balance_query->fetch_assoc();
            $cashback_balance = floatval($cb_row['credit_total'] ?? 0) - floatval($cb_row['debit_total'] ?? 0);
            if($cashback_balance < 0) {
                $cashback_balance = 0;
            }
        }

        // SUCCESS RESPONSE WITH NEW FIELDS
        $tbwallet = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
        $returnArr = array(
            "ResponseCode"=>"200",
            "Result"=>"true",
            "ResponseMsg"=> ($o_status == 'PreOrder') ? "Pre-Order Placed Successfully!!! Your order will be processed when the restaurant opens." : "Order Placed Successfully!!!",
            "wallet"=>$tbwallet['wallet'],
            "order_id" =>$oid,
            "cashback_amount" => floatval($cashback_amount),
            "current_cashback_balance" => round($cashback_balance, 2),
            "cashback_earned" => floatval($cashback_earned),
            "cashback_percentage" => floatval($cashback_percentage),
            "cashback_message" => $cashback_earned > 0 ? "₹" . $cashback_earned . " cashback has been added to your wallet!" : "No cashback earned for this order.",
            "delivery_radius_km" => number_format((float)zr_get_delivery_radius_km($vcomissions), 2, '.', ''),
            "o_status" => $o_status,
            "is_preorder" => ($o_status == 'PreOrder') ? 1 : 0,
            "rest_opens_at" => ($o_status == 'PreOrder') ? $rest_open_time : '',
            "razorpay_offer_id" => $razorpay_offer_id,
            "order_type" => $order_type,
            "takeaway_time" => $takeaway_time,
            "is_train_order" => $is_train_order,
            "train_details" => $is_train_order ? array(
                "pnr_number"   => $pnr_number,
                "train_number" => $train_number,
                "train_name"   => $train_name,
                "train_coach"  => $train_coach,
                "train_seat_no"=> $train_seat_no,
                "platform_no"  => $platform_no,
                "station_name" => $station_name
            ) : null,
            "is_scheduled" => $is_scheduled,
            "schedule_date" => $schedule_date,
            "schedule_time" => $schedule_time,
            "schedule_display_date" => $schedule_display_date,
            "schedule_display_time" => $schedule_display_time,
            "estimated_delivery_time" => intval($estimated_delivery_time),
            "order_end_time" => $order_end_time,
            "current_server_time" => date("Y-m-d H:i:s"),
            "auto_assignment" => array(
                "is_assigned" => $auto_assign_info['assigned'] ? 1 : 0,
                "rider_id" => $auto_assign_info['assigned'] ? $auto_assign_info['rider_id'] : 0,
                "rider_name" => $auto_assign_info['assigned'] ? $auto_assign_info['rider_name'] : '',
                "distance_km" => $auto_assign_info['assigned'] ? $auto_assign_info['distance_km'] : 0,
                "source" => $auto_assign_info['assigned'] ? ($auto_assign_info['source'] ?? '') : '',
                "active_orders" => $auto_assign_info['assigned'] ? ($auto_assign_info['active_orders'] ?? 0) : 0,
                "reason" => $auto_assign_info['assigned'] ? "assigned" : ($auto_assign_info['reason'] ?? 'not_assigned')
            )
        );
    } else {
        $tbwallet = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
        $returnArr = array(
            "ResponseCode"=>"200",
            "Result"=>"false",
            "ResponseMsg"=>"Wallet Balance Not There As Per Order Refresh One Time Screen!!!",
            "wallet"=>$tbwallet['wallet']
        );  
    }
}

echo json_encode($returnArr);
?>
