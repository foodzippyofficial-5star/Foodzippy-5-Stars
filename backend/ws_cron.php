<?php
/**
 * WebSocket Keep-Alive Cron Script
 *
 * Add this in cPanel → Cron Jobs → Every minute:
 *   * * * * * php /home/YOUR_CPANEL_USER/public_html/ws_cron.php >> /dev/null 2>&1
 *
 * Replace YOUR_CPANEL_USER with your actual cPanel username.
 */

$pidFile    = __DIR__ . '/ws-server/server.pid';
$logFile    = __DIR__ . '/ws-server/ws.log';
$serverFile = __DIR__ . '/ws-server/server.php';

function wsIsRunning($pidFile) {
    if (!file_exists($pidFile)) return false;
    $pid = trim(file_get_contents($pidFile));
    if (!$pid || !is_numeric($pid)) return false;
    return file_exists("/proc/$pid");
}

function wsLog($logFile, $msg) {
    file_put_contents($logFile, date('[Y-m-d H:i:s]') . ' ' . $msg . "\n", FILE_APPEND);
}

// Already running — nothing to do
if (wsIsRunning($pidFile)) {
    exit;
}

// Stale PID file — clean up
if (file_exists($pidFile)) {
    unlink($pidFile);
    wsLog($logFile, 'Stale PID file removed. Restarting server...');
}

// Find the PHP binary (cPanel servers vary)
$phpBinaries = [
    '/usr/local/bin/php',
    '/usr/bin/php',
    '/opt/cpanel/ea-php81/root/usr/bin/php',
    '/opt/cpanel/ea-php80/root/usr/bin/php',
    '/opt/cpanel/ea-php74/root/usr/bin/php',
];
$phpBin = null;
foreach ($phpBinaries as $bin) {
    if (file_exists($bin) && is_executable($bin)) {
        $phpBin = $bin;
        break;
    }
}
// Fallback: let the shell find it
if (!$phpBin) {
    $phpBin = trim(shell_exec('which php 2>/dev/null'));
}
if (!$phpBin) {
    wsLog($logFile, 'ERROR: PHP binary not found. Set path manually in ws_cron.php.');
    exit;
}

// Start the server
$cmd = "nohup {$phpBin} " . escapeshellarg($serverFile) . " >> " . escapeshellarg($logFile) . " 2>&1 & echo \$!";
$pid = trim(shell_exec($cmd));

if ($pid && is_numeric($pid)) {
    file_put_contents($pidFile, $pid);
    wsLog($logFile, "Server started. PID: $pid | PHP: $phpBin");
} else {
    wsLog($logFile, 'ERROR: Failed to start server. shell_exec may be disabled.');
}
