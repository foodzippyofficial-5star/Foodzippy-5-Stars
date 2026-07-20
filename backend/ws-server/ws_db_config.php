<?php
/**
 * WebSocket Server — Database Configuration
 *
 * SINGLE SOURCE OF TRUTH: this file auto-reads the SAME credentials your
 * main site uses (include/restconfig.php). You do NOT need to maintain
 * credentials here separately — when you update restconfig.php, the
 * WebSocket server picks up the change automatically on the next connection.
 *
 * If restconfig.php cannot be parsed for any reason, the manual fallback
 * values at the bottom are used instead.
 */

$restConfigPath = dirname(__DIR__) . '/include/restconfig.php';

if (is_file($restConfigPath)) {
    $src = file_get_contents($restConfigPath);

    // Match:  new mysqli("host", "user", "pass", "dbname"  [, port])
    if (preg_match(
        '/new\s+mysqli\s*\(\s*([\'"])(.*?)\1\s*,\s*([\'"])(.*?)\3\s*,\s*([\'"])(.*?)\5\s*,\s*([\'"])(.*?)\7\s*(?:,\s*(\d+)\s*)?\)/s',
        $src,
        $m
    )) {
        return [
            'host' => $m[2],
            'user' => $m[4],
            'pass' => $m[6],
            'name' => $m[8],
            'port' => isset($m[9]) && $m[9] !== '' ? (int) $m[9] : 3306,
        ];
    }
}

// ── Manual fallback (used only if restconfig.php cannot be parsed) ──────────
return [
    'host' => 'localhost',
    'port' => 3306,
    'user' => 'zippy_user',
    'pass' => 'Ashish@1011',
    'name' => 'zippy_db',
];
