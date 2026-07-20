<?php
include 'include/main_header.php';

// Ensure user_refund table exists
$table_check = $mysqli->query("SHOW TABLES LIKE 'user_refund'");
if(!$table_check || $table_check->num_rows == 0) {
    // Create table if it doesn't exist
    $create_sql = "
        CREATE TABLE IF NOT EXISTS `user_refund` (
          `id` INT(11) NOT NULL AUTO_INCREMENT,
          `user_id` INT(11) NOT NULL,
          `refund_id` VARCHAR(100) UNIQUE,
          `order_id` INT(11) DEFAULT 0,
          `amount` DECIMAL(10, 2) NOT NULL,
          `reason` TEXT NOT NULL,
          `refund_method` VARCHAR(100) DEFAULT 'Original Payment Method',
          `status` VARCHAR(50) DEFAULT 'pending',
          `approved_by` VARCHAR(100) DEFAULT NULL,
          `rejection_reason` TEXT DEFAULT NULL,
          `created_date` DATETIME DEFAULT CURRENT_TIMESTAMP,
          `approved_date` DATETIME DEFAULT NULL,
          PRIMARY KEY (`id`),
          FOREIGN KEY (`user_id`) REFERENCES `tbl_user`(`id`) ON DELETE CASCADE,
          KEY `status_idx` (`status`),
          KEY `user_id_idx` (`user_id`),
          KEY `created_date_idx` (`created_date`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
    ";
    $mysqli->query($create_sql);
}

// Ensure user_refund.user_id FK points to tbl_user for existing installations
$fk_check = $mysqli->query("SELECT CONSTRAINT_NAME, REFERENCED_TABLE_NAME FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_refund' AND COLUMN_NAME = 'user_id' AND REFERENCED_TABLE_NAME IS NOT NULL LIMIT 1");
if($fk_check) {
    $fk = $fk_check->fetch_assoc();
    if($fk && isset($fk['REFERENCED_TABLE_NAME']) && $fk['REFERENCED_TABLE_NAME'] !== 'tbl_user') {
        $mysqli->query("ALTER TABLE user_refund DROP FOREIGN KEY `".$fk['CONSTRAINT_NAME']."`");
        $mysqli->query("ALTER TABLE user_refund ADD CONSTRAINT fk_user_refund_user FOREIGN KEY (`user_id`) REFERENCES `tbl_user`(`id`) ON DELETE CASCADE");
    }
}

$id = isset($_GET['id']) ? intval($_GET['id']) : 0;
if($id <= 0) {
    echo '<script>alert("Invalid refund ID"); window.location.href="list_user_refund.php";</script>';
    exit;
}

$refund_q = $mysqli->query("
    SELECT ur.*, cu.name as user_name, cu.mobile 
    FROM user_refund ur
    LEFT JOIN tbl_user cu ON ur.user_id = cu.id 
    WHERE ur.id={$id}
");
$refund = $refund_q ? $refund_q->fetch_assoc() : null;

if(!$refund) {
    echo '<script>alert("Refund not found"); window.location.href="list_user_refund.php";</script>';
    exit;
}

function fmt($val, $currency) {
    return number_format(floatval($val), 2) . ' ' . $currency;
}
?>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header d-flex justify-content-between align-items-center">
                            <h4 class="card-title">Refund Request Details</h4>
                            <a href="list_user_refund.php" class="btn btn-secondary btn-sm">Back to List</a>
                        </div>
                        <div class="card-body">
                            <div class="row">
                                <div class="col-md-6">
                                    <h6>Refund ID</h6>
                                    <p><strong><?php echo isset($refund['refund_id']) ? $refund['refund_id'] : 'N/A'; ?></strong></p>

                                    <h6>User Name</h6>
                                    <p><?php echo isset($refund['user_name']) ? $refund['user_name'] : '-'; ?></p>

                                    <h6>User Mobile</h6>
                                    <p><?php echo isset($refund['mobile']) ? $refund['mobile'] : '-'; ?></p>

                                    <h6>Order ID</h6>
                                    <p><?php echo isset($refund['order_id']) && $refund['order_id'] > 0 ? $refund['order_id'] : '-'; ?></p>
                                </div>
                                <div class="col-md-6">
                                    <h6>Refund Amount</h6>
                                    <p class="text-danger"><strong><?php echo fmt($refund['amount'], $set['currency']); ?></strong></p>

                                    <h6>Refund Method</h6>
                                    <p><?php echo isset($refund['refund_method']) ? $refund['refund_method'] : '-'; ?></p>

                                    <h6>Status</h6>
                                    <p>
                                        <?php 
                                        $status = isset($refund['status']) ? $refund['status'] : 'pending';
                                        if($status === 'pending') {
                                            echo '<span class="badge badge-warning" style="padding:8px 15px;">⏳ Pending</span>';
                                        } elseif($status === 'approved') {
                                            echo '<span class="badge badge-success" style="padding:8px 15px;">✓ Approved</span>';
                                        } elseif($status === 'rejected') {
                                            echo '<span class="badge badge-danger" style="padding:8px 15px;">✗ Rejected</span>';
                                        }
                                        ?>
                                    </p>
                                </div>
                            </div>

                            <div class="row mt-3">
                                <div class="col-md-6">
                                    <h6>Request Date</h6>
                                    <p><?php echo isset($refund['created_date']) ? date("M d, Y h:i A", strtotime($refund['created_date'])) : '-'; ?></p>

                                    <h6>Approved By</h6>
                                    <p><?php echo !empty($refund['approved_by']) ? $refund['approved_by'] : '-'; ?></p>
                                </div>
                                <div class="col-md-6">
                                    <h6>Approval Date</h6>
                                    <p><?php echo !empty($refund['approved_date']) ? date("M d, Y h:i A", strtotime($refund['approved_date'])) : '-'; ?></p>
                                </div>
                            </div>

                            <div class="mt-4">
                                <h6>Refund Reason</h6>
                                <div class="card card-body" style="background: #f8f9fa;">
                                    <?php echo isset($refund['reason']) ? nl2br(htmlentities($refund['reason'])) : '-'; ?>
                                </div>
                            </div>

                            <?php if(!empty($refund['rejection_reason'])) { ?>
                            <div class="mt-3">
                                <h6 class="text-danger">Rejection Reason</h6>
                                <div class="card card-body" style="background: #fff5f5; border-color: #f5222d;">
                                    <?php echo nl2br(htmlentities($refund['rejection_reason'])); ?>
                                </div>
                            </div>
                            <?php } ?>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
</body>
</html>
