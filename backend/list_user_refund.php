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

// Handle refund approval/rejection
if(isset($_GET['action']) && isset($_GET['id'])) {
    $refund_id = intval($_GET['id']);
    $action = $_GET['action'];
    
    $refund = $mysqli->query("SELECT * FROM user_refund WHERE id={$refund_id}")->fetch_assoc();
    
    if(!$refund) {
        echo '<script>alert("Refund not found"); window.location.href="list_user_refund.php";</script>';
        exit;
    }
    
    if($action === 'approve') {
        $approved_by = isset($_SESSION['uname']) ? mysqli_real_escape_string($mysqli, $_SESSION['uname']) : 'Admin';
        $update = $mysqli->query("UPDATE user_refund SET status='approved', approved_by='{$approved_by}', approved_date=NOW() WHERE id={$refund_id}");
        if($update) {
            echo '<script>alert("Refund approved successfully"); window.location.href="list_user_refund.php";</script>';
        }
    } elseif($action === 'reject') {
        $reason = isset($_GET['reason']) ? mysqli_real_escape_string($mysqli, $_GET['reason']) : 'Admin rejection';
        $approved_by = isset($_SESSION['uname']) ? mysqli_real_escape_string($mysqli, $_SESSION['uname']) : 'Admin';
        $update = $mysqli->query("UPDATE user_refund SET status='rejected', approved_by='{$approved_by}', rejection_reason='{$reason}', approved_date=NOW() WHERE id={$refund_id}");
        if($update) {
            echo '<script>alert("Refund rejected successfully"); window.location.href="list_user_refund.php";</script>';
        }
    }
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
                    <div class="fz-page-header">
                        <div>
                            <h4>User Refund Requests</h4>
                            <p>View and manage user refund requests</p>
                        </div>
                        <a href="add_user_refund.php" class="btn-fz-primary"><i class="fa fa-plus"></i> New Refund</a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <!-- Filter Section -->
                            <div class="row mb-3">
                                <div class="col-md-12">
                                    <form method="GET" class="form-inline">
                                        <div class="form-group mr-3">
                                            <label for="status" class="mr-2">Status:</label>
                                            <select class="fz-form-control" id="status" name="status" onchange="this.form.submit()">
                                                <option value="">All</option>
                                                <option value="pending" <?php echo (isset($_GET['status']) && $_GET['status'] === 'pending') ? 'selected' : ''; ?>>Pending</option>
                                                <option value="approved" <?php echo (isset($_GET['status']) && $_GET['status'] === 'approved') ? 'selected' : ''; ?>>Approved</option>
                                                <option value="rejected" <?php echo (isset($_GET['status']) && $_GET['status'] === 'rejected') ? 'selected' : ''; ?>>Rejected</option>
                                            </select>
                                        </div>
                                        <a href="list_user_refund.php" class="btn-fz-outline">Reset</a>
                                    </form>
                                </div>
                            </div>

                            <div class="table-responsive">
                                <table class="table table-striped" id="example">
                                    <thead>
                                        <tr style="background:#f8f9fa;">
                                            <th>Sr No.</th>
                                            <th>Refund ID</th>
                                            <th>Order ID</th>
                                            <th>User Name</th>
                                            <th>Amount</th>
                                            <th>Reason</th>
                                            <th>Request Date</th>
                                            <th>Status</th>
                                            <th>Approved By</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $status_filter = '';
                                        if(isset($_GET['status']) && !empty($_GET['status'])) {
                                            $status = mysqli_real_escape_string($mysqli, $_GET['status']);
                                            $status_filter = " AND ur.status='{$status}'";
                                        }
                                        
                                        $refunds = $mysqli->query("
                                            SELECT ur.*, cu.name as user_name 
                                            FROM user_refund ur
                                            LEFT JOIN tbl_user cu ON ur.user_id = cu.id
                                            WHERE 1=1 {$status_filter}
                                            ORDER BY ur.created_date DESC
                                        ");
                                        
                                        $i = 0;
                                        if($refunds) {
                                        while($refund = $refunds->fetch_assoc()) {
                                            $i++;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td><strong><?php echo isset($refund['refund_id']) ? $refund['refund_id'] : 'N/A'; ?></strong></td>
                                            <td><?php echo isset($refund['order_id']) ? $refund['order_id'] : '-'; ?></td>
                                            <td><?php echo isset($refund['user_name']) ? $refund['user_name'] : 'Unknown'; ?></td>
                                            <td><strong class="text-danger"><?php echo isset($refund['amount']) ? number_format(floatval($refund['amount']), 2) . ' ' . $set['currency'] : '-'; ?></strong></td>
                                            <td><?php echo isset($refund['reason']) ? substr($refund['reason'], 0, 50) . (strlen($refund['reason']) > 50 ? '...' : '') : '-'; ?></td>
                                            <td><?php echo isset($refund['created_date']) ? date("M d, Y h:i A", strtotime($refund['created_date'])) : '-'; ?></td>
                                            <td>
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
                                            </td>
                                            <td><?php echo !empty($refund['approved_by']) ? '<span class="badge badge-info">'.$refund['approved_by'].'</span>' : '<span class="text-muted">-</span>'; ?></td>
                                            <td>
                                                <?php if($status === 'pending') { ?>
                                                    <button class="btn btn-sm btn-success" onclick="approveRefund(<?php echo $refund['id']; ?>)"><i class="fa fa-check"></i> Approve</button>
                                                    <button class="btn btn-sm btn-danger" onclick="rejectRefund(<?php echo $refund['id']; ?>)"><i class="fa fa-times"></i> Reject</button>
                                                <?php } else { ?>
                                                    <button class="btn btn-sm btn-info" onclick="viewDetails(<?php echo $refund['id']; ?>)"><i class="fa fa-eye"></i> View</button>
                                                <?php } ?>
                                            </td>
                                        </tr>
                                        <?php } } ?>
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
    function approveRefund(id) {
        if(confirm('Are you sure you want to approve this refund?')) {
            window.location.href = 'list_user_refund.php?action=approve&id=' + id;
        }
    }
    
    function rejectRefund(id) {
        var reason = prompt('Enter rejection reason:');
        if(reason) {
            window.location.href = 'list_user_refund.php?action=reject&id=' + id + '&reason=' + encodeURIComponent(reason);
        }
    }

    function viewDetails(id) {
        window.location.href = 'view_user_refund.php?id=' + id;
    }
    </script>
</body>
</html>
