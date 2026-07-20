<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

// Validation
if($rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
    echo json_encode($returnArr);
    exit;
}

// Get dine-in booking settings
$settings_query = $mysqli->query("SELECT * FROM tbl_dine_settings WHERE rest_id = ".$rest_id."");

if($settings_query && $settings_query->num_rows > 0)
{
    $settings = $settings_query->fetch_assoc();
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Settings retrieved successfully!",
        "SettingsData" => array(
            "id" => (int)$settings['id'],
            "rest_id" => (int)$settings['rest_id'],
            "is_dine_booking_enabled" => (int)$settings['is_dine_booking_enabled'],
            "is_enabled" => (int)$settings['is_dine_booking_enabled'] == 1 ? true : false,
            
            // Lunch Settings
            "lunch_start_time" => $settings['lunch_start_time'],
            "lunch_end_time" => $settings['lunch_end_time'],
            "lunch_per_guest_amount" => (float)$settings['lunch_per_guest_amount'],
            "lunch_start_time_formatted" => date('h:i A', strtotime($settings['lunch_start_time'])),
            "lunch_end_time_formatted" => date('h:i A', strtotime($settings['lunch_end_time'])),
            
            // Dinner Settings
            "dinner_start_time" => $settings['dinner_start_time'],
            "dinner_end_time" => $settings['dinner_end_time'],
            "dinner_per_guest_amount" => (float)$settings['dinner_per_guest_amount'],
            "dinner_start_time_formatted" => date('h:i A', strtotime($settings['dinner_start_time'])),
            "dinner_end_time_formatted" => date('h:i A', strtotime($settings['dinner_end_time'])),
            
            // Booking Rules
            "max_guests_per_booking" => (int)$settings['max_guests_per_booking'],
            "advance_booking_days" => (int)$settings['advance_booking_days'],
            "min_booking_hours" => (int)$settings['min_booking_hours'],
            
            // Cancellation Settings
            "allow_cancellation" => (int)$settings['allow_cancellation'],
            "cancellation_hours" => (int)$settings['cancellation_hours'],
            
            // Payment Settings
            "require_advance_payment" => (int)$settings['require_advance_payment'],
            "advance_payment_percent" => (float)$settings['advance_payment_percent'],
            "tax_percent" => (float)$settings['tax_percent'],
            
            "created_at" => $settings['created_at'],
            "updated_at" => $settings['updated_at']
        )
    );
}
else
{
    // No settings found - return default values
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "No settings found for this restaurant. Please configure settings first.",
        "SettingsData" => array(
            "is_dine_booking_enabled" => 0,
            "is_enabled" => false,
            "lunch_start_time" => "12:00:00",
            "lunch_end_time" => "15:30:00",
            "lunch_per_guest_amount" => 0.00,
            "dinner_start_time" => "19:00:00",
            "dinner_end_time" => "23:00:00",
            "dinner_per_guest_amount" => 0.00,
            "max_guests_per_booking" => 10,
            "advance_booking_days" => 30,
            "min_booking_hours" => 2,
            "allow_cancellation" => 1,
            "cancellation_hours" => 4,
            "require_advance_payment" => 1,
            "advance_payment_percent" => 50.00,
            "tax_percent" => 5.00
        )
    );
}

echo json_encode($returnArr);
?>
