<?php
header("Content-Type: application/json");
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = intval($jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? intval($data['rest_id']) : 0;
}

if($rest_id == 0) {
    echo json_encode(array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"rest_id is required."));
    exit;
}

$row = $mysqli->query("SELECT * FROM vendor_banners WHERE rest_id=".$rest_id." AND status=1")->fetch_assoc();

if($row) {
    $banner = array(
        "id"        => $row['id'],
        "rest_id"   => $row['rest_id'],
        "title"     => $row['title'],
        "img"       => $row['img'],
        "status"    => intval($row['status'])
    );
    echo json_encode(array("ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Banner fetched successfully.","BannerData"=>$banner));
} else {
    echo json_encode(array("ResponseCode"=>"404","Result"=>"false","ResponseMsg"=>"No active banner found for this restaurant.","BannerData"=>null));
}
