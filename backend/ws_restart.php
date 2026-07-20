<?php
// Simple security key — change this if needed
define('RESTART_KEY', 'foodzippy_ws_2026');

if (!isset($_GET['key']) || $_GET['key'] !== RESTART_KEY) {
    http_response_code(403);
    die(json_encode(['status' => 'error', 'message' => 'Unauthorized']));
}

header('Content-Type: application/json');

$serverScript = __DIR__ . '/ws-server/server.php';
$logFile      = __DIR__ . '/ws-server/ws.log';
$pidFile      = __DIR__ . '/ws-server/server.pid';

$results = [];

// ── Step 1: Kill existing process ─────────────────────────────────────
if (file_exists($pidFile)) {
    $oldPid = (int) trim(file_get_contents($pidFile));
    if ($oldPid > 0) {
        exec("kill -9 $oldPid 2>&1", $killOut, $killCode);
        $results['kill_pid'] = $oldPid;
        $results['kill_output'] = implode("\n", $killOut);
    }
    @unlink($pidFile);
    $results['pid_file_removed'] = true;
}

// Also kill by process name in case PID file is stale
exec("pkill -f 'php.*server\\.php' 2>&1", $pkillOut, $pkillCode);
$results['pkill_output'] = implode("\n", $pkillOut);

sleep(2);

// ── Step 2: Start new server ──────────────────────────────────────────
$phpBin = PHP_BINARY ?: '/usr/local/bin/php';
$cmd    = "$phpBin $serverScript >> $logFile 2>&1 & echo $!";
$newPid = (int) shell_exec($cmd);

if ($newPid > 0) {
    file_put_contents($pidFile, $newPid);
    $results['new_pid']  = $newPid;
    $results['status']   = 'restarted';
    $results['message']  = 'WebSocket server restarted successfully';
} else {
    $results['status']  = 'error';
    $results['message'] = 'Failed to start server — check if exec/shell_exec is enabled on this host';
}

// ── Step 3: Show last 10 lines of log ────────────────────────────────
$logLines = [];
if (file_exists($logFile)) {
    $lines    = file($logFile);
    $logLines = array_slice($lines, -10);
}
$results['log_tail'] = $logLines;
$results['timestamp'] = date('Y-m-d H:i:s');

echo json_encode($results, JSON_PRETTY_PRINT);
