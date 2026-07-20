<?php
header("Content-Type: application/json");
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

$data = json_decode(file_get_contents('php://input'), true);

if (empty($data['uid']) || empty($data['aid'])) {
    echo json_encode(array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"uid and aid are required!"));
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = intval($data['uid']);
}
$aid = intval($data['aid']);

// Verify user exists and is active
$user = $mysqli->query("SELECT id FROM tbl_user WHERE id=$uid AND status=1")->num_rows;
if ($user == 0) {
    echo json_encode(array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"User not found or deactivated!"));
    exit;
}

// Verify the address belongs to this user
$addr = $mysqli->query("SELECT id FROM tbl_address WHERE id=$aid AND uid=$uid")->num_rows;
if ($addr == 0) {
    echo json_encode(array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Address not found!"));
    exit;
}

$mysqli->query("DELETE FROM tbl_address WHERE id=$aid AND uid=$uid");

echo json_encode(array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Address Deleted Successfully!!!"));
