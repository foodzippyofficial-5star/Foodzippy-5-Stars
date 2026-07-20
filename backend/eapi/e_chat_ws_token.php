<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/support_chat_helper.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data) || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $userId = intval($jwt_claims['uid']);
} else {
    $userId = intval($data['user_id'] ?? 0);
}
$clientToken = trim((string)($data['token'] ?? ''));

if ($userId <= 0) {
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result'       => 'false',
        'ResponseMsg'  => 'user_id is required'
    ));
    exit;
}

// Verify user exists
$res  = $mysqli->query("SELECT id, fcm_token FROM tbl_user WHERE id = $userId LIMIT 1");
$user = $res ? $res->fetch_assoc() : null;

if (!$user) {
    echo json_encode(array(
        'ResponseCode' => '404',
        'Result'       => 'false',
        'ResponseMsg'  => 'User not found'
    ));
    exit;
}

// If FCM token provided and differs from stored, update it
if ($clientToken !== '' && $clientToken !== ($user['fcm_token'] ?? '')) {
    $escaped = $mysqli->real_escape_string($clientToken);
    $mysqli->query("UPDATE tbl_user SET fcm_token='$escaped' WHERE id=$userId");
}

// Issue socket token — no FCM match required
supportChatEnsureTables($mysqli);

$chatId    = supportChatBuildChatId('user', $userId);
$expiresAt = date('Y-m-d H:i:s', time() + 43200);

try {
    $token = bin2hex(random_bytes(24));
} catch (Exception $e) {
    $token = sha1(uniqid((string)mt_rand(), true) . microtime(true));
}

$mysqli->query("DELETE FROM chat_socket_tokens WHERE expires_at < NOW()");

$stmt = $mysqli->prepare('INSERT INTO chat_socket_tokens (sender_type, sender_id, chat_id, token, expires_at) VALUES (?, ?, ?, ?, ?)');
$senderType = 'user';
$stmt->bind_param('sisss', $senderType, $userId, $chatId, $token, $expiresAt);
$ok = $stmt->execute();
$stmt->close();

if (!$ok) {
    echo json_encode(array(
        'ResponseCode' => '500',
        'Result'       => 'false',
        'ResponseMsg'  => 'Failed to create socket token'
    ));
    exit;
}

$wsUrl = defined('WS_URL') ? WS_URL : supportChatResolvePublicWsUrl((int)(getenv('WS_PORT') ?: 8081));
if ($wsUrl === '') {
    echo json_encode(array(
        'ResponseCode' => '500',
        'Result'       => 'false',
        'ResponseMsg'  => 'WebSocket public URL is not configured.'
    ));
    exit;
}

echo json_encode(array(
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Support chat socket token generated',
    'chat'         => array(
        'chat_id'      => $chatId,
        'sender_type'  => 'user',
        'sender_id'    => (string)$userId,
        'socket_token' => $token,
        'expires_at'   => $expiresAt,
        'ws_url'       => $wsUrl
    )
));
