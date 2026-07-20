<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}
?>
<body>

    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">

            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>Coupon Report</h4>
                        <p class="text-muted mb-0">Regular order coupon usage report with user and restaurant details.</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="#">Coupon Code</a></li>
                        <li class="breadcrumb-item active">Coupon Report</li>
                    </ol>
                </div>
            </div>

            <?php
            $summary = $mysqli->query("SELECT COUNT(*) AS total_orders, COALESCE(SUM(cou_amt),0) AS total_discount, COALESCE(SUM(o_total),0) AS total_order_amount FROM tbl_order WHERE cou_amt > 0")->fetch_assoc();
            $today_summary = $mysqli->query("SELECT COUNT(*) AS today_orders, COALESCE(SUM(cou_amt),0) AS today_discount FROM tbl_order WHERE cou_amt > 0 AND DATE(odate) = CURDATE()")->fetch_assoc();
            ?>

            <div class="row mb-3">
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-primary">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo intval($summary['total_orders']); ?></h5>
                            <small>Coupon Orders</small>
                        </div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-success">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo $set['currency'] . number_format((float)$summary['total_discount'], 2); ?></h5>
                            <small>Total Discount Given</small>
                        </div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-info">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo $set['currency'] . number_format((float)$summary['total_order_amount'], 2); ?></h5>
                            <small>Total Order Amount</small>
                        </div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-warning">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo intval($today_summary['today_orders']); ?></h5>
                            <small>Today Coupon Orders</small>
                        </div>
                    </div>
                </div>
            </div>

            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4><i class="fa fa-line-chart mr-2"></i>Coupon Usage Report</h4>
                            <p>View coupon usage analytics and reports</p>
                        </div>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table id="coupon_report_table" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Order ID</th>
                                            <th>Order Date</th>
                                            <th>User</th>
                                            <th>Restaurant</th>
                                            <th>Coupon Code</th>
                                            <th>Discount</th>
                                            <th>Order Total</th>
                                            <th>Subtotal</th>
                                            <th>Status</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $stmt = $mysqli->query("SELECT o.id AS order_id, o.odate, o.uid, o.rest_id, o.cou_id, o.cou_amt, o.o_total, o.subtotal, o.o_status, u.name AS user_name, u.mobile AS user_mobile, u.ccode AS user_ccode, r.title AS restaurant_name, c.c_title AS coupon_code FROM tbl_order o LEFT JOIN tbl_user u ON o.uid = u.id LEFT JOIN rest_details r ON o.rest_id = r.id LEFT JOIN tbl_coupon c ON o.cou_id = c.id WHERE o.cou_amt > 0 ORDER BY o.id DESC");
                                        $i = 0;
                                        while ($row = $stmt->fetch_assoc()):
                                            $i++;
                                            $user_name = trim((string)($row['user_name'] ?? ''));
                                            if ($user_name === '') {
                                                $user_name = 'User #' . intval($row['uid']);
                                            }
                                            $user_mobile = trim((string)($row['user_mobile'] ?? ''));
                                            $user_ccode = trim((string)($row['user_ccode'] ?? ''));
                                            $restaurant_name = trim((string)($row['restaurant_name'] ?? ''));
                                            if ($restaurant_name === '') {
                                                $restaurant_name = 'Restaurant #' . intval($row['rest_id']);
                                            }
                                            $coupon_code = trim((string)($row['coupon_code'] ?? ''));
                                            if ($coupon_code === '') {
                                                $coupon_code = (intval($row['cou_id']) > 0) ? ('Coupon #' . intval($row['cou_id'])) : 'Auto/Manual';
                                            }
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td>
                                                <a href="orderdetails.php?id=<?php echo intval($row['order_id']); ?>" class="badge badge-light border" target="_blank">
                                                    #<?php echo intval($row['order_id']); ?>
                                                </a>
                                            </td>
                                            <td><?php echo date('d M Y, h:i A', strtotime($row['odate'])); ?></td>
                                            <td>
                                                <strong><?php echo htmlspecialchars($user_name); ?></strong>
                                                <?php if ($user_mobile !== ''): ?>
                                                    <br><small class="text-muted"><?php echo htmlspecialchars(trim($user_ccode . ' ' . $user_mobile)); ?></small>
                                                <?php endif; ?>
                                            </td>
                                            <td><?php echo htmlspecialchars($restaurant_name); ?></td>
                                            <td><span class="badge badge-primary"><?php echo htmlspecialchars($coupon_code); ?></span></td>
                                            <td><span class="text-success font-weight-bold"><?php echo $set['currency'] . number_format((float)$row['cou_amt'], 2); ?></span></td>
                                            <td><?php echo $set['currency'] . number_format((float)$row['o_total'], 2); ?></td>
                                            <td><?php echo $set['currency'] . number_format((float)$row['subtotal'], 2); ?></td>
                                            <td>
                                                <?php
                                                $status = strtolower(trim((string)$row['o_status']));
                                                if ($status === 'completed') {
                                                    echo '<span class="badge badge-success">Completed</span>';
                                                } elseif ($status === 'cancelled') {
                                                    echo '<span class="badge badge-danger">Cancelled</span>';
                                                } elseif ($status === 'pending') {
                                                    echo '<span class="badge badge-warning">Pending</span>';
                                                } else {
                                                    echo '<span class="badge badge-info">' . htmlspecialchars($row['o_status']) . '</span>';
                                                }
                                                ?>
                                            </td>
                                        </tr>
                                        <?php endwhile; ?>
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
    $(document).ready(function () {
        if ($.fn.DataTable) {
            $('#coupon_report_table').DataTable({
                responsive: true,
                pageLength: 25,
                order: [[1, 'desc']]
            });
        }
    });
    </script>

</body>
</html>
