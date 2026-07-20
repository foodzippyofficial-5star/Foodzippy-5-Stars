<?php
require __DIR__ . '/include/restconfig.php';

$queries = [
    'lats' => "ALTER TABLE tbl_rider ADD COLUMN lats VARCHAR(50) DEFAULT NULL AFTER landmark",
    'longs' => "ALTER TABLE tbl_rider ADD COLUMN longs VARCHAR(50) DEFAULT NULL AFTER lats",
    'current_lats' => "ALTER TABLE tbl_rider ADD COLUMN current_lats VARCHAR(50) DEFAULT NULL AFTER longs",
    'current_longs' => "ALTER TABLE tbl_rider ADD COLUMN current_longs VARCHAR(50) DEFAULT NULL AFTER current_lats",
    'is_online' => "ALTER TABLE tbl_rider ADD COLUMN is_online TINYINT(1) DEFAULT 0 AFTER current_longs",
    'last_location_at' => "ALTER TABLE tbl_rider ADD COLUMN last_location_at DATETIME DEFAULT NULL AFTER is_online",
];

foreach ($queries as $col => $sql) {
    $chk = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE '{$col}'");
    if ($chk && $chk->num_rows > 0) {
        echo "EXISTS: {$col}" . PHP_EOL;
        continue;
    }

    if ($mysqli->query($sql)) {
        echo "ADDED: {$col}" . PHP_EOL;
    } else {
        echo "FAILED: {$col} => {$mysqli->error}" . PHP_EOL;
    }
}
