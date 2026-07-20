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

$adminId = supportChatResolveAdminIdByUsername($mysqli, $_SESSION['uname']);
if ($adminId <= 0) {
    echo json_encode(array(
        'ResponseCode' => '404',
        'Result' => 'false',
        'ResponseMsg' => 'Admin identity not found'
    ));
    exit;
}

$issued = supportChatIssueSocketToken($mysqli, 'admin', $adminId, '', '', 43200);
if (empty($issued['ok'])) {
    echo json_encode(array(
        'ResponseCode' => '500',
        'Result' => 'false',
        'ResponseMsg' => (string)($issued['message'] ?? 'Failed to generate socket token')
    ));
    exit;
}

// Use WS_URL constant directly (set in chat_ws_config.php — auto-detects local vs live)
$wsUrl = defined('WS_URL') ? WS_URL : supportChatResolvePublicWsUrl((int)(getenv('WS_PORT') ?: 8081));
$warning = '';
if ($wsUrl === '') {
    $warning = 'WebSocket public URL is not configured.';
}

echo json_encode(array(
    'ResponseCode' => '200',
    'Result' => 'true',
    'ResponseMsg' => ($warning !== '' ? $warning : 'Admin socket token generated'),
    'ws_url' => $wsUrl,
    'chat' => array(
        'sender_type' => 'admin',
        'sender_id' => (string)$adminId,
        'socket_token' => (string)$issued['token'],
        'expires_at' => (string)$issued['expires_at']
    ),
    'WarningMsg' => $warning
));
