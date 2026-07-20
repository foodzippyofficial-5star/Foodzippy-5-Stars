<?php

require 'include/restconfig.php';

require 'include/Resteggy.php';

$cart_id = $_POST['id'];
$rest_id = $sdata["id"];

	  $table="tbl_pos_order";
$where = "where id=".$cart_id." and rest_id=".$rest_id."";
$h = new Resteggy();
	$check = $h->RestDeleteData($where,$table);