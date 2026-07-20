<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)).'/include/notification_events.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$booking_id = isset($data['booking_id']) ? $mysqli->real_escape_string($data['booking_id']) : '';
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$new_status = isset($data['new_status']) ? $mysqli->real_escape_string($data['new_status']) : '';
$cancellation_reason = isset($data['cancellation_reason']) ? $mysqli->real_escape_string($data['cancellation_reason']) : '';

// Validation
if($booking_id == '' || $rest_id == '' || $new_status == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Booking ID, Restaurant ID and Status are required!"
    );
    echo json_encode($returnArr);
    exit;
}

// Verify booking belongs to restaurant
$verify_query = $mysqli->query("SELECT * FROM tbl_dine_bookings WHERE id = ".$booking_id." AND rest_id = ".$rest_id."");

if($verify_query->num_rows == 0)
{
    $returnArr = array(
        "ResponseCode" => "404",
        "Result" => "false",
        "ResponseMsg" => "Booking not found or doesn't belong to your restaurant!"
    );
    echo json_encode($returnArr);
    exit;
}

$booking = $verify_query->fetch_assoc();

// Check if status change is valid
$current_status = $booking['booking_status'];
$allowed_transitions = array(
    'Pending' => array('Confirmed', 'Cancelled'),
    'Confirmed' => array('Completed', 'No-Show', 'Cancelled'),
    'Completed' => array(),
    'Cancelled' => array(),
    'No-Show' => array()
);

if(!in_array($new_status, $allowed_transitions[$current_status])) {
    $returnArr = array(
        "ResponseCode" => "403",
        "Result" => "false",
        "ResponseMsg" => "Cannot change status from ".$current_status." to ".$new_status."!"
    );
    echo json_encode($returnArr);
    exit;
}

// Update based on status
$update_query = "";
$success_msg = "";

switch($new_status)
{
    case 'Confirmed':
        $update_query = "UPDATE tbl_dine_bookings 
            SET booking_status = 'Confirmed', 
            confirmed_at = NOW(),
            updated_at = NOW()
            WHERE id = ".$booking_id."";
        $success_msg = "Booking confirmed successfully!";
        break;
        
    case 'Completed':
        $update_query = "UPDATE tbl_dine_bookings 
            SET booking_status = 'Completed',
            payment_status = 'Fully-Paid',
            pending_amount = 0.00,
            updated_at = NOW()
            WHERE id = ".$booking_id."";
        $success_msg = "Booking marked as completed!";
        break;
        
    case 'Cancelled':
        $reason = $cancellation_reason != '' ? $cancellation_reason : 'Cancelled by restaurant';
        $update_query = "UPDATE tbl_dine_bookings 
            SET booking_status = 'Cancelled',
            cancelled_at = NOW(),
            cancellation_reason = '".$reason."',
            updated_at = NOW()
            WHERE id = ".$booking_id."";
        $success_msg = "Booking cancelled successfully!";
        break;
        
    case 'No-Show':
        $update_query = "UPDATE tbl_dine_bookings 
            SET booking_status = 'No-Show',
            updated_at = NOW()
            WHERE id = ".$booking_id."";
        $success_msg = "Booking marked as No-Show!";
        break;
        
    default:
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid status! Use: Confirmed, Completed, Cancelled, No-Show"
        );
        echo json_encode($returnArr);
        exit;
}

// Execute update
if($mysqli->query($update_query))
{
    // Get updated booking details
    $updated_query = $mysqli->query("SELECT * FROM tbl_dine_bookings WHERE id = ".$booking_id."");
    $updated_booking = $updated_query->fetch_assoc();
    
    // Send notification to customer (optional)
    sendBookingNotification($booking_id, $new_status, $mysqli);
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => $success_msg,
        "UpdatedStatus" => array(
            "booking_id" => (int)$updated_booking['id'],
            "booking_number" => $updated_booking['booking_number'],
            "booking_status" => $updated_booking['booking_status'],
            "payment_status" => $updated_booking['payment_status'],
            "confirmed_at" => $updated_booking['confirmed_at'],
            "cancelled_at" => $updated_booking['cancelled_at'],
            "cancellation_reason" => $updated_booking['cancellation_reason'],
            "updated_at" => $updated_booking['updated_at']
        )
    );
}
else
{
    $returnArr = array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to update booking status!",
        "Error" => $mysqli->error
    );
}

echo json_encode($returnArr);

// Function to send notification (optional - integrate with your notification system)
function sendBookingNotification($booking_id, $status, $mysqli) {
    // Get booking and user details
    $query = $mysqli->query("
        SELECT b.*, u.name, u.mobile, u.ccode, u.fcm_token, u.email
        FROM tbl_dine_bookings b
        LEFT JOIN tbl_user u ON b.uid = u.id
        WHERE b.id = ".$booking_id."
    ");
    
    if($query && $query->num_rows > 0) {
        $booking = $query->fetch_assoc();
        
        // Prepare notification message
        $message = "";
        switch($status) {
            case 'Confirmed':
                $message = "Your table booking #".$booking['booking_number']." has been confirmed for ".date('d M Y', strtotime($booking['visiting_date']))." at ".date('h:i A', strtotime($booking['booking_time'])).". See you soon!";
                break;
            case 'Cancelled':
                $message = "Your table booking #".$booking['booking_number']." has been cancelled. Reason: ".$booking['cancellation_reason'].". Sorry for the inconvenience.";
                break;
            case 'Completed':
                $message = "Thank you for dining with us! Your booking #".$booking['booking_number']." is completed. We hope to see you again soon!";
                break;
        }
        
        // Send push notification (if FCM token exists)
        if(!empty($booking['fcm_token']) && $message !== '') {
            // Queued via existing infra (foodzippy.notifications.fcm) — never blocks this response.
            sendFcmToTokenSafe($booking['fcm_token'], "Booking Update", $message);
        }
        
        // Send SMS (if SMS API configured)
        // sendSMS($booking['ccode'].$booking['mobile'], $message);
        
        // Send Email (if email configured)
        // sendEmail($booking['email'], "Booking Update", $message);
    }
}
?>
