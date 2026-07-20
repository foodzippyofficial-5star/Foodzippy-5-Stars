<?php

namespace WsServer;

use Ratchet\ConnectionInterface;
use Ratchet\MessageComponentInterface;
use SplObjectStorage;
use Throwable;

class OrderRoomSocketServer implements MessageComponentInterface
{
    /** @var SplObjectStorage<ConnectionInterface, array{order_room:?string,chat_room:?string,client_id:string,is_authenticated:bool,sender_type:string,sender_id:int}> */
    private SplObjectStorage $clients;

    /** @var array<string, SplObjectStorage<ConnectionInterface, null>> */
    private array $rooms = [];

    /** @var array<string, SplObjectStorage<ConnectionInterface, null>> */
    private array $chatRooms = [];

    private string $dbHost = 'localhost';
    private int $dbPort = 3306;
    private string $dbUser = 'root';
    private string $dbPass = '';
    private string $dbName = 'foodzippy__db';

    private bool $chatHelperLoaded = false;

    public function __construct()
    {
        // Long-running socket process should handle DB failures manually instead of throwing hard exceptions.
        mysqli_report(MYSQLI_REPORT_OFF);
        $this->clients = new SplObjectStorage();
        $this->initChatDatabase();
    }

    public function onOpen(ConnectionInterface $conn): void
    {
        $this->clients->attach($conn, [
            'order_room' => null,
            'chat_room' => null,
            'client_id' => (string) $conn->resourceId,
            'is_authenticated' => false,
            'sender_type' => '',
            'sender_id' => 0,
        ]);

        $this->send($conn, [
            'type' => 'connected',
            'status' => 'ok',
            'client_id' => (string) $conn->resourceId,
            'message' => 'Connected to Foodzippy realtime socket',
            'features' => ['order_tracking', 'support_chat'],
            'server_version' => 'v2',
        ]);
    }

    public function onMessage(ConnectionInterface $from, $msg): void
    {
        try {
            $payload = json_decode((string) $msg, true);

            if (!is_array($payload) || empty($payload['type'])) {
                $this->sendError($from, 'Invalid JSON payload or missing type');
                return;
            }

            $type = (string) $payload['type'];

            if ($type === 'join') {
                $this->handleJoin($from, $payload);
                return;
            }

            if ($type === 'location_update') {
                $this->handleLocationUpdate($from, $payload);
                return;
            }

            if ($type === 'auth') {
                $this->handleAuth($from, $payload);
                return;
            }

            if ($type === 'chat_join') {
                $this->handleChatJoin($from, $payload);
                return;
            }

            if ($type === 'chat') {
                $this->handleChatMessage($from, $payload);
                return;
            }

            if ($type === 'ping') {
                $this->send($from, ['type' => 'pong']);
                return;
            }

            $this->sendError($from, 'Unknown message type');
        } catch (Throwable $e) {
            if ($this->isDbGoneAwayError($e)) {
                $this->sendDbError($from);
                return;
            }

            $this->sendError($from, 'Server error: ' . $e->getMessage());
        }
    }

    public function onClose(ConnectionInterface $conn): void
    {
        $this->leaveCurrentRoom($conn);
        $this->leaveCurrentChatRoom($conn);

        if ($this->clients->contains($conn)) {
            $this->clients->detach($conn);
        }
    }

    public function onError(ConnectionInterface $conn, \Exception $e): void
    {
        if ($this->isDbGoneAwayError($e)) {
            $this->sendDbError($conn);
            return;
        }

        $this->send($conn, [
            'type' => 'error',
            'status' => 'error',
            'message' => 'Server error: ' . $e->getMessage(),
        ]);

        $conn->close();
    }

    private function handleJoin(ConnectionInterface $conn, array $payload): void
    {
        if (empty($payload['order_id'])) {
            $this->sendError($conn, 'order_id is required for join');
            return;
        }

        $orderId = (string) $payload['order_id'];
        $clientId = isset($payload['client_id']) ? (string) $payload['client_id'] : (string) $conn->resourceId;

        $this->leaveCurrentRoom($conn);

        if (!isset($this->rooms[$orderId])) {
            $this->rooms[$orderId] = new SplObjectStorage();
        }

        $this->rooms[$orderId]->attach($conn);
        $meta = $this->clients->contains($conn) ? $this->clients[$conn] : [];
        $this->clients[$conn] = [
            'order_room' => $orderId,
            'chat_room' => (string) ($meta['chat_room'] ?? ''),
            'client_id' => $clientId,
            'is_authenticated' => (bool) ($meta['is_authenticated'] ?? false),
            'sender_type' => (string) ($meta['sender_type'] ?? ''),
            'sender_id' => (int) ($meta['sender_id'] ?? 0),
        ];

        $this->send($conn, [
            'type' => 'joined',
            'status' => 'ok',
            'order_id' => $orderId,
            'client_id' => $clientId,
            'message' => 'Joined order room successfully',
        ]);
    }

    private function handleLocationUpdate(ConnectionInterface $conn, array $payload): void
    {
        if (empty($payload['order_id']) || !isset($payload['lat']) || !isset($payload['lng'])) {
            $this->sendError($conn, 'order_id, lat and lng are required for location_update');
            return;
        }

        $meta = $this->clients->contains($conn) ? $this->clients[$conn] : ['order_room' => null, 'client_id' => (string) $conn->resourceId];
        $orderId = (string) $payload['order_id'];
        $currentRoom = isset($meta['order_room']) ? (string) $meta['order_room'] : '';

        if ($currentRoom !== $orderId) {
            $this->sendError($conn, 'Join the same order room before sending location updates');
            return;
        }

        if (!isset($this->rooms[$orderId])) {
            $this->sendError($conn, 'Order room does not exist');
            return;
        }

        $broadcastPayload = [
            'type' => 'location_update',
            'status' => 'ok',
            'order_id' => $orderId,
            'client_id' => (string) ($meta['client_id'] ?? $conn->resourceId),
            'lat' => (float) $payload['lat'],
            'lng' => (float) $payload['lng'],
            'timestamp' => date('c'),
        ];

        $this->broadcastToRoom($orderId, $broadcastPayload);
    }

    private function leaveCurrentRoom(ConnectionInterface $conn): void
    {
        if (!$this->clients->contains($conn)) {
            return;
        }

        $meta = $this->clients[$conn];
        $roomId = isset($meta['order_room']) ? (string) $meta['order_room'] : '';

        if ($roomId === '' || !isset($this->rooms[$roomId])) {
            return;
        }

        if ($this->rooms[$roomId]->contains($conn)) {
            $this->rooms[$roomId]->detach($conn);
        }

        if (count($this->rooms[$roomId]) === 0) {
            unset($this->rooms[$roomId]);
        }

        $this->clients[$conn] = [
            'order_room' => null,
            'chat_room' => (string) ($meta['chat_room'] ?? ''),
            'client_id' => (string) ($meta['client_id'] ?? $conn->resourceId),
            'is_authenticated' => (bool) ($meta['is_authenticated'] ?? false),
            'sender_type' => (string) ($meta['sender_type'] ?? ''),
            'sender_id' => (int) ($meta['sender_id'] ?? 0),
        ];
    }

    private function initChatDatabase(): void
    {
        $this->dbHost = (string) (getenv('CHAT_DB_HOST') ?: 'localhost');
        $this->dbPort = (int) (getenv('CHAT_DB_PORT') ?: 3306);
        $this->dbUser = (string) (getenv('CHAT_DB_USER') ?: 'root');
        $this->dbPass = (string) (getenv('CHAT_DB_PASS') ?: '');
        $this->dbName = (string) (getenv('CHAT_DB_NAME') ?: 'foodzippy__db');

        $this->loadChatHelper();

        // Best-effort schema bootstrap at server startup.
        $db = $this->createFreshDbConnection();
        if ($db && function_exists('supportChatEnsureTables')) {
            try {
                supportChatEnsureTables($db);
            } catch (Throwable $e) {
                // Ignore bootstrap failure here; runtime calls will report DB errors to client.
            }
            $db->close();
        }
    }

    private function loadChatHelper(): void
    {
        if ($this->chatHelperLoaded) {
            return;
        }

        $helperPath = dirname(__DIR__, 2) . '/include/support_chat_helper.php';
        if (file_exists($helperPath)) {
            require_once $helperPath;
            $this->chatHelperLoaded = true;
        }
    }

    private function readDbConfig(): array
    {
        // Re-read config file every time so credential updates take effect without restarting the server.
        $configFile = dirname(__DIR__) . '/ws_db_config.php';
        if (file_exists($configFile)) {
            $cfg = require $configFile;
            if (is_array($cfg)) {
                return [
                    'host' => (string) ($cfg['host'] ?? $this->dbHost),
                    'port' => (int)   ($cfg['port'] ?? $this->dbPort),
                    'user' => (string) ($cfg['user'] ?? $this->dbUser),
                    'pass' => (string) ($cfg['pass'] ?? $this->dbPass),
                    'name' => (string) ($cfg['name'] ?? $this->dbName),
                ];
            }
        }
        return [
            'host' => $this->dbHost,
            'port' => $this->dbPort,
            'user' => $this->dbUser,
            'pass' => $this->dbPass,
            'name' => $this->dbName,
        ];
    }

    private function createFreshDbConnection(): ?\mysqli
    {
        $cfg = $this->readDbConfig();

        try {
            $db = @new \mysqli($cfg['host'], $cfg['user'], $cfg['pass'], $cfg['name'], $cfg['port']);
        } catch (Throwable $e) {
            return null;
        }

        if (!$db || $db->connect_errno) {
            return null;
        }

        $db->set_charset('utf8mb4');

        // Guard for long-running scenarios in case a connection object is reused accidentally.
        if (!$db->ping()) {
            $db->close();
            return null;
        }

        return $db;
    }

    private function isDbGoneAwayError(Throwable $e): bool
    {
        $msg = strtolower($e->getMessage());
        return (strpos($msg, 'server has gone away') !== false || strpos($msg, 'lost connection') !== false);
    }

    private function handleAuth(ConnectionInterface $conn, array $payload): void
    {
        if (!function_exists('supportChatVerifySocketToken')) {
            $this->sendError($conn, 'Chat authentication service unavailable');
            return;
        }

        $db = $this->createFreshDbConnection();
        if (!$db) {
            $this->sendDbError($conn);
            return;
        }

        $senderType = supportChatNormalizeSenderType((string) ($payload['sender_type'] ?? ''));
        $senderId = intval($payload['sender_id'] ?? 0);
        $socketToken = trim((string) ($payload['token'] ?? ''));
        $chatId = trim((string) ($payload['chat_id'] ?? ''));

        if (!supportChatIsValidSenderType($senderType) || $senderId <= 0 || $socketToken === '') {
            $db->close();
            $this->sendError($conn, 'sender_type, sender_id and token are required for auth');
            return;
        }

        try {
            if (!supportChatVerifySocketToken($db, $senderType, $senderId, $socketToken, $chatId)) {
                $this->sendError($conn, 'Invalid or expired socket token');
                return;
            }
        } catch (Throwable $e) {
            if ($this->isDbGoneAwayError($e)) {
                $this->sendDbError($conn);
            } else {
                $this->sendError($conn, 'Server error: ' . $e->getMessage());
            }
            return;
        } finally {
            $db->close();
        }

        $meta = $this->clients->contains($conn) ? $this->clients[$conn] : [];
        $this->clients[$conn] = [
            'order_room' => (string) ($meta['order_room'] ?? ''),
            'chat_room' => (string) ($meta['chat_room'] ?? ''),
            'client_id' => (string) ($meta['client_id'] ?? $conn->resourceId),
            'is_authenticated' => true,
            'sender_type' => $senderType,
            'sender_id' => $senderId,
        ];

        $this->send($conn, [
            'type' => 'auth_ok',
            'status' => 'ok',
            'sender_type' => $senderType,
            'sender_id' => (string) $senderId,
            'message' => 'Authentication successful',
        ]);
    }

    private function handleChatJoin(ConnectionInterface $conn, array $payload): void
    {
        if (!function_exists('supportChatCanJoinChat')) {
            $this->sendError($conn, 'Chat service unavailable');
            return;
        }

        $meta = $this->clients->contains($conn) ? $this->clients[$conn] : [];
        if (empty($meta['is_authenticated'])) {
            $this->sendError($conn, 'Authenticate first using type=auth');
            return;
        }

        $chatId = trim((string) ($payload['chat_id'] ?? ''));
        if ($chatId === '') {
            $this->sendError($conn, 'chat_id is required for chat_join');
            return;
        }

        $senderType = (string) ($meta['sender_type'] ?? '');
        $senderId = (int) ($meta['sender_id'] ?? 0);

        if (!supportChatCanJoinChat($senderType, $senderId, $chatId)) {
            $this->sendError($conn, 'Unauthorized chat room for sender');
            return;
        }

        $this->leaveCurrentChatRoom($conn);

        if (!isset($this->chatRooms[$chatId])) {
            $this->chatRooms[$chatId] = new SplObjectStorage();
        }
        $this->chatRooms[$chatId]->attach($conn);

        $this->clients[$conn] = [
            'order_room' => (string) ($meta['order_room'] ?? ''),
            'chat_room' => $chatId,
            'client_id' => (string) ($meta['client_id'] ?? $conn->resourceId),
            'is_authenticated' => true,
            'sender_type' => $senderType,
            'sender_id' => $senderId,
        ];

        $this->send($conn, [
            'type' => 'chat_joined',
            'status' => 'ok',
            'chat_id' => $chatId,
            'message' => 'Joined chat room successfully',
        ]);
    }

    private function handleChatMessage(ConnectionInterface $conn, array $payload): void
    {
        if (!function_exists('supportChatStoreMessage')) {
            $this->sendError($conn, 'Chat persistence service unavailable');
            return;
        }

        $db = $this->createFreshDbConnection();
        if (!$db) {
            $this->sendDbError($conn);
            return;
        }

        $meta = $this->clients->contains($conn) ? $this->clients[$conn] : [];
        if (empty($meta['is_authenticated'])) {
            $db->close();
            $this->sendError($conn, 'Authenticate first using type=auth');
            return;
        }

        $chatId = trim((string) ($payload['chat_id'] ?? ''));
        $message = trim((string) ($payload['message'] ?? ''));
        $senderType = (string) ($meta['sender_type'] ?? '');
        $senderId = (int) ($meta['sender_id'] ?? 0);

        if ($chatId === '' || $message === '') {
            $db->close();
            $this->sendError($conn, 'chat_id and message are required for chat');
            return;
        }

        if (!supportChatCanJoinChat($senderType, $senderId, $chatId)) {
            $db->close();
            $this->sendError($conn, 'Unauthorized chat message');
            return;
        }

        $declaredType = supportChatNormalizeSenderType((string) ($payload['sender_type'] ?? $senderType));
        $declaredId = intval($payload['sender_id'] ?? $senderId);
        if ($declaredType !== $senderType || $declaredId !== $senderId) {
            $db->close();
            $this->sendError($conn, 'Sender identity mismatch');
            return;
        }

        if ((string) ($meta['chat_room'] ?? '') !== $chatId) {
            $this->handleChatJoin($conn, ['chat_id' => $chatId]);
        }

        try {
            $store = supportChatStoreMessage($db, $chatId, $senderId, $senderType, $message);
        } catch (Throwable $e) {
            if ($this->isDbGoneAwayError($e)) {
                $this->sendDbError($conn);
            } else {
                $this->sendError($conn, 'Server error: ' . $e->getMessage());
            }
            $db->close();
            return;
        }

        if (empty($store['ok'])) {
            $db->close();
            $this->sendError($conn, (string) ($store['message'] ?? 'Failed to store chat message'));
            return;
        }

        $timestamp = (string) ($store['created_at'] ?? date('Y-m-d H:i:s'));
        $broadcastPayload = [
            'type' => 'chat',
            'chat_id' => $chatId,
            'sender_id' => (string) $senderId,
            'sender_type' => $senderType,
            'message' => $message,
            'timestamp' => $timestamp,
            'id' => (int) ($store['id'] ?? 0),
        ];

        $this->broadcastToChatRoom($chatId, $broadcastPayload);

        $recipientOnline = $this->isChatRecipientOnline($chatId, $senderType);
        if (!$recipientOnline && function_exists('supportChatSendOfflinePushIfPossible')) {
            try {
                supportChatSendOfflinePushIfPossible($db, $chatId, $senderType, $message);
            } catch (Throwable $e) {
                // Push failure should not break chat delivery.
            }
        }

        $db->close();
    }

    private function leaveCurrentChatRoom(ConnectionInterface $conn): void
    {
        if (!$this->clients->contains($conn)) {
            return;
        }

        $meta = $this->clients[$conn];
        $chatRoomId = isset($meta['chat_room']) ? (string) $meta['chat_room'] : '';

        if ($chatRoomId !== '' && isset($this->chatRooms[$chatRoomId]) && $this->chatRooms[$chatRoomId]->contains($conn)) {
            $this->chatRooms[$chatRoomId]->detach($conn);
            if (count($this->chatRooms[$chatRoomId]) === 0) {
                unset($this->chatRooms[$chatRoomId]);
            }
        }

        $this->clients[$conn] = [
            'order_room' => (string) ($meta['order_room'] ?? ''),
            'chat_room' => null,
            'client_id' => (string) ($meta['client_id'] ?? $conn->resourceId),
            'is_authenticated' => (bool) ($meta['is_authenticated'] ?? false),
            'sender_type' => (string) ($meta['sender_type'] ?? ''),
            'sender_id' => (int) ($meta['sender_id'] ?? 0),
        ];
    }

    private function broadcastToChatRoom(string $chatId, array $payload): void
    {
        $alreadySent = new \SplObjectStorage();

        // Send to everyone in the specific chat room
        if (isset($this->chatRooms[$chatId])) {
            foreach ($this->chatRooms[$chatId] as $client) {
                try {
                    $this->send($client, $payload);
                    $alreadySent->attach($client);
                } catch (Throwable $e) {
                    // Skip dead socket and continue.
                }
            }
        }

        // Also deliver to all authenticated admins not already in this room
        // so admins receive every user message in real time regardless of which chat they have open
        foreach ($this->clients as $client) {
            if ($alreadySent->contains($client)) {
                continue;
            }
            $meta = $this->clients[$client];
            if (!empty($meta['is_authenticated']) && ($meta['sender_type'] ?? '') === 'admin') {
                try {
                    $this->send($client, $payload);
                } catch (Throwable $e) {
                    // Skip dead admin socket.
                }
            }
        }
    }

    private function isChatRecipientOnline(string $chatId, string $senderType): bool
    {
        if (!isset($this->chatRooms[$chatId])) {
            return false;
        }

        $senderType = function_exists('supportChatNormalizeSenderType')
            ? supportChatNormalizeSenderType($senderType)
            : strtolower($senderType);

        $targetType = $senderType === 'admin' ? '' : 'admin';
        $targetId = 0;

        if ($senderType === 'admin' && function_exists('supportChatParseChatId')) {
            $parsed = supportChatParseChatId($chatId);
            if (!$parsed) {
                return false;
            }
            $targetType = (string) ($parsed['sender_type'] ?? '');
            $targetId = (int) ($parsed['sender_id'] ?? 0);
        }

        foreach ($this->chatRooms[$chatId] as $client) {
            if (!$this->clients->contains($client)) {
                continue;
            }

            $meta = $this->clients[$client];
            if (empty($meta['is_authenticated'])) {
                continue;
            }

            $clientType = (string) ($meta['sender_type'] ?? '');
            $clientId = (int) ($meta['sender_id'] ?? 0);

            if ($targetType === 'admin') {
                if ($clientType === 'admin') {
                    return true;
                }
                continue;
            }

            if ($clientType === $targetType && $targetId > 0 && $clientId === $targetId) {
                return true;
            }
        }

        return false;
    }

    private function broadcastToRoom(string $orderId, array $payload): void
    {
        if (!isset($this->rooms[$orderId])) {
            return;
        }

        foreach ($this->rooms[$orderId] as $client) {
            try {
                $this->send($client, $payload);
            } catch (Throwable $e) {
                // Skip dead client and continue broadcasting to other room members.
            }
        }
    }

    private function send(ConnectionInterface $conn, array $payload): void
    {
        $conn->send(json_encode($payload, JSON_UNESCAPED_SLASHES));
    }

    private function sendError(ConnectionInterface $conn, string $message): void
    {
        $this->send($conn, [
            'type' => 'error',
            'status' => 'error',
            'message' => $message,
        ]);
    }

    private function sendDbError(ConnectionInterface $conn): void
    {
        $this->send($conn, [
            'type' => 'error',
            'message' => 'Database connection failed',
        ]);
    }
}
