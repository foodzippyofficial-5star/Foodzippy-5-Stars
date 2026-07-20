<?php
include 'include/main_header.php';
require_once __DIR__ . '/include/auto_assign_delivery.php';

if (!isset($_SESSION['ltype']) || $_SESSION['ltype'] == 'Restaurant') {
    header('Location: dashboard.php');
    exit;
}

processAllOrderAutoEscalations($mysqli, 5, 20, 20);

// Ensure table exists without loading the full auto_assign_delivery chain
$mysqli->query("CREATE TABLE IF NOT EXISTS admin_delivery_alerts (
    id INT(11) NOT NULL AUTO_INCREMENT,
    order_type VARCHAR(30) NOT NULL DEFAULT 'regular',
    order_id INT(11) NOT NULL,
    delivery_entry_id INT(11) NOT NULL DEFAULT 0,
    alert_type VARCHAR(60) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

// Mark as read action
if (isset($_GET['mark_read']) && intval($_GET['mark_read']) > 0) {
    $mark_id = intval($_GET['mark_read']);
    $mysqli->query("UPDATE admin_delivery_alerts SET is_read = 1 WHERE id = {$mark_id}");
    header('Location: subscription_order_alerts.php');
    exit;
}

if (isset($_GET['mark_all_read'])) {
    $mysqli->query("UPDATE admin_delivery_alerts SET is_read = 1 WHERE order_type = 'subscription'");
    header('Location: subscription_order_alerts.php');
    exit;
}

// Auto-resolve: mark read if subscription entry is no longer unassigned
// (if subscription_products row has a rider assigned, consider alert resolved)
$mysqli->query("
    UPDATE admin_delivery_alerts a
    INNER JOIN subscription_products sp ON sp.id = a.delivery_entry_id
    SET a.is_read = 1
    WHERE a.order_type = 'subscription'
            AND a.alert_type IN ('no_rider_10min', 'no_rider_10min_subscription')
      AND sp.delivery_boy_id IS NOT NULL
      AND sp.delivery_boy_id > 0
");

$filter = isset($_GET['filter']) && $_GET['filter'] === 'all' ? 'all' : 'unread';

if ($filter === 'all') {
    $alerts_q = $mysqli->query("SELECT a.id, a.order_id, a.delivery_entry_id, a.alert_type, a.title, a.message, a.is_read, a.created_at FROM admin_delivery_alerts a WHERE a.order_type = 'subscription' ORDER BY a.created_at DESC");
} else {
    $alerts_q = $mysqli->query("SELECT a.id, a.order_id, a.delivery_entry_id, a.alert_type, a.title, a.message, a.is_read, a.created_at FROM admin_delivery_alerts a WHERE a.order_type = 'subscription' AND a.is_read = 0 ORDER BY a.created_at DESC");
}

$alerts = [];
if ($alerts_q) {
    while ($row = $alerts_q->fetch_assoc()) {
        $alerts[] = $row;
    }
}

$unread_count = intval($mysqli->query("SELECT COUNT(*) AS cnt FROM admin_delivery_alerts WHERE order_type = 'subscription' AND is_read = 0")->fetch_assoc()['cnt'] ?? 0);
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
                        <h4>Subscription Order Alerts</h4>
                        <p class="mb-0">Subscription orders where no delivery boy accepted within 5 minutes.</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="list_subscription_orders.php">Subscription Orders</a></li>
                        <li class="breadcrumb-item active">Alerts</li>
                    </ol>
                </div>
            </div>

            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header d-flex justify-content-between align-items-center flex-wrap" style="gap:10px;">
                            <h4 class="card-title mb-0">
                                Subscription Order Alerts
                                <?php if ($unread_count > 0): ?>
                                    <span class="badge badge-danger ml-2"><?php echo $unread_count; ?> Unread</span>
                                <?php endif; ?>
                            </h4>
                            <div class="d-flex" style="gap:8px;">
                                <a href="subscription_order_alerts.php?filter=unread" class="btn btn-sm <?php echo $filter === 'unread' ? 'btn-primary' : 'btn-outline-primary'; ?>">Unread</a>
                                <a href="subscription_order_alerts.php?filter=all" class="btn btn-sm <?php echo $filter === 'all' ? 'btn-primary' : 'btn-outline-primary'; ?>">All</a>
                                <?php if ($unread_count > 0): ?>
                                    <a href="subscription_order_alerts.php?mark_all_read=1" class="btn btn-sm btn-outline-secondary" onclick="return confirm('Mark all alerts as read?')">Mark All Read</a>
                                <?php endif; ?>
                            </div>
                        </div>
                        <div class="card-body">
                            <?php if (empty($alerts)): ?>
                                <div class="text-center py-5 text-muted">
                                    <i class="fa fa-check-circle fa-3x mb-3 text-success"></i>
                                    <p class="mb-0">No <?php echo $filter === 'all' ? '' : 'unread '; ?>alerts found.</p>
                                </div>
                            <?php else: ?>
                                <div class="table-responsive">
                                    <table class="table table-bordered table-striped">
                                        <thead>
                                            <tr>
                                                <th>#</th>
                                                <th>Order No.</th>
                                                <th>Entry No.</th>
                                                <th>Alert</th>
                                                <th>Message</th>
                                                <th>Date &amp; Time</th>
                                                <th>Status</th>
                                                <th>Action</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php foreach ($alerts as $i => $alert): ?>
                                                <tr <?php echo $alert['is_read'] == 0 ? 'style="background:#fff8f0;"' : ''; ?>>
                                                    <td><?php echo $i + 1; ?></td>
                                                    <td>
                                                        <a href="view_subscription_order.php?id=<?php echo intval($alert['order_id']); ?>" class="text-primary font-weight-bold">
                                                            #<?php echo intval($alert['order_id']); ?>
                                                        </a>
                                                    </td>
                                                    <td>
                                                        <?php if (intval($alert['delivery_entry_id']) > 0): ?>
                                                            Entry #<?php echo intval($alert['delivery_entry_id']); ?>
                                                        <?php else: ?>
                                                            -
                                                        <?php endif; ?>
                                                    </td>
                                                    <td><?php echo htmlspecialchars($alert['title']); ?></td>
                                                    <td><?php echo htmlspecialchars($alert['message']); ?></td>
                                                    <td><?php echo date('d M Y, h:i A', strtotime($alert['created_at'])); ?></td>
                                                    <td>
                                                        <?php if ($alert['is_read'] == 0): ?>
                                                            <span class="badge badge-warning">Unread</span>
                                                        <?php else: ?>
                                                            <span class="badge badge-success">Read</span>
                                                        <?php endif; ?>
                                                    </td>
                                                    <td>
                                                        <a href="view_subscription_order.php?id=<?php echo intval($alert['order_id']); ?>" class="btn btn-xs btn-warning mr-1">View Order</a>
                                                        <?php if ($alert['is_read'] == 0): ?>
                                                            <a href="subscription_order_alerts.php?mark_read=<?php echo intval($alert['id']); ?>&filter=<?php echo $filter; ?>" class="btn btn-xs btn-secondary">Mark Read</a>
                                                        <?php endif; ?>
                                                    </td>
                                                </tr>
                                            <?php endforeach; ?>
                                        </tbody>
                                    </table>
                                </div>
                            <?php endif; ?>
                        </div>
                    </div>
                </div>
            </div>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
