<?php
include 'include/main_header.php';
if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php
    exit('You are not authorized');
}

$uid = isset($_GET['uid']) ? intval($_GET['uid']) : 0;

if($uid <= 0) {
    header('Location: userlist.php');
    exit;
}

// Get user details
$user = $mysqli->query("SELECT * FROM tbl_user WHERE id=" . $uid)->fetch_assoc();
if(!$user) {
    header('Location: userlist.php');
    exit;
}
?>
<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <!-- Page Header -->
            <div class="fz-page-header">
                <div>
                    <h4><?php echo htmlspecialchars($user['name']); ?>'s Order History</h4>
                    <p>User ID: <?php echo $user['id']; ?> | Mobile: <?php echo htmlspecialchars($user['mobile']); ?></p>
                </div>
                <a href="userlist.php" class="btn-fz-outline">← Back to Users</a>
            </div>

            <!-- Summary Cards -->
            <div class="row mb-4">
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="fz-stat-card fz-accent-purple">
                        <div class="fz-stat-icon"><i class="fa fa-shopping-cart"></i></div>
                        <div class="fz-stat-number"><?php
                            $total_orders = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_order WHERE user_id=" . $uid . " AND o_status='Completed'")->fetch_assoc();
                            echo $total_orders['cnt'];
                        ?></div>
                        <div class="fz-stat-label">Total Orders</div>
                    </div>
                </div>
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="fz-stat-card fz-accent-green">
                        <div class="fz-stat-icon"><i class="fa fa-rupee"></i></div>
                        <div class="fz-stat-number">₹<?php
                            $total_spent = $mysqli->query("SELECT SUM(o_total) as total FROM tbl_order WHERE user_id=" . $uid . " AND o_status='Completed'")->fetch_assoc();
                            echo number_format($total_spent['total'] ?? 0, 2);
                        ?></div>
                        <div class="fz-stat-label">Total Spent</div>
                    </div>
                </div>
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="fz-stat-card fz-accent-teal">
                        <div class="fz-stat-icon"><i class="fa fa-clock-o"></i></div>
                        <div class="fz-stat-number"><?php
                            $pending_orders = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_order WHERE user_id=" . $uid . " AND o_status!='Completed' AND o_status!='Cancelled'")->fetch_assoc();
                            echo $pending_orders['cnt'];
                        ?></div>
                        <div class="fz-stat-label">Pending Orders</div>
                    </div>
                </div>
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="fz-stat-card fz-accent-red">
                        <div class="fz-stat-icon"><i class="fa fa-ban"></i></div>
                        <div class="fz-stat-number"><?php
                            $cancelled = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_order WHERE user_id=" . $uid . " AND o_status='Cancelled'")->fetch_assoc();
                            echo $cancelled['cnt'];
                        ?></div>
                        <div class="fz-stat-label">Cancelled Orders</div>
                    </div>
                </div>
            </div>

            <!-- Orders Table -->
            <div class="row mb-4">
                <div class="col-12">
                    <div class="fz-card">
                        <div class="fz-card-header">
                            <h5>Order History</h5>
                        </div>
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th style="width: 10%;">Order ID</th>
                                            <th style="width: 15%;">Date & Time</th>
                                            <th style="width: 20%;">Restaurant</th>
                                            <th style="width: 12%;">Amount</th>
                                            <th style="width: 12%;">Status</th>
                                            <th style="width: 12%;">Payment</th>
                                            <th style="width: 19%;">Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $orders = $mysqli->query("
                                            SELECT
                                                o.id,
                                                o.o_date,
                                                o.o_total,
                                                o.o_status,
                                                o.payment_mode,
                                                r.title as restaurant_name
                                            FROM tbl_order o
                                            LEFT JOIN rest_details r ON o.rest_id = r.id
                                            WHERE o.user_id=" . $uid . "
                                            ORDER BY o.o_date DESC
                                            LIMIT 100
                                        ");

                                        if($orders && $orders->num_rows > 0) {
                                            while($order = $orders->fetch_assoc()) {
                                                $status_badge = '';
                                                if($order['o_status'] == 'Completed') {
                                                    $status_badge = '<span class="badge badge-success"><i class="fa fa-check"></i> Completed</span>';
                                                } elseif($order['o_status'] == 'Cancelled') {
                                                    $status_badge = '<span class="badge badge-danger"><i class="fa fa-times"></i> Cancelled</span>';
                                                } else {
                                                    $status_badge = '<span class="badge badge-warning"><i class="fa fa-clock-o"></i> ' . htmlspecialchars($order['o_status']) . '</span>';
                                                }
                                        ?>
                                        <tr>
                                            <td><strong>#<?php echo $order['id']; ?></strong></td>
                                            <td><?php echo date('d-m-Y H:i', strtotime($order['o_date'])); ?></td>
                                            <td><?php echo htmlspecialchars($order['restaurant_name'] ?? 'Unknown'); ?></td>
                                            <td><strong class="text-success">₹<?php echo number_format($order['o_total'], 2); ?></strong></td>
                                            <td><?php echo $status_badge; ?></td>
                                            <td><span class="badge badge-info"><?php echo htmlspecialchars($order['payment_mode'] ?? 'N/A'); ?></span></td>
                                            <td>
                                                <a href="orderdetails.php?id=<?php echo $order['id']; ?>" class="btn btn-info btn-xs">
                                                    <i class="fa fa-eye"></i> View
                                                </a>
                                                <a href="invoice.php?id=<?php echo $order['id']; ?>" class="btn btn-primary btn-xs">
                                                    <i class="fa fa-file-pdf-o"></i> Invoice
                                                </a>
                                            </td>
                                        </tr>
                                        <?php
                                            }
                                        } else {
                                            echo '<tr><td colspan="7" class="text-center text-muted py-4"><i class="fa fa-inbox fa-2x mb-2 d-block"></i>No orders found</td></tr>';
                                        }
                                        ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Weekly Spending Chart -->
            <div class="row">
                <div class="col-12">
                    <div class="fz-card">
                        <div class="fz-card-header">
                            <h5>Weekly Spending (Last 4 Weeks)</h5>
                        </div>
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th style="width: 25%;">Week</th>
                                            <th style="width: 20%;">Orders</th>
                                            <th style="width: 25%;">Total Spent</th>
                                            <th style="width: 30%;">Visual</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $weeks_spending = array();
                                        for($i = 3; $i >= 0; $i--) {
                                            $week_start = date('Y-m-d', strtotime('-' . (($i+1)*7) . ' days'));
                                            $week_end = date('Y-m-d', strtotime('-' . ($i*7) . ' days'));
                                            $week_label = date('M d', strtotime($week_start)) . ' - ' . date('M d', strtotime($week_end));

                                            $week_data = $mysqli->query("
                                                SELECT
                                                    COUNT(*) as orders,
                                                    SUM(o_total) as spent
                                                FROM tbl_order
                                                WHERE user_id=" . $uid . " AND o_status='Completed'
                                                AND o_date >= '" . $week_start . "' AND o_date < DATE_ADD('" . $week_end . "', INTERVAL 1 DAY)
                                            ")->fetch_assoc();

                                            $orders_count = $week_data['orders'] ?? 0;
                                            $spent_amount = $week_data['spent'] ?? 0;
                                        ?>
                                        <tr>
                                            <td><strong><?php echo $week_label; ?></strong></td>
                                            <td><span class="badge badge-info"><?php echo $orders_count; ?></span></td>
                                            <td><strong class="text-success">₹<?php echo number_format($spent_amount, 2); ?></strong></td>
                                            <td>
                                                <div class="progress" style="height: 20px;">
                                                    <?php
                                                    // Get max spent to calculate percentage
                                                    $max_spent = $mysqli->query("
                                                        SELECT MAX(weekly_spent) as max_spent FROM (
                                                            SELECT SUM(o_total) as weekly_spent
                                                            FROM tbl_order
                                                            WHERE user_id=" . $uid . " AND o_status='Completed'
                                                            AND o_date >= DATE_SUB(NOW(), INTERVAL 28 DAY)
                                                            GROUP BY WEEK(o_date)
                                                        ) as weeks
                                                    ")->fetch_assoc();

                                                    $percentage = ($max_spent['max_spent'] > 0) ? ($spent_amount / $max_spent['max_spent']) * 100 : 0;
                                                    ?>
                                                    <div class="progress-bar bg-info" role="progressbar" style="width: <?php echo $percentage; ?>%;">
                                                        <?php echo ($percentage > 10) ? round($percentage, 0) . '%' : ''; ?>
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

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
