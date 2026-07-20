<?php

$chatWsConfigPath = dirname(__FILE__) . '/chat_ws_config.php';
if (file_exists($chatWsConfigPath)) {
    require_once $chatWsConfigPath;
}

if (!function_exists('supportChatEnsureTables')) {
    function supportChatEnsureTables($mysqli)
    {
        $mysqli->query("CREATE TABLE IF NOT EXISTS chat_messages (
            id INT(11) NOT NULL AUTO_INCREMENT,
            chat_id VARCHAR(100) NOT NULL,
            sender_id INT(11) NOT NULL,
            sender_type VARCHAR(20) NOT NULL,
            message TEXT NOT NULL,
            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (id),
            KEY idx_chat_id (chat_id),
            KEY idx_created_at (created_at),
            KEY idx_sender (sender_type, sender_id)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        $mysqli->query("CREATE TABLE IF NOT EXISTS chat_socket_tokens (
            id INT(11) NOT NULL AUTO_INCREMENT,
            sender_type VARCHAR(20) NOT NULL,
            sender_id INT(11) NOT NULL,
            chat_id VARCHAR(100) DEFAULT NULL,
            token VARCHAR(100) NOT NULL,
            expires_at DATETIME NOT NULL,
            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (id),
            UNIQUE KEY uniq_token (token),
            KEY idx_sender_token (sender_type, sender_id),
            KEY idx_expiry (expires_at)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        return true;
    }
}

if (!function_exists('supportChatNormalizeSenderType')) {
    function supportChatNormalizeSenderType($senderType)
    {
        $senderType = strtolower(trim((string) $senderType));

        if ($senderType === 'customer') {
            $senderType = 'user';
        }

        if ($senderType === 'restaurant' || $senderType === 'store') {
            $senderType = 'vendor';
        }

        if ($senderType === 'deliveryboy' || $senderType === 'rider') {
            $senderType = 'delivery';
        }

        return $senderType;
    }
}

if (!function_exists('supportChatIsValidSenderType')) {
    function supportChatIsValidSenderType($senderType)
    {
        $senderType = supportChatNormalizeSenderType($senderType);
        return in_array($senderType, array('user', 'vendor', 'delivery', 'admin'), true);
    }
}

if (!function_exists('supportChatBuildChatId')) {
    function supportChatBuildChatId($senderType, $senderId)
    {
        $senderType = supportChatNormalizeSenderType($senderType);
        $senderId = intval($senderId);

        if (!in_array($senderType, array('user', 'vendor', 'delivery'), true) || $senderId <= 0) {
            return '';
        }

        return $senderType . '_' . $senderId;
    }
}

if (!function_exists('supportChatParseChatId')) {
    function supportChatParseChatId($chatId)
    {
        $chatId = trim((string) $chatId);
        if ($chatId === '' || strpos($chatId, '_') === false) {
            return null;
        }

        $parts = explode('_', $chatId, 2);
        if (count($parts) !== 2) {
            return null;
        }

        $senderType = supportChatNormalizeSenderType($parts[0]);
        $senderId = intval($parts[1]);

        if (!in_array($senderType, array('user', 'vendor', 'delivery'), true) || $senderId <= 0) {
            return null;
        }

        return array(
            'sender_type' => $senderType,
            'sender_id' => $senderId,
        );
    }
}

if (!function_exists('supportChatNormalizeTokenString')) {
    function supportChatNormalizeTokenString($token)
    {
        if (!is_string($token)) {
            return '';
        }

        $token = trim($token);
        if ($token === '' || strtolower($token) === 'null') {
            return '';
        }

        if (strpos($token, ',') !== false) {
            $parts = explode(',', $token);
            foreach ($parts as $part) {
                $part = trim($part);
                if ($part !== '') {
                    return $part;
                }
            }
            return '';
        }

        return $token;
    }
}

if (!function_exists('supportChatIsLoopbackWsHost')) {
    function supportChatIsLoopbackWsHost($host)
    {
        $host = strtolower(trim((string) $host));
        $host = trim($host, '[]');

        return in_array($host, array('0.0.0.0', '127.0.0.1', 'localhost', '::1'), true);
    }
}

if (!function_exists('supportChatResolvePublicWsUrl')) {
    function supportChatResolvePublicWsUrl($defaultPort = 8081)
    {
        $defaultPort = intval($defaultPort);
        if ($defaultPort <= 0) {
            $defaultPort = 8081;
        }

        $formatCandidate = function ($rawUrl, $fallbackScheme) use ($defaultPort) {
            $rawUrl = trim((string) $rawUrl);
            if ($rawUrl === '') {
                return '';
            }

            if (strpos($rawUrl, '://') === false) {
                $rawUrl = $fallbackScheme . '://' . $rawUrl;
            }

            $parts = @parse_url($rawUrl);
            if (!is_array($parts) || empty($parts['host'])) {
                return '';
            }

            $host = (string) $parts['host'];
            if (supportChatIsLoopbackWsHost($host)) {
                return '';
            }

            $scheme = strtolower((string) ($parts['scheme'] ?? $fallbackScheme));
            if (!in_array($scheme, array('ws', 'wss'), true)) {
                $scheme = $fallbackScheme;
            }

            $port = isset($parts['port']) ? intval($parts['port']) : 0;
            if ($port <= 0) {
                $port = $defaultPort;
            }

            $path = isset($parts['path']) ? (string) $parts['path'] : '';
            $query = isset($parts['query']) ? (string) $parts['query'] : '';

            $url = $scheme . '://' . $host . ':' . $port;
            if ($path !== '') {
                $url .= $path;
            }
            if ($query !== '') {
                $url .= '?' . $query;
            }

            return $url;
        };

        $fallbackScheme = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'wss' : 'ws');

        $candidates = array(
            (defined('WS_URL') ? (string) WS_URL : ''),
            (defined('CHAT_WS_PUBLIC_URL_DEFAULT') ? (string) CHAT_WS_PUBLIC_URL_DEFAULT : ''),
            getenv('CHAT_WS_PUBLIC_URL') ?: '',
            getenv('CHAT_WS_URL') ?: '',
        );

        $publicHost = trim((string) (getenv('CHAT_WS_PUBLIC_HOST') ?: ''));
        if ($publicHost !== '') {
            $candidates[] = $publicHost;
        }

        foreach ($candidates as $candidate) {
            $resolved = $formatCandidate($candidate, $fallbackScheme);
            if ($resolved !== '') {
                return $resolved;
            }
        }

        $httpHost = trim((string) ($_SERVER['HTTP_HOST'] ?? ''));
        if ($httpHost !== '') {
            $httpHost = explode(':', $httpHost)[0];
            $resolved = $formatCandidate($httpHost, $fallbackScheme);
            if ($resolved !== '') {
                return $resolved;
            }
        }

        $serverName = trim((string) ($_SERVER['SERVER_NAME'] ?? ''));
        if ($serverName !== '') {
            $resolved = $formatCandidate($serverName, $fallbackScheme);
            if ($resolved !== '') {
                return $resolved;
            }
        }

        return '';
    }
}

if (!function_exists('supportChatResolveIdentityTable')) {
    function supportChatResolveIdentityTable($senderType)
    {
        $senderType = supportChatNormalizeSenderType($senderType);

        if ($senderType === 'user') {
            return array('table' => 'tbl_user', 'name_col' => 'name', 'token_col' => 'fcm_token', 'mobile_col' => 'mobile');
        }

        if ($senderType === 'vendor') {
            return array('table' => 'rest_details', 'name_col' => 'title', 'token_col' => 'fcm_token', 'mobile_col' => 'mobile');
        }

        if ($senderType === 'delivery') {
            return array('table' => 'tbl_rider', 'name_col' => 'title', 'token_col' => 'fcm_token', 'mobile_col' => 'mobile');
        }

        if ($senderType === 'admin') {
            return array('table' => 'admin', 'name_col' => 'username', 'token_col' => '', 'mobile_col' => '');
        }

        return null;
    }
}

if (!function_exists('supportChatGetActorMeta')) {
    function supportChatGetActorMeta($mysqli, $senderType, $senderId)
    {
        $senderType = supportChatNormalizeSenderType($senderType);
        $senderId = intval($senderId);

        $resolved = supportChatResolveIdentityTable($senderType);
        if (!$resolved || $senderId <= 0) {
            return null;
        }

        $table = $resolved['table'];
        $nameCol = $resolved['name_col'];
        $mobileCol = $resolved['mobile_col'];
        $tokenCol = $resolved['token_col'];

        if ($mobileCol !== '') {
            $sql = "SELECT id, {$nameCol} AS display_name, {$mobileCol} AS mobile, " . ($tokenCol !== '' ? $tokenCol : "''") . " AS fcm_token FROM {$table} WHERE id=? LIMIT 1";
        } else {
            $sql = "SELECT id, {$nameCol} AS display_name, '' AS mobile, " . ($tokenCol !== '' ? $tokenCol : "''") . " AS fcm_token FROM {$table} WHERE id=? LIMIT 1";
        }

        $stmt = $mysqli->prepare($sql);
        if (!$stmt) {
            return null;
        }

        $stmt->bind_param('i', $senderId);
        $stmt->execute();
        $res = $stmt->get_result();
        $row = $res ? $res->fetch_assoc() : null;
        $stmt->close();

        if (!$row) {
            return null;
        }

        return array(
            'id' => intval($row['id']),
            'display_name' => (string) ($row['display_name'] ?? ''),
            'mobile' => (string) ($row['mobile'] ?? ''),
            'fcm_token' => supportChatNormalizeTokenString($row['fcm_token'] ?? ''),
            'sender_type' => $senderType,
        );
    }
}

if (!function_exists('supportChatValidateSenderByToken')) {
    function supportChatValidateSenderByToken($mysqli, $senderType, $senderId, $clientToken, &$meta = null)
    {
        $senderType = supportChatNormalizeSenderType($senderType);
        $senderId = intval($senderId);
        $clientToken = supportChatNormalizeTokenString($clientToken);

        if ($senderId <= 0 || !supportChatIsValidSenderType($senderType)) {
            return false;
        }

        $meta = supportChatGetActorMeta($mysqli, $senderType, $senderId);
        if (!$meta) {
            return false;
        }

        if ($senderType === 'admin') {
            return true;
        }

        $stored = supportChatNormalizeTokenString($meta['fcm_token'] ?? '');
        if ($stored === '' || $clientToken === '') {
            return false;
        }

        return hash_equals($stored, $clientToken);
    }
}

if (!function_exists('supportChatIssueSocketToken')) {
    function supportChatIssueSocketToken($mysqli, $senderType, $senderId, $clientToken = '', $chatId = '', $ttlSeconds = 43200)
    {
        supportChatEnsureTables($mysqli);

        $senderType = supportChatNormalizeSenderType($senderType);
        $senderId = intval($senderId);
        $clientToken = supportChatNormalizeTokenString($clientToken);
        $chatId = trim((string) $chatId);

        if (!supportChatIsValidSenderType($senderType) || $senderId <= 0) {
            return array('ok' => false, 'message' => 'Invalid sender identity');
        }

        if ($senderType !== 'admin') {
            $expectedChat = supportChatBuildChatId($senderType, $senderId);
            if ($chatId === '') {
                $chatId = $expectedChat;
            }
            if ($chatId !== $expectedChat) {
                return array('ok' => false, 'message' => 'Invalid chat_id for sender');
            }

            $meta = null;
            if (!supportChatValidateSenderByToken($mysqli, $senderType, $senderId, $clientToken, $meta)) {
                return array('ok' => false, 'message' => 'Sender token validation failed');
            }
        }

        $ttlSeconds = intval($ttlSeconds);
        if ($ttlSeconds <= 0) {
            $ttlSeconds = 43200;
        }

        $mysqli->query("DELETE FROM chat_socket_tokens WHERE expires_at < NOW()");

        try {
            $token = bin2hex(random_bytes(24));
        } catch (Exception $e) {
            $token = sha1(uniqid((string) mt_rand(), true) . microtime(true));
        }

        $expiresAt = date('Y-m-d H:i:s', time() + $ttlSeconds);

        $stmt = $mysqli->prepare('INSERT INTO chat_socket_tokens (sender_type, sender_id, chat_id, token, expires_at) VALUES (?, ?, ?, ?, ?)');
        if (!$stmt) {
            return array('ok' => false, 'message' => 'Failed to create socket token');
        }

        $stmt->bind_param('sisss', $senderType, $senderId, $chatId, $token, $expiresAt);
        $ok = $stmt->execute();
        $stmt->close();

        if (!$ok) {
            return array('ok' => false, 'message' => 'Failed to persist socket token');
        }

        return array(
            'ok' => true,
            'token' => $token,
            'expires_at' => $expiresAt,
            'chat_id' => $chatId,
            'sender_type' => $senderType,
            'sender_id' => $senderId,
        );
    }
}

if (!function_exists('supportChatVerifySocketToken')) {
    function supportChatVerifySocketToken($mysqli, $senderType, $senderId, $socketToken, $chatId = '')
    {
        supportChatEnsureTables($mysqli);

        $senderType = supportChatNormalizeSenderType($senderType);
        $senderId = intval($senderId);
        $socketToken = trim((string) $socketToken);
        $chatId = trim((string) $chatId);

        if (!supportChatIsValidSenderType($senderType) || $senderId <= 0 || $socketToken === '') {
            return false;
        }

        $stmt = $mysqli->prepare('SELECT id, chat_id, expires_at FROM chat_socket_tokens WHERE token=? AND sender_type=? AND sender_id=? LIMIT 1');
        if (!$stmt) {
            return false;
        }

        $stmt->bind_param('ssi', $socketToken, $senderType, $senderId);
        $stmt->execute();
        $res = $stmt->get_result();
        $row = $res ? $res->fetch_assoc() : null;
        $stmt->close();

        if (!$row) {
            return false;
        }

        if (strtotime((string) $row['expires_at']) < time()) {
            return false;
        }

        $storedChatId = trim((string) ($row['chat_id'] ?? ''));
        if ($chatId !== '' && $storedChatId !== '' && $storedChatId !== $chatId) {
            return false;
        }

        return true;
    }
}

if (!function_exists('supportChatCanJoinChat')) {
    function supportChatCanJoinChat($senderType, $senderId, $chatId)
    {
        $senderType = supportChatNormalizeSenderType($senderType);
        $senderId = intval($senderId);
        $chatId = trim((string) $chatId);

        if ($chatId === '' || $senderId <= 0 || !supportChatIsValidSenderType($senderType)) {
            return false;
        }

        if ($senderType === 'admin') {
            return supportChatParseChatId($chatId) !== null;
        }

        return hash_equals($chatId, supportChatBuildChatId($senderType, $senderId));
    }
}

if (!function_exists('supportChatStoreMessage')) {
    function supportChatStoreMessage($mysqli, $chatId, $senderId, $senderType, $message)
    {
        supportChatEnsureTables($mysqli);

        $chatId = trim((string) $chatId);
        $senderId = intval($senderId);
        $senderType = supportChatNormalizeSenderType($senderType);
        $message = trim((string) $message);

        if ($chatId === '' || $senderId <= 0 || $message === '' || !supportChatIsValidSenderType($senderType)) {
            return array('ok' => false, 'message' => 'Invalid message payload');
        }

        $stmt = $mysqli->prepare('INSERT INTO chat_messages (chat_id, sender_id, sender_type, message, created_at) VALUES (?, ?, ?, ?, NOW())');
        if (!$stmt) {
            return array('ok' => false, 'message' => 'Failed to prepare message insert');
        }

        $stmt->bind_param('siss', $chatId, $senderId, $senderType, $message);
        $ok = $stmt->execute();
        $insertId = $stmt->insert_id;
        $stmt->close();

        if (!$ok) {
            return array('ok' => false, 'message' => 'Failed to store message');
        }

        return array(
            'ok' => true,
            'id' => intval($insertId),
            'created_at' => date('Y-m-d H:i:s'),
        );
    }
}

if (!function_exists('supportChatFetchHistory')) {
    function supportChatFetchHistory($mysqli, $chatId, $limit = 100)
    {
        supportChatEnsureTables($mysqli);

        $chatId = trim((string) $chatId);
        $limit = intval($limit);

        if ($chatId === '') {
            return array();
        }

        if ($limit <= 0 || $limit > 500) {
            $limit = 100;
        }

        $sql = 'SELECT id, chat_id, sender_id, sender_type, message, created_at FROM chat_messages WHERE chat_id=? ORDER BY id DESC LIMIT ' . $limit;
        $stmt = $mysqli->prepare($sql);
        if (!$stmt) {
            return array();
        }

        $stmt->bind_param('s', $chatId);
        $stmt->execute();
        $res = $stmt->get_result();

        $messages = array();
        if ($res) {
            while ($row = $res->fetch_assoc()) {
                $messages[] = array(
                    'id' => intval($row['id']),
                    'chat_id' => (string) $row['chat_id'],
                    'sender_id' => (string) $row['sender_id'],
                    'sender_type' => (string) $row['sender_type'],
                    'message' => (string) $row['message'],
                    'timestamp' => (string) $row['created_at'],
                );
            }
        }

        $stmt->close();

        return array_reverse($messages);
    }
}

if (!function_exists('supportChatResolveAdminIdByUsername')) {
    function supportChatResolveAdminIdByUsername($mysqli, $username)
    {
        $username = trim((string) $username);
        if ($username === '') {
            return 0;
        }

        $stmt = $mysqli->prepare('SELECT id FROM admin WHERE username=? LIMIT 1');
        if (!$stmt) {
            return 0;
        }

        $stmt->bind_param('s', $username);
        $stmt->execute();
        $res = $stmt->get_result();
        $row = $res ? $res->fetch_assoc() : null;
        $stmt->close();

        return $row ? intval($row['id']) : 0;
    }
}

if (!function_exists('supportChatFetchChatListForAdmin')) {
    function supportChatFetchChatListForAdmin($mysqli, $limit = 200)
    {
        supportChatEnsureTables($mysqli);

        $limit = intval($limit);
        if ($limit <= 0 || $limit > 500) {
            $limit = 200;
        }

        $sql = "SELECT c.id, c.chat_id, c.sender_id, c.sender_type, c.message, c.created_at
                FROM chat_messages c
                INNER JOIN (
                    SELECT chat_id, MAX(id) AS max_id
                    FROM chat_messages
                    GROUP BY chat_id
                ) x ON x.max_id = c.id
                ORDER BY c.id DESC
                LIMIT {$limit}";

        $res = $mysqli->query($sql);
        if (!$res) {
            return array();
        }

        $chats = array();
        while ($row = $res->fetch_assoc()) {
            $chatId = (string) ($row['chat_id'] ?? '');
            $parsed = supportChatParseChatId($chatId);
            if (!$parsed) {
                continue;
            }

            $actorType = $parsed['sender_type'];
            $actorId = intval($parsed['sender_id']);
            $actorMeta = supportChatGetActorMeta($mysqli, $actorType, $actorId);

            $unread = 0;
            $stmtUnread = $mysqli->prepare("SELECT COUNT(*) AS cnt
                                           FROM chat_messages
                                           WHERE chat_id=?
                                           AND sender_type <> 'admin'
                                           AND id > COALESCE((SELECT MAX(id) FROM chat_messages WHERE chat_id=? AND sender_type='admin'), 0)");
            if ($stmtUnread) {
                $stmtUnread->bind_param('ss', $chatId, $chatId);
                $stmtUnread->execute();
                $unreadRes = $stmtUnread->get_result();
                $unreadRow = $unreadRes ? $unreadRes->fetch_assoc() : null;
                $unread = intval($unreadRow['cnt'] ?? 0);
                $stmtUnread->close();
            }

            $chats[] = array(
                'chat_id' => $chatId,
                'actor_type' => $actorType,
                'actor_id' => (string) $actorId,
                'actor_name' => (string) ($actorMeta['display_name'] ?? (ucfirst($actorType) . ' #' . $actorId)),
                'actor_mobile' => (string) ($actorMeta['mobile'] ?? ''),
                'last_message' => (string) ($row['message'] ?? ''),
                'last_message_at' => (string) ($row['created_at'] ?? ''),
                'unread_for_admin' => $unread,
            );
        }

        return $chats;
    }
}

if (!function_exists('supportChatSendOfflinePushIfPossible')) {
    function supportChatSendOfflinePushIfPossible($mysqli, $chatId, $senderType, $message)
    {
        $senderType = supportChatNormalizeSenderType($senderType);
        $message = trim((string) $message);

        $parsed = supportChatParseChatId($chatId);
        if (!$parsed) {
            return array('sent' => false, 'reason' => 'invalid_chat_id');
        }

        if ($senderType !== 'admin') {
            // Admin-side push token is not configured by default in this project.
            return array('sent' => false, 'reason' => 'admin_push_not_configured');
        }

        $recipientType = $parsed['sender_type'];
        $recipientId = intval($parsed['sender_id']);
        $recipientMeta = supportChatGetActorMeta($mysqli, $recipientType, $recipientId);
        if (!$recipientMeta) {
            return array('sent' => false, 'reason' => 'recipient_not_found');
        }

        $token = supportChatNormalizeTokenString($recipientMeta['fcm_token'] ?? '');
        if ($token === '') {
            return array('sent' => false, 'reason' => 'recipient_token_missing');
        }

        if (!function_exists('sendFcmToTokenSafe')) {
            require_once dirname(__FILE__) . '/notification_events.php';
        }

        if (!function_exists('sendFcmToTokenSafe')) {
            return array('sent' => false, 'reason' => 'fcm_helper_missing');
        }

        $title = 'New Support Reply';
        $body = $message !== '' ? $message : 'You have a new message from Admin.';

        $payload = array(
            'event' => 'support_chat_message',
            'chat_id' => (string) $chatId,
            'sender_type' => (string) $senderType,
            'sender_id' => '1',
            'target_type' => (string) $recipientType,
            'target_id' => (string) $recipientId,
        );

        $result = sendFcmToTokenSafe($token, $title, $body, $payload);
        if (is_array($result) && !empty($result['sent'])) {
            return $result;
        }

        return array('sent' => false, 'reason' => 'fcm_send_failed', 'response' => $result);
    }
}
