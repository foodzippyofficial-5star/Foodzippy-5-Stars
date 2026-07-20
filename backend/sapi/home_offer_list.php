<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
}
else 
{
    // Verify restaurant exists and is active
    $rest_check = $mysqli->query("SELECT id, title FROM rest_details WHERE id = ".$rest_id." AND status = 1");
    
    if($rest_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid restaurant or restaurant is inactive!"
        );
    }
    else
    {
        // Fetch all active offers
        $offer_query = $mysqli->query("
            SELECT * FROM tbl_home_offer 
            WHERE status = 1 
            ORDER BY display_order ASC, id DESC
        ");
        
        $pending_offers = array();
        $accepted_offers = array();
        $rejected_offers = array();
        
        if($offer_query && $offer_query->num_rows > 0)
        {
            while($offer = $offer_query->fetch_assoc())
            {
                // Parse rest_ids and pending_rest_ids
                $accepted_rest_ids = !empty($offer['rest_ids']) ? array_map('trim', explode(',', $offer['rest_ids'])) : array();
                $pending_rest_ids = !empty($offer['pending_rest_ids']) ? array_map('trim', explode(',', $offer['pending_rest_ids'])) : array();
                
                // Determine status for this restaurant
                $offer_status = 'pending'; // default
                
                if(in_array((string)$rest_id, $accepted_rest_ids, true)) {
                    $offer_status = 'accepted';
                } elseif(in_array((string)$rest_id, $pending_rest_ids, true)) {
                    $offer_status = 'rejected';
                }
                // If restaurant ID is not in either list, it's a new pending request
                
                // Build offer data
                $offer_data = array(
                    "id" => (int)$offer['id'],
                    "title" => $offer['title'],
                    "subtitle" => $offer['subtitle'] ? $offer['subtitle'] : '',
                    "discount_text" => $offer['discount_text'] ? $offer['discount_text'] : '',
                    "offer_img" => $offer['offer_img'],
                    "offer_type" => $offer['offer_type'],
                    "type_id" => $offer['type_id'] ? (int)$offer['type_id'] : null,
                    "external_link" => $offer['external_link'] ? $offer['external_link'] : null,
                    "display_order" => (int)$offer['display_order'],
                    "status" => $offer_status,
                    "created_at" => $offer['created_at']
                );
                
                // Categorize by status
                if($offer_status == 'accepted') {
                    $accepted_offers[] = $offer_data;
                } elseif($offer_status == 'rejected') {
                    $rejected_offers[] = $offer_data;
                } else {
                    $pending_offers[] = $offer_data;
                }
            }
        }
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Offers fetched successfully!",
            "TotalPending" => count($pending_offers),
            "TotalAccepted" => count($accepted_offers),
            "TotalRejected" => count($rejected_offers),
            "PendingOffers" => $pending_offers,
            "AcceptedOffers" => $accepted_offers,
            "RejectedOffers" => $rejected_offers
        );
    }
}

echo json_encode($returnArr);
?>
