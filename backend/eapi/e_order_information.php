<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/delivery_radius_helper.php';
ini_set('display_errors', 0);
ini_set('display_startup_errors', 0);
ini_set('log_errors', 1);
error_reporting(E_ALL);
header('Content-type: application/json');
$data = json_decode(file_get_contents('php://input'), true);
$orderid = isset($data['orderid']) ? (int)$data['orderid'] : 0;
if($orderid <= 0)
{
	$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong  try again !");
}
else 
{
	$order_q = $mysqli->query("select * from tbl_order where id=".$orderid." limit 1");
	if(!$order_q || $order_q->num_rows == 0)
	{
		$returnArr = array("ResponseCode"=>"404","Result"=>"false","ResponseMsg"=>"Order not found!");
		echo json_encode($returnArr);
		exit;
	}

	$olist = $order_q->fetch_assoc();
	$pol= array();
	$zol = array();
	
	
		$pol['order_id'] = $olist['id'];
		$restdata = $mysqli->query("select * from rest_details where id=".$olist['rest_id']." limit 1")->fetch_assoc();
		$riderdata = null;
		if(isset($olist['rid']) && (int)$olist['rid'] > 0)
		{
			$riderdata = $mysqli->query("select * from tbl_rider where id=".(int)$olist['rid']." limit 1")->fetch_assoc();
		}
		$pol['rest_name'] = ($restdata && isset($restdata['title'])) ? $restdata['title'] : '';
		$pol['rest_address'] = ($restdata && isset($restdata['full_address'])) ? $restdata['full_address'] : '';
		$pol['rest_img'] = ($restdata && isset($restdata['rimg'])) ? $restdata['rimg'] : '';
		$pol['rest_logo'] = ($restdata && isset($restdata['rlogo'])) ? $restdata['rlogo'] : '';
		$pol['delivery_radius_km'] = !empty($restdata) ? number_format((float)zr_get_delivery_radius_km($restdata), 2, '.', '') : '0.00';
		
		// ✅ PRE-ORDER: Auto-convert PreOrder → Pending when restaurant is now open
		$current_o_status = $olist['o_status'];
		if($current_o_status == 'PreOrder') {
			$rest_open_time  = $restdata['open_time'] ?? '';
			$rest_close_time = $restdata['close_time'] ?? '';
			$now = date('H:i');
			$restaurant_is_open_now = false;
			if(!empty($rest_open_time) && !empty($rest_close_time)) {
				if($rest_close_time > $rest_open_time) {
					$restaurant_is_open_now = ($now >= $rest_open_time && $now <= $rest_close_time);
				} else {
					$restaurant_is_open_now = ($now >= $rest_open_time || $now <= $rest_close_time);
				}
			}
			if($restaurant_is_open_now) {
				// Auto-convert PreOrder to Pending
				$mysqli->query("UPDATE tbl_order SET o_status='Pending' WHERE id=".$orderid."");
				$current_o_status = 'Pending';
			}
		}
		
		$pol['address_type'] = $olist['atype'];
		$pol['cust_address'] = $olist['address'];
		$subtotal = isset($olist['subtotal']) ? (float)$olist['subtotal'] : 0;
		$delivery_charge = isset($olist['d_charge']) ? (float)$olist['d_charge'] : 0;
		$tax_amount = isset($olist['tax']) ? (float)$olist['tax'] : 0;
		$rider_tip = isset($olist['tip']) ? (float)$olist['tip'] : 0;
		$rest_charge = isset($olist['rest_charge']) ? (float)$olist['rest_charge'] : 0;
		$wallet_amount = isset($olist['wall_amt']) ? (float)$olist['wall_amt'] : 0;
		$coupon_amount = isset($olist['cou_amt']) ? (float)$olist['cou_amt'] : 0;

		// Fetch surcharge from tbl_setting
		$setting_row = $mysqli->query("SELECT surcharge FROM tbl_setting LIMIT 1")->fetch_assoc();
		$surcharge_list = [];
		$total_surcharge = 0;
		if(!empty($setting_row['surcharge'])) {
			$decoded = json_decode($setting_row['surcharge'], true);
			if(is_array($decoded)) {
				foreach($decoded as $s) {
					$s_amount = floatval($s['amount'] ?? 0);
					$surcharge_list[] = [
						'title'  => $s['title'] ?? '',
						'amount' => $s_amount
					];
					$total_surcharge += $s_amount;
				}
			}
		}

		$calculated_total = ($subtotal + $delivery_charge + $tax_amount + $rider_tip + $rest_charge + $total_surcharge) - ($wallet_amount + $coupon_amount);
		if($calculated_total < 0)
		{
			$calculated_total = 0;
		}

		// Use the Razorpay-verified o_total saved in DB (covers offer discounts applied by Razorpay).
		// Fall back to recalculated total only if o_total is not set.
		$db_order_total = isset($olist['o_total']) ? (float)$olist['o_total'] : 0;
		$final_order_total = $db_order_total > 0 ? $db_order_total : $calculated_total;

		$pol['subtotal'] = $olist['subtotal'];
		$pol['order_total'] = number_format($final_order_total, 2, '.', '');
		$pol['delivery_charge'] = $olist['d_charge'];
		$pol['tax'] = $olist['tax'];
		$pol['rider_tip'] = $olist['tip'];
		$pol['rest_charge'] = $olist['rest_charge'];
		$pol['wall_amt'] = $olist['wall_amt'];
		$pol['cou_amt'] = $olist['cou_amt'];
		$pol['coupon_title'] = '';
		$pol['surcharge_list'] = $surcharge_list;
		$pol['total_surcharge'] = number_format($total_surcharge, 2, '.', '');

		// ── Razorpay Offer ───────────────────────────────────────────────────────
		$razorpay_offer_id          = $olist['razorpay_offer_id'] ?? '';
		$razorpay_offer_title       = '';
		$razorpay_offer_description = '';
		$razorpay_payment_method    = '';
		$razorpay_discount_amount   = 0.00;

		// Only show Razorpay offer/discount info for orders actually paid via a
		// verified Razorpay transaction (trans_id starts with 'pay_'). Prevents
		// COD/Wallet orders with a stray razorpay_offer_id from displaying a
		// bogus discount.
		$is_verified_razorpay_order = (!empty($olist['trans_id']) && strpos($olist['trans_id'], 'pay_') === 0);
		if (!$is_verified_razorpay_order) {
			$razorpay_offer_id = '';
		}

		if (!empty($razorpay_offer_id)) {
			// Look up offer details from our offers table
			$offer_safe = $mysqli->real_escape_string($razorpay_offer_id);
			$offer_q    = $mysqli->query("SELECT * FROM tbl_razorpay_offer WHERE offer_id = '$offer_safe' LIMIT 1");
			if ($offer_q && $offer_q->num_rows > 0) {
				$offer_row                  = $offer_q->fetch_assoc();
				$razorpay_offer_title       = $offer_row['title']          ?? '';
				$razorpay_offer_description = $offer_row['description']    ?? '';
				$razorpay_payment_method    = $offer_row['payment_method'] ?? '';
			}

			// Discount = what the user should have paid (calculated) minus what Razorpay actually charged (o_total)
			if ($db_order_total > 0 && $calculated_total > $db_order_total) {
				$razorpay_discount_amount = round($calculated_total - $db_order_total, 2);
			}
		}

		$pol['razorpay_offer_id']          = $razorpay_offer_id;
		$pol['razorpay_offer_title']       = $razorpay_offer_title;
		$pol['razorpay_offer_description'] = $razorpay_offer_description;
		$pol['razorpay_payment_method']    = $razorpay_payment_method;
		$pol['razorpay_discount_amount']   = number_format($razorpay_discount_amount, 2, '.', '');
		$pol['o_status'] = $current_o_status;
		$pol['cancel_reason'] = isset($olist['cancel_reason']) ? $olist['cancel_reason'] : '';
		// ✅ PRE-ORDER: Return preorder display info
		$pol['is_preorder'] = ($current_o_status == 'PreOrder') ? 1 : 0;
		$pol['rest_opens_at'] = ($current_o_status == 'PreOrder') ? ($restdata['open_time'] ?? '') : '';
		$pname = $mysqli->query("select * from tbl_payment_list where id=".$olist['p_method_id']." limit 1")->fetch_assoc();
		$pol['p_method_name'] = $pname ? $pname['title'] : '';
		$item = array();
		$list = array();
		$itemlist = $mysqli->query("select * from tbl_order_product where oid=".$olist['id']."");
		while($ilist = $itemlist->fetch_assoc())
		{
			$list['item_name'] = $ilist['ptitle'].' x '.$ilist['pquantity'];
			$list['item_addon'] = $ilist['addon'];
			$list['item_total'] = $ilist['pprice'] * $ilist['pquantity'];
			$list['is_veg'] = $ilist['is_veg'];
			$item[] = $list;
		}
		
		$pol['order_items'] = $item;
		if($olist['delivertime'] == '')
		{
			$pol['order_complete_date'] = '';
			$pol['rider_name'] = '';
		}
		else 
		{
		$pol['order_complete_date'] = date("F d, h:i A", strtotime($olist['delivertime']));
		$pol['rider_name'] = $riderdata ? $riderdata['title'] : '';
		}

		$pol['order_type'] = $olist['order_type'] ?? '';
		$pol['takeaway_time'] = $olist['takeaway_time'] ?? '';
		$pol['is_scheduled'] = intval($olist['is_scheduled'] ?? 0);
		$pol['schedule_date'] = $olist['schedule_date'] ?? '';
		$pol['schedule_time'] = $olist['schedule_time'] ?? '';
		$pol['schedule_display_date'] = $olist['schedule_display_date'] ?? '';
		$pol['schedule_display_time'] = $olist['schedule_display_time'] ?? '';
		$pol['estimated_delivery_time'] = intval($olist['estimated_delivery_time'] ?? 0);
		$pol['order_end_time'] = $olist['order_end_time'] ?? '';
		$pol['cutlery_needed'] = intval($olist['cutlery_needed'] ?? 0);
		$pol['doorbell'] = intval($olist['doorbell'] ?? 0);
		$pol['delivery_boy_note'] = $olist['delivery_boy_note'] ?? '';
		$pol['current_server_time'] = date("Y-m-d H:i:s");


$returnArr = array("OrderInfo"=>$pol,"current_server_time"=>date("Y-m-d H:i:s"),"ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Order Information  Get Successfully!!!");

}
echo json_encode($returnArr);