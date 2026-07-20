<?php
header("Content-Type: application/json");
require dirname(dirname(__FILE__)).'/include/restconfig.php';

$data = $mysqli->query("SELECT register_link FROM tbl_register_restaurant WHERE id=1")->fetch_assoc();
$link = $data['register_link'] ?? '';

echo json_encode(array(
    "ResponseCode"     => "200",
    "Result"           => "true",
    "ResponseMsg"      => "Restaurant registration link fetched successfully.",
    "register_link"    => $link
));
