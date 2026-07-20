<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
header('Content-type: text/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
} else {
    $uid  = isset($data['uid']) ? $data['uid'] : '';
}
$cid  = isset($data['cid']) ? $data['cid'] : '';
if($uid == '' or $cid == '')
{
	$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went Wrong!");
}
else 
{
    // Check if this is an auto coupon (id prefixed with AUTO-)
    if (strpos($cid, 'AUTO-') === 0) {
        $auto_id = intval(str_replace('AUTO-', '', $cid));
        $uid_int = intval($uid);
        $today = date('Y-m-d');

        $check_table = $mysqli->query("SHOW TABLES LIKE 'tbl_auto_coupon'");
        if ($check_table && $check_table->num_rows > 0 && $auto_id > 0 && $uid_int > 0) {
            $arow_q = $mysqli->query("SELECT * FROM tbl_auto_coupon WHERE id = {$auto_id} AND user_id = {$uid_int} AND is_used = 0 AND status = 1 AND expiry_date >= '{$today}' LIMIT 1");
            if ($arow_q && $arow_q->num_rows > 0) {
                // Mark as used
                $mysqli->query("UPDATE tbl_auto_coupon SET is_used = 1 WHERE id = {$auto_id}");
                $returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Auto Coupon Applied Successfully!!");
            } else {
                $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Auto Coupon is invalid, expired or already used!");
            }
        } else {
            $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Coupon Not Exist!!");
        }
    } else {
        $getcinfo = $mysqli->query("select * from tbl_coupon where id=".$cid."");
        $cinfo = $getcinfo->num_rows;

        if($cinfo != 0)
        {
            $returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Coupon Applied Successfully!!");
        }
        else 
        {
            $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Coupon Not Exist!!");
        }
    }
}

echo json_encode($returnArr);