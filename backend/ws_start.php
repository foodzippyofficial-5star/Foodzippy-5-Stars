<?php
ob_implicit_flush(true);
@ob_end_flush();

$pidFile    = __DIR__ . '/ws-server/server.pid';
$logFile    = __DIR__ . '/ws-server/ws.log';
$serverFile = __DIR__ . '/ws-server/server.php';

header('Content-Type: text/plain');

echo "=== WebSocket Server Manager ===\n\n";

// Find PHP binary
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
if (!$phpBin) {
    $found = trim(@shell_exec('which php 2>/dev/null'));
    if ($found) $phpBin = $found;
}
echo "PHP binary: " . ($phpBin ?: 'NOT FOUND') . "\n";

// Check if server is already running
$isRunning = false;
$oldPid    = null;
if (file_exists($pidFile)) {
    $oldPid = trim(file_get_contents($pidFile));
    if ($oldPid && is_numeric($oldPid) && file_exists("/proc/$oldPid")) {
        $isRunning = true;
    }
}

if ($isRunning) {
    if (isset($_GET['restart'])) {
        echo "Stopping old server (PID: $oldPid)...\n";

        // Try posix_kill first, fall back to shell kill
        if (function_exists('posix_kill')) {
            posix_kill((int)$oldPid, 15); // SIGTERM = 15
        } else {
            shell_exec("kill -15 $oldPid 2>/dev/null");
        }

        sleep(2);

        // Force kill if still running
        if (file_exists("/proc/$oldPid")) {
            echo "Force killing (SIGKILL)...\n";
            if (function_exists('posix_kill')) {
                posix_kill((int)$oldPid, 9);
            } else {
                shell_exec("kill -9 $oldPid 2>/dev/null");
            }
            sleep(1);
        }

        @unlink($pidFile);
        echo "Old server stopped.\n\n";
    } else {
        echo "STATUS: ALREADY RUNNING — PID: $oldPid\n";
        echo "\nTo restart: open ws_start.php?restart=1\n\n";
        echo "--- Recent Log ---\n";
        echo file_exists($logFile) ? file_get_contents($logFile) : '(no log)';
        exit;
    }
} else {
    if ($oldPid) {
        echo "Stale PID ($oldPid) found — process is dead. Starting fresh.\n";
        @unlink($pidFile);
    }
}

// Check shell_exec
if (!function_exists('shell_exec')) {
    echo "ERROR: shell_exec is disabled. Contact hosting support.\n";
    exit;
}

if (!$phpBin) {
    echo "ERROR: PHP binary not found. Edit ws_start.php and set \$phpBin manually.\n";
    exit;
}

// Start server
echo "Starting WebSocket server...\n";
$cmd = "nohup {$phpBin} " . escapeshellarg($serverFile) . " >> " . escapeshellarg($logFile) . " 2>&1 & echo \$!";
$pid = trim(shell_exec($cmd));

if ($pid && is_numeric($pid)) {
    file_put_contents($pidFile, $pid);
    echo "SUCCESS — PID: $pid\n";
    echo "Log: ws-server/ws.log\n\n";
    sleep(2);
    echo "--- Log Output ---\n";
    echo file_exists($logFile) ? file_get_contents($logFile) : '(log not yet written)';
} else {
    echo "FAILED — shell_exec returned no PID.\n";
    echo "Command was: $cmd\n";
    echo "Try running directly via SSH:\n";
    echo "  nohup $phpBin $serverFile >> $logFile 2>&1 &\n";
}
