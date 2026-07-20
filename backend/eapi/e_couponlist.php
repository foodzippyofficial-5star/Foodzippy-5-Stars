<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';

header('Content-type: text/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$pol = array();
$c = array();
$timestamp = date("Y-m-d");
$rid = isset($data['rid']) ? $data['rid'] : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? intval($data['uid']) : 0;
}

// Regular coupons for this restaurant
$sel = $mysqli->query("select * from tbl_coupon where status=1 and  restid REGEXP  '[[:<:]]".$rid."[[:>:]]'");
while($row = $sel->fetch_assoc())
{
    if($row['cdate'] < $timestamp)
	{
		$mysqli->query("update tbl_coupon set status=0 where id=".$row['id']."");
	}
	else 
	{
		$pol['id'] = $row['id'];
		$pol['c_img'] = $row['c_img'];
		$pol['cdate'] = $row['cdate'];
		$pol['c_desc'] = $row['c_desc'];
		$pol['c_value'] = $row['c_value'];
		$pol['coupon_code'] = $row['c_title'];
		$pol['coupon_title'] = $row['ctitle'];
		$pol['min_amt'] = $row['min_amt'];
		$pol['is_auto'] = 0;
		$c[] = $pol;
	}	
}

// Auto coupons for this user (active, unused, not expired, for this restaurant)
if ($uid > 0) {
    $rid_int = intval($rid);
    $auto_where = "user_id = {$uid} AND status = 1 AND is_used = 0 AND expiry_date >= '{$timestamp}'";
    if ($rid_int > 0) {
        $auto_where .= " AND (rest_id = {$rid_int} OR rest_id = 0)";
    }
    $check_table = $mysqli->query("SHOW TABLES LIKE 'tbl_auto_coupon'");
    if ($check_table && $check_table->num_rows > 0) {
        $auto_sel = $mysqli->query("SELECT * FROM tbl_auto_coupon WHERE {$auto_where} ORDER BY id DESC");
        if ($auto_sel) {
            while ($arow = $auto_sel->fetch_assoc()) {
                $c[] = array(
                    'id'           => 'AUTO-' . $arow['id'],
                    'c_img'        => '',
                    'cdate'        => $arow['expiry_date'],
                    'c_desc'       => 'Auto coupon generated because your order was cancelled due to no delivery boy. Use it on your next order!',
                    'c_value'      => strval($arow['discount_value']),
                    'coupon_code'  => $arow['coupon_code'],
                    'coupon_title' => 'Sorry Coupon',
                    'min_amt'      => strval($arow['min_order_amount']),
                    'is_auto'      => 1,
                );
            }
        }
    }
}

if(empty($c))
{
	$returnArr = array("couponlist"=>$c,"ResponseCode"=>"200","Result"=>"false","ResponseMsg"=>"Coupon Not Founded!");
}
else 
{
$returnArr = array("couponlist"=>$c,"ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Coupon List Founded!");
}
echo json_encode($returnArr);
?>