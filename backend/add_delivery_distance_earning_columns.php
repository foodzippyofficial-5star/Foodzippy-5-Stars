<?php
require 'include/restconfig.php';
require 'include/delivery_distance_earning_helper.php';

header('Content-Type: application/json');

ensureDeliveryDistanceEarningColumns($mysqli);

echo json_encode(array(
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Delivery distance earning columns and tbl_dboy_earning_config table ensured successfully.'
));
