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
$restaurant_filter = "b.rest_id IN (".$restaurant_ids_sql.")";

// Keep one primary restaurant id for fallbacks where a single id is needed.
$restaurant_id = !empty($restaurant_ids) ? intval($restaurant_ids[0]) : 0;

// SAFE DATE HANDLING
$filter_date = 'all';
if(isset($_GET['date']) && !empty($_GET['date'])) {
    $temp_date = $_GET['date'];
    // Validate date format
    if($temp_date != 'all' && preg_match('/^\d{4}-\d{2}-\d{2}$/', $temp_date)) {
        $filter_date = $temp_date;
    }
}

$filter_status = isset($_GET['status']) && !empty($_GET['status']) ? $_GET['status'] : 'all';

// Build date filter query
$date_filter = "";
if($filter_date != 'all') {
    $date_filter = " AND DATE(b.visiting_date) = '".$mysqli->real_escape_string($filter_date)."'";
}

// Build status filter query
$status_filter = "";
if($filter_status != 'all') {
    $status_filter = " AND b.booking_status = '".$mysqli->real_escape_string($filter_status)."'";
}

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

$stats_query = $mysqli->query("\n    SELECT \n        COUNT(*) as total_bookings,\n        SUM(CASE WHEN b.booking_status = 'Pending' THEN 1 ELSE 0 END) as pending,\n        SUM(CASE WHEN b.booking_status = 'Confirmed' THEN 1 ELSE 0 END) as confirmed,\n        SUM(CASE WHEN b.booking_status = 'Completed' THEN 1 ELSE 0 END) as completed,\n        SUM(CASE WHEN b.booking_status = 'Cancelled' THEN 1 ELSE 0 END) as cancelled,\n        SUM(CASE WHEN b.booking_status = 'No-Show' THEN 1 ELSE 0 END) as no_show,\n        SUM(b.number_of_guests) as total_guests,\n        SUM(CASE WHEN b.booking_status != 'Cancelled' THEN b.total_amount ELSE 0 END) as total_revenue,\n        SUM(CASE WHEN b.booking_status != 'Cancelled' THEN b.advance_amount ELSE 0 END) as advance_collected\n    FROM tbl_dine_bookings b\n    WHERE ".$restaurant_filter.$date_filter.$status_filter."\n");

if($stats_query && $stats_query->num_rows > 0) {
    $stats_data = $stats_query->fetch_assoc();
    $stats['total_bookings'] = intval($stats_data['total_bookings']);
    $stats['pending'] = intval($stats_data['pending']);
    $stats['confirmed'] = intval($stats_data['confirmed']);
    $stats['completed'] = intval($stats_data['completed']);
    $stats['cancelled'] = intval($stats_data['cancelled']);
    $stats['no_show'] = intval($stats_data['no_show']);
    $stats['total_guests'] = intval($stats_data['total_guests']);
    $stats['total_revenue'] = (float)$stats_data['total_revenue'];
    $stats['advance_collected'] = (float)$stats_data['advance_collected'];
}

$bookings = array();
$bookings_query = $mysqli->query("\n    SELECT\n        b.*,\n        u.name AS user_name,\n        u.mobile AS user_mobile,\n        u.ccode AS user_ccode,\n        r.title AS restaurant_name\n    FROM tbl_dine_bookings b\n    LEFT JOIN tbl_user u ON b.uid = u.id\n    LEFT JOIN rest_details r ON b.rest_id = r.id\n    WHERE ".$restaurant_filter.$date_filter.$status_filter."\n    ORDER BY b.visiting_date DESC, b.booking_time ASC, b.id DESC\n");

if($bookings_query && $bookings_query->num_rows > 0) {
    while($booking = $bookings_query->fetch_assoc()) {
        $bookings[] = $booking;
    }
}
?>

<body>
    <style>
        /* Remove hover effect from table header */
        #dine_bookings_table thead tr:hover {
            background-color: #ff6600 !important;
        }
        #dine_bookings_table thead th:hover {
            background-color: #ff6600 !important;
            color: white !important;
        }
    </style>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            
            <!-- Page Header -->
            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>Dine-In Bookings</h4>
                        <p class="mb-0">Manage your table bookings</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">Dine-In Bookings</li>
                    </ol>
                </div>
            </div>

            <!-- Stats Cards -->
            <div class="row">
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-warning">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-clock"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Pending</p>
                                    <h3 class="text-white"><?php echo (int)$stats['pending']; ?></h3>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-success">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-check-circle"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Confirmed</p>
                                    <h3 class="text-white"><?php echo (int)$stats['confirmed']; ?></h3>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-info">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-star"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Completed</p>
                                    <h3 class="text-white"><?php echo (int)$stats['completed']; ?></h3>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-primary">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-rupee"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Revenue</p>
                                    <h3 class="text-white">₹<?php echo number_format((float)$stats['total_revenue'], 0); ?></h3>
                                    <small>Advance: ₹<?php echo number_format((float)$stats['advance_collected'], 0); ?></small>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Bookings Table -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header d-block d-sm-flex">
                            <h4 class="card-title mb-2 mb-sm-0">
                                <?php 
                                if($filter_date == 'all') {
                                    echo 'All Bookings';
                                } else {
                                    // SAFE DATE DISPLAY
                                    $display_date = date('d M Y', strtotime($filter_date));
                                    echo 'Bookings for ' . $display_date;
                                }
                                ?>
                            </h4>
                            <div class="btn-group mt-2 mt-sm-0" role="group">
                                <a href="?status=all&date=<?php echo urlencode($filter_date); ?>" class="btn btn-sm <?php echo $filter_status == 'all' ? 'btn-primary' : 'btn-outline-primary'; ?>">
                                    All
                                </a>
                                <a href="?status=Pending&date=<?php echo urlencode($filter_date); ?>" class="btn btn-sm <?php echo $filter_status == 'Pending' ? 'btn-warning' : 'btn-outline-warning'; ?>">
                                    Pending
                                </a>
                                <a href="?status=Confirmed&date=<?php echo urlencode($filter_date); ?>" class="btn btn-sm <?php echo $filter_status == 'Confirmed' ? 'btn-success' : 'btn-outline-success'; ?>">
                                    Confirmed
                                </a>
                                <a href="?status=Completed&date=<?php echo urlencode($filter_date); ?>" class="btn btn-sm <?php echo $filter_status == 'Completed' ? 'btn-info' : 'btn-outline-info'; ?>">
                                    Completed
                                </a>
                                <a href="?status=Cancelled&date=<?php echo urlencode($filter_date); ?>" class="btn btn-sm <?php echo $filter_status == 'Cancelled' ? 'btn-danger' : 'btn-outline-danger'; ?>">
                                    Cancelled
                                </a>
                            </div>
                        </div>
                        <div class="card-body">
                            
                            <!-- Date Filter -->
                            <form method="GET" action="" class="mb-4">
                                <div class="row">
                                    <div class="col-md-4 mb-3">
                                        <label>Select Date</label>
                                        <input type="date" name="date" class="form-control" value="<?php echo $filter_date != 'all' ? htmlspecialchars($filter_date) : ''; ?>">
                                        <input type="hidden" name="status" value="<?php echo htmlspecialchars($filter_status); ?>">
                                    </div>
                                    <div class="col-md-2 mb-3">
                                        <label>&nbsp;</label>
                                        <button type="submit" class="btn btn-primary btn-block">
                                            <i class="la la-search"></i> Search
                                        </button>
                                    </div>
                                    <div class="col-md-6">
                                        <label>Quick Filters</label><br>
                                        <div class="d-flex flex-wrap">
                                            <a href="?status=<?php echo urlencode($filter_status); ?>&date=all" class="btn btn-sm <?php echo $filter_date == 'all' ? 'btn-secondary' : 'btn-outline-secondary'; ?> mb-2 mr-2">
                                                All Dates
                                            </a>
                                            <a href="?status=<?php echo urlencode($filter_status); ?>&date=<?php echo date('Y-m-d'); ?>" class="btn btn-sm <?php echo $filter_date == date('Y-m-d') ? 'btn-secondary' : 'btn-outline-secondary'; ?> mb-2 mr-2">
                                                Today
                                            </a>
                                            <a href="?status=<?php echo urlencode($filter_status); ?>&date=<?php echo date('Y-m-d', strtotime('+1 day')); ?>" class="btn btn-sm mb-2 mr-2 btn-outline-secondary">
                                                Tomorrow
                                            </a>
                                            <a href="dine_settings.php" class="btn btn-info btn-sm mb-2">
                                                <i class="la la-cog"></i> Settings
                                            </a>
                                        </div>
                                    </div>
                                </div>
                            </form>

                            <!-- Table -->
                            <div class="table-responsive">
                                <table id="dine_bookings_table" class="display table table-striped table-hover" style="min-width: 845px">
                                    <thead style="background-color: #ff6600; color: white;">
                                        <tr>
                                            <th style="color: white; font-weight: 600;">S.No</th>
                                            <th style="color: white; font-weight: 600;">Booking Number</th>
                                            <th style="color: white; font-weight: 600;">Booking Type</th>
                                            <th style="color: white; font-weight: 600;">Date</th>
                                            <th style="color: white; font-weight: 600;">Guests</th>
                                            <th style="color: white; font-weight: 600;">Meal</th>
                                            <th style="color: white; font-weight: 600;">Time</th>
                                            <th style="color: white; font-weight: 600;">Amount</th>
                                            <th style="color: white; font-weight: 600;">Payment</th>
                                            <th style="color: white; font-weight: 600;">Status</th>
                                            <th style="color: white; font-weight: 600;">Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php if(!empty($bookings)) { ?>
                                            <?php $sr = 1; ?>
                                            <?php foreach($bookings as $booking) { ?>
                                                <?php
                                                $status_class = 'secondary';
                                                if($booking['booking_status'] == 'Pending') {
                                                    $status_class = 'warning';
                                                } elseif($booking['booking_status'] == 'Confirmed') {
                                                    $status_class = 'success';
                                                } elseif($booking['booking_status'] == 'Completed') {
                                                    $status_class = 'info';
                                                } elseif($booking['booking_status'] == 'Cancelled') {
                                                    $status_class = 'danger';
                                                }

                                                $payment_class = 'secondary';
                                                if($booking['payment_status'] == 'Pending') {
                                                    $payment_class = 'warning';
                                                } elseif($booking['payment_status'] == 'Advance-Paid') {
                                                    $payment_class = 'info';
                                                } elseif($booking['payment_status'] == 'Fully-Paid') {
                                                    $payment_class = 'success';
                                                } elseif($booking['payment_status'] == 'Refunded') {
                                                    $payment_class = 'danger';
                                                }

                                                $customer_name = !empty($booking['customer_name']) ? $booking['customer_name'] : (isset($booking['user_name']) ? $booking['user_name'] : 'N/A');
                                                $customer_phone = !empty($booking['customer_phone']) ? $booking['customer_phone'] : (isset($booking['user_mobile']) ? $booking['user_mobile'] : '');
                                                ?>
                                                <tr>
                                                    <td><strong><?php echo $sr++; ?></strong></td>
                                                    <td>
                                                        <strong>#<?php echo htmlspecialchars($booking['booking_number']); ?></strong><br>
                                                        <small class="text-muted"><?php echo htmlspecialchars($booking['restaurant_name']); ?></small>
                                                    </td>
                                                    <td>
                                                        <strong>Customer Booking</strong><br>
                                                        <small class="text-muted"><?php echo htmlspecialchars($customer_name); ?><?php echo !empty($customer_phone) ? ' | '.htmlspecialchars($customer_phone) : ''; ?></small>
                                                    </td>
                                                    <td>
                                                        <strong><?php echo date('d M Y', strtotime($booking['visiting_date'])); ?></strong><br>
                                                        <small class="text-muted"><?php echo date('l', strtotime($booking['visiting_date'])); ?></small>
                                                    </td>
                                                    <td>
                                                        <span class="badge badge-info"><?php echo intval($booking['number_of_guests']); ?> Guests</span>
                                                    </td>
                                                    <td>
                                                        <?php if($booking['meal_type'] == 'Lunch') { ?>
                                                            <span class="badge badge-warning"><i class="la la-sun"></i> Lunch</span>
                                                        <?php } else { ?>
                                                            <span class="badge badge-primary"><i class="la la-moon"></i> Dinner</span>
                                                        <?php } ?>
                                                    </td>
                                                    <td><?php echo date('h:i A', strtotime($booking['booking_time'])); ?></td>
                                                    <td>
                                                        <strong class="text-success">₹<?php echo number_format((float)$booking['total_amount'], 2); ?></strong><br>
                                                        <small class="text-muted">Adv: ₹<?php echo number_format((float)$booking['advance_amount'], 2); ?></small>
                                                    </td>
                                                    <td>
                                                        <span class="badge badge-<?php echo $payment_class; ?>"><?php echo htmlspecialchars($booking['payment_status']); ?></span>
                                                    </td>
                                                    <td>
                                                        <span class="badge badge-<?php echo $status_class; ?>"><?php echo htmlspecialchars($booking['booking_status']); ?></span>
                                                    </td>
                                                    <td style="white-space:nowrap;">
                                                        <a href="view_dine_booking.php?id=<?php echo intval($booking['id']); ?>" class="btn btn-info btn-sm mb-1">
                                                            <i class="fa fa-eye"></i> View
                                                        </a>
                                                        <?php if($booking['booking_status'] == 'Pending') { ?>
                                                            <button type="button" class="btn btn-success btn-sm mb-1" onclick="updateStatus(<?php echo intval($booking['id']); ?>, 'Confirmed', <?php echo intval($booking['rest_id']); ?>)">
                                                                <i class="fa fa-check"></i> Confirm
                                                            </button>
                                                            <button type="button" class="btn btn-danger btn-sm mb-1" onclick="cancelBooking(<?php echo intval($booking['id']); ?>, <?php echo intval($booking['rest_id']); ?>)">
                                                                <i class="fa fa-times"></i> Cancel
                                                            </button>
                                                        <?php } elseif($booking['booking_status'] == 'Confirmed') { ?>
                                                            <button type="button" class="btn btn-primary btn-sm mb-1" onclick="updateStatus(<?php echo intval($booking['id']); ?>, 'Completed', <?php echo intval($booking['rest_id']); ?>)">
                                                                <i class="fa fa-check-double"></i> Complete
                                                            </button>
                                                            <button type="button" class="btn btn-secondary btn-sm mb-1" onclick="updateStatus(<?php echo intval($booking['id']); ?>, 'No-Show', <?php echo intval($booking['rest_id']); ?>)">
                                                                <i class="fa fa-user-times"></i> No-Show
                                                            </button>
                                                        <?php } ?>
                                                    </td>
                                                </tr>
                                            <?php } ?>
                                        <?php } else { ?>
                                            <tr>
                                                <td colspan="11" class="text-center py-5">
                                                    <i class="la la-inbox" style="font-size: 48px; color: #ccc;"></i>
                                                    <h5 class="mt-3">No bookings found</h5>
                                                    <p class="text-muted mb-0">Try changing filters or check dine-in bookings from the app.</p>
                                                </td>
                                            </tr>
                                        <?php } ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <script>
    $(document).ready(function() {
        $('#dine_bookings_table').DataTable({
            "order": [[ 3, "desc" ]],
            "pageLength": 25,
            "responsive": true
        });
    });

    function updateStatus(bookingId, newStatus, restId) {
        if(confirm('Are you sure?')) {
            $.post('sapi/dine_update_status.php', 
                JSON.stringify({
                    booking_id: bookingId,
                    rest_id: restId,
                    new_status: newStatus
                }), 
                function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success(response.ResponseMsg);
                        setTimeout(function(){ location.reload(); }, 1500);
                    } else {
                        toastr.error(response.ResponseMsg);
                    }
                }, 'json'
            );
        }
    }

    function cancelBooking(bookingId, restId) {
        var reason = prompt('Cancellation reason:');
        if(reason) {
            $.post('sapi/dine_update_status.php', 
                JSON.stringify({
                    booking_id: bookingId,
                    rest_id: restId,
                    new_status: 'Cancelled',
                    cancellation_reason: reason
                }), 
                function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success('Cancelled!');
                        setTimeout(function(){ location.reload(); }, 1500);
                    } else {
                        toastr.error(response.ResponseMsg);
                    }
                }, 'json'
            );
        }
    }
    </script>
</body>
</html>
