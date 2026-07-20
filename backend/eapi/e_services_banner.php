<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data)) $data = [];

// Support both GET params and JSON body
$service_type  = isset($data['service_type'])  ? $mysqli->real_escape_string($data['service_type'])  : (isset($_GET['service_type'])  ? $mysqli->real_escape_string($_GET['service_type'])  : '');
$type          = isset($data['type'])          ? $mysqli->real_escape_string($data['type'])          : (isset($_GET['type'])          ? $mysqli->real_escape_string($_GET['type'])          : '');
$is_zippy_cafe = isset($data['is_zippy_cafe']) ? intval($data['is_zippy_cafe'])                      : (isset($_GET['is_zippy_cafe']) ? intval($_GET['is_zippy_cafe'])                      : -1); // -1 = no filter

// Build query based on filters
$where_conditions = array("status=1");

if($service_type != '')
{
    $where_conditions[] = "service_type='".$service_type."'";
}

if($type != '')
{
    $where_conditions[] = "type='".$type."'";
}

if($is_zippy_cafe === 0 || $is_zippy_cafe === 1)
{
    $where_conditions[] = "is_zippy_cafe=".$is_zippy_cafe;
}

$where_clause = implode(" AND ", $where_conditions);
$query = $mysqli->query("SELECT * FROM `tbl_services_banner` WHERE ".$where_clause." ORDER BY id DESC");

$banners = array();

if($query->num_rows > 0)
{
    while($row = $query->fetch_assoc())
    {
        $banner = array();
        $banner['id']            = $row['id'];
        $banner['img']           = $row['img'];
        $banner['service_type']  = $row['service_type'];
        $banner['type']          = $row['type'];
        $banner['is_zippy_cafe'] = intval($row['is_zippy_cafe'] ?? 0);
        $banner['status']        = $row['status'];
        
        $banners[] = $banner;
    }
    
    $returnArr = array(
        "ResponseCode"         => "200",
        "Result"               => "true",
        "ResponseMsg"          => "Services Banner Get Successfully!",
        "service_type_filter"  => $service_type != '' ? $service_type : 'all',
        "type_filter"          => $type != '' ? $type : 'all',
        "is_zippy_cafe_filter" => $is_zippy_cafe === -1 ? 'all' : $is_zippy_cafe,
        "total_banners"        => count($banners),
        "ServicesBannerData"   => $banners
    );
}
else
{
    $returnArr = array(
        "ResponseCode"         => "200",
        "Result"               => "true",
        "ResponseMsg"          => "No Services Banner Found!",
        "service_type_filter"  => $service_type != '' ? $service_type : 'all',
        "type_filter"          => $type != '' ? $type : 'all',
        "is_zippy_cafe_filter" => $is_zippy_cafe === -1 ? 'all' : $is_zippy_cafe,
        "total_banners"        => 0,
        "ServicesBannerData"   => array()
    );
}

echo json_encode($returnArr);
?>
