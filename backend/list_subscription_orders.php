<?php 
include 'include/main_header.php';

if(!isset($_SESSION['ltype']) || $_SESSION['ltype'] == 'Delivery') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}
?>

<body>
    <style>
        .otp-column-cell {
            padding-right: 40px !important;
            min-width: 150px;
        }
        
        .otp-box {
            border: 3px solid #FF6B6B !important;
            border-radius: 8px !important;
            padding: 12px 14px !important;
            background-color: #fff5f5 !important;
            display: inline-block !important;
            min-width: 130px !important;
            text-align: center !important;
            box-shadow: 0 2px 6px rgba(255, 107, 107, 0.15);
        }
        
        .otp-code {
            color: #FF6B6B !important;
            font-size: 20px !important;
            font-weight: bold !important;
            letter-spacing: 3px !important;
            display: block !important;
            margin-bottom: 6px !important;
        }
        
        .otp-expiry {
            font-size: 11px !important;
            color: #999 !important;
            display: block !important;
            margin-bottom: 8px !important;
        }
        
        .action-column-cell {
            padding-left: 30px !important;
            min-width: 60px;
        }

        #example thead th {
            padding: 14px 20px !important;
            white-space: nowrap;
        }

        #example tbody td {
            padding: 14px 20px !important;
            vertical-align: middle !important;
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
                        <h4>Subscription Orders</h4>
                        <p class="mb-0">Manage all tiffin subscription orders</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">Subscription Orders</li>
                    </ol>
                </div>
            </div>

            <!-- Stats Cards -->
            <div class="row">
                <?php 
                $current_ltype = strtolower(trim((string)($_SESSION['ltype'] ?? '')));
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

                // Treat non-admin users as vendor scope users and include all mapped restaurants.
                $is_restaurant_user = ($current_ltype !== 'admin');
                $rest_where = $is_restaurant_user ? (" WHERE rest_id IN (" . $restaurant_ids_sql . ")") : "";
                $rest_where_active = $is_restaurant_user ? (" WHERE rest_id IN (" . $restaurant_ids_sql . ") AND status = 'active'") : " WHERE status = 'active'";
                $rest_where_pending = $is_restaurant_user ? (" WHERE rest_id IN (" . $restaurant_ids_sql . ") AND status = 'pending'") : " WHERE status = 'pending'";
                $rest_where_revenue = $is_restaurant_user ? (" WHERE rest_id IN (" . $restaurant_ids_sql . ") AND status IN ('active', 'completed')") : " WHERE status IN ('active', 'completed')";
                
                // Total Orders
                $total_orders = $mysqli->query("SELECT COUNT(*) as total FROM subscription_orders" . $rest_where)->fetch_assoc()['total'];
                
                // Active Orders
                $active_orders = $mysqli->query("SELECT COUNT(*) as total FROM subscription_orders" . $rest_where_active)->fetch_assoc()['total'];
                
                // Pending Orders
                $pending_orders = $mysqli->query("SELECT COUNT(*) as total FROM subscription_orders" . $rest_where_pending)->fetch_assoc()['total'];
                
                // Total Revenue
                $total_revenue = $mysqli->query("SELECT SUM(amount) as total FROM subscription_orders" . $rest_where_revenue)->fetch_assoc()['total'];
                ?>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-primary">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-shopping-cart"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Total Orders</p>
                                    <h3 class="text-white"><?php echo $total_orders; ?></h3>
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
                                    <p class="mb-1">Active Orders</p>
                                    <h3 class="text-white"><?php echo $active_orders; ?></h3>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-warning">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-clock"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Pending Orders</p>
                                    <h3 class="text-white"><?php echo $pending_orders; ?></h3>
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
                                    <i class="la la-rupee"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Total Revenue</p>
                                    <h3 class="text-white">₹<?php echo number_format($total_revenue, 2); ?></h3>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Filter Tabs -->
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Subscription Orders</h4>
                            <div class="btn-group" role="group">
                                <a href="?status=all" class="btn btn-sm <?php echo (!isset($_GET['status']) || $_GET['status'] == 'all') ? 'btn-primary' : 'btn-outline-primary'; ?>">
                                    All Orders
                                </a>
                                <a href="?status=active" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'active') ? 'btn-success' : 'btn-outline-success'; ?>">
                                    Active
                                </a>
                                <a href="?status=pending" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'pending') ? 'btn-warning' : 'btn-outline-warning'; ?>">
                                    Pending
                                </a>
                                <a href="?status=completed" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'completed') ? 'btn-info' : 'btn-outline-info'; ?>">
                                    Completed
                                </a>
                                <a href="?status=cancelled" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'cancelled') ? 'btn-danger' : 'btn-outline-danger'; ?>">
                                    Cancelled
                                </a>
                            </div>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="example" class="display" style="min-width: 845px">
                                    <thead>
                                        <tr>
                                            <th>Order ID</th>
                                            <th>Customer</th>
                                            <th>Plan Details</th>
                                            <th>Duration</th>
                                            <th>Amount</th>
                                            <th>Payment</th>
                                            <th>Status</th>
                                            <th>Progress</th>
                                            <th>OTP</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        // Build query based on filter
                                        $filter = '';
                                        if(isset($_GET['status']) && $_GET['status'] != 'all') {
                                            $status = $mysqli->real_escape_string($_GET['status']);
                                            $filter = " AND so.status = '$status'";
                                        }

                                        $vendor_filter = $is_restaurant_user ? (" AND so.rest_id IN (" . $restaurant_ids_sql . ")") : "";
                                        
                                        $stmt = $mysqli->query(" 
                                            SELECT so.*, 
                                                u.name as customer_name, 
                                                u.mobile as customer_mobile,
                                                u.ccode as customer_ccode,
                                                tsp.title as plan_title,
                                                tsp.days as plan_days,
                                                COALESCE(spa.total_deliveries, 0) as total_deliveries,
                                                COALESCE(spa.completed_deliveries, 0) as completed_deliveries,
                                                COALESCE(spa.holidays, 0) as holidays
                                            FROM subscription_orders so
                                            LEFT JOIN tbl_user u ON so.user_id = u.id
                                            LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
                                            LEFT JOIN (
                                                SELECT 
                                                    order_id,
                                                    COUNT(*) as total_deliveries,
                                                    SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed_deliveries,
                                                    SUM(CASE WHEN is_holiday = 1 THEN 1 ELSE 0 END) as holidays
                                                FROM subscription_products
                                                GROUP BY order_id
                                            ) spa ON so.id = spa.order_id
                                            WHERE 1=1 {$vendor_filter} $filter
                                            ORDER BY so.id DESC
                                        ");

                                        if(!$stmt) {
                                            echo '<tr><td colspan="10" class="text-center text-danger">Failed to load subscription orders.</td></tr>';
                                        } else while($row = $stmt->fetch_assoc()) {
                                            $progress_percentage = ($row['total_deliveries'] > 0) ? round(($row['completed_deliveries'] / $row['total_deliveries']) * 100) : 0;
                                            $plan_days = intval($row['plan_days'] ?? 0);
                                            $plan_title = !empty($row['plan_title']) ? $row['plan_title'] : ('Plan #'.intval($row['sid'] ?? 0));
                                            $amount = isset($row['amount']) ? (float)$row['amount'] : 0;
                                            $per_day_price = ($plan_days > 0) ? number_format($amount / $plan_days, 2) : '0.00';
                                            $order_date_src = !empty($row['created_at']) ? $row['created_at'] : ($row['start_date'] ?? '');
                                            $order_date_label = (!empty($order_date_src) && strtotime($order_date_src)) ? date('d M Y', strtotime($order_date_src)) : '-';
                                            
                                            // Format mobile number with country code
                                            $full_mobile = trim(($row['customer_ccode'] ?? '') . ' ' . ($row['customer_mobile'] ?? ''));
                                        ?>
                                        <tr>
                                            <td>
                                                <strong>#<?php echo $row['id']; ?></strong><br>
                                                <small class="text-muted"><?php echo $order_date_label; ?></small>
                                            </td>
                                            
                                            <td>
                                                <strong><?php echo htmlspecialchars((string)($row['customer_name'] ?? 'Unknown User')); ?></strong><br>
                                                <small class="text-muted">
                                                    <i class="fa fa-phone"></i> <?php echo htmlspecialchars($full_mobile !== '' ? $full_mobile : '-'); ?>
                                                </small>
                                            </td>
                                            
                                            <td>
                                                <strong><?php echo htmlspecialchars((string)$plan_title); ?></strong><br>
                                                <span class="badge badge-info"><?php echo ($plan_days > 0 ? $plan_days : '-'); ?> Days Plan</span>
                                            </td>
                                            
                                            <td>
                                                <small>
                                                    <strong>Start:</strong> <?php echo date('d M Y', strtotime($row['start_date'])); ?><br>
                                                    <strong>End:</strong> <?php echo date('d M Y', strtotime($row['end_date'])); ?>
                                                </small>
                                            </td>
                                            
                                            <td>
                                                <strong>₹<?php echo number_format($amount, 2); ?></strong><br>
                                                <small class="text-muted">₹<?php echo $per_day_price; ?>/day</small>
                                            </td>
                                            
                                            <td>
                                                <span class="badge badge-dark"><?php echo strtoupper($row['method']); ?></span><br>
                                                <small class="text-muted"><?php echo htmlspecialchars($row['txn_no']); ?></small>
                                            </td>
                                            
                                            <td>
                                                <?php 
                                                $status_class = '';
                                                switch($row['status']) {
                                                    case 'active': $status_class = 'success'; break;
                                                    case 'pending': $status_class = 'warning'; break;
                                                    case 'completed': $status_class = 'info'; break;
                                                    case 'cancelled': $status_class = 'danger'; break;
                                                    default: $status_class = 'secondary'; break;
                                                }
                                                ?>
                                                <span class="badge badge-<?php echo $status_class; ?>">
                                                    <?php echo ucfirst((string)($row['status'] ?? 'unknown')); ?>
                                                </span>
                                            </td>
                                            
                                            <td>
                                                <div class="progress" style="height: 10px;">
                                                    <div class="progress-bar bg-success" role="progressbar" 
                                                         style="width: <?php echo $progress_percentage; ?>%" 
                                                         aria-valuenow="<?php echo $progress_percentage; ?>" 
                                                         aria-valuemin="0" aria-valuemax="100">
                                                    </div>
                                                </div>
                                                <small class="text-muted">
                                                    <?php echo $row['completed_deliveries']; ?>/<?php echo $row['total_deliveries']; ?> delivered
                                                    <?php if($row['holidays'] > 0) { ?>
                                                        | <?php echo $row['holidays']; ?> holidays
                                                    <?php } ?>
                                                </small>
                                            </td>
                                            
                                            <td class="otp-column-cell">
                                                <?php if(!empty($row['otp'])) { ?>
                                                    <div class="otp-box">
                                                        <span class="otp-code"><?php echo htmlspecialchars($row['otp']); ?></span>
                                                        <?php if(!empty($row['otp_expiry_at'])) { ?>
                                                            <span class="otp-expiry">Exp: <?php echo date('d M H:i', strtotime($row['otp_expiry_at'])); ?></span>
                                                        <?php } ?>
                                                        <button class="btn btn-xs btn-outline-primary" onclick="copyOTP('<?php echo htmlspecialchars($row['otp']); ?>')" style="margin-top: 5px; padding: 3px 8px; font-size: 11px;">Copy</button>
                                                    </div>
                                                <?php } else { ?>
                                                    <span class="text-muted" style="font-size: 16px; font-weight: bold; color: #ddd;">—</span>
                                                <?php } ?>
                                            </td>
                                            
                                            <td class="action-column-cell">
                                                <div class="dropdown">
                                                    <button type="button" class="btn btn-primary light sharp" data-toggle="dropdown">
                                                        <svg width="20px" height="20px" viewBox="0 0 24 24" version="1.1">
                                                            <g stroke="none" stroke-width="1" fill="none" fill-rule="evenodd">
                                                                <rect x="0" y="0" width="24" height="24"/>
                                                                <circle fill="#000000" cx="5" cy="12" r="2"/>
                                                                <circle fill="#000000" cx="12" cy="12" r="2"/>
                                                                <circle fill="#000000" cx="19" cy="12" r="2"/>
                                                            </g>
                                                        </svg>
                                                    </button>
                                                    <div class="dropdown-menu">
                                                        <a class="dropdown-item" href="view_subscription_order.php?id=<?php echo $row['id']; ?>">
                                                            <i class="fa fa-eye text-info"></i> View Details
                                                        </a>
                                                        <a class="dropdown-item" href="subscription_schedule.php?id=<?php echo $row['id']; ?>">
                                                            <i class="fa fa-calendar text-primary"></i> Delivery Schedule
                                                        </a>
                                                        <?php if($row['status'] == 'pending') { ?>
                                                        <a class="dropdown-item" href="javascript:void(0);" onclick="activateOrder(<?php echo $row['id']; ?>)">
                                                            <i class="fa fa-check text-success"></i> Activate Order
                                                        </a>
                                                        <?php } ?>
                                                        <?php if($row['status'] == 'active') { ?>
                                                        <a class="dropdown-item" href="javascript:void(0);" onclick="cancelOrder(<?php echo $row['id']; ?>)">
                                                            <i class="fa fa-times text-danger"></i> Cancel Order
                                                        </a>
                                                        <?php } ?>
                                                    </div>
                                                </div>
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

    <?php include 'include/eatgft.php';?>

    <script>
    function activateOrder(orderId) {
        if(confirm('Are you sure you want to activate this subscription order?')) {
            $.ajax({
                url: 'api/update_subscription_status.php',
                type: 'POST',
                data: JSON.stringify({
                    order_id: orderId,
                    status: 'active'
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        alert('Order activated successfully!');
                        location.reload();
                    } else {
                        alert('Error: ' + response.ResponseMsg);
                    }
                },
                error: function(xhr, status, error) {
                    alert('Error: Failed to activate order');
                    console.error(error);
                }
            });
        }
    }

    function cancelOrder(orderId) {
        if(confirm('Are you sure you want to cancel this subscription order?')) {
            $.ajax({
                url: 'api/update_subscription_status.php',
                type: 'POST',
                data: JSON.stringify({
                    order_id: orderId,
                    status: 'cancelled'
                }),
                contentType: 'application/json',
                dataType: 'json',
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        alert('Order cancelled successfully!');
                        location.reload();
                    } else {
                        alert('Error: ' + response.ResponseMsg);
                    }
                },
                error: function(xhr, status, error) {
                    alert('Error: Failed to cancel order');
                    console.error(error);
                }
            });
        }
    }

    function copyOTP(otp) {
        if(!otp) return;
        if (navigator.clipboard && window.isSecureContext) {
            navigator.clipboard.writeText(otp).then(function() {
                alert('OTP copied to clipboard');
            }, function(err) {
                alert('Failed to copy OTP');
            });
        } else {
            var textArea = document.createElement("textarea");
            textArea.value = otp;
            document.body.appendChild(textArea);
            textArea.focus();
            textArea.select();
            try {
                document.execCommand('copy');
                alert('OTP copied to clipboard');
            } catch (err) {
                alert('Failed to copy OTP');
            }
            document.body.removeChild(textArea);
        }
    }
    </script>
</body>
</html>
