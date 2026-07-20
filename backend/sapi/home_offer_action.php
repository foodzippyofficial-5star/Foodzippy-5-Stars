<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

// Disable HTML error output (errors will only go to log file)
ini_set('display_errors', 0);
ini_set('display_startup_errors', 0);
ini_set('log_errors', 1);
error_reporting(E_ALL);

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$offer_id = isset($data['offer_id']) ? $mysqli->real_escape_string($data['offer_id']) : '';
$action = isset($data['action']) ? $mysqli->real_escape_string($data['action']) : ''; // 'accept' or 'reject'

// Log the request for debugging (check error_log file)
error_log("Home Offer Action - REST_ID: $rest_id, OFFER_ID: $offer_id, ACTION: $action");

if($rest_id == '' || $offer_id == '' || $action == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID, Offer ID and Action are required!"
    );
}
else if($action != 'accept' && $action != 'reject')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Invalid action! Use 'accept' or 'reject'."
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
        // Verify offer exists and is active
        $offer_check = $mysqli->query("SELECT * FROM tbl_home_offer WHERE id = ".$offer_id." AND status = 1");
        
        if($offer_check->num_rows == 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid offer or offer is inactive!"
            );
        }
        else
        {
            $offer_data = $offer_check->fetch_assoc();
            
            // Parse existing restaurant IDs
            $accepted_rest_ids = !empty($offer_data['rest_ids']) ? array_map('trim', explode(',', $offer_data['rest_ids'])) : array();
            $pending_rest_ids = !empty($offer_data['pending_rest_ids']) ? array_map('trim', explode(',', $offer_data['pending_rest_ids'])) : array();
            
            // Remove restaurant ID from both lists first (to avoid duplicates)
            $accepted_rest_ids = array_filter($accepted_rest_ids, function($id) use ($rest_id) {
                return trim($id) != $rest_id;
            });
            $pending_rest_ids = array_filter($pending_rest_ids, function($id) use ($rest_id) {
                return trim($id) != $rest_id;
            });
            
            if($action == 'accept')
            {
                // Add to accepted list and clear any previous rejection marker
                $accepted_rest_ids[] = (string)$rest_id;
                $message = "Offer accepted successfully!";
            }
            else // reject
            {
                // Persist rejection so offer does not appear again as pending after refresh
                $pending_rest_ids[] = (string)$rest_id;
                $message = "Offer rejected successfully!";
            }
            
            // Convert arrays back to comma-separated strings
            $accepted_rest_ids = array_values(array_unique(array_filter($accepted_rest_ids, 'strlen')));
            $pending_rest_ids = array_values(array_unique(array_filter($pending_rest_ids, 'strlen')));

            $rest_ids_str = !empty($accepted_rest_ids) ? implode(',', $accepted_rest_ids) : '';
            $pending_rest_ids_str = !empty($pending_rest_ids) ? implode(',', $pending_rest_ids) : '';
            
            // Update the offer
            $update_query = "UPDATE tbl_home_offer SET 
                            rest_ids = '".$mysqli->real_escape_string($rest_ids_str)."',
                            pending_rest_ids = '".$mysqli->real_escape_string($pending_rest_ids_str)."'
                            WHERE id = ".$offer_id;
            
            error_log("Update Query: " . $update_query);
            
            if($mysqli->query($update_query))
            {
                error_log("Update successful for offer ID: " . $offer_id);
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => $message,
                    "OfferID" => (int)$offer_id,
                    "Action" => $action
                );
            }
            else
            {
                error_log("Update failed: " . $mysqli->error);
                $returnArr = array(
                    "ResponseCode" => "401",
                    "Result" => "false",
                    "ResponseMsg" => "Failed to update offer: " . $mysqli->error
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
