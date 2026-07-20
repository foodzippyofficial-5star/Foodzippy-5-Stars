<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

header('Content-type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: POST, GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data)) $data = $_GET;

// Optional filters
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $mysqli->real_escape_string($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? $mysqli->real_escape_string($data['uid']) : '';
}
$is_zippy_cafe = isset($data['is_zippy_cafe']) ? intval($data['is_zippy_cafe']) : -1; // -1 = no filter

// Build WHERE clause
$where = "status = 1";
if ($is_zippy_cafe === 0 || $is_zippy_cafe === 1) {
    $where .= " AND is_zippy_cafe = $is_zippy_cafe";
}

$banner_query = $mysqli->query(
    "SELECT * FROM tbl_home_banner WHERE $where ORDER BY display_order ASC, id DESC"
);

if ($banner_query && $banner_query->num_rows > 0)
{
    $banners = array();

    while ($banner = $banner_query->fetch_assoc())
    {
        $target_data = null;
        $action_type = "none";

        if ($banner['banner_type'] == 'Restaurant' && $banner['type_id'] != null)
        {
            $rest_query = $mysqli->query("SELECT id, title, rimg, landmark, rate, dtime, status, rstatus FROM rest_details WHERE id = ".$banner['type_id']);
            if ($rest_query && $rest_query->num_rows > 0)
            {
                $rest = $rest_query->fetch_assoc();
                $target_data = array(
                    "rest_id"            => (int)$rest['id'],
                    "rest_title"         => $rest['title'],
                    "rest_img"           => $rest['rimg'],
                    "rest_address"       => $rest['landmark'],
                    "rest_rating"        => $rest['rate'],
                    "rest_delivery_time" => $rest['dtime'],
                    "rest_is_open"       => (int)$rest['rstatus']
                );
                $action_type = "open_restaurant";
            }
        }
        else if ($banner['banner_type'] == 'Category' && $banner['type_id'] != null)
        {
            $cat_query = $mysqli->query("SELECT id, cat_name, cat_img FROM tbl_category WHERE id = ".$banner['type_id']." AND cat_status = 1");
            if ($cat_query && $cat_query->num_rows > 0)
            {
                $cat = $cat_query->fetch_assoc();
                $target_data = array(
                    "cat_id"   => (int)$cat['id'],
                    "cat_name" => $cat['cat_name'],
                    "cat_img"  => $cat['cat_img']
                );
                $action_type = "open_category";
            }
        }
        else if ($banner['banner_type'] == 'External' && $banner['external_link'])
        {
            $target_data = array("external_url" => $banner['external_link']);
            $action_type = "open_url";
        }

        $banners[] = array(
            "id"             => (int)$banner['id'],
            "title"          => $banner['title'],
            "subtitle"       => $banner['subtitle'] ? $banner['subtitle'] : '',
            "banner_img"     => $banner['banner_img'],
            "banner_type"    => $banner['banner_type'],
            "action_type"    => $action_type,
            "type_id"        => $banner['type_id'] ? (int)$banner['type_id'] : null,
            "external_link"  => $banner['external_link'] ? $banner['external_link'] : null,
            "target_data"    => $target_data,
            "display_order"  => (int)$banner['display_order'],
            "is_zippy_cafe"  => (int)($banner['is_zippy_cafe'] ?? 0),
        );
    }

    $returnArr = array(
        "ResponseCode"   => "200",
        "Result"         => "true",
        "ResponseMsg"    => "Home banners fetched successfully!",
        "TotalBanners"   => count($banners),
        "is_zippy_cafe"  => $is_zippy_cafe === -1 ? "all" : $is_zippy_cafe,
        "Banners"        => $banners
    );
}
else
{
    $returnArr = array(
        "ResponseCode"  => "200",
        "Result"        => "true",
        "ResponseMsg"   => "No active banners found!",
        "TotalBanners"  => 0,
        "is_zippy_cafe" => $is_zippy_cafe === -1 ? "all" : $is_zippy_cafe,
        "Banners"       => []
    );
}

echo json_encode($returnArr);
?>
