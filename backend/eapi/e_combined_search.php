<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/delivery_radius_helper.php';

ini_set('display_errors', 0);
error_reporting(0);
header('Content-Type: application/json');

$data    = json_decode(file_get_contents('php://input'), true);
$keyword = isset($data['keyword']) ? trim($data['keyword']) : '';
$lats    = isset($data['lats'])    ? trim($data['lats'])    : '';
$longs   = isset($data['longs'])   ? trim($data['longs'])   : '';
$uid     = isset($data['uid'])     ? intval($data['uid'])   : 0;

if($keyword === '' || $lats === '' || $longs === '') {
    echo json_encode(["ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"keyword, lats and longs are required!"]);
    exit;
}

if(mb_strlen($keyword) < 2) {
    echo json_encode(["ResponseCode"=>"200","Result"=>"true","ResponseMsg"=>"Search results fetched successfully!",
        "keyword"=>$keyword,"total_restaurants"=>0,"total_food_items"=>0,"food_items"=>[]]);
    exit;
}

$kw    = $mysqli->real_escape_string($keyword);
$lats  = (float)$lats;
$longs = (float)$longs;

// Bounding box ~100 km — broad enough to catch all nearby results
$lat_min = $lats - 1.00;
$lat_max = $lats + 1.00;
$lng_min = $longs - 1.30;
$lng_max = $longs + 1.30;

// ── FOOD ITEM SEARCH (across all active restaurants near user) ────────────────
$item_sql = "
    SELECT mi.id, mi.title, mi.item_img, mi.price, mi.is_veg, mi.is_egg,
           mi.cdesc, mi.is_customize, mi.rid,
           rd.title    AS rest_name,
           rd.rimg     AS rest_img,
           rd.rstatus  AS rest_is_open,
           rd.lats     AS rest_lats,
           rd.longs    AS rest_longs,
           rd.dtime    AS rest_delivery_time,
           rd.rate     AS rest_rating,
           (((acos(
               sin(($lats * pi()/180)) * sin((rd.lats * pi()/180)) +
               cos(($lats * pi()/180)) * cos((rd.lats * pi()/180)) *
               cos((($longs - rd.longs) * pi()/180))
           )) * 180/pi()) * 60 * 1.1515 * 1.609344) AS distance_km
    FROM menu_item mi
    INNER JOIN rest_details rd ON rd.id = mi.rid
    WHERE mi.status = 1
      AND rd.status = 1
      AND rd.lats  BETWEEN $lat_min AND $lat_max
      AND rd.longs BETWEEN $lng_min AND $lng_max
      AND mi.title LIKE '%$kw%'
    ORDER BY distance_km ASC
    LIMIT 100
";

$item_result = $mysqli->query($item_sql);
$food_items  = [];
$unique_rests = [];

if($item_result && $item_result->num_rows > 0) {
    while($item = $item_result->fetch_assoc()) {
        $distanceKm = (float)$item['distance_km'];
        $veg_flag   = intval($item['is_veg']);

        $unique_rests[$item['rid']] = 1;

        $food_items[] = [
            'item_id'      => intval($item['id']),
            'item_name'    => $item['title'],
            'item_img'     => $item['item_img'],
            'item_price'   => $item['price'],
            'item_desc'    => $item['cdesc'],
            'is_veg'       => $veg_flag,
            'is_customize' => intval($item['is_customize']),
            'restaurant'   => [
                'rest_id'           => intval($item['rid']),
                'rest_name'         => $item['rest_name'],
                'rest_img'          => $item['rest_img'],
                'rest_is_open'      => intval($item['rest_is_open']),
                'rest_rating'       => $item['rest_rating'],
                'rest_delivery_time'=> $item['rest_delivery_time'],
                'rest_distance'     => number_format($distanceKm, 2, '.', '') . ' Kms',
            ],
            'result_type' => 'food_item',
        ];
    }
}

echo json_encode([
    "ResponseCode"      => "200",
    "Result"            => "true",
    "ResponseMsg"       => "Search results fetched successfully!",
    "keyword"           => $keyword,
    "total_restaurants" => count($unique_rests),
    "total_food_items"  => count($food_items),
    "food_items"        => $food_items,
]);
