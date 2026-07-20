<?php
require 'db.php';
require dirname(__DIR__) . '/include/jwt_helper.php';
$data = json_decode(file_get_contents('php://input'), true);
if($data['mobile'] == ''  or $data['password'] == '')
{
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went Wrong!");
}
else
{
    $mobile = strip_tags(mysqli_real_escape_string($mysqli,$data['mobile']));
    $password = strip_tags(mysqli_real_escape_string($mysqli,$data['password']));

$chek = $mysqli->query("select * from tbl_rider where (mobile='".$mobile."' or email='".$mobile."') and status = 1 and password='".$password."'");
$status = $mysqli->query("select * from tbl_rider where status = 1");
if($status->num_rows !=0)
{
if($chek->num_rows != 0)
{
    $c = $mysqli->query("select * from tbl_rider where  email='".$mobile."' and status = 1 and password='".$password."'")->fetch_assoc();
 $curr = $mysqli->query("select * from tbl_setting")->fetch_assoc();

    // Phase 1 (JWT rollout): issue a token alongside the existing response.
    // Purely additive — current app builds ignore unknown fields.
    $jwt_token = generateJwt([
        'rider_id' => intval($c['id']),
        'role'     => 'delivery_boy',
    ]);

    $returnArr = array("dboydata"=>$c,"currency"=>$curr['currency'],"token"=>$jwt_token,"ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Login successfully!");
}
else
{
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Invalid Email/Mobile No or Password!!!");
}
}
else  
{
	 $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Your Status Deactivate!!!");
}
}

echo json_encode($returnArr);