<?php 
require 'db.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
require dirname( dirname(__FILE__) ).'/include/delivery_distance_earning_helper.php';
$getkey = $mysqli->query("select * from tbl_setting")->fetch_assoc();
define('ONE_KEY',$getkey['one_key']);
define('ONE_HASH',$getkey['one_hash']);
define('s_key',$getkey['s_key']);
define('s_hash',$getkey['s_hash']);
 header( 'Content-Type: text/html; charset=utf-8' ); 
$data = json_decode(file_get_contents('php://input'), true);

$oid = $data['oid'];
$status = $data['status'];
$rid = $data['rid'];

function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
    $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
}

function appendRegularOrderScheduleFields($payload, $orderRow)
{
		if(!is_array($payload)) {
				$payload = array();
		}

		if(!is_array($orderRow) || empty($orderRow)) {
				$payload['is_scheduled'] = 0;
				$payload['schedule_date'] = '';
				$payload['schedule_time'] = '';
				$payload['schedule_display_date'] = '';
				$payload['schedule_display_time'] = '';
				$payload['order_type'] = 'delivery';
				$payload['takeaway_time'] = '';
				$payload['estimated_delivery_time'] = 0;
				$payload['order_end_time'] = null;
				return $payload;
		}

		$payload['is_scheduled'] = isset($orderRow['is_scheduled']) ? intval($orderRow['is_scheduled']) : 0;
		$payload['schedule_date'] = isset($orderRow['schedule_date']) ? $orderRow['schedule_date'] : '';
		$payload['schedule_time'] = isset($orderRow['schedule_time']) ? $orderRow['schedule_time'] : '';
		$payload['schedule_display_date'] = isset($orderRow['schedule_display_date']) ? $orderRow['schedule_display_date'] : '';
		$payload['schedule_display_time'] = isset($orderRow['schedule_display_time']) ? $orderRow['schedule_display_time'] : '';
		$payload['order_type'] = (isset($orderRow['order_type']) && $orderRow['order_type'] !== '') ? $orderRow['order_type'] : 'delivery';
		$payload['takeaway_time'] = isset($orderRow['takeaway_time']) ? $orderRow['takeaway_time'] : '';
		$payload['estimated_delivery_time'] = isset($orderRow['estimated_delivery_time']) ? intval($orderRow['estimated_delivery_time']) : 0;
		$payload['order_end_time'] = isset($orderRow['order_end_time']) ? $orderRow['order_end_time'] : null;

		return $payload;
}

function notifyVendorWaitingForNewRider($mysqli, $oid, $store_id, $rid, $vendorRejectMsg)
{
	notifyVendorRiderRejectedReassigning(
		$mysqli,
		'regular',
		intval($oid),
		intval($store_id),
		intval($rid),
		$vendorRejectMsg
	);
}

if ($oid =='' or $status =='' or $rid == '')
{
$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong  try again !");
}
else 
{
    
    $oid = strip_tags(mysqli_real_escape_string($mysqli,$oid));
	$jwt_claims = validateJwtOptional();
	if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
	    $rid = strip_tags(mysqli_real_escape_string($mysqli, $jwt_claims['rider_id']));
	} else {
	    $rid = strip_tags(mysqli_real_escape_string($mysqli,$rid));
	}
    $status = strip_tags(mysqli_real_escape_string($mysqli,$status));
	
	$checks = $mysqli->query("select * from tbl_order where id=".$oid."")->fetch_assoc();
	$store_id = $checks['rest_id'];
            $udata = $mysqli->query("select * from tbl_user where id=".$checks['uid']."")->fetch_assoc();
$name = $udata['name'];			
		
		$uid = $checks['uid'];
		
	$check = $mysqli->query("select *  from tbl_order where rid=".$rid." and id=".$oid."")->num_rows;
	if($check != 0)
	{
if($status == 'accept')
{
	$otp = random_int(1000, 9999);
	$riderdata = $mysqli->query("select * from tbl_rider where id=".$rid."")->fetch_assoc();
	$riderName = isset($riderdata['title']) && trim($riderdata['title']) !== '' ? trim($riderdata['title']) : ('Delivery Boy #' . $rid);
	$accept = $riderdata['accept'] + 1;
	// Use rider's registered base location, not live GPS from app.
	// Live GPS is unreliable (rider could open the app from any city).
	$lats  = !empty($riderdata['lats'])  ? $riderdata['lats']  : ($data['lats']  ?? '');
	$longs = !empty($riderdata['longs']) ? $riderdata['longs'] : ($data['longs'] ?? '');
	$table="tbl_order";
  $field = array('o_status'=>'Processing','order_status'=>4,'rlats'=>$lats,'rlongs'=>$longs,'otp'=>$otp);
  $where = "where id=".$oid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);
	  
	  $table="tbl_rider";
  $field = array('accept'=>$accept);
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);

	  setRiderAssignState($mysqli, intval($rid), 1);
	  
	   
	   

sendOneSignalNotificationByTag(
	ONE_KEY, ONE_HASH, 'userid', $checks['uid'],
	"Order Processed!!", $name.', Your Order #'.$oid.' Has Been Processed.',
	array("order_id" => $oid), siteURL().'/eatggy/order_process_img/process.png'
);

	notifyVendorRiderAcceptedWithOtp($mysqli, 'regular', intval($oid), intval($store_id), intval($rid), (string)$otp);

	// Note: this duplicates notifyVendorRiderAcceptedWithOtp's store notification above
	// (same "Delivery Boy Accepted Order" event, sent via a second channel) — pre-existing
	// behavior, preserved as-is, only converted from blocking curl to async.
	sendOneSignalNotificationByTag(
		s_key, s_hash, 'storeid', $store_id,
		"Delivery Boy Accepted Order", $riderName.' has accepted order #'.$oid.'. OTP is '.$otp.'.',
		array("order_id" => $oid, "type" => 'normal')
	);
$timestamp = date("Y-m-d H:i:s");

$title_mains = "Delivery Boy Accepted Order";
$descriptions = $riderName.' accepted order #'.$oid.'. OTP is '.$otp.'.';

	   $table="tbl_snoti";
	   
  $field_values=array("sid","datetime","title","description");
  $data_values=array("$store_id","$timestamp","$title_mains","$descriptions");
  
    $h = new Resteggy();
	   $h->restinsertdata_Api($field_values,$data_values,$table);

	$returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Order Accepted Successfully!!!!!","Next_step"=>"pickup");    
	
}
else if($status == 'pickup')
{
	$otp = $data['otp'];
	$counter = $mysqli->query("select * from tbl_order where id=".$oid." and otp='".$otp."'")->num_rows;
	if($counter !=0)
	{
	
	$table="tbl_order";
  $field = array('o_status'=>'On Route','order_status'=>6);
  $where = "where id=".$oid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);
	  
	
	
	
	
	sendOneSignalNotificationByTag(
	ONE_KEY, ONE_HASH, 'userid', $checks['uid'],
	"Order On Route!!", $name.', Your Order #'.$oid.' Out For Delivery.',
	array("order_id" => $oid), siteURL().'/eatggy/order_process_img/onroute.png'
);

sendOneSignalNotificationByTag(
	s_key, s_hash, 'storeid', $store_id,
	"Order On Route!!", 'Order #'.$oid.' Out For Delivery.',
	array("order_id" => $oid, "type" => 'normal')
);
$timestamp = date("Y-m-d H:i:s");

$title_mains = "Order On Route!!";
$descriptions = 'Order #'.$oid.' Out For Delivery.';

	   $table="tbl_snoti";
	   
  $field_values=array("sid","datetime","title","description");
  $data_values=array("$store_id","$timestamp","$title_mains","$descriptions");
  
    $h = new Resteggy();
	   $h->restinsertdata_Api($field_values,$data_values,$table);
	   

	$returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Order Pickup Successfully!!!!!","Next_step"=>"Deliverey");    
	notifyUserOutForDelivery($mysqli, 'regular', $oid, intval($checks['uid']));
	}
else 
{
	$returnArr = array("ResponseCode"=>"401","Result"=>"true","ResponseMsg"=>"Otp Not Match Please Check Proper !!!","Next_step"=>"pickup");
}	
}
else if($status == 'reject')
{
	
	$riderdata = $mysqli->query("select * from tbl_rider where id=".$rid."")->fetch_assoc();
	$riderName = isset($riderdata['title']) && trim($riderdata['title']) !== '' ? trim($riderdata['title']) : ('Delivery Boy #' . $rid);
	$reject = $riderdata['reject'] + 1;
	$table="tbl_order";
  $field = array('order_status'=>"5",'rid'=>"0",'o_status'=>'accepted');
  $where = "where id=".$oid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);

	  setRiderAssignState($mysqli, intval($rid), 0);

	  $reassign_info = autoAssignRegularOrderRider($mysqli, intval($oid), intval($store_id), 5, array(intval($rid)));
	  if(!empty($reassign_info['assigned'])) {
		  $mysqli->query("UPDATE tbl_order SET o_status='accepted' WHERE id=".intval($oid));
		  notifyRiderOrderAssigned(
			  $mysqli,
			  'regular',
			  intval($oid),
			  intval($reassign_info['rider_id'] ?? 0),
			  intval($store_id)
		  );
	  } else {
		  $mysqli->query("UPDATE tbl_order SET o_status='accepted' WHERE id=".intval($oid));
	  }
	  
	   $table="tbl_rider";
  $field = array('reject'=>$reject);
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);
	

$vendorRejectMsg = $riderName.' rejected your order #'.$oid.'. We are assigning you nearest another new delivery boy soon regarding your order.';
if(!empty($reassign_info['assigned'])) {
	$vendorRejectMsg = $riderName.' rejected your order #'.$oid.'. Another delivery boy has been assigned.';
}

notifyVendorWaitingForNewRider($mysqli, $oid, $store_id, $rid, $vendorRejectMsg);

sendOneSignalNotificationByTag(
	s_key, s_hash, 'storeid', $store_id,
	!empty($reassign_info['assigned']) ? "New Rider Assigned" : "Assigning New Delivery Boy",
	$vendorRejectMsg,
	array("order_id" => $oid, "type" => 'normal')
);
$timestamp = date("Y-m-d H:i:s");

$title_mains = !empty($reassign_info['assigned']) ? "New Rider Assigned" : "Assigning New Delivery Boy";
$descriptions = $vendorRejectMsg;

	   $table="tbl_snoti";
	   
  $field_values=array("sid","datetime","title","description");
  $data_values=array("$store_id","$timestamp","$title_mains","$descriptions");
  
    $h = new Resteggy();
	   $h->restinsertdata_Api($field_values,$data_values,$table);
	   
	  
	$returnArr = array(
		"ResponseCode"=>"200",
		"Result"=>"false",
		"ResponseMsg"=>"Order Rejected Successfully!!!!!",
		"rider_assignment" => array(
			"assigned" => !empty($reassign_info['assigned']),
			"rider_id" => intval($reassign_info['rider_id'] ?? 0),
			"distance_km" => isset($reassign_info['distance_km']) ? $reassign_info['distance_km'] : null,
			"source" => isset($reassign_info['source']) ? $reassign_info['source'] : '',
			"wait_message" => !empty($reassign_info['assigned']) ? '' : 'As soon as we find an available delivery boy, we will assign soon.'
		)
	);    
}
else if($status == 'complete')
{
	ensureDeliveryDistanceEarningColumns($mysqli);
	$distance_earning_data = computeOrderDistanceEarning($mysqli, $checks);
	saveOrderDistanceEarning($mysqli, intval($oid), $distance_earning_data);

	$riderdata = $mysqli->query("select * from tbl_rider where id=".$rid."")->fetch_assoc();
	$complete = $riderdata['complete'] + 1;
	
	
	
	
	$timestamp = date("Y-m-d H:i:s");
	
	$table="tbl_order";
  $field = array('o_status'=>'Completed','order_status'=>7,'delivertime'=>$timestamp);
  $where = "where id=".$oid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);
	  
	  $checkcomplete = $mysqli->query("select * from tbl_order where uid=".$uid." and o_status='Completed'")->num_rows;
	if($checkcomplete == 1)
	{
	$wallet = $mysqli->query("select * from tbl_setting")->fetch_assoc();
		$fin = $wallet['rcredit'];
	$uinfo = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
	$refercode = $uinfo['refercode'];
	if($refercode != 0)
	{
		$getm = $mysqli->query("select * from tbl_user where code=".$refercode."")->fetch_assoc();
		$fuid = $getm['id'];
		$mysqli->query("insert into wallet_report(`uid`,`message`,`status`,`amt`)values(".$fuid.",'Refer User Credit Added!!','Credit',".$fin.")");
		$mysqli->query("update tbl_user set wallet= wallet+".$fin." where code=".$refercode."");
	}
	}
	
	  $table="tbl_rider";
  $field = array('complete'=>$complete);
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $h->RestupdateData_Api($field,$table,$where);

	  setRiderAssignState($mysqli, intval($rid), 0);
	  
	  
	   
	   
	   
	sendOneSignalNotificationByTag(
	ONE_KEY, ONE_HASH, 'userid', $checks['uid'],
	"Order Delivered!!", $name.', Your Order #'.$oid.' Has Been Delivered.',
	array("order_id" => $oid), siteURL().'/eatggy/order_process_img/complete.png'
);

sendOneSignalNotificationByTag(
	s_key, s_hash, 'storeid', $store_id,
	"Order Delivered!!", 'Order #'.$oid.' Has Been Delivered.',
	array("order_id" => $oid, "type" => 'normal')
);
$timestamp = date("Y-m-d H:i:s");

$title_mains = "Order Delivered!!";
$descriptions = 'Order #'.$oid.' Has Been Delivered.';

	   $table="tbl_snoti";
	   
  $field_values=array("sid","datetime","title","description");
  $data_values=array("$store_id","$timestamp","$title_mains","$descriptions");
  
    $h = new Resteggy();
	   $h->restinsertdata_Api($field_values,$data_values,$table);
	   
	$returnArr = array(
		"ResponseCode"=>"200",
		"Result"=>"true",
		"ResponseMsg"=>"Order Delivered Successfully!!!!!",
		"Next_step"=>"Done",
		"distance_earning" => array(
			"calculation_status" => !empty($distance_earning_data['ok']) ? 'success' : 'fallback',
			"rider_to_rest_distance_km" => floatval($distance_earning_data['rider_to_rest_distance_km'] ?? 0),
			"rest_to_user_distance_km" => floatval($distance_earning_data['rest_to_user_distance_km'] ?? 0),
			"total_delivery_distance_km" => floatval($distance_earning_data['total_delivery_distance_km'] ?? 0),
			"rider_to_rest_duration_sec" => intval($distance_earning_data['rider_to_rest_duration_sec'] ?? 0),
			"rest_to_user_duration_sec" => intval($distance_earning_data['rest_to_user_duration_sec'] ?? 0),
			"total_delivery_duration_sec" => intval($distance_earning_data['total_delivery_duration_sec'] ?? 0),
			"per_km_rate" => floatval($distance_earning_data['per_km_rate'] ?? 0),
			"base_fare" => floatval($distance_earning_data['base_fare'] ?? 0),
			"earning" => floatval($distance_earning_data['earning'] ?? 0),
			"error" => isset($distance_earning_data['error']) ? $distance_earning_data['error'] : ''
		)
	);    
	notifyUserDelivered($mysqli, 'regular', $oid, intval($checks['uid']));
}
else 
{
	$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong  try again !");
}
	}
	else 
	{
		$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Sorry This Order Assign to Other Rider Or Cancelled!");
	}
}
if(isset($checks) && is_array($checks)) {
	$returnArr = appendRegularOrderScheduleFields($returnArr, $checks);
}
echo json_encode($returnArr);
mysqli_close($mysqli);
?>