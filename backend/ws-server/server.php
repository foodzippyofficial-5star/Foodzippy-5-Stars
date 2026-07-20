<?php

require __DIR__ . '/vendor/autoload.php';

use Ratchet\Http\HttpServer;
use Ratchet\Server\IoServer;
use Ratchet\WebSocket\WsServer;
use WsServer\OrderRoomSocketServer;

// Load DB config from ws_db_config.php and set as env vars
$dbConfigFile = __DIR__ . '/ws_db_config.php';
if (file_exists($dbConfigFile)) {
    $dbCfg = require $dbConfigFile;
    if (is_array($dbCfg)) {
        putenv('CHAT_DB_HOST=' . ($dbCfg['host'] ?? 'localhost'));
        putenv('CHAT_DB_PORT=' . ($dbCfg['port'] ?? 3306));
        putenv('CHAT_DB_USER=' . ($dbCfg['user'] ?? 'root'));
        putenv('CHAT_DB_PASS=' . ($dbCfg['pass'] ?? ''));
        putenv('CHAT_DB_NAME=' . ($dbCfg['name'] ?? 'foodzippy__db'));
    }
}

$host = getenv('WS_HOST') ?: '0.0.0.0';
$port = (int) (getenv('WS_PORT') ?: 8081);

$socketServer = new OrderRoomSocketServer();

$server = IoServer::factory(
    new HttpServer(
        new WsServer($socketServer)
    ),
    $port,
    $host
);

echo 'WebSocket server started on ws://' . $host . ':' . $port . PHP_EOL;

$server->run();
