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

supportChatEnsureTables($mysqli);
$chats = supportChatFetchChatListForAdmin($mysqli, 250);

echo json_encode(array(
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => 'Chat list fetched successfully',
    'chats' => $chats
));
