<?php
/**
 * Pop Up Banners API
 *
 * GET  /eapi/e_popup_banners.php                          — all active banners
 * GET  /eapi/e_popup_banners.php?banner_type=general      — general only
 * GET  /eapi/e_popup_banners.php?banner_type=link_to_restaurant
 * GET  /eapi/e_popup_banners.php?rest_id=5               — banners linked to restaurant 5
 *
 * Also accepts JSON POST body with the same keys.
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

// Support both GET params and JSON body
$input = json_decode(file_get_contents('php://input'), true);
if (!is_array($input)) $input = [];

$banner_type = isset($input['banner_type']) ? trim($input['banner_type'])
             : (isset($_GET['banner_type'])  ? trim($_GET['banner_type']) : '');
$rest_id     = isset($input['rest_id'])     ? intval($input['rest_id'])
             : (isset($_GET['rest_id'])      ? intval($_GET['rest_id'])  : 0);

$valid_types = ['general', 'link_to_restaurant'];

$where = ["pb.status = 1"];

if($banner_type !== '' && in_array($banner_type, $valid_types)) {
    $banner_type_safe = $mysqli->real_escape_string($banner_type);
    $where[] = "pb.banner_type = '$banner_type_safe'";
}
if($rest_id > 0) {
    $where[] = "pb.rest_id = $rest_id";
}

$sql = "
    SELECT
        pb.id,
        pb.title,
        pb.banner_img,
        pb.banner_type,
        pb.rest_id,
        pb.status,
        pb.created_at,
        rd.title          AS restaurant_name,
        rd.rimg           AS restaurant_image,
        rd.landmark       AS restaurant_address,
        rd.rate           AS restaurant_rating,
        rd.dtime          AS delivery_time,
        rd.rstatus        AS restaurant_is_open,
        rd.is_zippy_cafe  AS restaurant_is_zippy_cafe
    FROM tbl_popup_banner pb
    LEFT JOIN rest_details rd ON rd.id = pb.rest_id AND pb.rest_id > 0
    WHERE " . implode(" AND ", $where) . "
    ORDER BY pb.id DESC
";

$result  = $mysqli->query($sql);
$banners = [];

if($result && $result->num_rows > 0) {
    while($row = $result->fetch_assoc()) {
        $item = [
            'id'          => intval($row['id']),
            'title'       => $row['title'],
            'banner_img'  => $row['banner_img'],
            'banner_type' => $row['banner_type'],
            'rest_id'     => intval($row['rest_id']),
            'status'      => intval($row['status']),
            'created_at'  => $row['created_at'],
            'restaurant'  => null,
        ];

        if($row['banner_type'] === 'link_to_restaurant' && intval($row['rest_id']) > 0 && !empty($row['restaurant_name'])) {
            $item['restaurant'] = [
                'restaurant_id'           => intval($row['rest_id']),
                'restaurant_name'         => $row['restaurant_name'],
                'restaurant_image'        => $row['restaurant_image'],
                'restaurant_address'      => $row['restaurant_address'],
                'restaurant_rating'       => $row['restaurant_rating'],
                'delivery_time'           => $row['delivery_time'],
                'restaurant_is_open'      => intval($row['restaurant_is_open'] ?? 0),
                'restaurant_is_zippy_cafe'=> intval($row['restaurant_is_zippy_cafe'] ?? 0),
            ];
        }

        $banners[] = $item;
    }

    echo json_encode([
        'ResponseCode'        => '200',
        'Result'              => 'true',
        'ResponseMsg'         => 'Pop up banners fetched successfully!',
        'banner_type_filter'  => $banner_type !== '' ? $banner_type : 'all',
        'rest_id_filter'      => $rest_id > 0 ? $rest_id : 'all',
        'total_banners'       => count($banners),
        'PopUpBannerData'     => $banners,
    ]);
} else {
    echo json_encode([
        'ResponseCode'        => '200',
        'Result'              => 'true',
        'ResponseMsg'         => 'No pop up banners found!',
        'banner_type_filter'  => $banner_type !== '' ? $banner_type : 'all',
        'rest_id_filter'      => $rest_id > 0 ? $rest_id : 'all',
        'total_banners'       => 0,
        'PopUpBannerData'     => [],
    ]);
}
