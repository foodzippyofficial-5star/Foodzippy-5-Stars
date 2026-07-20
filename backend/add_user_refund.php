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

// Handle form submission
if(isset($_POST['submit'])) {
    $user_id = intval($_POST['user_id']);
    $order_id = isset($_POST['order_id']) ? intval($_POST['order_id']) : 0;
    $amount = floatval($_POST['amount']);
    $reason = mysqli_real_escape_string($mysqli, $_POST['reason']);
    $refund_method = isset($_POST['refund_method']) ? mysqli_real_escape_string($mysqli, $_POST['refund_method']) : 'Original Payment Method';
    
    // Validate inputs
    if($user_id <= 0 || $amount <= 0 || empty($reason)) {
        echo '<script>alert("Please fill all required fields"); window.history.back();</script>';
        exit;
    }
    
    // Check if user exists
    $user = $mysqli->query("SELECT * FROM tbl_user WHERE id={$user_id}")->fetch_assoc();
    if(!$user) {
        echo '<script>alert("User not found"); window.history.back();</script>';
        exit;
    }
    
    // Generate unique refund ID
    $refund_id = 'REF-' . date('YmdHis') . '-' . $user_id;
    
    // Insert refund request
    $insert = $mysqli->query("
        INSERT INTO user_refund (user_id, order_id, amount, reason, refund_method, refund_id, status, created_date)
        VALUES ({$user_id}, {$order_id}, {$amount}, '{$reason}', '{$refund_method}', '{$refund_id}', 'pending', NOW())
    ");
    
    if($insert) {
        echo '<script>alert("Refund request created successfully. Refund ID: ' . $refund_id . '"); window.location.href="list_user_refund.php";</script>';
    } else {
        echo '<script>alert("Error creating refund: ' . $mysqli->error . '"); window.history.back();</script>';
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
                            <h4>Create User Refund</h4>
                            <p>Process a user refund request</p>
                        </div>
                        <a href="list_user_refund.php" class="btn-fz-outline">← Back</a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <form method="post" id="refundForm">
                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label class="fz-form-label" for="user_id"><strong>Select User</strong></label>
                                            <select class="fz-form-control" id="user_id" name="user_id" required>
                                                <option value="">-- Select User --</option>
                                                <?php
                                                $users = $mysqli->query("SELECT id, name, mobile FROM tbl_user WHERE status=1 ORDER BY name ASC");
                                                if($users) {
                                                    while($user = $users->fetch_assoc()) {
                                                        echo '<option value="'.$user['id'].'">'.$user['name'].' ('.$user['mobile'].')</option>';
                                                    }
                                                }
                                                ?>
                                            </select>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label class="fz-form-label" for="order_id"><strong>Order ID (Optional)</strong></label>
                                            <input type="number" class="fz-form-control" id="order_id" name="order_id" placeholder="Enter order ID">
                                        </div>
                                    </div>
                                </div>

                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label class="fz-form-label" for="amount"><strong>Refund Amount</strong></label>
                                            <input type="number" class="fz-form-control" id="amount" name="amount" step="0.01" placeholder="Enter refund amount" required>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label class="fz-form-label" for="refund_method"><strong>Refund Method</strong></label>
                                            <select class="fz-form-control" id="refund_method" name="refund_method" required>
                                                <option value="Original Payment Method">Original Payment Method</option>
                                                <option value="Wallet Credit">Wallet Credit</option>
                                                <option value="Bank Transfer">Bank Transfer</option>
                                                <option value="UPI">UPI Transfer</option>
                                            </select>
                                        </div>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label class="fz-form-label" for="reason"><strong>Refund Reason</strong></label>
                                    <textarea class="fz-form-control" id="reason" name="reason" rows="4" placeholder="Enter reason for refund" required></textarea>
                                </div>

                                <div class="text-left">
                                    <button type="submit" name="submit" class="btn-fz-primary"><i class="fa fa-paper-plane"></i> Create Refund</button>
                                    <a href="list_user_refund.php" class="btn btn-secondary"><i class="fa fa-arrow-left"></i> Back to List</a>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
</body>
</html>
