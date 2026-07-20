<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';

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
    // Get dine-in settings
    $settings_query = $mysqli->query("SELECT * FROM tbl_dine_settings WHERE rest_id = ".$rest_id."");
    
    if($settings_query && $settings_query->num_rows > 0)
    {
        $settings = $settings_query->fetch_assoc();
        
        // Get restaurant details
        $rest_query = $mysqli->query("SELECT id, title, landmark, rimg FROM rest_details WHERE id = ".$rest_id."");
        $rest_data = $rest_query->fetch_assoc();
        
        $response_data = array(
            "restaurant_info" => array(
                "rest_id" => $rest_data['id'],
                "rest_name" => $rest_data['title'],
                "rest_address" => $rest_data['landmark'],
                "rest_image" => $rest_data['rimg']
            ),
            "booking_settings" => array(
                "is_dine_booking_enabled" => $settings['is_dine_booking_enabled'] == 1 ? true : false,
                "max_guests_per_booking" => (int)$settings['max_guests_per_booking'],
                "advance_booking_days" => (int)$settings['advance_booking_days'],
                "min_booking_hours" => (int)$settings['min_booking_hours'],
                "allow_cancellation" => $settings['allow_cancellation'] == 1 ? true : false,
                "cancellation_hours" => (int)$settings['cancellation_hours']
            ),
            "lunch_settings" => array(
                "start_time" => date('h:i A', strtotime($settings['lunch_start_time'])),
                "end_time" => date('h:i A', strtotime($settings['lunch_end_time'])),
                "per_guest_amount" => (float)$settings['lunch_per_guest_amount'],
                "formatted_amount" => "₹".number_format($settings['lunch_per_guest_amount'], 2)
            ),
            "dinner_settings" => array(
                "start_time" => date('h:i A', strtotime($settings['dinner_start_time'])),
                "end_time" => date('h:i A', strtotime($settings['dinner_end_time'])),
                "per_guest_amount" => (float)$settings['dinner_per_guest_amount'],
                "formatted_amount" => "₹".number_format($settings['dinner_per_guest_amount'], 2)
            ),
            "payment_settings" => array(
                "require_advance_payment" => $settings['require_advance_payment'] == 1 ? true : false,
                "advance_payment_percent" => (float)$settings['advance_payment_percent'],
                "tax_percent" => (float)$settings['tax_percent']
            ),
            "time_slots" => array(
                "lunch" => array(
                    "label" => "Lunch",
                    "value" => "Lunch",
                    "start_time" => $settings['lunch_start_time'],
                    "end_time" => $settings['lunch_end_time'],
                    "per_guest_amount" => (float)$settings['lunch_per_guest_amount']
                ),
                "dinner" => array(
                    "label" => "Dinner",
                    "value" => "Dinner",
                    "start_time" => $settings['dinner_start_time'],
                    "end_time" => $settings['dinner_end_time'],
                    "per_guest_amount" => (float)$settings['dinner_per_guest_amount']
                )
            )
        );
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Settings retrieved successfully!",
            "SettingsData" => $response_data
        );
    }
    else
    {
        $returnArr = array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Dine-in booking not available for this restaurant!"
        );
    }
}

echo json_encode($returnArr);
?>
