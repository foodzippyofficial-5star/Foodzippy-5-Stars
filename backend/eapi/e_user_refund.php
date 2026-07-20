<?php
header('Content-Type: application/json');
include '../include/restconfig.php';
include '../include/jwt_helper.php';

/**
 * API: e_user_refund.php
 * Purpose: Create a refund request from user app
 */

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

$input = json_decode(file_get_contents('php://input'), true);

// Validate required fields
if(!isset($input['user_id']) || empty($input['user_id'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'User ID required'
    ]);
    exit;
}

if(!isset($input['amount']) || $input['amount'] <= 0) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Valid amount required'
    ]);
    exit;
}

if(!isset($input['reason']) || empty($input['reason'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'Refund reason required'
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($input['user_id']);
}
$order_id = isset($input['order_id']) ? intval($input['order_id']) : 0;
$amount = floatval($input['amount']);
$reason = mysqli_real_escape_string($mysqli, $input['reason']);
$refund_method = isset($input['refund_method']) ? mysqli_real_escape_string($mysqli, $input['refund_method']) : 'Original Payment Method';

// Verify user exists
$user = $mysqli->query("SELECT * FROM tbl_user WHERE id={$user_id}")->fetch_assoc();
if(!$user) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'User not found'
    ]);
    exit;
}

// Check if user already has a pending refund
$pending_check = $mysqli->query("
    SELECT id FROM user_refund 
    WHERE user_id={$user_id} AND status='pending' 
    LIMIT 1
")->fetch_assoc();

if($pending_check) {
    echo json_encode([
        'ResponseCode' => '409',
        'Result' => 'false',
        'ResponseMsg' => 'You already have a pending refund request.',
        'refund_id' => isset($pending_check['refund_id']) ? $pending_check['refund_id'] : null
    ]);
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
    echo json_encode([
        'ResponseCode' => '200',
        'Result' => 'true',
        'ResponseMsg' => 'Refund request created successfully',
        'refund_id' => $refund_id,
        'user_id' => $user_id,
        'order_id' => $order_id > 0 ? $order_id : null,
        'amount' => number_format($amount, 2),
        'refund_method' => $refund_method,
        'status' => 'pending',
        'created_at' => date('Y-m-d H:i:s'),
        'expected_appr_time' => 'Within 24-48 hours',
        'currency' => $set['currency']
    ]);
} else {
    echo json_encode([
        'ResponseCode' => '500',
        'Result' => 'false',
        'ResponseMsg' => 'Error creating refund request: ' . $mysqli->error
    ]);
}
?>
