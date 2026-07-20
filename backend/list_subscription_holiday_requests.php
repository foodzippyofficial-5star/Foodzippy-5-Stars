<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$restaurant_id = $sdata['id'];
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
                        <h4>Holiday Requests</h4>
                        <p class="mb-0">Manage customer holiday requests</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">Holiday Requests</li>
                    </ol>
                </div>
            </div>

            <!-- Stats Cards -->
            <div class="row">
                <?php 
                // Get statistics
                $total_requests = $mysqli->query("SELECT COUNT(*) as total 
                    FROM subscription_holiday_requests shr 
                    LEFT JOIN subscription_orders so ON shr.order_id = so.id 
                    WHERE so.rest_id = $restaurant_id")->fetch_assoc()['total'];
                
                $pending_requests = $mysqli->query("SELECT COUNT(*) as total 
                    FROM subscription_holiday_requests shr 
                    LEFT JOIN subscription_orders so ON shr.order_id = so.id 
                    WHERE so.rest_id = $restaurant_id AND shr.status = 'pending'")->fetch_assoc()['total'];
                
                $approved_requests = $mysqli->query("SELECT COUNT(*) as total 
                    FROM subscription_holiday_requests shr 
                    LEFT JOIN subscription_orders so ON shr.order_id = so.id 
                    WHERE so.rest_id = $restaurant_id AND shr.status = 'approved'")->fetch_assoc()['total'];
                
                $rejected_requests = $mysqli->query("SELECT COUNT(*) as total 
                    FROM subscription_holiday_requests shr 
                    LEFT JOIN subscription_orders so ON shr.order_id = so.id 
                    WHERE so.rest_id = $restaurant_id AND shr.status = 'rejected'")->fetch_assoc()['total'];
                ?>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-primary">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-calendar"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Total Requests</p>
                                    <h3 class="text-white"><?php echo $total_requests; ?></h3>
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
                                    <p class="mb-1">Pending</p>
                                    <h3 class="text-white"><?php echo $pending_requests; ?></h3>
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
                                    <p class="mb-1">Approved</p>
                                    <h3 class="text-white"><?php echo $approved_requests; ?></h3>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
                
                <div class="col-xl-3 col-lg-6 col-sm-6">
                    <div class="widget-stat card bg-danger">
                        <div class="card-body p-4">
                            <div class="media">
                                <span class="mr-3">
                                    <i class="la la-times-circle"></i>
                                </span>
                                <div class="media-body text-white">
                                    <p class="mb-1">Rejected</p>
                                    <h3 class="text-white"><?php echo $rejected_requests; ?></h3>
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
                            <h4 class="card-title">Holiday Requests</h4>
                            <div class="btn-group" role="group">
                                <a href="?status=all" class="btn btn-sm <?php echo (!isset($_GET['status']) || $_GET['status'] == 'all') ? 'btn-primary' : 'btn-outline-primary'; ?>">
                                    All Requests
                                </a>
                                <a href="?status=pending" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'pending') ? 'btn-warning' : 'btn-outline-warning'; ?>">
                                    Pending
                                </a>
                                <a href="?status=approved" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'approved') ? 'btn-success' : 'btn-outline-success'; ?>">
                                    Approved
                                </a>
                                <a href="?status=rejected" class="btn btn-sm <?php echo (isset($_GET['status']) && $_GET['status'] == 'rejected') ? 'btn-danger' : 'btn-outline-danger'; ?>">
                                    Rejected
                                </a>
                            </div>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="example" class="display" style="min-width: 845px">
                                    <thead>
                                        <tr>
                                            <th>Request ID</th>
                                            <th>Order Details</th>
                                            <th>Customer</th>
                                            <th>Holiday Date</th>
                                            <th>Reason</th>
                                            <th>Request Date</th>
                                            <th>Status</th>
                                            <th>Admin Notes</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        // Build filter
                                        $filter = '';
                                        if(isset($_GET['status']) && $_GET['status'] != 'all') {
                                            $status = $mysqli->real_escape_string($_GET['status']);
                                            $filter = " AND shr.status = '$status'";
                                        }
                                        
                                        $stmt = $mysqli->query("
                                            SELECT shr.*, 
                                                u.name as customer_name, 
                                                u.mobile as customer_mobile,
                                                u.ccode as customer_ccode,
                                                so.id as order_id,
                                                so.start_date,
                                                so.end_date,
                                                tsp.title as plan_title
                                            FROM subscription_holiday_requests shr
                                            LEFT JOIN tbl_user u ON shr.user_id = u.id
                                            LEFT JOIN subscription_orders so ON shr.order_id = so.id
                                            LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
                                            WHERE so.rest_id = $restaurant_id $filter
                                            ORDER BY shr.created_at DESC
                                        ");

                                        while($row = $stmt->fetch_assoc()) {
                                            $status_class = '';
                                            $status_icon = '';
                                            switch($row['status']) {
                                                case 'approved': 
                                                    $status_class = 'success'; 
                                                    $status_icon = 'check-circle';
                                                    break;
                                                case 'pending': 
                                                    $status_class = 'warning'; 
                                                    $status_icon = 'clock';
                                                    break;
                                                case 'rejected': 
                                                    $status_class = 'danger'; 
                                                    $status_icon = 'times-circle';
                                                    break;
                                            }
                                            
                                            // Check if date is in past
                                            $is_past = (strtotime($row['requested_date']) < strtotime(date('Y-m-d')));
                                            $is_today = (date('Y-m-d', strtotime($row['requested_date'])) == date('Y-m-d'));
                                        ?>
                                        <tr>
                                            <td>
                                                <strong>#<?php echo $row['id']; ?></strong>
                                            </td>
                                            
                                            <td>
                                                <strong>Order #<?php echo $row['order_id']; ?></strong><br>
                                                <small class="text-muted"><?php echo htmlspecialchars($row['plan_title']); ?></small><br>
                                                <small class="text-primary">
                                                    <?php echo date('d M', strtotime($row['start_date'])); ?> - 
                                                    <?php echo date('d M Y', strtotime($row['end_date'])); ?>
                                                </small>
                                            </td>
                                            
                                            <td>
                                                <strong><?php echo htmlspecialchars($row['customer_name']); ?></strong><br>
                                                <small class="text-muted">
                                                    <i class="fa fa-phone"></i> <?php echo $row['customer_ccode'] . ' ' . $row['customer_mobile']; ?>
                                                </small>
                                            </td>
                                            
                                            <td>
                                                <strong><?php echo date('d M Y', strtotime($row['requested_date'])); ?></strong><br>
                                                <small class="text-muted"><?php echo date('l', strtotime($row['requested_date'])); ?></small>
                                                <?php if($is_today) { ?>
                                                <br><span class="badge badge-danger">Today</span>
                                                <?php } elseif($is_past) { ?>
                                                <br><span class="badge badge-secondary">Past</span>
                                                <?php } ?>
                                            </td>
                                            
                                            <td>
                                                <?php if(!empty($row['reason'])) { ?>
                                                <small><?php echo htmlspecialchars(substr($row['reason'], 0, 50)); ?>
                                                <?php if(strlen($row['reason']) > 50) echo '...'; ?>
                                                </small>
                                                <?php } else { ?>
                                                <small class="text-muted">No reason provided</small>
                                                <?php } ?>
                                            </td>
                                            
                                            <td>
                                                <?php echo date('d M Y', strtotime($row['created_at'])); ?><br>
                                                <small class="text-muted"><?php echo date('h:i A', strtotime($row['created_at'])); ?></small>
                                            </td>
                                            
                                            <td>
                                                <span class="badge badge-<?php echo $status_class; ?>">
                                                    <i class="fa fa-<?php echo $status_icon; ?>"></i>
                                                    <?php echo ucfirst($row['status']); ?>
                                                </span>
                                            </td>
                                            
                                            <td>
                                                <?php if(!empty($row['admin_notes'])) { ?>
                                                <small><?php echo htmlspecialchars($row['admin_notes']); ?></small>
                                                <?php } else { ?>
                                                <small class="text-muted">-</small>
                                                <?php } ?>
                                            </td>
                                            
                                            <td>
                                                <?php if($row['status'] == 'pending') { ?>
                                                <button class="btn btn-success btn-xs mb-1" onclick="approveRequest(<?php echo $row['id']; ?>)">
                                                    <i class="fa fa-check"></i> Approve
                                                </button>
                                                <button class="btn btn-danger btn-xs" onclick="rejectRequest(<?php echo $row['id']; ?>)">
                                                    <i class="fa fa-times"></i> Reject
                                                </button>
                                                <?php } else { ?>
                                                <a href="view_subscription_order.php?id=<?php echo $row['order_id']; ?>" class="btn btn-info btn-xs">
                                                    <i class="fa fa-eye"></i> View Order
                                                </a>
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
        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <script>
    function approveRequest(requestId) {
        let notes = prompt('Enter approval notes (optional):');
        
        $.ajax({
            url: 'api/update_holiday_request.php',
            type: 'POST',
            data: JSON.stringify({
                request_id: requestId,
                status: 'approved',
                admin_notes: notes || ''
            }),
            contentType: 'application/json',
            dataType: 'json',
            success: function(response) {
                if(response.ResponseCode == '200') {
                    alert(response.ResponseMsg);
                    location.reload();
                } else {
                    alert('Error: ' + response.ResponseMsg);
                }
            },
            error: function(xhr, status, error) {
                alert('Error: Failed to approve request');
                console.error(error);
            }
        });
    }

    function rejectRequest(requestId) {
        let notes = prompt('Enter reason for rejection (required):');
        
        if(notes && notes.trim() !== '') {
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
                        alert(response.ResponseMsg);
                        location.reload();
                    } else {
                        alert('Error: ' + response.ResponseMsg);
                    }
                },
                error: function(xhr, status, error) {
                    alert('Error: Failed to reject request');
                    console.error(error);
                }
            });
        } else {
            alert('Rejection reason is required!');
        }
    }
    </script>
</body>
</html>
