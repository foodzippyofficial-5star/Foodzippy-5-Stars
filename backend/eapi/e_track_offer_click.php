<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';
require dirname( dirname(__FILE__) ).'/include/jwt_helper.php';

header('Content-type: application/json');

// Parse JSON input
$data = json_decode(file_get_contents('php://input'), true);
if($data) {
    $uid = isset($data['uid']) ? $data['uid'] : '';
    $offer_id = isset($data['offer_id']) ? $data['offer_id'] : '';
} else {
    $uid = isset($_POST['uid']) ? $_POST['uid'] : '';
    $offer_id = isset($_POST['offer_id']) ? $_POST['offer_id'] : '';
}

// Phase 2 (JWT rollout): if a valid token is present, its uid takes priority
// over the body/POST-derived uid above (which remains the fallback, unchanged).
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
}

// Validate inputs
if(empty($uid) || empty($offer_id)) {
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"User ID and Offer ID are required!");
    echo json_encode($returnArr);
    exit;
}

// Check if user already clicked this offer
$check_query = "SELECT id FROM tbl_offer_popup_clicks WHERE user_id = $uid AND offer_id = $offer_id";
$check_result = $mysqli->query($check_query);

if($check_result->num_rows > 0) {
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "false",
        "ResponseMsg" => "You have already used this offer!"
    );
} else {
    // Track the click
    $insert_query = "INSERT INTO tbl_offer_popup_clicks (user_id, offer_id) VALUES ($uid, $offer_id)";
    
    if($mysqli->query($insert_query)) {
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Offer tracked successfully!"
        );
    } else {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Error tracking offer!"
        );
    }
}

echo json_encode($returnArr);
?>
