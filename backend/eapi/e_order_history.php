<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/delivery_radius_helper.php';
require dirname( dirname(__FILE__) ).'/include/auto_assign_delivery.php';
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
error_reporting(E_ALL);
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
	processAllOrderAutoEscalations($mysqli, 5, 20, 20);

	$page = isset($data['page']) ? intval($data['page']) : 1;
	if($page <= 0) {
		$page = 1;
	}

	$pno = ($page - 1) * 5;
	$status_filter = strtolower(trim((string)($data['status_filter'] ?? 'all')));
	$where_clause = "uid=".$uid;

	if($status_filter === 'cancelled') {
		$where_clause .= " and LOWER(o_status)='cancelled'";
	} elseif($status_filter === 'completed') {
		$where_clause .= " and LOWER(o_status)='completed'";
	} elseif($status_filter === 'active') {
		$where_clause .= " and LOWER(o_status) NOT IN ('completed','cancelled')";
	} elseif($status_filter === 'pending') {
		$where_clause .= " and LOWER(o_status)='pending'";
	}

	$olist = $mysqli->query("select * from tbl_order where ".$where_clause." order by id desc limit ".$pno.",5");
	$pol= array();
	$zol = array();
	
	while($row = $olist->fetch_assoc())
	{
		$pol['order_id'] = $row['id'];
		$restdata = $mysqli->query("select * from rest_details where id=".$row['rest_id']."")->fetch_assoc();
		$pol['rest_name'] = $restdata['title'];
		$pol['rest_landmark'] = $restdata['landmark'];
		$pol['rest_image'] = $restdata['rlogo'] ?? ''; // Restaurant logo/image
		$pol['delivery_radius_km'] = !empty($restdata) ? number_format((float)zr_get_delivery_radius_km($restdata), 2, '.', '') : '0.00';
		$pol['order_total'] = $row['o_total'];
		$pol['o_status'] = $row['o_status'];
		$pol['cancel_reason'] = isset($row['cancel_reason']) ? $row['cancel_reason'] : '';
		$pol['estimated_delivery_time'] = intval($row['estimated_delivery_time'] ?? 0);
		$pol['order_end_time'] = $row['order_end_time'] ?? '';
		$pol['current_server_time'] = date("Y-m-d H:i:s");
		$item = array();
		$itemlist = $mysqli->query("select * from tbl_order_product where oid=".$row['id']."");
		$items_with_images = array();
		$first_item_image = ''; // Thumbnail of first item
		$item_count = 0;
		while($ilist = $itemlist->fetch_assoc())
		{
			$item_display = $ilist['ptitle'].' x '.$ilist['pquantity'];
			$item[] = $item_display;
			
			// Fetch item image from menu_item table using pid
			$product_id = intval($ilist['pid'] ?? 0);
			$product_image = '';
			if($product_id > 0) {
				$pdata = $mysqli->query("SELECT item_img FROM menu_item WHERE id=".$product_id."")->fetch_assoc();
				if($pdata && !empty($pdata['item_img'])) {
					$product_image = $pdata['item_img'];
					// Store first item image as thumbnail
					if($item_count === 0) {
						$first_item_image = $product_image;
					}
				}
			}
			
			$items_with_images[] = array(
				'item_name' => $ilist['ptitle'],
				'quantity' => intval($ilist['pquantity']),
				'price' => floatval($ilist['pprice']),
				'addon' => $ilist['addon'],
				'is_veg' => intval($ilist['is_veg'] ?? 0),
				'image' => $product_image
			);
			$item_count++;
		}
		$pol['order_items'] = implode(',',$item);
		$pol['order_items_detailed'] = $items_with_images;
		$pol['order_thumbnail'] = $first_item_image; // First item image for quick preview
		if($row['delivertime'] == '')
		{
			$pol['order_complete_date'] = '';
		}
		else 
		{
		$pol['order_complete_date'] = date("F d, h:i A", strtotime($row['delivertime']));
		}
		$pol['rest_rate'] = $row['rest_store'];
		if($row['rest_store'] == 0)
		{
		$pol['rest_text'] = '';
		}
		else 
		{
			$pol['rest_text'] = $row['rest_title'];
		}
		
		$pol['rider_rate'] = $row['rider_rate'];
		
		if($row['rider_rate'] == 0)
		{
		$pol['rider_text'] = '';
		}
		else 
		{
			$pol['rider_text'] = $row['rider_title'];
		}
		
		
		$zol[] = $pol;
	}
	$returnArr = array(
		"OrderHistory"=>$zol,
		"current_server_time"=>date("Y-m-d H:i:s"),
		"status_filter"=>$status_filter,
		"ResponseCode"=>"200",
		"Result"=>"true",
		"ResponseMsg"=>"Order History  Get Successfully!!!"
	);

}
echo json_encode($returnArr);