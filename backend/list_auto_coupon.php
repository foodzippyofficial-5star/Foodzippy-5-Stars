<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}

// Ensure the table exists
require_once 'include/auto_assign_delivery.php';
ensureAutoCouponTable($mysqli);

// Handle manual status toggle (activate/deactivate)
if (!empty($_GET['toggle_id'])) {
    $tid = intval($_GET['toggle_id']);
    if ($tid > 0) {
        $cur = $mysqli->query("SELECT status FROM tbl_auto_coupon WHERE id = $tid LIMIT 1");
        if ($cur && $cur->num_rows > 0) {
            $curRow  = $cur->fetch_assoc();
            $new_status = $curRow['status'] == 1 ? 0 : 1;
            $mysqli->query("UPDATE tbl_auto_coupon SET status = $new_status WHERE id = $tid");
        }
    }
    header('Location: list_auto_coupon.php');
    exit;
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
                        <h4>Auto Coupons</h4>
                        <p class="text-muted mb-0">Coupons auto-generated when an order is cancelled due to no delivery boy within 20 minutes.</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="#">Coupon Code</a></li>
                        <li class="breadcrumb-item active">Auto Coupon</li>
                    </ol>
                </div>
            </div>

            <!-- Summary Cards -->
            <?php
            $total_q   = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_auto_coupon");
            $total     = $total_q ? intval($total_q->fetch_assoc()['cnt']) : 0;

            $active_q  = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_auto_coupon WHERE status = 1 AND is_used = 0 AND expiry_date >= CURDATE()");
            $active    = $active_q ? intval($active_q->fetch_assoc()['cnt']) : 0;

            $used_q    = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_auto_coupon WHERE is_used = 1");
            $used      = $used_q ? intval($used_q->fetch_assoc()['cnt']) : 0;

            $expired_q = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_auto_coupon WHERE expiry_date < CURDATE() AND is_used = 0");
            $expired   = $expired_q ? intval($expired_q->fetch_assoc()['cnt']) : 0;
            ?>
            <div class="row mb-3">
                <div class="col-6 col-md-3">
                    <div class="card text-white" style="background:#6f42c1;">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo $total; ?></h5>
                            <small>Total Auto Coupons</small>
                        </div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-success">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo $active; ?></h5>
                            <small>Active (Unused)</small>
                        </div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-info">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo $used; ?></h5>
                            <small>Used</small>
                        </div>
                    </div>
                </div>
                <div class="col-6 col-md-3">
                    <div class="card text-white bg-warning">
                        <div class="card-body py-3">
                            <h5 class="mb-1"><?php echo $expired; ?></h5>
                            <small>Expired (Unused)</small>
                        </div>
                    </div>
                </div>
            </div>

            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4><i class="fa fa-ticket mr-2"></i>Auto Coupon List</h4>
                            <p>View and manage all auto coupons</p>
                        </div>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table id="auto_coupon_table" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Coupon Code</th>
                                            <th>Customer</th>
                                            <th>Order</th>
                                            <th>Restaurant</th>
                                            <th>Discount</th>
                                            <th>Min Order</th>
                                            <th>Expiry Date</th>
                                            <th>Used</th>
                                            <th>Status</th>
                                            <th>Created At</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $stmt = $mysqli->query("
                                            SELECT ac.*,
                                                   u.name AS customer_name, u.mobile AS customer_mobile,
                                                   rd.title AS rest_name
                                            FROM tbl_auto_coupon ac
                                            LEFT JOIN tbl_user u   ON ac.user_id  = u.id
                                            LEFT JOIN rest_details rd ON ac.rest_id = rd.id
                                            ORDER BY ac.id DESC
                                        ");
                                        $i = 0;
                                        $today = date('Y-m-d');
                                        while ($row = $stmt->fetch_assoc()):
                                            $i++;
                                            $is_expired = ($row['expiry_date'] < $today);
                                            $customer   = htmlspecialchars($row['customer_name'] ?? 'Customer #' . $row['user_id']);
                                            $mobile     = htmlspecialchars($row['customer_mobile'] ?? '');
                                            $rest_name  = htmlspecialchars($row['rest_name'] ?? 'Restaurant #' . $row['rest_id']);
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td>
                                                <strong class="text-primary" style="font-family:monospace;font-size:14px;">
                                                    <?php echo htmlspecialchars($row['coupon_code']); ?>
                                                </strong>
                                            </td>
                                            <td>
                                                <strong><?php echo $customer; ?></strong>
                                                <?php if ($mobile): ?>
                                                <br><small class="text-muted"><?php echo $mobile; ?></small>
                                                <?php endif; ?>
                                            </td>
                                            <td>
                                                <a href="orderdetails.php?id=<?php echo intval($row['order_id']); ?>" class="badge badge-light border" target="_blank">
                                                    #<?php echo intval($row['order_id']); ?>
                                                </a>
                                            </td>
                                            <td><?php echo $rest_name; ?></td>
                                            <td>
                                                <span class="badge badge-success badge-lg" style="font-size:13px;">
                                                    <?php echo $set['currency']; ?><?php echo number_format($row['discount_value'], 0); ?>
                                                </span>
                                            </td>
                                            <td>
                                                <?php echo ($row['min_order_amount'] > 0) ? $set['currency'] . number_format($row['min_order_amount'], 0) : '<span class="text-muted">None</span>'; ?>
                                            </td>
                                            <td>
                                                <?php if ($is_expired): ?>
                                                    <span class="text-danger"><?php echo date('d M Y', strtotime($row['expiry_date'])); ?></span>
                                                    <br><small class="text-danger">Expired</small>
                                                <?php else: ?>
                                                    <span class="text-success"><?php echo date('d M Y', strtotime($row['expiry_date'])); ?></span>
                                                <?php endif; ?>
                                            </td>
                                            <td>
                                                <?php if ($row['is_used']): ?>
                                                    <span class="badge badge-info"><i class="fa fa-check"></i> Used</span>
                                                <?php else: ?>
                                                    <span class="badge badge-warning">Unused</span>
                                                <?php endif; ?>
                                            </td>
                                            <td>
                                                <?php if ($row['status'] == 1 && !$is_expired && !$row['is_used']): ?>
                                                    <span class="badge badge-success">Active</span>
                                                <?php elseif ($is_expired): ?>
                                                    <span class="badge badge-secondary">Expired</span>
                                                <?php elseif ($row['is_used']): ?>
                                                    <span class="badge badge-info">Used</span>
                                                <?php else: ?>
                                                    <span class="badge badge-danger">Disabled</span>
                                                <?php endif; ?>
                                            </td>
                                            <td><small><?php echo date('d M Y, h:i A', strtotime($row['created_at'])); ?></small></td>
                                            <td>
                                                <a href="list_auto_coupon.php?toggle_id=<?php echo $row['id']; ?>"
                                                   class="btn btn-<?php echo $row['status'] == 1 ? 'danger' : 'success'; ?> btn-xs shadow"
                                                   title="<?php echo $row['status'] == 1 ? 'Disable' : 'Enable'; ?> coupon"
                                                   onclick="return confirm('<?php echo $row['status'] == 1 ? 'Disable' : 'Enable'; ?> this coupon?')">
                                                    <i class="fa fa-<?php echo $row['status'] == 1 ? 'ban' : 'check'; ?>"></i>
                                                </a>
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
            $('#auto_coupon_table').DataTable({
                responsive: true,
                pageLength: 25,
                order: [[0, 'asc']],
                columnDefs: [{ orderable: false, targets: [11] }]
            });
        }
    });
    </script>

</body>
</html>
