<?php
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/support_chat_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data) || empty($data)) {
    $data = $_POST;
}

$riderId = intval($data['rider_id'] ?? 0);
$clientToken = trim((string)($data['token'] ?? ''));

if ($riderId <= 0 || $clientToken === '') {
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result' => 'false',
        'ResponseMsg' => 'rider_id and token are required'
    ));
    exit;
}

$chatId = supportChatBuildChatId('delivery', $riderId);
$issued = supportChatIssueSocketToken($mysqli, 'delivery', $riderId, $clientToken, $chatId, 43200);

if (empty($issued['ok'])) {
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result' => 'false',
        'ResponseMsg' => (string)($issued['message'] ?? 'Token validation failed')
    ));
    exit;
}

$wsUrl = supportChatResolvePublicWsUrl((int)(getenv('WS_PORT') ?: 8081));
if ($wsUrl === '') {
    echo json_encode(array(
        'ResponseCode' => '500',
        'Result' => 'false',
        'ResponseMsg' => 'WebSocket public URL is not configured. Set CHAT_WS_PUBLIC_URL to a client-reachable ws/wss URL.'
    ));
    exit;
}

echo json_encode(array(
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Support chat socket token generated',
    'chat' => array(
        'chat_id' => $chatId,
        'sender_type' => 'delivery',
        'sender_id' => (string)$riderId,
        'socket_token' => (string)$issued['token'],
        'expires_at' => (string)$issued['expires_at'],
        'ws_url' => $wsUrl
    )
));
