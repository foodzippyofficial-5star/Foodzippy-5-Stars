 <?php
require 'db.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';
require dirname( dirname(__FILE__) ).'/include/notification_events.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
 header( 'Content-Type: text/html; charset=utf-8' ); 
$data = json_decode(file_get_contents('php://input'), true);

$getkey = $mysqli->query("select * from tbl_setting")->fetch_assoc();
define('ONE_KEY',$getkey['one_key']);
define('ONE_HASH',$getkey['one_hash']);


function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
    $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
}

$oid = $data['oid'];
$status = $data['status'];
if ($oid =='' or $status =='' or $status == '')
{
$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong  try again !");
}
else 
{
	ensureRegularOrderAssignmentColumns($mysqli);
	$decision_timestamp = date("Y-m-d H:i:s");
		
	$table="tbl_order";
	if($status == 1)
	{
  $field = array('a_status'=>'1','order_status'=>'1','o_status'=>'accepted');
	}
	else 
	{
		 $field = array('a_status'=>'2','order_status'=>'2','o_status'=>'Cancelled','cancel_reason'=>'Cancelled by restaurant');
	} 
  $where = "where id=".$oid."";
$h = new Resteggy();
	  $check = $h->RestupdateData_Api($field,$table,$where);

	  if($status == 1) {
		  $mysqli->query("UPDATE tbl_order SET vendor_accepted_at = COALESCE(vendor_accepted_at, '{$decision_timestamp}'), auto_assign_started_at = COALESCE(auto_assign_started_at, vendor_accepted_at, '{$decision_timestamp}') WHERE id=".intval($oid));
	  }
	  
	  if($status == 1)
	  {
		   $checks = $mysqli->query("select * from tbl_order where id=".$oid."")->fetch_assoc();

		   $assignInfo = array('assigned' => false, 'reason' => 'order_not_found');
		   if(!empty($checks)) {
			   $assignInfo = autoAssignRegularOrderRider($mysqli, intval($oid), intval($checks['rest_id'] ?? 0), 5);
			   if(!empty($assignInfo['assigned'])) {
				   notifyRiderOrderAssigned(
					   $mysqli,
					   'regular',
					   intval($oid),
					   intval($assignInfo['rider_id'] ?? 0),
					   intval($checks['rest_id'] ?? 0)
				   );
			   }
		   }

		   notifyUserVendorAccepted($mysqli, 'regular', $oid, intval($checks['uid'] ?? 0), intval($checks['rest_id'] ?? 0));
	  $uid = $checks['uid'];
			$udata = $mysqli->query("select * from tbl_user where id=".$checks['uid']."")->fetch_assoc();
$name = $udata['name'];

	  
	  $timestamp = date("Y-m-d H:i:s");

sendOneSignalNotificationByTag(
	ONE_KEY, ONE_HASH, 'userid', $checks['uid'],
	"Order Confirmed!!", $name.', Your Order #'.$oid.' Has Been Confirmed.',
	array("order_id" => $oid), siteURL().'/eatggy/order_process_img/confirmed.png'
);

		   if(empty($assignInfo['assigned'])) {
			   $assignmentWaitMsg = 'No delivery boy is currently available within 5 km. We are fetching delivery boy and as soon as available we will assign a new delivery partner.';
			   sendOneSignalNotificationByTag(
				   $getkey['s_key'], $getkey['s_hash'], 'storeid', intval($checks['rest_id'] ?? 0),
				   "Assigning Delivery Boy", $assignmentWaitMsg,
				   array("order_id" => $oid, "type" => 'normal')
			   );
		   }
	  }
	  else
	  {
		   $order_for_release = $mysqli->query("select rid from tbl_order where id=".$oid." limit 1")->fetch_assoc();
		   if(!empty($order_for_release['rid'])) {
			   setRiderAssignState($mysqli, intval($order_for_release['rid']), 0);
		   }
	  }
     if(isset($assignInfo) && is_array($assignInfo)) {
        $returnArr = array(
            "ResponseCode"=>"200",
            "Result"=>"true",
            "ResponseMsg"=>"Status Changed Successfully!!!!!",
            "rider_assignment" => array(
                "assigned" => !empty($assignInfo['assigned']),
                "rider_id" => intval($assignInfo['rider_id'] ?? 0),
                "distance_km" => isset($assignInfo['distance_km']) ? $assignInfo['distance_km'] : null,
                "source" => isset($assignInfo['source']) ? $assignInfo['source'] : '',
                "wait_message" => !empty($assignInfo['assigned']) ? '' : 'No delivery boy available within 5 km now. We are fetching a delivery boy and will assign as soon as available.'
            )
        );
     } else {
        $returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Status Changed Successfully!!!!!");
     }
}
echo json_encode($returnArr);
mysqli_close($mysqli);
?>