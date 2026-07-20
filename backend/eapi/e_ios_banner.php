<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

header('Content-Type: application/json');

$service_type = isset($_GET['service_type']) ? $mysqli->real_escape_string(trim($_GET['service_type'])) : '';
$type         = isset($_GET['type'])         ? $mysqli->real_escape_string(trim($_GET['type']))         : '';

$where = ["status = 1"];
if($service_type !== '') $where[] = "service_type = '$service_type'";
if($type !== '')         $where[] = "type = '$type'";

$sql    = "SELECT * FROM tbl_ios_banner WHERE " . implode(" AND ", $where) . " ORDER BY id DESC";
$result = $mysqli->query($sql);

$banners = [];
if($result && $result->num_rows > 0) {
    while($row = $result->fetch_assoc()) {
        $banners[] = [
            'id'           => intval($row['id']),
            'img'          => $row['img'],
            'service_type' => $row['service_type'],
            'type'         => $row['type'],
            'header_color' => $row['header_color'],
            'tap_bg_color' => $row['tap_bg_color'],
            'status'       => intval($row['status'])
        ];
    }
    echo json_encode([
        'ResponseCode'      => '200',
        'Result'            => 'true',
        'ResponseMsg'       => 'iOS Banners fetched successfully!',
        'service_type_filter' => $service_type !== '' ? $service_type : 'all',
        'type_filter'       => $type !== '' ? $type : 'all',
        'total_banners'     => count($banners),
        'IosBannerData'     => $banners
    ]);
} else {
    echo json_encode([
        'ResponseCode'      => '200',
        'Result'            => 'true',
        'ResponseMsg'       => 'No iOS Banners Found!',
        'service_type_filter' => $service_type !== '' ? $service_type : 'all',
        'type_filter'       => $type !== '' ? $type : 'all',
        'total_banners'     => 0,
        'IosBannerData'     => []
    ]);
}
