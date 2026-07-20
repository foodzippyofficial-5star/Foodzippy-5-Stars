<?php
/**
 * Ads Banners API
 *
 * GET /eapi/e_ads_banners.php
 * GET /eapi/e_ads_banners.php?banner_type=home
 * GET /eapi/e_ads_banners.php?banner_type=flash
 * GET /eapi/e_ads_banners.php?banner_type=high-protein
 * GET /eapi/e_ads_banners.php?banner_type=cart
 *
 * Response: JSON
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

header('Content-Type: application/json');

$valid_types = ['home', 'flash', 'high-protein', 'cart'];

// Support both GET params and JSON body
$input = json_decode(file_get_contents('php://input'), true);
if (!is_array($input)) $input = [];

$banner_type   = isset($input['banner_type'])   ? trim($input['banner_type'])   : (isset($_GET['banner_type']) ? trim($_GET['banner_type']) : '');
$banner_type   = $mysqli->real_escape_string($banner_type);
$is_zippy_cafe = isset($input['is_zippy_cafe']) ? intval($input['is_zippy_cafe']) : (isset($_GET['is_zippy_cafe']) ? intval($_GET['is_zippy_cafe']) : -1);

$where = ["status = 1"];
if($banner_type !== '' && in_array($banner_type, $valid_types)) {
    $where[] = "banner_type = '$banner_type'";
}
if($is_zippy_cafe === 0 || $is_zippy_cafe === 1) {
    $where[] = "is_zippy_cafe = $is_zippy_cafe";
}

$sql    = "SELECT * FROM tbl_ads_banner WHERE " . implode(" AND ", $where) . " ORDER BY display_order ASC, id DESC";
$result = $mysqli->query($sql);

$banners = [];
if($result && $result->num_rows > 0) {
    while($row = $result->fetch_assoc()) {
        $banners[] = [
            'id'             => intval($row['id']),
            'title'          => $row['title'],
            'banner_img'     => $row['banner_img'],
            'banner_type'    => $row['banner_type'],
            'display_order'  => intval($row['display_order']),
            'is_zippy_cafe'  => intval($row['is_zippy_cafe'] ?? 0),
            'status'         => intval($row['status']),
            'created_at'     => $row['created_at'],
        ];
    }
    echo json_encode([
        'ResponseCode'        => '200',
        'Result'              => 'true',
        'ResponseMsg'         => 'Ads banners fetched successfully!',
        'banner_type_filter'  => $banner_type !== '' ? $banner_type : 'all',
        'is_zippy_cafe_filter'=> $is_zippy_cafe === -1 ? 'all' : $is_zippy_cafe,
        'total_banners'       => count($banners),
        'AdsBannerData'       => $banners,
    ]);
} else {
    echo json_encode([
        'ResponseCode'        => '200',
        'Result'              => 'true',
        'ResponseMsg'         => 'No ads banners found!',
        'banner_type_filter'  => $banner_type !== '' ? $banner_type : 'all',
        'is_zippy_cafe_filter'=> $is_zippy_cafe === -1 ? 'all' : $is_zippy_cafe,
        'total_banners'       => 0,
        'AdsBannerData'       => [],
    ]);
}
