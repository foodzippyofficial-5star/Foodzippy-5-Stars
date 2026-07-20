<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Optional: User ID for personalization (can be empty)
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $mysqli->real_escape_string($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? $mysqli->real_escape_string($data['uid']) : '';
}

// Optional: Cashback type filter (Student/Corporate)
$cashback_type = isset($data['cashback_type']) ? $mysqli->real_escape_string($data['cashback_type']) : '';

// Build query with optional filters
$query = "SELECT * FROM tbl_cashback_banner WHERE status = 1";

if(!empty($cashback_type))
{
    $query .= " AND cashback_type = '$cashback_type'";
}

$query .= " ORDER BY id DESC";

$banner_query = $mysqli->query($query);

if($banner_query && $banner_query->num_rows > 0)
{
    $banners = array();

    while($banner = $banner_query->fetch_assoc())
    {
        $banner_item = array(
            "id" => (int)$banner['id'],
            "banner_name" => $banner['banner_name'],
            "banner_img" => $banner['banner_img'],
            "cashback_type" => $banner['cashback_type'],
            "status" => (int)$banner['status']
        );

        $banners[] = $banner_item;
    }

    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Cashback banners fetched successfully!",
        "TotalBanners" => count($banners),
        "Banners" => $banners,
        "Status" => "success"
    );
}
else
{
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "No active cashback banners found!",
        "TotalBanners" => 0,
        "Banners" => [],
        "Status" => "success"
    );
}

echo json_encode($returnArr);
?>
