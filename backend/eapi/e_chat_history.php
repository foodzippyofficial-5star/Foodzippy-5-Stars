<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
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

$userId = intval($data['user_id'] ?? 0);
$clientToken = trim((string)($data['token'] ?? ''));
$chatId = trim((string)($data['chat_id'] ?? ''));

if ($userId <= 0 || $clientToken === '') {
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result' => 'false',
        'ResponseMsg' => 'user_id and token are required'
    ));
    exit;
}

$meta = null;
if (!supportChatValidateSenderByToken($mysqli, 'user', $userId, $clientToken, $meta)) {
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result' => 'false',
        'ResponseMsg' => 'Invalid sender token'
    ));
    exit;
}

$expectedChatId = supportChatBuildChatId('user', $userId);
if ($chatId === '') {
    $chatId = $expectedChatId;
}
if ($chatId !== $expectedChatId) {
    echo json_encode(array(
        'ResponseCode' => '403',
        'Result' => 'false',
        'ResponseMsg' => 'Unauthorized chat_id'
    ));
    exit;
}

$limit = intval($data['limit'] ?? 150);
if ($limit <= 0 || $limit > 500) {
    $limit = 150;
}

$messages = supportChatFetchHistory($mysqli, $chatId, $limit);

echo json_encode(array(
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Chat history fetched successfully',
    'chat_id' => $chatId,
    'messages' => $messages
));
