<?php
header('Content-Type: application/json');
include 'include/restconfig.php';

// Create user_refund table if it doesn't exist
$create_table = $mysqli->query("
    CREATE TABLE IF NOT EXISTS `user_refund` (
      `id` INT(11) NOT NULL AUTO_INCREMENT,
    `user_id` INT(11) NOT NULL COMMENT 'Foreign key to tbl_user',
      `refund_id` VARCHAR(100) UNIQUE COMMENT 'Unique Refund ID (REF-YYYYMMDDHHMMSS-userid)',
      `order_id` INT(11) DEFAULT 0 COMMENT 'Related order ID (if applicable)',
      `amount` DECIMAL(10, 2) NOT NULL COMMENT 'Refund amount',
      `reason` TEXT NOT NULL COMMENT 'Reason for refund',
      `refund_method` VARCHAR(100) DEFAULT 'Original Payment Method' COMMENT 'Refund Method: Original Payment Method|Wallet Credit|Bank Transfer|UPI',
      `status` VARCHAR(50) DEFAULT 'pending' COMMENT 'pending|approved|rejected',
      `approved_by` VARCHAR(100) DEFAULT NULL COMMENT 'Admin user who approved/rejected',
      `rejection_reason` TEXT DEFAULT NULL COMMENT 'Reason for rejection (if rejected)',
      `created_date` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Request creation date',
      `approved_date` DATETIME DEFAULT NULL COMMENT 'Date when refund was approved/rejected',
      PRIMARY KEY (`id`),
    FOREIGN KEY (`user_id`) REFERENCES `tbl_user`(`id`) ON DELETE CASCADE,
      KEY `status_idx` (`status`),
      KEY `user_id_idx` (`user_id`),
      KEY `created_date_idx` (`created_date`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
");

// Migrate existing FK to tbl_user if table already existed with tbl_customer reference
$fk_check = $mysqli->query("SELECT CONSTRAINT_NAME, REFERENCED_TABLE_NAME FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_refund' AND COLUMN_NAME = 'user_id' AND REFERENCED_TABLE_NAME IS NOT NULL LIMIT 1");
if($fk_check) {
  $fk = $fk_check->fetch_assoc();
  if($fk && isset($fk['REFERENCED_TABLE_NAME']) && $fk['REFERENCED_TABLE_NAME'] !== 'tbl_user') {
    $mysqli->query("ALTER TABLE user_refund DROP FOREIGN KEY `".$fk['CONSTRAINT_NAME']."`");
    $mysqli->query("ALTER TABLE user_refund ADD CONSTRAINT fk_user_refund_user FOREIGN KEY (`user_id`) REFERENCES `tbl_user`(`id`) ON DELETE CASCADE");
  }
}

// Check if table was created or already exists
$check_table = $mysqli->query("SHOW TABLES LIKE 'user_refund'");

if($check_table && $check_table->num_rows > 0) {
    echo json_encode([
        'success' => true,
        'message' => 'User Refund table is ready',
        'status' => 'Table exists or was created successfully'
    ]);
} else {
    echo json_encode([
        'success' => false,
        'message' => 'Failed to create user_refund table',
        'error' => $mysqli->error
    ]);
}
?>
