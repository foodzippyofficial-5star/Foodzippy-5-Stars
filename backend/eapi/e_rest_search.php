<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/delivery_radius_helper.php';
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
error_reporting(E_ALL);
header('Content-type: text/json');
$data = json_decode(file_get_contents('php://input'), true);
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
} else {
    $uid = $data['uid'];
}
$lats = $data['lats'];
$longs = $data['longs'];
$keyword = $data['keyword'];
if($lats == '')
{
	$returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong  try again !");
}
else 
{
	
	
	
	

function distance($lat1, $lon1, $lat2, $lon2, $unit) {

  $theta = $lon1 - $lon2;
  $dist = sin(deg2rad($lat1)) * sin(deg2rad($lat2)) +  cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * cos(deg2rad($theta));
  $dist = acos($dist);
  $dist = rad2deg($dist);
  $miles = $dist * 60 * 1.1515;
  $unit = strtoupper($unit);

  if ($unit == "K") {
      return ($miles * 1.609344);
  } else if ($unit == "N") {
      return ($miles * 0.8684);
  } else {
      return $miles;
  }
}

$sql_distance = $mysqli->query("SELECT (((acos(sin((".$lats."*pi()/180)) * sin((`lats`*pi()/180))+cos((".$lats."*pi()/180)) * cos((`lats`*pi()/180)) * cos(((".$longs."-`longs`)*pi()/180))))*180/pi())*60*1.1515*1.609344) as distance,id FROM rest_details where status=1 and title like '%".$keyword."%'");

$pop = array();
	$pol = array();

while($row = $sql_distance->fetch_assoc())
{
	$distanceKm = (float)$row['distance'];
	$mitem = $mysqli->query("select * from menu_item where status=1 and rid=".$row['id']."")->num_rows;
	if($mitem != 0)
	{
	$query = $mysqli->query("select * from rest_details where id=".$row['id']."");
	
	while($lol = $query->fetch_assoc())
	{
		$radiusKm = zr_get_delivery_radius_km($lol);
		if(!zr_is_within_radius_by_distance($distanceKm, $radiusKm)) {
			continue;
		}

		$pol['rest_id'] = $lol['id'];
		$pol['rest_title'] = $lol['title'];
		if($lol['rstatus'] == 1)
		{
		$pol['rest_img'] = $lol['rimg'];
		}
		else 
		{
			$pol['rest_img'] = $lol['close_img'];
		}
		$checkrate = $mysqli->query("SELECT *  FROM tbl_order where rest_id=".$lol['id']." and o_status='Completed' and rest_store !=0")->num_rows;
		if($checkrate !=0)
		{
			$rdata_rest = $mysqli->query("SELECT sum(rest_store)/count(*) as rate_rest FROM tbl_order where rest_id=".$lol['id']." and o_status='Completed' and rest_store !=0")->fetch_assoc();
			$pol['rest_rating'] = number_format((float)$rdata_rest['rate_rest'], 2, '.', '');
		}
		else 
		{
		$pol['rest_rating'] = $lol['rate'];
		}
		$pol['rest_deliverytime'] = $lol['dtime'];
		$pol['rest_costfortwo'] = $lol['atwo'];
		$pol['rest_is_veg'] = $lol['is_pure'];
		$pol['rest_is_open'] = $lol['rstatus'];
		$pol['rest_full_address'] = $lol['landmark'];
		$pol['rest_charge'] = $lol['store_charge'];
		if($lol['coupon_display'] == 0)
		{
			$pol['cou_title'] = '';
			$pol['cou_subtitle'] = '';
		}
		else 
		{
			
				
			$fetch = $mysqli->query("select * from tbl_coupon where id=".$lol['coupon_display']." and status=1")->fetch_assoc();
			$timestamp = date("Y-m-d");	
			if($fetch['cdate']  == '')
			{
				$pol['cou_title'] = '';
			$pol['cou_subtitle'] = '';
			}
			else 
			{
			if($fetch['cdate'] < $timestamp)
	{
		$mysqli->query("update tbl_coupon set status=0 where id=".$fetch['id']."");
		$mysqli->query("update rest_details set coupon_display=0 where coupon_display=".$fetch['id']."");
		$pol['cou_title'] = '';
			$pol['cou_subtitle'] = '';
	}
	else 
	{
		$pol['cou_title'] = $fetch['ctitle'];
			$pol['cou_subtitle'] = $fetch['subtitle'];
	}
			}
			
		}
		$pol['rest_dcharge'] = $lol['dcharge'];
		$pol['rest_morder'] = $lol['morder'];
		$pol['rest_sdesc'] = $lol['sdesc'];
		$pol['delivery_radius_km'] = number_format((float)$radiusKm, 2, '.', '');
		$pol['rest_distance'] = number_format((float)$distanceKm, 2, '.', '').' Kms';
		$pol['IS_FAVOURITE'] = $mysqli->query("select * from tbl_fav where uid=".$uid." and rest_id=".$lol['id']."")->num_rows;
		$pop[] = $pol;
	}
}
}


	$returnArr = array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Restaurant Search Data Get Successfully!","restuarant_data"=>$pop);
	
}
echo json_encode($returnArr);