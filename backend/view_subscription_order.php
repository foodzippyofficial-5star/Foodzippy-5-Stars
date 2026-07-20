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
        tsp.description as plan_description,
        tsp.days as plan_days,
        rd.title as rest_name
    FROM subscription_orders so
    LEFT JOIN tbl_user u ON so.user_id = u.id
    LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
    LEFT JOIN rest_details rd ON so.rest_id = rd.id
    WHERE so.id = $order_id {$order_scope}
");

if($order_query->num_rows == 0) {
    header('Location: subscription_orders.php');
    exit;
}

$order = $order_query->fetch_assoc();

// ✅ UPDATED: Get delivery statistics with meal_type breakdown
$stats = $mysqli->query("SELECT 
    COUNT(*) as total,
    SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed,
    SUM(CASE WHEN status = 'scheduled' THEN 1 ELSE 0 END) as upcoming,
    SUM(CASE WHEN status = 'skipped' THEN 1 ELSE 0 END) as skipped,
    SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as holidays,
    SUM(CASE WHEN meal_type = 'breakfast' THEN 1 ELSE 0 END) as breakfast_count,
    SUM(CASE WHEN meal_type = 'lunch' THEN 1 ELSE 0 END) as lunch_count,
    SUM(CASE WHEN meal_type = 'dinner' THEN 1 ELSE 0 END) as dinner_count
    FROM subscription_products WHERE order_id = $order_id")->fetch_assoc();

// ✅ NEW: Get unique days count
$unique_days = $mysqli->query("SELECT COUNT(DISTINCT delivery_date) as days 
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
                        <h4>Subscription Order Details</h4>
                        <p class="mb-0">Order #<?php echo $order_id; ?></p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <a href="subscription_invoice.php?id=<?php echo $order_id; ?>" class="btn btn-outline-danger text-nowrap rounded-0 mr-3" target="_blank">
                        <i class="fa fa-file-pdf-o"></i> View Invoice
                    </a>
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="list_subscription_orders.php">Subscription Orders</a></li>
                        <li class="breadcrumb-item active">Order Details</li>
                    </ol>
                </div>
            </div>

            <div class="row">
                <!-- Order Information -->
                <div class="col-xl-8">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Order Information</h4>
                            <?php 
                            $status_class = '';
                            switch($order['status']) {
                                case 'active': $status_class = 'success'; break;
                                case 'pending': $status_class = 'warning'; break;
                                case 'completed': $status_class = 'info'; break;
                                case 'cancelled': $status_class = 'danger'; break;
                            }
                            ?>
                            <span class="badge badge-<?php echo $status_class; ?> badge-lg">
                                <?php echo ucfirst($order['status']); ?>
                            </span>
                        </div>
                        <div class="card-body">
                            <div class="row">
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Order ID</label>
                                    <p class="form-control-static">#<?php echo $order['id']; ?></p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Order Date</label>
                                    <p class="form-control-static">
                                        <?php echo date('d M Y, h:i A', strtotime($order['created_at'])); ?>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Subscription Plan</label>
                                    <p class="form-control-static">
                                        <strong><?php echo htmlspecialchars($order['plan_title']); ?></strong><br>
                                        <span class="badge badge-info"><?php echo $order['plan_days']; ?> Days</span>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Plan Description</label>
                                    <p class="form-control-static">
                                        <?php echo htmlspecialchars($order['plan_description']); ?>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Start Date</label>
                                    <p class="form-control-static">
                                        <i class="fa fa-calendar text-primary"></i> 
                                        <?php echo date('d M Y', strtotime($order['start_date'])); ?>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">End Date</label>
                                    <p class="form-control-static">
                                        <i class="fa fa-calendar text-danger"></i> 
                                        <?php echo date('d M Y', strtotime($order['end_date'])); ?>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Total Amount</label>
                                    <p class="form-control-static">
                                        <strong class="text-success">₹<?php echo number_format($order['amount'], 2); ?></strong>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Per Day Price</label>
                                    <p class="form-control-static">
                                        ₹<?php echo number_format($order['amount'] / $order['plan_days'], 2); ?>/day
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Payment Method</label>
                                    <p class="form-control-static">
                                        <span class="badge badge-dark"><?php echo strtoupper($order['method']); ?></span>
                                    </p>
                                </div>
                                <div class="col-md-6 mb-3">
                                    <label class="text-black font-w600">Transaction Number</label>
                                    <p class="form-control-static">
                                        <code><?php echo htmlspecialchars($order['txn_no']); ?></code>
                                    </p>
                                </div>
                            </div>
                        </div>
                    </div>

                    <!-- Delivery Statistics -->
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Delivery Statistics</h4>
                        </div>
                        <div class="card-body">
                            <div class="row text-center">
                                <div class="col-md-3 col-6 mb-3">
                                    <div class="widget-stat card bg-primary">
                                        <div class="card-body p-3">
                                            <div class="media text-white">
                                                <div class="media-body text-center">
                                                    <p class="mb-1">Total Meals</p>
                                                    <h3 class="text-white"><?php echo $stats['total']; ?></h3>
                                                    <small><?php echo $unique_days['days']; ?> Days</small>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                                <div class="col-md-3 col-6 mb-3">
                                    <div class="widget-stat card bg-success">
                                        <div class="card-body p-3">
                                            <div class="media text-white">
                                                <div class="media-body text-center">
                                                    <p class="mb-1">Delivered</p>
                                                    <h3 class="text-white"><?php echo $stats['completed']; ?></h3>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                                <div class="col-md-3 col-6 mb-3">
                                    <div class="widget-stat card bg-warning">
                                        <div class="card-body p-3">
                                            <div class="media text-white">
                                                <div class="media-body text-center">
                                                    <p class="mb-1">Upcoming</p>
                                                    <h3 class="text-white"><?php echo $stats['upcoming']; ?></h3>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                                <div class="col-md-3 col-6 mb-3">
                                    <div class="widget-stat card bg-info">
                                        <div class="card-body p-3">
                                            <div class="media text-white">
                                                <div class="media-body text-center">
                                                    <p class="mb-1">Holidays</p>
                                                    <h3 class="text-white"><?php echo $stats['holidays']; ?></h3>
                                                </div>
                                            </div>
                                        </div>
                                    </div>
                                </div>
                            </div>

                            <!-- ✅ NEW: Meal Type Breakdown -->
                            <div class="row text-center mb-3">
                                <div class="col-md-4 col-4">
                                    <div class="border rounded p-2 bg-light">
                                        <h4 class="mb-0 text-warning">☕ <?php echo $stats['breakfast_count']; ?></h4>
                                        <small class="text-muted">Breakfast</small>
                                    </div>
                                </div>
                                <div class="col-md-4 col-4">
                                    <div class="border rounded p-2 bg-light">
                                        <h4 class="mb-0 text-primary">🍽️ <?php echo $stats['lunch_count']; ?></h4>
                                        <small class="text-muted">Lunch</small>
                                    </div>
                                </div>
                                <div class="col-md-4 col-4">
                                    <div class="border rounded p-2 bg-light">
                                        <h4 class="mb-0 text-dark">🌙 <?php echo $stats['dinner_count']; ?></h4>
                                        <small class="text-muted">Dinner</small>
                                    </div>
                                </div>
                            </div>

                            <!-- Progress Bar -->
                            <div class="progress mb-2" style="height: 20px;">
                                <?php 
                                $completed_percent = ($stats['total'] > 0) ? round(($stats['completed'] / $stats['total']) * 100) : 0;
                                $upcoming_percent = ($stats['total'] > 0) ? round(($stats['upcoming'] / $stats['total']) * 100) : 0;
                                $holiday_percent = ($stats['total'] > 0) ? round(($stats['holidays'] / $stats['total']) * 100) : 0;
                                ?>
                                <div class="progress-bar bg-success" style="width: <?php echo $completed_percent; ?>%">
                                    <?php echo $completed_percent; ?>%
                                </div>
                                <div class="progress-bar bg-warning" style="width: <?php echo $upcoming_percent; ?>%">
                                    <?php echo $upcoming_percent; ?>%
                                </div>
                                <div class="progress-bar bg-info" style="width: <?php echo $holiday_percent; ?>%">
                                    <?php echo $holiday_percent; ?>%
                                </div>
                            </div>
                            <p class="text-center text-muted">
                                <span class="text-success">■</span> Delivered 
                                <span class="text-warning">■</span> Upcoming 
                                <span class="text-info">■</span> Holidays
                            </p>
                        </div>
                    </div>
                </div>

                <!-- Customer Information -->
                <div class="col-xl-4">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Customer Information</h4>
                        </div>
                        <div class="card-body">
                            <div class="media mb-3">
                                <div class="media-body">
                                    <h5 class="mt-0 mb-1"><?php echo htmlspecialchars($order['customer_name']); ?></h5>
                                    <p class="text-muted mb-0">
                                        <i class="fa fa-phone text-primary"></i> 
                                        <?php echo $order['customer_ccode'] . ' ' . $order['customer_mobile']; ?>
                                    </p>
                                </div>
                            </div>
                            <hr>
                            <div class="d-grid gap-2">
                                <a href="tel:<?php echo $order['customer_ccode'].$order['customer_mobile']; ?>" 
                                   class="btn btn-primary btn-block mb-2">
                                    <i class="fa fa-phone"></i> Call Customer
                                </a>
                                <a href="subscription_schedule.php?id=<?php echo $order_id; ?>" 
                                   class="btn btn-info btn-block">
                                    <i class="fa fa-calendar"></i> View Delivery Schedule
                                </a>
                            </div>
                        </div>
                    </div>

                    <!-- Quick Actions -->
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Quick Actions</h4>
                            <div class="float-right">
                                <a href="subscription_invoice.php?id=<?php echo $order_id; ?>" class="btn btn-outline-danger text-nowrap rounded-0 mr-2" target="_blank">
                                    <i class="fa fa-file-pdf-o"></i> View Invoice
                                </a>
                            </div>
                        </div>
                        <div class="card-body">
                            <?php if($order['status'] == 'pending') { ?>
                            <button class="btn btn-success btn-block mb-2" onclick="updateStatus('active')">
                                <i class="fa fa-check"></i> Activate Subscription
                            </button>
                            <?php } ?>
                            
                            <?php if($order['status'] == 'active') { ?>
                            <button class="btn btn-info btn-block mb-2" onclick="updateStatus('completed')">
                                <i class="fa fa-check-circle"></i> Mark as Completed
                            </button>
                            <button class="btn btn-danger btn-block mb-2" onclick="updateStatus('cancelled')">
                                <i class="fa fa-times"></i> Cancel Subscription
                            </button>
                            <?php } ?>
                            
                            <a href="list_subscription_orders.php" class="btn btn-dark btn-block">
                                <i class="fa fa-arrow-left"></i> Back to Orders
                            </a>
                        </div>
                    </div>
                </div>
            </div>

            <!-- ✅ UPDATED: Delivery Schedule Table with Meal Type -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Recent Delivery Schedule (Last 30 Meals)</h4>
                            <a href="subscription_schedule.php?id=<?php echo $order_id; ?>" class="btn btn-primary btn-sm">
                                View Full Schedule
                            </a>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table class="table table-striped">
                                    <thead>
                                        <tr>
                                            <th>Date</th>
                                            <th>Day</th>
                                            <th>Meal Type</th>
                                            <th>Item</th>
                                            <th>Status</th>
                                            <th>Notes</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        // ✅ UPDATED: Added meal_type to query
                                        $schedule = $mysqli->query("
                                            SELECT sp.*, 
                                                mi.title as item_title,
                                                mi.item_img,
                                                mi.is_veg,
                                                mi.is_egg
                                            FROM subscription_products sp
                                            LEFT JOIN menu_item mi ON sp.product_id = mi.id
                                            WHERE sp.order_id = $order_id
                                            ORDER BY sp.delivery_date ASC, 
                                            FIELD(sp.meal_type, 'breakfast', 'lunch', 'dinner') ASC
                                            LIMIT 30
                                        ");
                                        
                                        while($day = $schedule->fetch_assoc()) {
                                            $status_badge = '';
                                            switch($day['status']) {
                                                case 'delivered': $status_badge = 'success'; break;
                                                case 'scheduled': $status_badge = 'warning'; break;
                                                case 'skipped': $status_badge = 'secondary'; break;
                                                case 'holiday': $status_badge = 'info'; break;
                                            }
                                            
                                            // ✅ NEW: Meal type badges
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
                                        ?>
                                        <tr>
                                            <td><?php echo date('d M Y', strtotime($day['delivery_date'])); ?></td>
                                            <td><?php echo date('D', strtotime($day['delivery_date'])); ?></td>
                                            <td>
                                                <span class="badge <?php echo $meal_badge; ?>">
                                                    <?php echo $meal_icon; ?> <?php echo ucfirst($day['meal_type']); ?>
                                                </span>
                                            </td>
                                            <td>
                                                <?php if($day['item_img']) { ?>
                                                <img src="<?php echo $day['item_img']; ?>" alt="" width="30" class="rounded mr-2">
                                                <?php } ?>
                                                <?php echo htmlspecialchars($day['item_title']); ?>
                                                <?php if($day['is_veg'] == 1) { ?>
                                                <span class="badge badge-success badge-sm ml-1">Veg</span>
                                                <?php } elseif($day['is_egg'] == 1) { ?>
                                                <span class="badge badge-warning badge-sm ml-1">Egg</span>
                                                <?php } else { ?>
                                                <span class="badge badge-danger badge-sm ml-1">Non-Veg</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <span class="badge badge-<?php echo $status_badge; ?>">
                                                    <?php echo ucfirst($day['status']); ?>
                                                </span>
                                                <?php if($day['is_holiday']) { ?>
                                                <span class="badge badge-info ml-1">Holiday</span>
                                                <?php } ?>
                                            </td>
                                            <td><small><?php echo htmlspecialchars($day['notes']); ?></small></td>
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
    function updateStatus(newStatus) {
        let confirmMsg = '';
        if(newStatus == 'active') {
            confirmMsg = 'Are you sure you want to activate this subscription?';
        } else if(newStatus == 'cancelled') {
            confirmMsg = 'Are you sure you want to cancel this subscription?';
        } else if(newStatus == 'completed') {
            confirmMsg = 'Are you sure you want to mark this subscription as completed?';
        }
        
        if(confirm(confirmMsg)) {
            $.ajax({
                url: 'api/update_subscription_status.php',
                type: 'POST',
                data: JSON.stringify({
                    order_id: <?php echo $order_id; ?>,
                    status: newStatus
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success('Status updated successfully!');
                        setTimeout(function(){ location.reload(); }, 1500);
                    } else {
                        toastr.error('Error: ' + response.ResponseMsg);
                    }
                },
                error: function(xhr, status, error) {
                    toastr.error('Error: Failed to update status');
                    console.error(error);
                }
            });
        }
    }
    </script>
</body>
</html>
