<?php
/**
 * Backend Test Helper — bypasses FCM token validation
 * Use only for development/testing. Do NOT expose in production.
 *
 * GET  ?action=users            → list first 20 users from tbl_user
 * POST {user_id}               → issue socket token without FCM check
 */
require __DIR__ . '/include/restconfig.php';
require __DIR__ . '/include/support_chat_helper.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }
header('Content-Type: application/json');

// ── List users (for picking a valid user_id) ──────────────────────────────
if (($_GET['action'] ?? '') === 'users') {
    $res = $mysqli->query("SELECT id, name, mobile, fcm_token FROM tbl_user ORDER BY id DESC LIMIT 20");
    $users = [];
    while ($row = $res->fetch_assoc()) {
        $users[] = [
            'id'            => intval($row['id']),
            'name'          => $row['name'],
            'mobile'        => $row['mobile'],
            'has_fcm_token' => !empty($row['fcm_token']),
        ];
    }
    echo json_encode(['ResponseCode' => '200', 'Result' => 'true', 'users' => $users]);
    exit;
}

// ── Issue admin socket token (no FCM needed for admins) ──────────────────
if (($_GET['action'] ?? '') === 'admin_token') {
    $adminId = intval($_GET['admin_id'] ?? 1);
    supportChatEnsureTables($mysqli);
    $issued = supportChatIssueSocketToken($mysqli, 'admin', $adminId, '', '', 43200);
    echo json_encode(['ResponseCode' => '200', 'Result' => 'true', 'chat' => [
        'sender_type' => 'admin', 'sender_id' => (string)$adminId,
        'socket_token' => $issued['token'], 'expires_at' => $issued['expires_at'],
    ]]);
    exit;
}

// ── Issue socket token bypassing FCM check ────────────────────────────────
$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data)) $data = $_POST;

$userId = intval($data['user_id'] ?? $_GET['user_id'] ?? 0);

if ($userId <= 0) {
    echo json_encode(['ResponseCode' => '400', 'Result' => 'false', 'ResponseMsg' => 'user_id is required']);
    exit;
}

$res  = $mysqli->query("SELECT id, name, mobile, fcm_token FROM tbl_user WHERE id = $userId LIMIT 1");
$user = $res ? $res->fetch_assoc() : null;

if (!$user) {
    echo json_encode(['ResponseCode' => '404', 'Result' => 'false', 'ResponseMsg' => "User #$userId not found in tbl_user. Use ?action=users to list valid IDs."]);
    exit;
}

supportChatEnsureTables($mysqli);

$chatId     = supportChatBuildChatId('user', $userId);
$senderType = 'user';
$expiresAt  = date('Y-m-d H:i:s', time() + 43200);

try {
    $token = bin2hex(random_bytes(24));
} catch (Exception $e) {
    $token = sha1(uniqid((string)mt_rand(), true) . microtime(true));
}

$mysqli->query("DELETE FROM chat_socket_tokens WHERE expires_at < NOW()");

$stmt = $mysqli->prepare('INSERT INTO chat_socket_tokens (sender_type, sender_id, chat_id, token, expires_at) VALUES (?, ?, ?, ?, ?)');
$stmt->bind_param('sisss', $senderType, $userId, $chatId, $token, $expiresAt);
$ok = $stmt->execute();
$stmt->close();

if (!$ok) {
    echo json_encode(['ResponseCode' => '500', 'Result' => 'false', 'ResponseMsg' => 'DB insert failed']);
    exit;
}

$wsUrl = defined('WS_URL') ? WS_URL : 'wss://192.169.144.65:8081';

echo json_encode([
    'ResponseCode'    => '200',
    'Result'          => 'true',
    'ResponseMsg'     => 'Test token issued (FCM check bypassed)',
    'user_name'       => $user['name'],
    'user_mobile'     => $user['mobile'],
    'fcm_token_in_db' => !empty($user['fcm_token']) ? substr($user['fcm_token'], 0, 20) . '...' : '(empty)',
    'chat' => [
        'chat_id'      => $chatId,
        'sender_type'  => 'user',
        'sender_id'    => (string)$userId,
        'socket_token' => $token,
        'expires_at'   => $expiresAt,
        'ws_url'       => $wsUrl,
    ]
]);
