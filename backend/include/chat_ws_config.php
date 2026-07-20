<?php
if (!defined('WS_URL')) {
    $wsHost = $_SERVER['SERVER_NAME'] ?? $_SERVER['HTTP_HOST'] ?? 'localhost';
    $wsHost = strtolower(explode(':', $wsHost)[0]);
    $isLocal = in_array($wsHost, ['localhost', '127.0.0.1', '::1'], true);

    define('WS_URL', $isLocal
        ? 'ws://localhost:8081'                       // local XAMPP
        : 'wss://zippy.truebasket.in/chat-ws'         // live server via Apache proxy
    );
}

if (!defined('CHAT_WS_PUBLIC_URL_DEFAULT')) {
    define('CHAT_WS_PUBLIC_URL_DEFAULT', WS_URL);
}
