<?php
ini_set('display_errors', 0);
error_reporting(0);

// Catch any fatal error and return as JSON (for debugging live server issues)
register_shutdown_function(function() {
    $error = error_get_last();
    if ($error && in_array($error['type'], [E_ERROR, E_PARSE, E_CORE_ERROR, E_COMPILE_ERROR])) {
        if (!headers_sent()) {
            header('Content-type: application/json');
        }
        echo json_encode([
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server Error: " . $error['message'],
            "error_file" => basename($error['file']),
            "error_line" => $error['line']
        ]);
    }
});

require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)).'/include/jwt_helper.php';

header('Content-type: application/json');

// Ensure table exists and has all required columns (safe - ignore if fails)
if(isset($mysqli) && $mysqli) {
    $mysqli->query("ALTER TABLE `tbl_dine_bookings` ADD COLUMN IF NOT EXISTS `discount_amount` FLOAT DEFAULT 0 AFTER `subtotal`");
    $mysqli->query("ALTER TABLE `tbl_dine_bookings` ADD COLUMN IF NOT EXISTS `subtotal_after_discount` FLOAT DEFAULT 0 AFTER `discount_amount`");
}

if(!isset($mysqli) || !$mysqli) {
    echo json_encode(["ResponseCode" => "500", "Result" => "false", "ResponseMsg" => "Database connection failed!"]);
    exit;
}

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $mysqli->real_escape_string($jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? $mysqli->real_escape_string($data['uid']) : '';
}
$status_filter = isset($data['status_filter']) ? $mysqli->real_escape_string($data['status_filter']) : '';

// Validation
if($uid == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID is required!"
    );
}
else
{
    // Build status filter query
    $status_query = "";
    if($status_filter != '' && $status_filter != 'All')
    {
        $status_query = " AND booking_status = '".$status_filter."'";
    }
    
    // Fetch all bookings for user
    $bookings_query = $mysqli->query("
        SELECT * FROM tbl_dine_bookings 
        WHERE uid = ".$uid.$status_query." 
        ORDER BY id DESC
    ");
    
    if($bookings_query && $bookings_query->num_rows > 0)
    {
        $bookings_list = array();
        
        while($booking = $bookings_query->fetch_assoc())
        {
            // Get restaurant details
            $rest_query = $mysqli->query("SELECT id, title, rimg, landmark, mobile, lats, longs FROM rest_details WHERE id = ".$booking['rest_id']."");
            $rest_data = ($rest_query && $rest_query->num_rows > 0) ? $rest_query->fetch_assoc() : array();
            
            // Get restaurant settings for additional info
            $settings_query = $mysqli->query("SELECT tax_percent, advance_payment_percent FROM tbl_dine_settings WHERE rest_id = ".$booking['rest_id']."");
            $settings = $settings_query ? $settings_query->fetch_assoc() : null;
            
            // Calculate booking date difference
            $booking_datetime = strtotime($booking['visiting_date'].' '.$booking['booking_time']);
            $current_datetime = time();
            $is_upcoming = $booking_datetime > $current_datetime;
            $is_today = date('Y-m-d', $booking_datetime) == date('Y-m-d');
            
            // Time remaining calculation
            $time_difference = $booking_datetime - $current_datetime;
            $days_remaining = floor($time_difference / (60 * 60 * 24));
            $hours_remaining = floor(($time_difference % (60 * 60 * 24)) / (60 * 60));
            
            $time_remaining_text = "";
            if($is_upcoming)
            {
                if($is_today)
                {
                    $time_remaining_text = "Today at ".date('H:i', strtotime($booking['booking_time']));
                }
                else if($days_remaining == 1)
                {
                    $time_remaining_text = "Tomorrow at ".date('H:i', strtotime($booking['booking_time']));
                }
                else if($days_remaining > 1)
                {
                    $time_remaining_text = "In ".$days_remaining." days";
                }
                else
                {
                    $time_remaining_text = "In ".$hours_remaining." hours";
                }
            }
            else
            {
                $time_remaining_text = "Past booking";
            }
            
            // Status badge color
            $status_color = "";
            switch($booking['booking_status'])
            {
                case 'Pending':
                    $status_color = "#FFA500"; // Orange
                    break;
                case 'Confirmed':
                    $status_color = "#4CAF50"; // Green
                    break;
                case 'Cancelled':
                    $status_color = "#F44336"; // Red
                    break;
                case 'Completed':
                    $status_color = "#2196F3"; // Blue
                    break;
                case 'No Show':
                    $status_color = "#9E9E9E"; // Grey
                    break;
                default:
                    $status_color = "#757575";
            }
            
            // Payment status color
            $payment_color = "";
            switch($booking['payment_status'])
            {
                case 'Pending':
                    $payment_color = "#FF9800";
                    break;
                case 'Advance Paid':
                    $payment_color = "#03A9F4";
                    break;
                case 'Paid':
                    $payment_color = "#4CAF50";
                    break;
                case 'Refunded':
                    $payment_color = "#9C27B0";
                    break;
                default:
                    $payment_color = "#757575";
            }
            
            // Can cancel check (can cancel if booking is Pending/Confirmed and at least 2 hours before)
            $can_cancel = false;
            if(($booking['booking_status'] == 'Pending' || $booking['booking_status'] == 'Confirmed') && $time_difference > 7200) // 2 hours = 7200 seconds
            {
                $can_cancel = true;
            }
            
            // Can modify check
            $can_modify = false;
            if($booking['booking_status'] == 'Pending' && $time_difference > 7200)
            {
                $can_modify = true;
            }
            
            $booking_item = array(
                "booking_id" => (int)($booking['id'] ?? 0),
                "booking_number" => $booking['booking_number'] ?? '',
                "booking_status" => $booking['booking_status'] ?? 'Pending',
                "booking_status_color" => $status_color,
                "payment_status" => $booking['payment_status'] ?? 'Pending',
                "payment_status_color" => $payment_color,
                "restaurant" => array(
                    "rest_id" => (int)($rest_data['id'] ?? 0),
                    "rest_title" => $rest_data['title'] ?? 'N/A',
                    "rest_img" => $rest_data['rimg'] ?? '',
                    "rest_address" => $rest_data['landmark'] ?? '',
                    "rest_phone" => $rest_data['mobile'] ?? '',
                    "rest_lats" => $rest_data['lats'] ?? '',
                    "rest_longs" => $rest_data['longs'] ?? ''
                ),
                "booking_details" => array(
                    "number_of_guests" => (int)($booking['number_of_guests'] ?? 0),
                    "visiting_date" => date('d M Y', strtotime($booking['visiting_date'] ?? 'now')),
                    "visiting_date_raw" => $booking['visiting_date'] ?? '',
                    "day_name" => date('l', strtotime($booking['visiting_date'] ?? 'now')),
                    "meal_type" => $booking['meal_type'] ?? '',
                    "booking_time" => date('H:i', strtotime($booking['booking_time'] ?? '00:00')),
                    "booking_time_raw" => $booking['booking_time'] ?? '',
                    "special_request" => $booking['special_request'] ?? ''
                ),
                "customer_info" => array(
                    "customer_name" => $booking['customer_name'] ?? '',
                    "customer_phone" => $booking['customer_phone'] ?? '',
                    "customer_email" => $booking['customer_email'] ?? ''
                ),
                "amount_details" => array(
                    "per_guest_amount" => (float)($booking['per_guest_amount'] ?? 0),
                    "subtotal" => (float)($booking['subtotal'] ?? 0),
                    "discount_amount" => (float)($booking['discount_amount'] ?? 0),
                    "subtotal_after_discount" => (float)($booking['subtotal_after_discount'] ?? ($booking['subtotal'] ?? 0)),
                    "tax_amount" => (float)($booking['tax_amount'] ?? 0),
                    "tax_percent" => $settings ? (float)$settings['tax_percent'] : 0,
                    "total_amount" => (float)($booking['total_amount'] ?? 0),
                    "advance_amount" => (float)($booking['advance_amount'] ?? 0),
                    "advance_percent" => $settings ? (float)$settings['advance_payment_percent'] : 0,
                    "pending_amount" => (float)($booking['pending_amount'] ?? 0),
                    "formatted_subtotal" => "₹".number_format($booking['subtotal'] ?? 0, 2),
                    "formatted_discount" => "₹".number_format($booking['discount_amount'] ?? 0, 2),
                    "formatted_after_discount" => "₹".number_format($booking['subtotal_after_discount'] ?? ($booking['subtotal'] ?? 0), 2),
                    "formatted_tax" => "₹".number_format($booking['tax_amount'] ?? 0, 2),
                    "formatted_total" => "₹".number_format($booking['total_amount'] ?? 0, 2),
                    "formatted_advance" => "₹".number_format($booking['advance_amount'] ?? 0, 2),
                    "formatted_pending" => "₹".number_format($booking['pending_amount'] ?? 0, 2)
                ),
                "timing_info" => array(
                    "is_upcoming" => $is_upcoming,
                    "is_today" => $is_today,
                    "days_remaining" => $days_remaining,
                    "hours_remaining" => $hours_remaining,
                    "time_remaining_text" => $time_remaining_text
                ),
                "actions" => array(
                    "can_cancel" => $can_cancel,
                    "can_modify" => $can_modify,
                    "can_pay_pending" => ($booking['payment_status'] ?? '') == 'Advance Paid' && ($booking['pending_amount'] ?? 0) > 0
                ),
                "timestamps" => array(
                    "created_at" => $booking['created_at'] ?? '',
                    "updated_at" => $booking['updated_at'] ?? '',
                    "created_at_formatted" => date('d M Y h:i A', strtotime($booking['created_at'] ?? 'now'))
                ),
                "cancellation_info" => array(
                    "cancelled_at" => $booking['cancelled_at'] ?? null,
                    "cancelled_by" => $booking['cancelled_by'] ?? null,
                    "cancellation_reason" => $booking['cancellation_reason'] ?? null
                )
            );
            
            $bookings_list[] = $booking_item;
        }
        
        // Statistics
        $total_bookings = count($bookings_list);

        $pending_result = $mysqli->query("SELECT COUNT(*) as count FROM tbl_dine_bookings WHERE uid = ".$uid." AND booking_status = 'Pending'");
        $pending_count = ($pending_result && $pending_result->num_rows > 0) ? $pending_result->fetch_assoc()['count'] : 0;

        $confirmed_result = $mysqli->query("SELECT COUNT(*) as count FROM tbl_dine_bookings WHERE uid = ".$uid." AND booking_status = 'Confirmed'");
        $confirmed_count = ($confirmed_result && $confirmed_result->num_rows > 0) ? $confirmed_result->fetch_assoc()['count'] : 0;

        $cancelled_result = $mysqli->query("SELECT COUNT(*) as count FROM tbl_dine_bookings WHERE uid = ".$uid." AND booking_status = 'Cancelled'");
        $cancelled_count = ($cancelled_result && $cancelled_result->num_rows > 0) ? $cancelled_result->fetch_assoc()['count'] : 0;

        $completed_result = $mysqli->query("SELECT COUNT(*) as count FROM tbl_dine_bookings WHERE uid = ".$uid." AND booking_status = 'Completed'");
        $completed_count = ($completed_result && $completed_result->num_rows > 0) ? $completed_result->fetch_assoc()['count'] : 0;
        
        $upcoming_bookings = array_filter($bookings_list, function($booking) {
            return $booking['timing_info']['is_upcoming'] && 
                   ($booking['booking_status'] == 'Pending' || $booking['booking_status'] == 'Confirmed');
        });
        
        $past_bookings = array_filter($bookings_list, function($booking) {
            return !$booking['timing_info']['is_upcoming'] || 
                   $booking['booking_status'] == 'Completed' || 
                   $booking['booking_status'] == 'Cancelled';
        });
        
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Bookings fetched successfully!",
            "BookingStats" => array(
                "total_bookings" => (int)$total_bookings,
                "pending_count" => (int)$pending_count,
                "confirmed_count" => (int)$confirmed_count,
                "cancelled_count" => (int)$cancelled_count,
                "completed_count" => (int)$completed_count,
                "upcoming_count" => count($upcoming_bookings),
                "past_count" => count($past_bookings)
            ),
            "AllBookings" => $bookings_list,
            "UpcomingBookings" => array_values($upcoming_bookings),
            "PastBookings" => array_values($past_bookings)
        );
    }
    else
    {
        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "No bookings found!",
            "BookingStats" => array(
                "total_bookings" => 0,
                "pending_count" => 0,
                "confirmed_count" => 0,
                "cancelled_count" => 0,
                "completed_count" => 0,
                "upcoming_count" => 0,
                "past_count" => 0
            ),
            "AllBookings" => [],
            "UpcomingBookings" => [],
            "PastBookings" => []
        );
    }
}

echo json_encode($returnArr);
?>
