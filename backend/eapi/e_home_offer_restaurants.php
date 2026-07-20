<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $mysqli->real_escape_string($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? $mysqli->real_escape_string($data['uid']) : '';
}
$lats     = isset($data['lats']) ? $mysqli->real_escape_string($data['lats']) : '';
$longs    = isset($data['longs']) ? $mysqli->real_escape_string($data['longs']) : '';
$offer_id = isset($data['offer_id']) ? (int)$data['offer_id'] : 0;

if($uid === '' || $offer_id === 0)
{
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result'       => 'false',
        'ResponseMsg'  => 'uid and offer_id are required!'
    ));
    exit;
}

function distance_km($lat1, $lon1, $lat2, $lon2) {
    $theta = $lon1 - $lon2;
    $dist  = sin(deg2rad($lat1)) * sin(deg2rad($lat2)) +  cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * cos(deg2rad($theta));
    $dist  = acos($dist);
    $dist  = rad2deg($dist);
    $miles = $dist * 60 * 1.1515;
    return ($miles * 1.609344); // KM
}

// Fetch offer
$offer_q = $mysqli->query("SELECT * FROM tbl_home_offer WHERE id = ".$offer_id." AND status = 1");
if(!$offer_q || $offer_q->num_rows == 0)
{
    echo json_encode(array(
        'ResponseCode' => '404',
        'Result'       => 'false',
        'ResponseMsg'  => 'Offer not found or inactive!'
    ));
    exit;
}

$offer = $offer_q->fetch_assoc();

// Parse restaurant IDs that accepted this offer
$rest_ids_raw = isset($offer['rest_ids']) ? trim($offer['rest_ids']) : '';
if($rest_ids_raw === '')
{
    echo json_encode(array(
        'ResponseCode' => '200',
        'Result'       => 'true',
        'ResponseMsg'  => 'No restaurant has accepted this offer yet.',
        'Offer'        => array(
            'id'            => (int)$offer['id'],
            'title'         => $offer['title'],
            'subtitle'      => $offer['subtitle'] ? $offer['subtitle'] : '',
            'discount_text' => $offer['discount_text'] ? $offer['discount_text'] : '',
            'offer_img'     => $offer['offer_img'],
            'offer_type'    => $offer['offer_type']
        ),
        'Restaurants' => array()
    ));
    exit;
}

$rest_id_parts = array_filter(explode(',', $rest_ids_raw));
$rest_id_ints  = array();
foreach($rest_id_parts as $rid){
    $rid = (int)trim($rid);
    if($rid > 0){
        $rest_id_ints[] = $rid;
    }
}
$rest_id_ints = array_unique($rest_id_ints);

if(empty($rest_id_ints))
{
    echo json_encode(array(
        'ResponseCode' => '200',
        'Result'       => 'true',
        'ResponseMsg'  => 'No restaurant has accepted this offer yet.',
        'Offer'        => array(
            'id'            => (int)$offer['id'],
            'title'         => $offer['title'],
            'subtitle'      => $offer['subtitle'] ? $offer['subtitle'] : '',
            'discount_text' => $offer['discount_text'] ? $offer['discount_text'] : '',
            'offer_img'     => $offer['offer_img'],
            'offer_type'    => $offer['offer_type']
        ),
        'Restaurants' => array()
    ));
    exit;
}

$id_list = implode(',', $rest_id_ints);

$rest_q = $mysqli->query("SELECT * FROM rest_details WHERE status = 1 AND id IN (".$id_list.")");

$restaurants = array();

if($rest_q && $rest_q->num_rows > 0)
{
    while($r = $rest_q->fetch_assoc())
    {
        // Skip restaurants with no active menu items
        $mitem = $mysqli->query("SELECT id FROM menu_item WHERE status = 1 AND rid = ".$r['id'])->num_rows;
        if($mitem == 0){
            continue;
        }

        // Rating from orders if available
        $checkrate = $mysqli->query("SELECT id FROM tbl_order WHERE rest_id = ".$r['id']." AND o_status = 'Completed' AND rest_store != 0")->num_rows;
        if($checkrate != 0)
        {
            $rdata_rest = $mysqli->query("SELECT SUM(rest_store)/COUNT(*) AS rate_rest FROM tbl_order WHERE rest_id = ".$r['id']." AND o_status = 'Completed' AND rest_store != 0")->fetch_assoc();
            $rating = number_format((float)$rdata_rest['rate_rest'], 2, '.', '');
        }
        else
        {
            $rating = $r['rate'];
        }

        $is_open = (int)$r['rstatus'];
        $img     = $is_open === 1 ? $r['rimg'] : $r['close_img'];

        $distance = '';
        if($lats !== '' && $longs !== '' && $r['lats'] != '' && $r['longs'] != ''){
            $distance_km = distance_km($r['lats'], $r['longs'], $lats, $longs);
            $distance    = number_format((float)$distance_km, 2, '.', '').' Kms';
        }

        $restaurants[] = array(
            'rest_id'          => (int)$r['id'],
            'rest_title'       => $r['title'],
            'rest_img'         => $img,
            'rest_full_address'=> $r['landmark'],
            'rest_rating'      => $rating,
            'rest_deliverytime'=> $r['dtime'],
            'rest_costfortwo'  => $r['atwo'],
            'rest_is_veg'      => $r['is_pure'],
            'rest_is_open'     => $is_open,
            'rest_charge'      => $r['store_charge'],
            'rest_dcharge'     => $r['dcharge'],
            'rest_morder'      => $r['morder'],
            'rest_sdesc'       => $r['sdesc'],
            'rest_distance'    => $distance,
            'IS_FAVOURITE'     => $mysqli->query("SELECT id FROM tbl_fav WHERE uid = ".$uid." AND rest_id = ".$r['id'])->num_rows
        );
    }
}

$offer_info = array(
    'id'            => (int)$offer['id'],
    'title'         => $offer['title'],
    'subtitle'      => $offer['subtitle'] ? $offer['subtitle'] : '',
    'discount_text' => $offer['discount_text'] ? $offer['discount_text'] : '',
    'offer_img'     => $offer['offer_img'],
    'offer_type'    => $offer['offer_type'],
    'accepted_restaurant_count' => count($restaurants)
);

echo json_encode(array(
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Restaurants for offer fetched successfully!',
    'Offer'        => $offer_info,
    'Restaurants'  => $restaurants
));
exit;
?>
