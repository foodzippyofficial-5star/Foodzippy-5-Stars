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
$status_filter = isset($data['status']) ? $mysqli->real_escape_string($data['status']) : 'all';
$date_filter = isset($data['date']) ? $mysqli->real_escape_string($data['date']) : 'all';
$page = isset($data['page']) ? (int)$data['page'] : 1;
$limit = isset($data['limit']) ? (int)$data['limit'] : 50;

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

// Get settings data for display
$settings_query = $mysqli->query("SELECT * FROM tbl_dine_settings WHERE rest_id = ".$rest_id."");
$has_settings = ($settings_query && $settings_query->num_rows > 0);
$settings_data = $has_settings ? $settings_query->fetch_assoc() : null;

// Build query filters
$where_clause = "WHERE rest_id = " . $rest_id;

// Status filter
if($status_filter != 'all' && in_array($status_filter, array('Pending', 'Confirmed', 'Completed', 'Cancelled', 'No-Show')))
{
    $where_clause .= " AND booking_status = '".$status_filter."'";
}

// Date filter
if($date_filter != 'all' && preg_match('/^\d{4}-\d{2}-\d{2}$/', $date_filter))
{
    $where_clause .= " AND DATE(visiting_date) = '".$date_filter."'";
}

// Calculate offset
$offset = ($page - 1) * $limit;

// Get total count
$count_query = $mysqli->query("SELECT COUNT(*) as total FROM tbl_dine_bookings ".$where_clause);
$total_records = 0;
if($count_query) {
    $count_data = $count_query->fetch_assoc();
    $total_records = (int)$count_data['total'];
}

// Get statistics
$stats_query = $mysqli->query("
    SELECT 
        COUNT(*) as total_bookings,
        SUM(CASE WHEN booking_status = 'Pending' THEN 1 ELSE 0 END) as pending,
        SUM(CASE WHEN booking_status = 'Confirmed' THEN 1 ELSE 0 END) as confirmed,
        SUM(CASE WHEN booking_status = 'Completed' THEN 1 ELSE 0 END) as completed,
        SUM(CASE WHEN booking_status = 'Cancelled' THEN 1 ELSE 0 END) as cancelled,
        SUM(CASE WHEN booking_status = 'No-Show' THEN 1 ELSE 0 END) as no_show,
        SUM(number_of_guests) as total_guests,
        SUM(CASE WHEN booking_status != 'Cancelled' THEN total_amount ELSE 0 END) as total_revenue,
        SUM(CASE WHEN booking_status != 'Cancelled' THEN advance_amount ELSE 0 END) as advance_collected
    FROM tbl_dine_bookings
    WHERE rest_id = ".$rest_id."
");

$stats = array(
    'total_bookings' => 0,
    'pending' => 0,
    'confirmed' => 0,
    'completed' => 0,
    'cancelled' => 0,
    'no_show' => 0,
    'total_guests' => 0,
    'total_revenue' => 0,
    'advance_collected' => 0
);

if($stats_query && $stats_query->num_rows > 0) {
    $stats = $stats_query->fetch_assoc();
}

// Prepare bookings array
$bookings_array = array();

// If settings enabled and status is all or confirmed, include settings as bookings
if($has_settings && $settings_data['is_dine_booking_enabled'] == 1 && ($status_filter == 'all' || $status_filter == 'Confirmed'))
{
    // Add Lunch Settings
    $bookings_array[] = array(
        "id" => 0,
        "booking_number" => "LUNCH-SETTINGS",
        "booking_type" => "settings",
        "customer_name" => "Lunch Booking",
        "customer_phone" => "",
        "customer_email" => "",
        "number_of_guests" => (int)$settings_data['max_guests_per_booking'],
        "visiting_date" => date('Y-m-d'),
        "visiting_date_formatted" => date('d M Y'),
        "meal_type" => "Lunch",
        "booking_time" => $settings_data['lunch_start_time'],
        "booking_time_formatted" => date('h:i A', strtotime($settings_data['lunch_start_time'])) . ' - ' . date('h:i A', strtotime($settings_data['lunch_end_time'])),
        "time_range" => date('h:i A', strtotime($settings_data['lunch_start_time'])) . ' - ' . date('h:i A', strtotime($settings_data['lunch_end_time'])),
        "per_guest_amount" => (float)$settings_data['lunch_per_guest_amount'],
        "subtotal" => 0.00,
        "tax_amount" => 0.00,
        "total_amount" => (float)$settings_data['lunch_per_guest_amount'],
        "advance_amount" => 0.00,
        "advance_percent" => (float)$settings_data['advance_payment_percent'],
        "pending_amount" => 0.00,
        "special_request" => "",
        "booking_status" => "Confirmed",
        "payment_status" => "Settings Active",
        "created_at" => date('Y-m-d H:i:s'),
        "created_at_formatted" => date('d M Y')
    );
    
    // Add Dinner Settings
    $bookings_array[] = array(
        "id" => 0,
        "booking_number" => "DINNER-SETTINGS",
        "booking_type" => "settings",
        "customer_name" => "Dinner Booking",
        "customer_phone" => "",
        "customer_email" => "",
        "number_of_guests" => (int)$settings_data['max_guests_per_booking'],
        "visiting_date" => date('Y-m-d'),
        "visiting_date_formatted" => date('d M Y'),
        "meal_type" => "Dinner",
        "booking_time" => $settings_data['dinner_start_time'],
        "booking_time_formatted" => date('h:i A', strtotime($settings_data['dinner_start_time'])) . ' - ' . date('h:i A', strtotime($settings_data['dinner_end_time'])),
        "time_range" => date('h:i A', strtotime($settings_data['dinner_start_time'])) . ' - ' . date('h:i A', strtotime($settings_data['dinner_end_time'])),
        "per_guest_amount" => (float)$settings_data['dinner_per_guest_amount'],
        "subtotal" => 0.00,
        "tax_amount" => 0.00,
        "total_amount" => (float)$settings_data['dinner_per_guest_amount'],
        "advance_amount" => 0.00,
        "advance_percent" => (float)$settings_data['advance_payment_percent'],
        "pending_amount" => 0.00,
        "special_request" => "",
        "booking_status" => "Confirmed",
        "payment_status" => "Settings Active",
        "created_at" => date('Y-m-d H:i:s'),
        "created_at_formatted" => date('d M Y')
    );
}

// Get actual bookings from database
$bookings_query = $mysqli->query("
    SELECT 
        b.*,
        u.name as user_name,
        u.mobile as user_mobile,
        u.ccode as user_ccode
    FROM tbl_dine_bookings b
    LEFT JOIN tbl_user u ON b.uid = u.id
    ".$where_clause."
    ORDER BY b.visiting_date DESC, b.booking_time ASC
    LIMIT ".$limit." OFFSET ".$offset."
");

if($bookings_query && $bookings_query->num_rows > 0)
{
    while($booking = $bookings_query->fetch_assoc())
    {
        // Use customer data from booking or fallback to user data
        $customer_name = !empty($booking['customer_name']) ? $booking['customer_name'] : $booking['user_name'];
        $customer_phone = !empty($booking['customer_phone']) ? $booking['customer_phone'] : $booking['user_mobile'];
        $customer_ccode = !empty($booking['customer_ccode']) ? $booking['customer_ccode'] : (!empty($booking['user_ccode']) ? $booking['user_ccode'] : '+91');
        
        $bookings_array[] = array(
            "id" => (int)$booking['id'],
            "booking_number" => $booking['booking_number'],
            "booking_type" => "customer",
            "uid" => (int)$booking['uid'],
            "customer_name" => $customer_name,
            "customer_phone" => $customer_phone,
            "customer_ccode" => $customer_ccode,
            "customer_full_phone" => $customer_ccode . ' ' . $customer_phone,
            "customer_email" => $booking['customer_email'],
            "number_of_guests" => (int)$booking['number_of_guests'],
            "visiting_date" => $booking['visiting_date'],
            "visiting_date_formatted" => date('d M Y', strtotime($booking['visiting_date'])),
            "visiting_day" => date('l', strtotime($booking['visiting_date'])),
            "meal_type" => $booking['meal_type'],
            "booking_time" => $booking['booking_time'],
            "booking_time_formatted" => date('h:i A', strtotime($booking['booking_time'])),
            "per_guest_amount" => (float)$booking['per_guest_amount'],
            "subtotal" => (float)$booking['subtotal'],
            "tax_amount" => (float)$booking['tax_amount'],
            "total_amount" => (float)$booking['total_amount'],
            "advance_amount" => (float)$booking['advance_amount'],
            "pending_amount" => (float)$booking['pending_amount'],
            "special_request" => $booking['special_request'],
            "booking_status" => $booking['booking_status'],
            "payment_status" => $booking['payment_status'],
            "confirmed_at" => $booking['confirmed_at'],
            "completed_at" => $booking['completed_at'],
            "cancelled_at" => $booking['cancelled_at'],
            "cancellation_reason" => $booking['cancellation_reason'],
            "created_at" => $booking['created_at'],
            "updated_at" => $booking['updated_at'],
            "created_at_formatted" => date('d M Y h:i A', strtotime($booking['created_at']))
        );
    }
}

$returnArr = array(
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "Bookings retrieved successfully!",
    "Statistics" => array(
        "total_bookings" => (int)$stats['total_bookings'],
        "pending" => (int)$stats['pending'],
        "confirmed" => (int)$stats['confirmed'],
        "completed" => (int)$stats['completed'],
        "cancelled" => (int)$stats['cancelled'],
        "no_show" => (int)$stats['no_show'],
        "total_guests" => (int)$stats['total_guests'],
        "total_revenue" => (float)$stats['total_revenue'],
        "advance_collected" => (float)$stats['advance_collected'],
        "formatted_revenue" => "₹" . number_format((float)$stats['total_revenue'], 2),
        "formatted_advance" => "₹" . number_format((float)$stats['advance_collected'], 2)
    ),
    "Pagination" => array(
        "current_page" => $page,
        "per_page" => $limit,
        "total_records" => $total_records,
        "total_pages" => ceil($total_records / $limit)
    ),
    "BookingsData" => $bookings_array
);

echo json_encode($returnArr);
?>
