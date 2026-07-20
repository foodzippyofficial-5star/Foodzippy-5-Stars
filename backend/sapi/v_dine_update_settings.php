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
$is_dine_booking_enabled = isset($data['is_dine_booking_enabled']) ? (int)$data['is_dine_booking_enabled'] : 1;
$lunch_start_time = isset($data['lunch_start_time']) ? $mysqli->real_escape_string($data['lunch_start_time']) : '';
$lunch_end_time = isset($data['lunch_end_time']) ? $mysqli->real_escape_string($data['lunch_end_time']) : '';
$lunch_per_guest_amount = isset($data['lunch_per_guest_amount']) ? (float)$data['lunch_per_guest_amount'] : 0;
$dinner_start_time = isset($data['dinner_start_time']) ? $mysqli->real_escape_string($data['dinner_start_time']) : '';
$dinner_end_time = isset($data['dinner_end_time']) ? $mysqli->real_escape_string($data['dinner_end_time']) : '';
$dinner_per_guest_amount = isset($data['dinner_per_guest_amount']) ? (float)$data['dinner_per_guest_amount'] : 0;
$max_guests_per_booking = isset($data['max_guests_per_booking']) ? (int)$data['max_guests_per_booking'] : 10;
$advance_booking_days = isset($data['advance_booking_days']) ? (int)$data['advance_booking_days'] : 30;
$min_booking_hours = isset($data['min_booking_hours']) ? (int)$data['min_booking_hours'] : 2;
$allow_cancellation = isset($data['allow_cancellation']) ? (int)$data['allow_cancellation'] : 1;
$cancellation_hours = isset($data['cancellation_hours']) ? (int)$data['cancellation_hours'] : 4;
$require_advance_payment = isset($data['require_advance_payment']) ? (int)$data['require_advance_payment'] : 1;
$advance_payment_percent = isset($data['advance_payment_percent']) ? (float)$data['advance_payment_percent'] : 50.00;
$tax_percent = isset($data['tax_percent']) ? (float)$data['tax_percent'] : 5.00;

// Validation
if($rest_id == '' || $lunch_start_time == '' || $lunch_end_time == '' || $dinner_start_time == '' || $dinner_end_time == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "All required fields must be provided!"
    );
    echo json_encode($returnArr);
    exit;
}

// Check if settings exist
$check = $mysqli->query("SELECT id FROM tbl_dine_settings WHERE rest_id = ".$rest_id."");

if($check->num_rows > 0)
{
    // Update existing settings
    $update = $mysqli->query("UPDATE tbl_dine_settings SET 
        is_dine_booking_enabled = ".$is_dine_booking_enabled.",
        lunch_start_time = '".$lunch_start_time."',
        lunch_end_time = '".$lunch_end_time."',
        lunch_per_guest_amount = ".$lunch_per_guest_amount.",
        dinner_start_time = '".$dinner_start_time."',
        dinner_end_time = '".$dinner_end_time."',
        dinner_per_guest_amount = ".$dinner_per_guest_amount.",
        max_guests_per_booking = ".$max_guests_per_booking.",
        advance_booking_days = ".$advance_booking_days.",
        min_booking_hours = ".$min_booking_hours.",
        allow_cancellation = ".$allow_cancellation.",
        cancellation_hours = ".$cancellation_hours.",
        require_advance_payment = ".$require_advance_payment.",
        advance_payment_percent = ".$advance_payment_percent.",
        tax_percent = ".$tax_percent.",
        updated_at = NOW()
        WHERE rest_id = ".$rest_id."");
    
    if($update)
    {
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Settings updated successfully!"
        );
    }
    else
    {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Failed to update settings!",
            "Error" => $mysqli->error
        );
    }
}
else
{
    // Insert new settings
    $insert = $mysqli->query("INSERT INTO tbl_dine_settings 
        (rest_id, is_dine_booking_enabled, lunch_start_time, lunch_end_time, lunch_per_guest_amount, 
        dinner_start_time, dinner_end_time, dinner_per_guest_amount, max_guests_per_booking, 
        advance_booking_days, min_booking_hours, allow_cancellation, cancellation_hours, 
        require_advance_payment, advance_payment_percent, tax_percent, created_at, updated_at) 
        VALUES 
        (".$rest_id.", ".$is_dine_booking_enabled.", '".$lunch_start_time."', '".$lunch_end_time."', ".$lunch_per_guest_amount.", 
        '".$dinner_start_time."', '".$dinner_end_time."', ".$dinner_per_guest_amount.", ".$max_guests_per_booking.", 
        ".$advance_booking_days.", ".$min_booking_hours.", ".$allow_cancellation.", ".$cancellation_hours.", 
        ".$require_advance_payment.", ".$advance_payment_percent.", ".$tax_percent.", NOW(), NOW())");
    
    if($insert)
    {
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Settings created successfully!"
        );
    }
    else
    {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Failed to create settings!",
            "Error" => $mysqli->error
        );
    }
}

echo json_encode($returnArr);
?>
