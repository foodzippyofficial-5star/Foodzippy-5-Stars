<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

header('Content-type: application/json');

// Ensure table has discount columns
$mysqli->query("ALTER TABLE `tbl_dine_bookings` ADD COLUMN IF NOT EXISTS `discount_amount` FLOAT DEFAULT 0 AFTER `subtotal`");
$mysqli->query("ALTER TABLE `tbl_dine_bookings` ADD COLUMN IF NOT EXISTS `subtotal_after_discount` FLOAT DEFAULT 0 AFTER `discount_amount`");

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $mysqli->real_escape_string($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? $mysqli->real_escape_string($data['uid']) : '';
}
$rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
$number_of_guests = isset($data['number_of_guests']) ? (int)$data['number_of_guests'] : 0;
$visiting_date = isset($data['visiting_date']) ? $mysqli->real_escape_string($data['visiting_date']) : '';
$meal_type = isset($data['meal_type']) ? $mysqli->real_escape_string($data['meal_type']) : '';
$booking_time = isset($data['booking_time']) ? $mysqli->real_escape_string($data['booking_time']) : '';
$customer_name = isset($data['customer_name']) ? $mysqli->real_escape_string($data['customer_name']) : '';
$customer_phone = isset($data['customer_phone']) ? $mysqli->real_escape_string($data['customer_phone']) : '';
$customer_email = isset($data['customer_email']) ? $mysqli->real_escape_string($data['customer_email']) : '';
$special_request = isset($data['special_request']) ? $mysqli->real_escape_string($data['special_request']) : '';
$discount_amount = isset($data['discount']) ? (float)$data['discount'] : 0; // New: Discount amount

// Validation
if($uid == '' || $rest_id == '' || $number_of_guests == 0 || $visiting_date == '' || $meal_type == '' || $booking_time == '' || $customer_name == '' || $customer_phone == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "All fields are required!"
    );
}
else
{
    // Get restaurant settings
    $settings_query = $mysqli->query("SELECT * FROM tbl_dine_settings WHERE rest_id = ".$rest_id."");
    
    if(!$settings_query || $settings_query->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Dine-in booking not available for this restaurant!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    $settings = $settings_query->fetch_assoc();
    
    // Check if booking is enabled
    if($settings['is_dine_booking_enabled'] != 1)
    {
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Dine-in booking is currently disabled!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // Check max guests
    if($number_of_guests > $settings['max_guests_per_booking'])
    {
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Maximum ".$settings['max_guests_per_booking']." guests allowed per booking!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // Check advance booking days
    $current_date = date('Y-m-d');
    $max_booking_date = date('Y-m-d', strtotime('+'.$settings['advance_booking_days'].' days'));
    
    if($visiting_date < $current_date)
    {
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Cannot book for past dates!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    if($visiting_date > $max_booking_date)
    {
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Can only book ".$settings['advance_booking_days']." days in advance!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // Check minimum booking hours
    $booking_datetime = strtotime($visiting_date.' '.$booking_time);
    $current_datetime = time();
    $hours_difference = ($booking_datetime - $current_datetime) / 3600;
    
    if($hours_difference < $settings['min_booking_hours'])
    {
        $returnArr = array(
            "ResponseCode" => "403",
            "Result" => "false",
            "ResponseMsg" => "Booking must be made at least ".$settings['min_booking_hours']." hours in advance!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // Get per guest amount based on meal type
    $per_guest_amount = 0;
    if($meal_type == 'Lunch')
    {
        $per_guest_amount = $settings['lunch_per_guest_amount'];
    }
    else if($meal_type == 'Dinner')
    {
        $per_guest_amount = $settings['dinner_per_guest_amount'];
    }
    else
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid meal type! Use 'Lunch' or 'Dinner'"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    // Calculate amounts with discount
    $subtotal = $number_of_guests * $per_guest_amount;
    $subtotal_after_discount = max(0, $subtotal - $discount_amount); // Ensure non-negative
    $tax_amount = round($subtotal_after_discount * $settings['tax_percent'] / 100, 2);
    $total_amount = $subtotal_after_discount + $tax_amount;
    $advance_amount = round($total_amount * $settings['advance_payment_percent'] / 100, 2);
    $pending_amount = $total_amount - $advance_amount;
    
    // Generate booking number
    $booking_number = 'DINE'.date('YmdHis').rand(100, 999);
    
    // Insert booking
    $insert_query = "INSERT INTO tbl_dine_bookings
        (booking_number, uid, rest_id, number_of_guests, visiting_date, meal_type, booking_time,
        per_guest_amount, subtotal, discount_amount, subtotal_after_discount, tax_amount, total_amount, advance_amount, pending_amount,
        customer_name, customer_phone, customer_email, special_request, booking_status, payment_status)
        VALUES
        ('".$booking_number."', ".$uid.", ".$rest_id.", ".$number_of_guests.", '".$visiting_date."', '".$meal_type."', '".$booking_time."',
        ".$per_guest_amount.", ".$subtotal.", ".$discount_amount.", ".$subtotal_after_discount.", ".$tax_amount.", ".$total_amount.", ".$advance_amount.", ".$pending_amount.",
        '".$customer_name."', '".$customer_phone."', '".$customer_email."', '".$special_request."', 'Pending', 'Pending')";
    
    if($mysqli->query($insert_query))
    {
        $booking_id = $mysqli->insert_id;
        
        // Get inserted booking details
        $booking_query = $mysqli->query("SELECT * FROM tbl_dine_bookings WHERE id = ".$booking_id."");
        $booking_data = $booking_query->fetch_assoc();
        
        // Get restaurant details
        $rest_query = $mysqli->query("SELECT title, landmark FROM rest_details WHERE id = ".$rest_id."");
        $rest_data = $rest_query->fetch_assoc();
        
        $response_data = array(
            "booking_id" => (int)$booking_data['id'],
            "booking_number" => $booking_data['booking_number'],
            "restaurant_name" => $rest_data['title'],
            "restaurant_address" => $rest_data['landmark'],
            "customer_name" => $booking_data['customer_name'],
            "customer_phone" => $booking_data['customer_phone'],
            "number_of_guests" => (int)$booking_data['number_of_guests'],
            "visiting_date" => date('d M Y', strtotime($booking_data['visiting_date'])),
            "visiting_date_raw" => $booking_data['visiting_date'],
            "meal_type" => $booking_data['meal_type'],
            "booking_time" => date('H:i', strtotime($booking_data['booking_time'])),
            "booking_time_raw" => $booking_data['booking_time'],
            "special_request" => $booking_data['special_request'],
            "amount_details" => array(
                "per_guest_amount" => (float)$booking_data['per_guest_amount'],
                "subtotal" => (float)$booking_data['subtotal'],
                "discount_amount" => (float)$booking_data['discount_amount'],
                "subtotal_after_discount" => (float)$booking_data['subtotal_after_discount'],
                "tax_amount" => (float)$booking_data['tax_amount'],
                "tax_percent" => (float)$settings['tax_percent'],
                "total_amount" => (float)$booking_data['total_amount'],
                "advance_amount" => (float)$booking_data['advance_amount'],
                "advance_percent" => (float)$settings['advance_payment_percent'],
                "pending_amount" => (float)$booking_data['pending_amount'],
                "formatted_subtotal" => "₹".number_format($booking_data['subtotal'], 2),
                "formatted_discount" => "₹".number_format($booking_data['discount_amount'], 2),
                "formatted_after_discount" => "₹".number_format($booking_data['subtotal_after_discount'], 2),
                "formatted_tax" => "₹".number_format($booking_data['tax_amount'], 2),
                "formatted_total" => "₹".number_format($booking_data['total_amount'], 2),
                "formatted_advance" => "₹".number_format($booking_data['advance_amount'], 2),
                "formatted_pending" => "₹".number_format($booking_data['pending_amount'], 2)
            ),
            "booking_status" => $booking_data['booking_status'],
            "payment_status" => $booking_data['payment_status'],
            "created_at" => $booking_data['created_at']
        );
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Booking created successfully!",
            "BookingData" => $response_data
        );
    }
    else
    {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Failed to create booking. Please try again!",
            "Error" => $mysqli->error
        );
    }
}

echo json_encode($returnArr);
?>
