<?php 

require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';



$data = json_decode(file_get_contents('php://input'), true);



$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
} else {
    $uid = $data['uid'];
}

if($uid == '')

{

	$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong  try again !");

}

else 

{ 

$count = $mysqli->query("select * from tbl_user where id=".$uid."")->num_rows;

if($count != 0)

{

$wallet = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();

$curr = $mysqli->query("select scredit,rcredit from tbl_setting")->fetch_assoc();

$returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Wallet Balance Get Successfully!","code"=>$wallet['code'],"signupcredit"=>$curr['scredit'],"refercredit"=>$curr['rcredit']);

}

else 

{

	$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Not Exist User!");

}

}

echo json_encode($returnArr);



