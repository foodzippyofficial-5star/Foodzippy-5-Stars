<?php
header('Content-Type: application/json');
include '../include/restconfig.php';
include '../include/jwt_helper.php';

/**
 * API: e_user_refund_list.php
 * Purpose: Get list of refund requests for a user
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

if(!isset($input['user_id']) || empty($input['user_id'])) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result' => 'false',
        'ResponseMsg' => 'User ID required'
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($input['user_id']);
}
$status = isset($input['status']) && !empty($input['status']) ? mysqli_real_escape_string($mysqli, $input['status']) : 'all';
$limit = isset($input['limit']) ? intval($input['limit']) : 10;
$offset = isset($input['offset']) ? intval($input['offset']) : 0;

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

// Build status filter
$status_filter = '';
if($status !== 'all') {
    $status_filter = " AND status='{$status}'";
}

// Get total count
$count_query = $mysqli->query("
    SELECT COUNT(*) as total 
    FROM user_refund 
    WHERE user_id={$user_id}{$status_filter}
");
$count = isset($count_query) && $count_query ? $count_query->fetch_assoc()['total'] : 0;

// Get refund requests
$refunds_query = $mysqli->query("
    SELECT * FROM user_refund 
    WHERE user_id={$user_id}{$status_filter}
    ORDER BY created_date DESC
    LIMIT {$limit} OFFSET {$offset}
");

$refunds = [];
if($refunds_query) {
    while($refund = $refunds_query->fetch_assoc()) {
        $status_val = isset($refund['status']) ? $refund['status'] : 'pending';
        $refunds[] = [
            'id' => isset($refund['id']) ? $refund['id'] : null,
            'refund_id' => isset($refund['refund_id']) ? $refund['refund_id'] : null,
            'order_id' => isset($refund['order_id']) && $refund['order_id'] > 0 ? $refund['order_id'] : null,
            'amount' => isset($refund['amount']) ? number_format(floatval($refund['amount']), 2) : null,
            'reason' => isset($refund['reason']) ? substr($refund['reason'], 0, 100) : null,
            'refund_method' => isset($refund['refund_method']) ? $refund['refund_method'] : null,
            'status' => $status_val,
            'status_badge' => $status_val === 'pending' ? '⏳ Pending' : ($status_val === 'approved' ? '✓ Approved' : '✗ Rejected'),
            'created_on' => isset($refund['created_date']) ? date('M d, Y h:i A', strtotime($refund['created_date'])) : null,
            'approved_on' => !empty($refund['approved_date']) ? date('M d, Y h:i A', strtotime($refund['approved_date'])) : null,
            'approved_by' => !empty($refund['approved_by']) ? $refund['approved_by'] : null,
            'rejection_reason' => isset($refund['rejection_reason']) ? $refund['rejection_reason'] : null
        ];
    }
}

// Calculate summary
$summary_query = $mysqli->query("
    SELECT 
        COALESCE(SUM(CASE WHEN status='pending' THEN amount ELSE 0 END), 0) as pending_total,
        COALESCE(SUM(CASE WHEN status='approved' THEN amount ELSE 0 END), 0) as approved_total,
        COALESCE(SUM(CASE WHEN status='rejected' THEN amount ELSE 0 END), 0) as rejected_total
    FROM user_refund 
    WHERE user_id={$user_id}
");
$summary = $summary_query ? $summary_query->fetch_assoc() : ['pending_total' => 0, 'approved_total' => 0, 'rejected_total' => 0];

echo json_encode([
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Refund requests retrieved successfully',
    'user_info' => [
        'user_id' => $user_id,
        'user_name' => isset($user['name']) ? $user['name'] : 'Unknown'
    ],
    'summary' => [
        'pending_amount' => number_format(floatval($summary['pending_total']), 2),
        'approved_amount' => number_format(floatval($summary['approved_total']), 2),
        'rejected_amount' => number_format(floatval($summary['rejected_total']), 2),
        'currency' => $set['currency']
    ],
    'refund_requests' => $refunds,
    'pagination' => [
        'total' => intval($count),
        'limit' => $limit,
        'offset' => $offset,
        'has_more' => ($offset + $limit) < $count
    ],
    'filter' => [
        'status' => $status
    ]
]);
?>
