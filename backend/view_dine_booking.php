<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

// Build vendor restaurant scope. Some vendor accounts are mapped to multiple restaurant IDs.
$restaurant_ids = array();

if(isset($sdata['id'])) {
    $restaurant_ids[] = intval($sdata['id']);
}

if(isset($_SESSION['rid'])) {
    $restaurant_ids[] = intval($_SESSION['rid']);
}

if(!empty($_SESSION['uname'])) {
    $session_email = $mysqli->real_escape_string((string)$_SESSION['uname']);
    $rest_lookup = $mysqli->query("SELECT id FROM rest_details WHERE email = '".$session_email."'");
    if($rest_lookup) {
        while($rest_row = $rest_lookup->fetch_assoc()) {
            $restaurant_ids[] = intval($rest_row['id']);
        }
    }
}

$restaurant_ids = array_values(array_unique(array_filter($restaurant_ids, function($id) {
    return intval($id) > 0;
})));

$restaurant_ids_sql = !empty($restaurant_ids) ? implode(',', $restaurant_ids) : '0';

// Get booking ID from URL
$booking_id = isset($_GET['id']) ? intval($_GET['id']) : 0;

if($booking_id == 0) {
    header('Location: dine_bookings.php');
    exit;
}

// Fetch booking details
$booking_query = $mysqli->query("
    SELECT
        b.*,
        u.name as customer_name,
        u.mobile as customer_mobile,
        u.ccode as customer_ccode,
        r.title as restaurant_name,
        r.full_address as restaurant_address,
        r.mobile as restaurant_mobile
    FROM tbl_dine_bookings b
    LEFT JOIN tbl_user u ON b.uid = u.id
    LEFT JOIN rest_details r ON b.rest_id = r.id
    WHERE b.id = ".$booking_id."
        AND b.rest_id IN (".$restaurant_ids_sql.")
");

if(!$booking_query || $booking_query->num_rows == 0) {
    header('Location: dine_bookings.php');
    exit;
}

$booking = $booking_query->fetch_assoc();
$booking_rest_id = intval($booking['rest_id']);
$full_mobile = $booking['customer_ccode'] . ' ' . $booking['customer_mobile'];
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            
            <!-- Page Header -->
            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>Booking Details</h4>
                        <p class="mb-0">#<?php echo htmlspecialchars($booking['booking_number']); ?></p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="dine_bookings.php">Dine-In Bookings</a></li>
                        <li class="breadcrumb-item active">Booking Details</li>
                    </ol>
                </div>
            </div>

            <!-- Status Alert -->
            <div class="row">
                <div class="col-12">
                    <?php
                    $alert_class = '';
                    $alert_icon = '';
                    switch($booking['booking_status']) {
                        case 'Pending':
                            $alert_class = 'alert-warning';
                            $alert_icon = 'la-clock';
                            break;
                        case 'Confirmed':
                            $alert_class = 'alert-success';
                            $alert_icon = 'la-check-circle';
                            break;
                        case 'Completed':
                            $alert_class = 'alert-info';
                            $alert_icon = 'la-check-double';
                            break;
                        case 'Cancelled':
                            $alert_class = 'alert-danger';
                            $alert_icon = 'la-times-circle';
                            break;
                        case 'No-Show':
                            $alert_class = 'alert-secondary';
                            $alert_icon = 'la-user-times';
                            break;
                    }
                    ?>
                    <div class="alert <?php echo $alert_class; ?> alert-dismissible fade show">
                        <i class="la <?php echo $alert_icon; ?>" style="font-size: 24px;"></i>
                        <strong>Booking Status: <?php echo $booking['booking_status']; ?></strong>
                        <?php if($booking['booking_status'] == 'Cancelled' && !empty($booking['cancellation_reason'])) { ?>
                            <br><small>Reason: <?php echo htmlspecialchars($booking['cancellation_reason']); ?></small>
                        <?php } ?>
                        <button type="button" class="close" data-dismiss="alert" aria-label="Close">
                            <span aria-hidden="true">&times;</span>
                        </button>
                    </div>
                </div>
            </div>

            <div class="row">
                
                <!-- Customer Information -->
                <div class="col-xl-4 col-lg-6">
                    <div class="card">
                        <div class="card-header bg-primary">
                            <h4 class="card-title text-white"><i class="la la-user"></i> Customer Information</h4>
                        </div>
                        <div class="card-body">
                            <div class="profile-personal-info">
                                <div class="row mb-3">
                                    <div class="col-sm-4 col-5">
                                        <h5 class="f-w-500">Name</h5>
                                    </div>
                                    <div class="col-sm-8 col-7">
                                        <span><?php echo htmlspecialchars($booking['customer_name']); ?></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-4 col-5">
                                        <h5 class="f-w-500">Mobile</h5>
                                    </div>
                                    <div class="col-sm-8 col-7">
                                        <span><i class="la la-phone"></i> <?php echo htmlspecialchars($full_mobile); ?></span>
                                    </div>
                                </div>
                                <?php if(!empty($booking['special_requests'])) { ?>
                                <div class="row mb-3">
                                    <div class="col-12">
                                        <h5 class="f-w-500">Special Requests</h5>
                                        <p class="text-muted mt-2"><?php echo nl2br(htmlspecialchars($booking['special_requests'])); ?></p>
                                    </div>
                                </div>
                                <?php } ?>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Booking Information -->
                <div class="col-xl-4 col-lg-6">
                    <div class="card">
                        <div class="card-header bg-success">
                            <h4 class="card-title text-white"><i class="la la-calendar"></i> Booking Information</h4>
                        </div>
                        <div class="card-body">
                            <div class="profile-personal-info">
                                <div class="row mb-3">
                                    <div class="col-sm-5 col-5">
                                        <h5 class="f-w-500">Booking No.</h5>
                                    </div>
                                    <div class="col-sm-7 col-7">
                                        <span><strong><?php echo htmlspecialchars($booking['booking_number']); ?></strong></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-5 col-5">
                                        <h5 class="f-w-500">Visiting Date</h5>
                                    </div>
                                    <div class="col-sm-7 col-7">
                                        <span><?php echo date('l, d M Y', strtotime($booking['visiting_date'])); ?></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-5 col-5">
                                        <h5 class="f-w-500">Time</h5>
                                    </div>
                                    <div class="col-sm-7 col-7">
                                        <span><?php echo date('h:i A', strtotime($booking['booking_time'])); ?></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-5 col-5">
                                        <h5 class="f-w-500">Meal Type</h5>
                                    </div>
                                    <div class="col-sm-7 col-7">
                                        <?php if($booking['meal_type'] == 'Lunch') { ?>
                                        <span class="badge badge-warning badge-lg"><i class="la la-sun"></i> Lunch</span>
                                        <?php } else { ?>
                                        <span class="badge badge-primary badge-lg"><i class="la la-moon"></i> Dinner</span>
                                        <?php } ?>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-5 col-5">
                                        <h5 class="f-w-500">Guests</h5>
                                    </div>
                                    <div class="col-sm-7 col-7">
                                        <span class="badge badge-info badge-lg"><?php echo $booking['number_of_guests']; ?> Persons</span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-5 col-5">
                                        <h5 class="f-w-500">Booked On</h5>
                                    </div>
                                    <div class="col-sm-7 col-7">
                                        <span><?php echo date('d M Y, h:i A', strtotime($booking['created_at'])); ?></span>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Payment Information -->
                <div class="col-xl-4 col-lg-12">
                    <div class="card">
                        <div class="card-header bg-info">
                            <h4 class="card-title text-white"><i class="la la-rupee"></i> Payment Information</h4>
                        </div>
                        <div class="card-body">
                            <div class="profile-personal-info">
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h5 class="f-w-500">Subtotal</h5>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <span>₹<?php echo number_format($booking['subtotal'], 2); ?></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h5 class="f-w-500">Tax (<?php echo $booking['tax_percent']; ?>%)</h5>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <span>₹<?php echo number_format($booking['tax_amount'], 2); ?></span>
                                    </div>
                                </div>
                                <hr>
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h4 class="f-w-600 text-success">Total Amount</h4>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <h4 class="text-success">₹<?php echo number_format($booking['total_amount'], 2); ?></h4>
                                    </div>
                                </div>
                                <hr>
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h5 class="f-w-500">Advance Paid</h5>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <span class="text-info"><strong>₹<?php echo number_format($booking['advance_amount'], 2); ?></strong></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h5 class="f-w-500">Pending Amount</h5>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <span class="text-danger"><strong>₹<?php echo number_format($booking['pending_amount'], 2); ?></strong></span>
                                    </div>
                                </div>
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h5 class="f-w-500">Payment Status</h5>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <?php
                                        $payment_class = '';
                                        switch($booking['payment_status']) {
                                            case 'Pending': $payment_class = 'warning'; break;
                                            case 'Partial': $payment_class = 'info'; break;
                                            case 'Paid':
                                            case 'Fully-Paid': $payment_class = 'success'; break;
                                            default: $payment_class = 'secondary';
                                        }
                                        ?>
                                        <span class="badge badge-<?php echo $payment_class; ?> badge-lg">
                                            <?php echo ucfirst($booking['payment_status']); ?>
                                        </span>
                                    </div>
                                </div>
                                <?php if(!empty($booking['transaction_id'])) { ?>
                                <div class="row mb-3">
                                    <div class="col-sm-6 col-6">
                                        <h5 class="f-w-500">Transaction ID</h5>
                                    </div>
                                    <div class="col-sm-6 col-6 text-right">
                                        <small class="text-muted"><?php echo htmlspecialchars($booking['transaction_id']); ?></small>
                                    </div>
                                </div>
                                <?php } ?>
                            </div>
                        </div>
                    </div>
                </div>

            </div>

            <!-- Action Buttons -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-body text-center">
                            <a href="dine_bookings.php" class="btn btn-secondary btn-lg">
                                <i class="la la-arrow-left"></i> Back to Bookings
                            </a>
                            
                            <?php if($booking['booking_status'] == 'Pending') { ?>
                            <button class="btn btn-success btn-lg" onclick="updateStatus(<?php echo $booking['id']; ?>, 'Confirmed')">
                                <i class="la la-check"></i> Confirm Booking
                            </button>
                            <button class="btn btn-danger btn-lg" onclick="cancelBooking(<?php echo $booking['id']; ?>)">
                                <i class="la la-times"></i> Cancel Booking
                            </button>
                            <?php } else if($booking['booking_status'] == 'Confirmed') { ?>
                            <button class="btn btn-info btn-lg" onclick="updateStatus(<?php echo $booking['id']; ?>, 'Completed')">
                                <i class="la la-check-double"></i> Mark Completed
                            </button>
                            <button class="btn btn-secondary btn-lg" onclick="updateStatus(<?php echo $booking['id']; ?>, 'No-Show')">
                                <i class="la la-user-times"></i> Mark No-Show
                            </button>
                            <?php } ?>
                            
                            <button class="btn btn-primary btn-lg" onclick="printBooking()">
                                <i class="la la-print"></i> Print
                            </button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Timeline (if timestamps exist) -->
            <?php if(!empty($booking['confirmed_at']) || !empty($booking['cancelled_at'])) { ?>
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Booking Timeline</h4>
                        </div>
                        <div class="card-body">
                            <div class="timeline">
                                <div class="timeline-item">
                                    <div class="timeline-badge badge-success">
                                        <i class="la la-plus"></i>
                                    </div>
                                    <div class="timeline-content">
                                        <h5 class="mb-1">Booking Created</h5>
                                        <small class="text-muted"><?php echo date('d M Y, h:i A', strtotime($booking['created_at'])); ?></small>
                                    </div>
                                </div>
                                
                                <?php if(!empty($booking['confirmed_at'])) { ?>
                                <div class="timeline-item">
                                    <div class="timeline-badge badge-info">
                                        <i class="la la-check"></i>
                                    </div>
                                    <div class="timeline-content">
                                        <h5 class="mb-1">Booking Confirmed</h5>
                                        <small class="text-muted"><?php echo date('d M Y, h:i A', strtotime($booking['confirmed_at'])); ?></small>
                                    </div>
                                </div>
                                <?php } ?>
                                
                                <?php if(!empty($booking['cancelled_at'])) { ?>
                                <div class="timeline-item">
                                    <div class="timeline-badge badge-danger">
                                        <i class="la la-times"></i>
                                    </div>
                                    <div class="timeline-content">
                                        <h5 class="mb-1">Booking Cancelled</h5>
                                        <small class="text-muted"><?php echo date('d M Y, h:i A', strtotime($booking['cancelled_at'])); ?></small>
                                        <?php if(!empty($booking['cancellation_reason'])) { ?>
                                            <p class="mt-2 mb-0"><strong>Reason:</strong> <?php echo htmlspecialchars($booking['cancellation_reason']); ?></p>
                                        <?php } ?>
                                    </div>
                                </div>
                                <?php } ?>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            <?php } ?>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <style>
    .timeline {
        position: relative;
        padding: 20px 0;
    }
    .timeline-item {
        position: relative;
        padding-left: 60px;
        margin-bottom: 30px;
    }
    .timeline-badge {
        position: absolute;
        left: 0;
        top: 0;
        width: 40px;
        height: 40px;
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 18px;
        color: white;
    }
    .timeline-item:before {
        content: '';
        position: absolute;
        left: 19px;
        top: 40px;
        height: calc(100% + 10px);
        width: 2px;
        background: #e0e0e0;
    }
    .timeline-item:last-child:before {
        display: none;
    }
    </style>

    <script>
    function updateStatus(bookingId, newStatus) {
        if(confirm('Are you sure you want to mark this booking as ' + newStatus + '?')) {
            $.ajax({
                url: 'sapi/dine_update_status.php',
                type: 'POST',
                data: JSON.stringify({
                    booking_id: bookingId,
                    rest_id: <?php echo $booking_rest_id; ?>,
                    new_status: newStatus
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success(response.ResponseMsg);
                        setTimeout(function(){ location.reload(); }, 1500);
                    } else {
                        toastr.error(response.ResponseMsg);
                    }
                },
                error: function(xhr, status, error) {
                    toastr.error('Failed to update status');
                    console.error(error);
                }
            });
        }
    }

    function cancelBooking(bookingId) {
        var reason = prompt('Please enter cancellation reason:');
        if(reason && reason.trim() !== '') {
            $.ajax({
                url: 'sapi/dine_update_status.php',
                type: 'POST',
                data: JSON.stringify({
                    booking_id: bookingId,
                    rest_id: <?php echo $booking_rest_id; ?>,
                    new_status: 'Cancelled',
                    cancellation_reason: reason
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success('Booking cancelled successfully!');
                        setTimeout(function(){ location.reload(); }, 1500);
                    } else {
                        toastr.error(response.ResponseMsg);
                    }
                },
                error: function(xhr, status, error) {
                    toastr.error('Failed to cancel booking');
                    console.error(error);
                }
            });
        }
    }

    function printBooking() {
        window.print();
    }
    </script>
</body>
</html>
