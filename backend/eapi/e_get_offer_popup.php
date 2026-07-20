<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';

header('Content-type: application/json');

// Parse JSON input
$data = json_decode(file_get_contents('php://input'), true);
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
} else {
    if($data) {
        $uid = isset($data['uid']) ? $data['uid'] : '';
    } else {
        $uid = isset($_POST['uid']) ? $_POST['uid'] : '';
    }
}

// Validate user ID
if(empty($uid)) {
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"User ID is required!");
    echo json_encode($returnArr);
    exit;
}

// Get active offer popup that user hasn't clicked yet
$offer_query = "SELECT op.* FROM tbl_offer_popup op 
                WHERE op.status = 1 
                AND op.id NOT IN (
                    SELECT offer_id FROM tbl_offer_popup_clicks WHERE user_id = $uid
                )
                ORDER BY op.id DESC 
                LIMIT 1";

$offer_result = $mysqli->query($offer_query);

if($offer_result->num_rows > 0) {
    $offer = $offer_result->fetch_assoc();
    $offer_percentage = floatval(preg_replace('/[^0-9.]/', '', (string)$offer['offer_text']));
    if($offer_percentage < 0) {
        $offer_percentage = 0;
    }
    
    // Build response
    $offerData = array(
        'offer_id' => $offer['id'],
        'banner_title' => $offer['banner_title'],
        'banner_type' => $offer['banner_type'],
        'offer_text' => $offer['offer_text'],
        'offer_percentage' => $offer_percentage,
        'offer_percentage_text' => ($offer_percentage > 0 ? rtrim(rtrim(number_format($offer_percentage, 2, '.', ''), '0'), '.').'%' : ''),
        'banner_img' => $offer['banner_img']
    );
    
    // Add link based on banner type
    if($offer['banner_type'] == 'restaurant' && !empty($offer['restaurant_id'])) {
        $offerData['restaurant_id'] = $offer['restaurant_id'];
        
        // Get restaurant details
        $rest = $mysqli->query("SELECT id, title, rimg FROM rest_details WHERE id = ".$offer['restaurant_id']." AND status = 1")->fetch_assoc();
        if($rest) {
            $offerData['restaurant_name'] = $rest['title'];
            $offerData['restaurant_image'] = $rest['rimg'];
        }
    } elseif($offer['banner_type'] == 'external') {
        $offerData['external_link'] = $offer['external_link'];
    }
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Offer found!",
        "OfferData" => $offerData
    );
} else {
    // No offer available for this user
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "false",
        "ResponseMsg" => "No offer available!",
        "OfferData" => array()
    );
}

echo json_encode($returnArr);
?>
