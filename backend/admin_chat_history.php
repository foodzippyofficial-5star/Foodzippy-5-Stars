<?php
require dirname(__FILE__) . '/include/restconfig.php';
require dirname(__FILE__) . '/include/support_chat_helper.php';

header('Content-Type: application/json');

if (!isset($_SESSION['uname']) || !isset($_SESSION['ltype']) || $_SESSION['ltype'] !== 'Admin') {
    echo json_encode(array(
        'ResponseCode' => '401',
        'Result' => 'false',
        'ResponseMsg' => 'Unauthorized'
    ));
    exit;
}

$data = json_decode(file_get_contents('php://input'), true);
if (!is_array($data)) {
    $data = $_GET;
}

$chatId = trim((string)($data['chat_id'] ?? ''));
if ($chatId === '' || !supportChatParseChatId($chatId)) {
    echo json_encode(array(
        'ResponseCode' => '422',
        'Result' => 'false',
        'ResponseMsg' => 'Valid chat_id is required'
    ));
    exit;
}

$limit = intval($data['limit'] ?? 150);
if ($limit <= 0 || $limit > 500) {
    $limit = 150;
}

supportChatEnsureTables($mysqli);
$messages = supportChatFetchHistory($mysqli, $chatId, $limit);

echo json_encode(array(
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Chat history fetched successfully',
    'chat_id' => $chatId,
    'messages' => $messages
));
