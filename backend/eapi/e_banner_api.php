<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// User-facing API must only return published banners.
$query = $mysqli->query("SELECT * FROM `tbl_banner` WHERE status=1 ORDER BY id DESC");

$banners = array();

if($query->num_rows > 0)
{
    while($row = $query->fetch_assoc())
    {
        $banner = array();
        $banner['id'] = $row['id'];
        $banner['img'] = $row['img'];
        $banner['rid'] = $row['rid'];
        $banner['status'] = $row['status'];
        
        // Get restaurant name if rid is not 0
        if($row['rid'] != 0)
        {
            $rest = $mysqli->query("SELECT id, title FROM rest_details WHERE id=".$row['rid'])->fetch_assoc();
            if($rest)
            {
                $banner['restaurant_id'] = $rest['id'];
                $banner['restaurant_name'] = $rest['title'];
                $banner['is_clickable'] = true;
            }
            else
            {
                $banner['restaurant_id'] = 0;
                $banner['restaurant_name'] = 'Restaurant Not Found';
                $banner['is_clickable'] = false;
            }
        }
        else
        {
            $banner['restaurant_id'] = 0;
            $banner['restaurant_name'] = 'Unclickable';
            $banner['is_clickable'] = false;
        }
        
        $banners[] = $banner;
    }
    
    $returnArr = array(
        "ResponseCode"=>"200",
        "Result"=>"true",
        "ResponseMsg"=>"Banners Get Successfully!",
        "total_banners"=>count($banners),
        "BannerData"=>$banners
    );
}
else
{
    $returnArr = array(
        "ResponseCode"=>"200",
        "Result"=>"true",
        "ResponseMsg"=>"No Banners Found!",
        "total_banners"=>0,
        "BannerData"=>array()
    );
}

echo json_encode($returnArr);
?>
