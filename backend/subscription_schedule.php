<?php 
include 'include/main_header.php';

if(!isset($_SESSION['ltype']) || $_SESSION['ltype'] == 'Delivery') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$order_id = isset($_GET['id']) ? intval($_GET['id']) : 0;
$is_restaurant_user = ($_SESSION['ltype'] == 'Restaurant');
$restaurant_id = $is_restaurant_user ? intval($sdata['id']) : 0;

$order_scope = $is_restaurant_user ? (" AND so.rest_id = " . $restaurant_id) : "";

if($order_id == 0) {
    header('Location: subscription_orders.php');
    exit;
}

// Get order details
$order_query = $mysqli->query("
    SELECT so.*, 
        u.name as customer_name, 
        u.mobile as customer_mobile,
        u.ccode as customer_ccode,
        tsp.title as plan_title,
        tsp.days as plan_days
    FROM subscription_orders so
    LEFT JOIN tbl_user u ON so.user_id = u.id
    LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
    WHERE so.id = $order_id {$order_scope}
");

if($order_query->num_rows == 0) {
    header('Location: subscription_orders.php');
    exit;
}

$order = $order_query->fetch_assoc();

// Get delivery statistics with meal_type breakdown
$stats = $mysqli->query("SELECT 
    COUNT(*) as total,
    SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed,
    SUM(CASE WHEN status = 'scheduled' THEN 1 ELSE 0 END) as upcoming,
    SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as holidays,
    SUM(CASE WHEN meal_type = 'breakfast' THEN 1 ELSE 0 END) as breakfast_count,
    SUM(CASE WHEN meal_type = 'lunch' THEN 1 ELSE 0 END) as lunch_count,
    SUM(CASE WHEN meal_type = 'dinner' THEN 1 ELSE 0 END) as dinner_count
    FROM subscription_products WHERE order_id = $order_id")->fetch_assoc();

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
                        <h4>Delivery Schedule</h4>
                        <p class="mb-0">Order #<?php echo $order_id; ?> - <?php echo htmlspecialchars($order['customer_name']); ?></p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="list_subscription_orders.php">Subscription Orders</a></li>
                        <li class="breadcrumb-item active">Delivery Schedule</li>
                    </ol>
                </div>
            </div>

            <!-- Order Summary Card -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-body">
                            <div class="row align-items-center">
                                <div class="col-md-3">
                                    <h5 class="mb-0"><?php echo htmlspecialchars($order['plan_title']); ?></h5>
                                    <p class="text-muted mb-0">
                                        <i class="fa fa-calendar"></i> 
                                        <?php echo date('d M Y', strtotime($order['start_date'])); ?> 
                                        to 
                                        <?php echo date('d M Y', strtotime($order['end_date'])); ?>
                                    </p>
                                </div>
                                <div class="col-md-2 text-center">
                                    <h3 class="text-primary mb-0"><?php echo $stats['total']; ?></h3>
                                    <small class="text-muted">Total Meals</small>
                                </div>
                                <div class="col-md-2 text-center">
                                    <h3 class="text-success mb-0"><?php echo $stats['completed']; ?></h3>
                                    <small class="text-muted">Delivered</small>
                                </div>
                                <div class="col-md-2 text-center">
                                    <h3 class="text-warning mb-0"><?php echo $stats['upcoming']; ?></h3>
                                    <small class="text-muted">Upcoming</small>
                                </div>
                                <div class="col-md-2 text-center">
                                    <h3 class="text-info mb-0"><?php echo $stats['holidays']; ?></h3>
                                    <small class="text-muted">Holidays</small>
                                </div>
                                <div class="col-md-1 text-right">
                                    <a href="view_subscription_order.php?id=<?php echo $order_id; ?>" class="btn btn-primary btn-sm">
                                        <i class="fa fa-arrow-left"></i>
                                    </a>
                                </div>
                            </div>
                            
                            <!-- ✅ NEW: Meal Type Breakdown -->
                            <div class="row mt-3">
                                <div class="col-md-4 text-center">
                                    <div class="badge badge-warning" style="font-size: 14px;">
                                        ☕ Breakfast: <?php echo $stats['breakfast_count']; ?>
                                    </div>
                                </div>
                                <div class="col-md-4 text-center">
                                    <div class="badge badge-primary" style="font-size: 14px;">
                                        🍽️ Lunch: <?php echo $stats['lunch_count']; ?>
                                    </div>
                                </div>
                                <div class="col-md-4 text-center">
                                    <div class="badge badge-dark" style="font-size: 14px;">
                                        🌙 Dinner: <?php echo $stats['dinner_count']; ?>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Delivery Schedule Table -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Complete Delivery Schedule</h4>
                            <div class="btn-group" role="group">
                                <a href="?id=<?php echo $order_id; ?>&filter=all" 
                                   class="btn btn-sm <?php echo (!isset($_GET['filter']) || $_GET['filter'] == 'all') ? 'btn-primary' : 'btn-outline-primary'; ?>">
                                    All
                                </a>
                                <a href="?id=<?php echo $order_id; ?>&filter=delivered" 
                                   class="btn btn-sm <?php echo (isset($_GET['filter']) && $_GET['filter'] == 'delivered') ? 'btn-success' : 'btn-outline-success'; ?>">
                                    Delivered
                                </a>
                                <a href="?id=<?php echo $order_id; ?>&filter=scheduled" 
                                   class="btn btn-sm <?php echo (isset($_GET['filter']) && $_GET['filter'] == 'scheduled') ? 'btn-warning' : 'btn-outline-warning'; ?>">
                                    Upcoming
                                </a>
                                <a href="?id=<?php echo $order_id; ?>&filter=holiday" 
                                   class="btn btn-sm <?php echo (isset($_GET['filter']) && $_GET['filter'] == 'holiday') ? 'btn-info' : 'btn-outline-info'; ?>">
                                    Holidays
                                </a>
                            </div>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table class="table table-hover">
                                    <thead>
                                        <tr>
                                            <th>#</th>
                                            <th>Date</th>
                                            <th>Day</th>
                                            <th>Meal Type</th>
                                            <th>Item</th>
                                            <th>Status</th>
                                            <th>Notes</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        // Build filter query
                                        $filter_sql = '';
                                        if(isset($_GET['filter']) && $_GET['filter'] != 'all') {
                                            $filter = $mysqli->real_escape_string($_GET['filter']);
                                            if($filter == 'holiday') {
                                                $filter_sql = " AND sp.is_holiday = 1";
                                            } else {
                                                $filter_sql = " AND sp.status = '$filter'";
                                            }
                                        }
                                        
                                        // ✅ UPDATED: Order by meal_type
                                        $schedule = $mysqli->query("
                                            SELECT sp.*, 
                                                mi.title as item_title,
                                                mi.item_img,
                                                mi.is_veg,
                                                mi.is_egg
                                            FROM subscription_products sp
                                            LEFT JOIN menu_item mi ON sp.product_id = mi.id
                                            WHERE sp.order_id = $order_id $filter_sql
                                            ORDER BY sp.delivery_date ASC, 
                                            FIELD(sp.meal_type, 'breakfast', 'lunch', 'dinner') ASC
                                        ");
                                        
                                        $counter = 1;
                                        $current_date = null;
                                        
                                        while($day = $schedule->fetch_assoc()) {
                                            $status_badge = '';
                                            $status_icon = '';
                                            switch($day['status']) {
                                                case 'delivered': 
                                                    $status_badge = 'success'; 
                                                    $status_icon = 'check-circle';
                                                    break;
                                                case 'scheduled': 
                                                    $status_badge = 'warning'; 
                                                    $status_icon = 'clock';
                                                    break;
                                                case 'skipped': 
                                                    $status_badge = 'secondary'; 
                                                    $status_icon = 'times-circle';
                                                    break;
                                                case 'holiday': 
                                                    $status_badge = 'info'; 
                                                    $status_icon = 'calendar';
                                                    break;
                                            }
                                            
                                            // Check if date is today
                                            $is_today = (date('Y-m-d', strtotime($day['delivery_date'])) == date('Y-m-d'));
                                            $row_class = $is_today ? 'table-active' : '';
                                            
                                            // ✅ NEW: Meal type icons and badges
                                            $meal_icon = '';
                                            $meal_badge = '';
                                            switch($day['meal_type']) {
                                                case 'breakfast':
                                                    $meal_icon = '☕';
                                                    $meal_badge = 'badge-warning';
                                                    break;
                                                case 'lunch':
                                                    $meal_icon = '🍽️';
                                                    $meal_badge = 'badge-primary';
                                                    break;
                                                case 'dinner':
                                                    $meal_icon = '🌙';
                                                    $meal_badge = 'badge-dark';
                                                    break;
                                            }
                                            
                                            // Show date separator for new dates
                                            if($current_date != $day['delivery_date']) {
                                                $current_date = $day['delivery_date'];
                                                ?>
                                                <tr class="bg-light">
                                                    <td colspan="8">
                                                        <strong>
                                                            <i class="fa fa-calendar"></i> 
                                                            <?php echo date('d M Y', strtotime($day['delivery_date'])); ?> 
                                                            (<?php echo date('l', strtotime($day['delivery_date'])); ?>)
                                                            <?php if($is_today) { ?>
                                                            <span class="badge badge-danger ml-2">TODAY</span>
                                                            <?php } ?>
                                                        </strong>
                                                    </td>
                                                </tr>
                                                <?php
                                            }
                                        ?>
                                        <tr class="<?php echo $row_class; ?>">
                                            <td><?php echo $counter++; ?></td>
                                            <td>
                                                <?php echo date('d M', strtotime($day['delivery_date'])); ?>
                                            </td>
                                            <td><?php echo date('D', strtotime($day['delivery_date'])); ?></td>
                                            <td>
                                                <span class="badge <?php echo $meal_badge; ?>">
                                                    <?php echo $meal_icon; ?> <?php echo ucfirst($day['meal_type']); ?>
                                                </span>
                                            </td>
                                            <td>
                                                <?php if($day['item_img']) { ?>
                                                <img src="<?php echo $day['item_img']; ?>" alt="" width="40" class="rounded mr-2">
                                                <?php } ?>
                                                <strong><?php echo htmlspecialchars($day['item_title']); ?></strong>
                                                <?php if($day['is_veg'] == 1) { ?>
                                                <span class="badge badge-success ml-1">Veg</span>
                                                <?php } elseif($day['is_egg'] == 1) { ?>
                                                <span class="badge badge-warning ml-1">Egg</span>
                                                <?php } else { ?>
                                                <span class="badge badge-danger ml-1">Non-Veg</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <span class="badge badge-<?php echo $status_badge; ?>">
                                                    <i class="fa fa-<?php echo $status_icon; ?>"></i>
                                                    <?php echo ucfirst($day['status']); ?>
                                                </span>
                                                <?php if($day['is_holiday']) { ?>
                                                <span class="badge badge-info ml-1">Holiday</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <small><?php echo htmlspecialchars($day['notes']); ?></small>
                                            </td>
                                            <td>
                                                <?php if($day['status'] == 'scheduled' && !$day['is_holiday']) { ?>
                                                <button class="btn btn-success btn-xs" onclick="markDelivered(<?php echo $day['id']; ?>)">
                                                    <i class="fa fa-check"></i> Delivered
                                                </button>
                                                <?php } ?>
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

            <!-- Holiday Requests -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Holiday Requests</h4>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table class="table table-striped">
                                    <thead>
                                        <tr>
                                            <th>Request Date</th>
                                            <th>Holiday Date</th>
                                            <th>Reason</th>
                                            <th>Status</th>
                                            <th>Admin Notes</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $holidays = $mysqli->query("
                                            SELECT shr.* 
                                            FROM subscription_holiday_requests shr
                                            WHERE shr.order_id = $order_id
                                            ORDER BY shr.requested_date ASC
                                        ");
                                        
                                        if($holidays->num_rows > 0) {
                                            while($holiday = $holidays->fetch_assoc()) {
                                                $status_class = '';
                                                switch($holiday['status']) {
                                                    case 'approved': $status_class = 'success'; break;
                                                    case 'pending': $status_class = 'warning'; break;
                                                    case 'rejected': $status_class = 'danger'; break;
                                                }
                                        ?>
                                        <tr>
                                            <td><?php echo date('d M Y', strtotime($holiday['created_at'])); ?></td>
                                            <td><strong><?php echo date('d M Y', strtotime($holiday['requested_date'])); ?></strong></td>
                                            <td><?php echo htmlspecialchars($holiday['reason']); ?></td>
                                            <td>
                                                <span class="badge badge-<?php echo $status_class; ?>">
                                                    <?php echo ucfirst($holiday['status']); ?>
                                                </span>
                                            </td>
                                            <td><?php echo htmlspecialchars($holiday['admin_notes']); ?></td>
                                            <td>
                                                <?php if($holiday['status'] == 'pending') { ?>
                                                <button class="btn btn-success btn-xs mr-1" onclick="approveHoliday(<?php echo $holiday['id']; ?>)">
                                                    <i class="fa fa-check"></i> Approve
                                                </button>
                                                <button class="btn btn-danger btn-xs" onclick="rejectHoliday(<?php echo $holiday['id']; ?>)">
                                                    <i class="fa fa-times"></i> Reject
                                                </button>
                                                <?php } ?>
                                            </td>
                                        </tr>
                                        <?php 
                                            }
                                        } else {
                                        ?>
                                        <tr>
                                            <td colspan="6" class="text-center text-muted">No holiday requests</td>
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

    <?php include 'include/eatgft.php';?>

    <script>
    function markDelivered(productId) {
        if(confirm('Mark this delivery as completed?')) {
            $.ajax({
                url: 'api/update_delivery_status.php',
                type: 'POST',
                data: JSON.stringify({
                    product_id: productId,
                    status: 'delivered'
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success('Delivery marked as completed!');
                        setTimeout(function(){ location.reload(); }, 1000);
                    } else {
                        toastr.error('Error: ' + response.ResponseMsg);
                    }
                },
                error: function() {
                    toastr.error('Error: Failed to update status');
                }
            });
        }
    }

    function approveHoliday(requestId) {
        let notes = prompt('Enter admin notes (optional):');
        
        $.ajax({
            url: 'api/update_holiday_request.php',
            type: 'POST',
            data: JSON.stringify({
                request_id: requestId,
                status: 'approved',
                admin_notes: notes
            }),
            contentType: 'application/json',
            dataType: 'json',
            success: function(response) {
                if(response.ResponseCode == '200') {
                    toastr.success(response.ResponseMsg);
                    setTimeout(function(){ location.reload(); }, 2000);
                } else {
                    toastr.error('Error: ' + response.ResponseMsg);
                }
            },
            error: function() {
                toastr.error('Error: Failed to approve request');
            }
        });
    }

    function rejectHoliday(requestId) {
        let notes = prompt('Enter reason for rejection:');
        
        if(notes) {
            $.ajax({
                url: 'api/update_holiday_request.php',
                type: 'POST',
                data: JSON.stringify({
                    request_id: requestId,
                    status: 'rejected',
                    admin_notes: notes
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.info(response.ResponseMsg);
                        setTimeout(function(){ location.reload(); }, 2000);
                    } else {
                        toastr.error('Error: ' + response.ResponseMsg);
                    }
                },
                error: function() {
                    toastr.error('Error: Failed to reject request');
                }
            });
        }
    }
    </script>
</body>
</html>
