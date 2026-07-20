<?php
header("Content-Type: application/json");
require dirname(dirname(__FILE__)).'/include/restconfig.php';

$setting = $mysqli->query("SELECT add_address_link FROM tbl_address_manager WHERE id=1")->fetch_assoc();
$link = $setting['add_address_link'] ?? '';

echo json_encode(array(
    "ResponseCode"     => "200",
    "Result"           => "true",
    "ResponseMsg"      => "Address link fetched successfully.",
    "add_address_link" => $link
));
