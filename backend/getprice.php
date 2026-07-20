<?php

require 'include/restconfig.php';

$cat = $mysqli->query("SELECT sum(`price` * `quantity`) as total_price FROM `tbl_pos_order` where rest_id=".$sdata['id']."")->fetch_assoc();
echo empty($cat['total_price']) ? '0'.$set['currency'] : $cat['total_price'].$set['currency'];