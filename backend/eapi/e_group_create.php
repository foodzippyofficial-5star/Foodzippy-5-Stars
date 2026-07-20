<?php
header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

// Auto-create group order tables
function ensureGroupOrderTables($mysqli) {
    $mysqli->query("
        CREATE TABLE IF NOT EXISTS `tbl_group_order` (
            `id` INT(11) NOT NULL AUTO_INCREMENT,
            `token` VARCHAR(64) NOT NULL UNIQUE,
            `rest_id` INT(11) NOT NULL,
            `host_uid` INT(11) NOT NULL,
            `status` ENUM('active','locked','completed','cancelled') NOT NULL DEFAULT 'active',
            `expires_at` DATETIME NOT NULL,
            `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (`id`),
            KEY `token_idx` (`token`),
            KEY `host_uid_idx` (`host_uid`),
            KEY `status_idx` (`status`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    ");

    $mysqli->query("
        CREATE TABLE IF NOT EXISTS `tbl_group_member` (
            `id` INT(11) NOT NULL AUTO_INCREMENT,
            `group_token` VARCHAR(64) NOT NULL,
            `uid` INT(11) NOT NULL,
            `user_name` VARCHAR(200) NOT NULL DEFAULT '',
            `is_host` TINYINT(1) NOT NULL DEFAULT 0,
            `joined_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (`id`),
            UNIQUE KEY `unique_member` (`group_token`, `uid`),
            KEY `group_token_idx` (`group_token`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    ");

    $mysqli->query("
        CREATE TABLE IF NOT EXISTS `tbl_group_cart` (
            `id` INT(11) NOT NULL AUTO_INCREMENT,
            `group_token` VARCHAR(64) NOT NULL,
            `uid` INT(11) NOT NULL,
            `user_name` VARCHAR(200) NOT NULL DEFAULT '',
            `pid` INT(11) NOT NULL DEFAULT 0,
            `ptitle` VARCHAR(500) NOT NULL,
            `pprice` DECIMAL(10,2) NOT NULL DEFAULT 0,
            `pquantity` INT(11) NOT NULL DEFAULT 1,
            `addon` TEXT,
            `is_veg` TINYINT(1) NOT NULL DEFAULT 0,
            `added_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (`id`),
            KEY `group_token_idx` (`group_token`),
            KEY `uid_idx` (`uid`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
    ");
}

ensureGroupOrderTables($mysqli);

$input = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
} else {
    $uid = isset($input['uid']) ? intval($input['uid']) : 0;
}
$rest_id = isset($input['rest_id']) ? intval($input['rest_id']) : 0;

if ($uid <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'uid required']);
    exit;
}
if ($rest_id <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'rest_id required']);
    exit;
}

$user = $mysqli->query("SELECT * FROM tbl_user WHERE id={$uid} LIMIT 1")->fetch_assoc();
if (!$user) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'User not found']);
    exit;
}

$rest = $mysqli->query("SELECT * FROM rest_details WHERE id={$rest_id} AND status=1 LIMIT 1")->fetch_assoc();
if (!$rest) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => 'Restaurant not found or inactive']);
    exit;
}

// Check if host already has an active group for this restaurant
$existing = $mysqli->query("
    SELECT token FROM tbl_group_order
    WHERE host_uid={$uid} AND rest_id={$rest_id} AND status='active' AND expires_at > NOW()
    LIMIT 1
")->fetch_assoc();

if ($existing) {
    $token = $existing['token'];
} else {
    // Generate unique token
    $token = 'GRP-' . strtoupper(bin2hex(random_bytes(12)));
    $expires_at = date('Y-m-d H:i:s', strtotime('+2 hours'));

    $mysqli->query("
        INSERT INTO tbl_group_order (token, rest_id, host_uid, status, expires_at)
        VALUES ('{$token}', {$rest_id}, {$uid}, 'active', '{$expires_at}')
    ");

    // Add host as first member
    $host_name = $mysqli->real_escape_string($user['name'] ?? 'Host');
    $mysqli->query("
        INSERT IGNORE INTO tbl_group_member (group_token, uid, user_name, is_host)
        VALUES ('{$token}', {$uid}, '{$host_name}', 1)
    ");
}

// Build share link and QR
$protocol  = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
$base_url  = $protocol . '://' . $_SERVER['HTTP_HOST'];
$share_link = $base_url . '/join_group.php?token=' . $token;
$qr_url    = 'https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=' . urlencode($share_link);

echo json_encode([
    'ResponseCode'  => '200',
    'Result'        => 'true',
    'ResponseMsg'   => 'Group order created successfully',
    'group_token'   => $token,
    'share_link'    => $share_link,
    'qr_url'        => $qr_url,
    'whatsapp_text' => urlencode("Join my Group Order on FoodZippy at " . $rest['title'] . "! Tap to join: " . $share_link),
    'rest_name'     => $rest['title'],
    'rest_img'      => $rest['rimg'] ?? '',
    'host_name'     => $user['name'] ?? 'Host',
    'expires_in'    => '2 hours',
    'expires_at'    => date('Y-m-d H:i:s', strtotime('+2 hours')),
    'status'        => 'active'
]);
?>
