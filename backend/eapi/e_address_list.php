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
	$count = $mysqli->query("select * from tbl_address where uid=".$uid."")->num_rows;
	if($count != 0)
	{
	$cy = $mysqli->query("select * from tbl_address where uid=".$uid."");
	$p = array();
	$q = array();
	while($adata = $cy->fetch_assoc())
	{
		$p['id'] = $adata['id'];
		$p['uid'] = $adata['uid'];
		$p['hno'] = $adata['houseno'];
		$p['address'] = $adata['address'];
		$p['lat_map'] = $adata['lat_map'];
		$p['long_map'] = $adata['long_map'];
		
		
		$p['landmark'] = $adata['landmark'];
		$p['type'] = $adata['type'];
		if($adata['type'] == 'Office')
		{
			$p['address_image'] = 'a_icon/ic_office_current_location.png';
		}
		else if($adata['type'] == 'Home')
		{
			$p['address_image'] = 'a_icon/ic_home_current_location.png';
		}
		else
		{
			$p['address_image'] = 'a_icon/ic_other_current_location.png';
		}
		
		$q[] = $p;
	}
	$setting = $mysqli->query("SELECT add_address_link FROM tbl_address_manager WHERE id=1")->fetch_assoc();
	$add_address_link = $setting['add_address_link'] ?? '';
	$returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Address List Get Successfully!!!","add_address_link"=>$add_address_link,"AddressList"=>$q);
	}
	else 
	{
		$setting = $mysqli->query("SELECT add_address_link FROM tbl_address_manager WHERE id=1")->fetch_assoc();
		$add_address_link = $setting['add_address_link'] ?? '';
		$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Address List Not Found!!","add_address_link"=>$add_address_link);
	}
}
echo json_encode($returnArr);
?>