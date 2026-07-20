<?php

require 'include/restconfig.php';

require 'include/Resteggy.php';

$cart_id = $_POST['id'];
$qun = $_POST['qun'];
$rest_id = $sdata["id"];


$table="tbl_pos_order";
  $field = array('quantity'=>$qun,'rest_id'=>$rest_id);
  $where = "where id=".$cart_id." and rest_id=".$rest_id."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
