<?php
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
$data = json_decode(file_get_contents('php://input'), true);
header('Content-type: application/json');

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $sid = (int) $jwt_claims['rest_id'];
} else {
    $sid = isset($data['sid']) ? (int)$data['sid'] : 0;
}
$order_id = isset($data['order_id']) ? (int)$data['order_id'] : 0;

if($sid <= 0 || $order_id <= 0)
{
 $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went Wrong!");    
}
else
{
	$order_query = $mysqli->query("select * from tbl_order where id=".$order_id." and rest_id=".$sid." limit 1");
	if(!$order_query || $order_query->num_rows == 0)
	{
		$returnArr = array("ResponseCode"=>"404","Result"=>"false","ResponseMsg"=>"Order not found for this restaurant!");
		echo json_encode($returnArr);
		exit;
	}

  $olist = $order_query->fetch_assoc();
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
		
		$pol['order_type'] = $olist['order_type'] ?? 'takeaway';
		$pol['takeaway_time'] = $olist['takeaway_time'] ?? '';
		$pol['is_scheduled'] = $olist['is_scheduled'] ?? 0;
		$pol['schedule_date'] = $olist['schedule_date'] ?? '';
		$pol['schedule_time'] = $olist['schedule_time'] ?? '';
		$pol['schedule_display_date'] = $olist['schedule_display_date'] ?? '';
		$pol['schedule_display_time'] = $olist['schedule_display_time'] ?? '';

		// Train order fields
		$pol['is_train_order'] = intval($olist['is_train_order'] ?? 0);
		if($pol['is_train_order']) {
			$pol['train_details'] = array(
				'pnr_number'    => $olist['pnr_number']    ?? '',
				'train_number'  => $olist['train_number']  ?? '',
				'train_name'    => $olist['train_name']    ?? '',
				'train_coach'   => $olist['train_coach']   ?? '',
				'train_seat_no' => $olist['train_seat_no'] ?? '',
				'platform_no'   => $olist['platform_no']   ?? '',
				'station_name'  => $olist['station_name']  ?? ''
			);
		} else {
			$pol['train_details'] = null;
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
		$surcharge_list  = [];
		$total_surcharge = 0;
		if(!empty($setting_row['surcharge'])) {
			$decoded = json_decode($setting_row['surcharge'], true);
			if(is_array($decoded)) {
				foreach($decoded as $s) {
					$s_amount = floatval($s['amount'] ?? 0);
					$surcharge_list[] = ['title' => $s['title'] ?? '', 'amount' => $s_amount];
					$total_surcharge += $s_amount;
				}
			}
		}

		$calculated_total = ($subtotal + $delivery_charge + $tax_amount + $rider_tip + $rest_charge + $total_surcharge) - ($wallet_amount + $coupon_amount);
		if($calculated_total < 0) { $calculated_total = 0; }

		// Use Razorpay-verified o_total if available
		$db_order_total   = isset($olist['o_total']) ? (float)$olist['o_total'] : 0;
		$final_order_total = $db_order_total > 0 ? $db_order_total : $calculated_total;

		// Razorpay Offer
		$razorpay_offer_id          = $olist['razorpay_offer_id'] ?? '';
		$razorpay_offer_title       = '';
		$razorpay_offer_description = '';
		$razorpay_payment_method    = '';
		$razorpay_discount_amount   = 0.00;

		// Only show Razorpay offer/discount info for orders actually paid via a
		// verified Razorpay transaction. Prevents COD/Wallet orders with a stray
		// razorpay_offer_id from displaying a bogus discount.
		$is_verified_razorpay_order = (!empty($olist['trans_id']) && strpos($olist['trans_id'], 'pay_') === 0);
		if (!$is_verified_razorpay_order) {
			$razorpay_offer_id = '';
		}

		if(!empty($razorpay_offer_id)) {
			$offer_safe = $mysqli->real_escape_string($razorpay_offer_id);
			$offer_q    = $mysqli->query("SELECT * FROM tbl_razorpay_offer WHERE offer_id = '$offer_safe' LIMIT 1");
			if($offer_q && $offer_q->num_rows > 0) {
				$offer_row                  = $offer_q->fetch_assoc();
				$razorpay_offer_title       = $offer_row['title']          ?? '';
				$razorpay_offer_description = $offer_row['description']    ?? '';
				$razorpay_payment_method    = $offer_row['payment_method'] ?? '';
			}
			if($db_order_total > 0 && $calculated_total > $db_order_total) {
				$razorpay_discount_amount = round($calculated_total - $db_order_total, 2);
			}
		}

		$pol['subtotal']         = $olist['subtotal'];
		$pol['delivery_charge']  = $olist['d_charge'];
		$pol['tax']              = $olist['tax'];
		$pol['rider_tip']        = $olist['tip'];
		$pol['rest_charge']      = $olist['rest_charge'];
		$pol['wall_amt']         = $olist['wall_amt'];
		$pol['cou_amt']          = $olist['cou_amt'];
		$pol['surcharge_list']   = $surcharge_list;
		$pol['total_surcharge']  = number_format($total_surcharge, 2, '.', '');
		$pol['razorpay_offer_id']          = $razorpay_offer_id;
		$pol['razorpay_offer_title']       = $razorpay_offer_title;
		$pol['razorpay_offer_description'] = $razorpay_offer_description;
		$pol['razorpay_payment_method']    = $razorpay_payment_method;
		$pol['razorpay_discount_amount']   = number_format($razorpay_discount_amount, 2, '.', '');
		$pol['order_total']      = number_format($final_order_total, 2, '.', '');
		$pol['Order_flow_id']    = $olist['order_status'];
		$pol['coupon_title']     = '';
		$pol['otp'] = $olist['otp'] ?? '';
		$pol['o_status'] = $olist['o_status'];
		$pname = $mysqli->query("select * from tbl_payment_list where id=".$olist['p_method_id']."")->fetch_assoc();
		$pol['p_method_name'] = ($pname && isset($pname['title'])) ? $pname['title'] : 'Unknown';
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
		}
		else 
		{
		$pol['order_complete_date'] = date("F d, h:i A", strtotime($olist['delivertime']));
		}
		if($riderdata && $riderdata['title'] != '')
		{
		$pol['rider_name'] = $riderdata['title'];
		$pol['rider_img'] = $riderdata['rimg'];
		$pol['rider_mobile'] = $riderdata['mobile'];
		}
		else 
		{
			$pol['rider_name'] = '';
		$pol['rider_img'] = '';
		$pol['rider_mobile'] = '';
		}
		$returnArr = array("OrderInfo"=>$pol,"ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Order Information  Get Successfully!!!");
}
echo json_encode($returnArr);

?>