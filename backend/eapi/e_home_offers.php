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

// Fetch active offers ordered by display_order
$offer_query = $mysqli->query("
    SELECT * FROM tbl_home_offer 
    WHERE status = 1 
    ORDER BY display_order ASC, id DESC
");

if($offer_query && $offer_query->num_rows > 0)
{
    $offers = array();
    
    while($offer = $offer_query->fetch_assoc())
    {
        // Initialize target data
        $target_data = null;
        $action_type = "none"; // none, open_restaurant, open_category, open_url
        
        // Get target details based on offer type
        if($offer['offer_type'] == 'Restaurant' && $offer['type_id'] != null)
        {
            $rest_query = $mysqli->query("SELECT id, title, rimg, landmark, rate, dtime, status, rstatus FROM rest_details WHERE id = ".$offer['type_id']."");
            
            if($rest_query && $rest_query->num_rows > 0)
            {
                $rest = $rest_query->fetch_assoc();
                
                $target_data = array(
                    "rest_id" => (int)$rest['id'],
                    "rest_title" => $rest['title'],
                    "rest_img" => $rest['rimg'],
                    "rest_address" => $rest['landmark'],
                    "rest_rating" => $rest['rate'],
                    "rest_delivery_time" => $rest['dtime'],
                    "rest_is_open" => (int)$rest['rstatus']
                );
                
                $action_type = "open_restaurant";
            }
        }
        else if($offer['offer_type'] == 'Category' && $offer['type_id'] != null)
        {
            $cat_query = $mysqli->query("SELECT id, cat_name, cat_img FROM tbl_category WHERE id = ".$offer['type_id']." AND cat_status = 1");
            
            if($cat_query && $cat_query->num_rows > 0)
            {
                $cat = $cat_query->fetch_assoc();
                
                $target_data = array(
                    "cat_id" => (int)$cat['id'],
                    "cat_name" => $cat['cat_name'],
                    "cat_img" => $cat['cat_img']
                );
                
                $action_type = "open_category";
            }
        }
        else if($offer['offer_type'] == 'External' && $offer['external_link'])
        {
            $target_data = array(
                "external_url" => $offer['external_link']
            );
            
            $action_type = "open_url";
        }
        
        $offer_item = array(
            "id" => (int)$offer['id'],
            "title" => $offer['title'],
            "subtitle" => $offer['subtitle'] ? $offer['subtitle'] : '',
            "discount_text" => $offer['discount_text'] ? $offer['discount_text'] : '',
            "offer_img" => $offer['offer_img'],
            "offer_type" => $offer['offer_type'],
            "action_type" => $action_type,
            "type_id" => $offer['type_id'] ? (int)$offer['type_id'] : null,
            "external_link" => $offer['external_link'] ? $offer['external_link'] : null,
            "target_data" => $target_data,
            "display_order" => (int)$offer['display_order']
        );
        
        $offers[] = $offer_item;
    }
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Home offers fetched successfully!",
        "TotalOffers" => count($offers),
        "Offers" => $offers
    );
}
else
{
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "No active offers found!",
        "TotalOffers" => 0,
        "Offers" => []
    );
}

echo json_encode($returnArr);
?>
