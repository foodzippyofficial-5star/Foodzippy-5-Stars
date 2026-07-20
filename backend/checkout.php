<?php
require 'include/restconfig.php';
require 'include/Resteggy.php';

if(isset($_POST['paymentype']) and isset($_POST['customer']))
{

$customer = $_POST['customer'];
$rest_id = $sdata["id"];
$customerData = $mysqli->query("select * from tbl_customer where id=".$customer."")->fetch_assoc();
$name = $customerData['name'];
$mobile = $customerData['mobile'];
$payment_type = $_POST['paymentype'];
$cat = $mysqli->query("SELECT sum(`price` * `quantity`) as total_price FROM `tbl_pos_order` where rest_id=".$rest_id."")->fetch_assoc();
$total = empty($cat['total_price']) ? "0" : $cat['total_price'];

$table="tbl_porder";
  $field_values=array("rest_id","name","mobile","payment_type","total");
  $data_values=array("$rest_id","$name","$mobile","$payment_type","$total");
  
$h = new Resteggy();
	  $order_id = $h->restinsertdata_id($field_values,$data_values,$table);
	  
	  $posorder = $mysqli->query("SELECT * FROM `tbl_pos_order` where rest_id=".$rest_id."");
	  while($row = $posorder->fetch_assoc())
  {
	  $id = $row["id"];
	  $ptitle = $mysqli->real_escape_string($row['ptitle']);
	  $menuid = $row['menuid'];
	  $product_id = $row['product_id'];
	  $price = $row['price'];
	  $addon = $row['addon'];
	  $is_veg = $row['is_veg'];
	  $quantity = $row['quantity'];
	  $product_total = $row['price'] * $row['quantity'];
	  
	  $table="tbl_porder_item";
  $field_values=array("order_id","ptitle","menuid","product_id","price","addon","is_veg","quantity","product_total");
  $data_values=array("$order_id","$ptitle","$menuid","$product_id","$price","$addon","$is_veg","$quantity","$product_total");
  
$h = new Resteggy();
	   $h->restinsertdata($field_values,$data_values,$table);
	  
	  $table="tbl_pos_order";
$where = "where id=".$id."";
$h = new Resteggy();
	$check = $h->RestDeleteData($where,$table);
  }
	  
}