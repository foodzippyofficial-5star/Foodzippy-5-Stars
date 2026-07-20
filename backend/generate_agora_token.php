<?php
header('Content-Type: application/json');

require_once __DIR__ . '/agora_config.php';
require_once __DIR__ . '/include/restconfig.php';  // provides $mysqli
require_once __DIR__ . '/include/firebase.php';    // provides sendFCMDataOnlyNotification()

function respond($code, $result, $msg, $extra = array())
{
    http_response_code($code === '200' ? 200 : 400);
    echo json_encode(array_merge(array(
        'ResponseCode' => (string)$code,
        'Result' => $result ? 'true' : 'false',
        'ResponseMsg' => $msg
    ), $extra));
    exit;
}

$accessToken2Path = __DIR__ . '/agora/AccessToken2.php';
$rtcTokenBuilderPath = __DIR__ . '/agora/RtcTokenBuilder2.php';

if(!file_exists($accessToken2Path) || !file_exists($rtcTokenBuilderPath)) {
    respond('401', false, 'Agora SDK files missing. Ensure /agora/AccessToken2.php and /agora/RtcTokenBuilder2.php exist.');
}

require_once $accessToken2Path;
require_once $rtcTokenBuilderPath;

// Optional API key check
if(defined('AGORA_TOKEN_API_KEY') && AGORA_TOKEN_API_KEY !== '') {
    $headers = function_exists('getallheaders') ? getallheaders() : array();
    $receivedApiKey = '';
    if(isset($headers['X-AGORA-API-KEY'])) {
        $receivedApiKey = trim((string)$headers['X-AGORA-API-KEY']);
    } elseif(isset($headers['x-agora-api-key'])) {
        $receivedApiKey = trim((string)$headers['x-agora-api-key']);
    }

    if($receivedApiKey === '' || !hash_equals(AGORA_TOKEN_API_KEY, $receivedApiKey)) {
        respond('401', false, 'Unauthorized: invalid Agora API key');
    }
}

if(AGORA_APP_ID === 'YOUR_AGORA_APP_ID' || AGORA_APP_CERTIFICATE === 'YOUR_AGORA_APP_CERTIFICATE') {
    respond('401', false, 'Agora config is not set. Update agora_config.php with real App ID and App Certificate.');
}

$rawBody = file_get_contents('php://input');
$data = json_decode($rawBody, true);
if(!is_array($data)) {
    $data = $_POST;
}

$channelName = isset($data['channel_name']) ? trim((string)$data['channel_name']) : '';
$singleUid = isset($data['uid']) ? intval($data['uid']) : null;
$riderUid = isset($data['rider_uid']) ? intval($data['rider_uid']) : null;
$userUid = isset($data['user_uid']) ? intval($data['user_uid']) : null;
$expireSeconds = isset($data['expire_seconds']) ? intval($data['expire_seconds']) : AGORA_DEFAULT_EXPIRE_SECONDS;

// FCM incoming-call fields (optional — only needed when rider initiates a call)
$userId  = isset($data['user_id'])  ? intval($data['user_id'])  : 0;  // DB tbl_user.id
$orderId = isset($data['order_id']) ? intval($data['order_id']) : 0;  // order ID for channel naming

if($channelName === '') {
    respond('401', false, 'channel_name is required');
}

if($singleUid === null && $riderUid === null && $userUid === null) {
    respond('401', false, 'Provide at least one of uid, rider_uid, user_uid');
}

if($expireSeconds < AGORA_MIN_EXPIRE_SECONDS) {
    $expireSeconds = AGORA_MIN_EXPIRE_SECONDS;
}
if($expireSeconds > AGORA_MAX_EXPIRE_SECONDS) {
    $expireSeconds = AGORA_MAX_EXPIRE_SECONDS;
}

$now = time();
$privilegeExpireTs = $now + $expireSeconds;

$role = RtcTokenBuilder2::ROLE_PUBLISHER;

$tokens = array();

if($singleUid !== null) {
    if($singleUid < 0) {
        respond('401', false, 'uid must be >= 0');
    }
    $tokens['uid'] = $singleUid;
    $tokens['token'] = RtcTokenBuilder2::buildTokenWithUid(
        AGORA_APP_ID,
        AGORA_APP_CERTIFICATE,
        $channelName,
        $singleUid,
        $role,
        $expireSeconds,
        $expireSeconds
    );
}

if($riderUid !== null) {
    if($riderUid < 0) {
        respond('401', false, 'rider_uid must be >= 0');
    }
    $tokens['rider_uid'] = $riderUid;
    $tokens['rider_token'] = RtcTokenBuilder2::buildTokenWithUid(
        AGORA_APP_ID,
        AGORA_APP_CERTIFICATE,
        $channelName,
        $riderUid,
        $role,
        $expireSeconds,
        $expireSeconds
    );
}

if($userUid !== null) {
    if($userUid < 0) {
        respond('401', false, 'user_uid must be >= 0');
    }
    $tokens['user_uid'] = $userUid;
    $tokens['user_token'] = RtcTokenBuilder2::buildTokenWithUid(
        AGORA_APP_ID,
        AGORA_APP_CERTIFICATE,
        $channelName,
        $userUid,
        $role,
        $expireSeconds,
        $expireSeconds
    );
}

// -----------------------------------------------------------------------
// FCM incoming-call push (app closed / background case)
// Only fires when rider initiates a call:
//   - user_uid must be set (so user_token was generated)
//   - user_id  must be a valid DB row id  (to fetch fcm_token)
//   - order_id must be provided           (used as call channel reference)
// App-open case is handled by Realtime Database on the client side.
// -----------------------------------------------------------------------
$fcmPushResult = ['sent' => false, 'reason' => 'not_attempted'];

if ($userUid !== null && $userId > 0 && $orderId > 0) {
    $safeUserId = intval($userId);
    $userRow = $mysqli->query("SELECT fcm_token FROM tbl_user WHERE id = {$safeUserId} LIMIT 1");

    if ($userRow && $userRow->num_rows > 0) {
        $fcmToken = trim((string)($userRow->fetch_assoc()['fcm_token'] ?? ''));

        if ($fcmToken !== '' && strtolower($fcmToken) !== 'null') {
            $fcmPayload = [
                'type'    => 'incoming_call',
                'channel' => 'order_' . $orderId,
                'token'   => isset($tokens['user_token']) ? (string)$tokens['user_token'] : '',
                'caller'  => 'rider'
            ];

            $fcmResponse = sendFCMDataOnlyNotification($fcmToken, $fcmPayload);
            $fcmPushResult = ['sent' => true, 'response' => $fcmResponse];
        } else {
            $fcmPushResult = ['sent' => false, 'reason' => 'no_fcm_token'];
        }
    } else {
        $fcmPushResult = ['sent' => false, 'reason' => 'user_not_found'];
    }
}

respond('200', true, 'Agora token generated successfully', array_merge(array(
    'app_id' => AGORA_APP_ID,
    'channel_name' => $channelName,
    'role' => 'publisher',
    'expire_seconds' => $expireSeconds,
    'privilege_expire_ts' => $privilegeExpireTs,
    'fcm_push' => $fcmPushResult
), $tokens));

