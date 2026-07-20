<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';

$data = json_decode(file_get_contents('php://input'), true);
if($data['uid'] == '')
{
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went Wrong!");
}
else
{
    $jwt_claims = validateJwtOptional();
    if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
        $uid = strip_tags(mysqli_real_escape_string($mysqli, $jwt_claims['uid']));
    } else {
        $uid = strip_tags(mysqli_real_escape_string($mysqli,$data['uid']));
    }
    
    
$check = $mysqli->query("select * from tbl_faq where status=1");
$op = array();
while($row = $check->fetch_assoc())
{
		$op[] = $row;
}
$returnArr = array("FaqData"=>$op,"ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Faq List Get Successfully!!");
}
echo json_encode($returnArr);