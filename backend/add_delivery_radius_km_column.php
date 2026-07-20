<?php
require dirname(__FILE__) . '/include/restconfig.php';

header('Content-Type: text/plain');

$check = $mysqli->query("SHOW COLUMNS FROM rest_details LIKE 'delivery_radius_km'");
if(!$check) {
    echo "Failed to check column: " . $mysqli->error . PHP_EOL;
    exit;
}

if($check->num_rows == 0) {
    $alter = $mysqli->query("ALTER TABLE rest_details ADD COLUMN delivery_radius_km DECIMAL(10,2) NULL DEFAULT NULL AFTER dradius");
    if(!$alter) {
        echo "Failed to add column delivery_radius_km: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Column delivery_radius_km added successfully." . PHP_EOL;
} else {
    echo "Column delivery_radius_km already exists." . PHP_EOL;
}

$backfill = $mysqli->query("UPDATE rest_details SET delivery_radius_km = dradius WHERE (delivery_radius_km IS NULL OR delivery_radius_km = 0) AND dradius IS NOT NULL AND dradius != ''");
if(!$backfill) {
    echo "Backfill failed: " . $mysqli->error . PHP_EOL;
    exit;
}

echo "Backfill complete. Rows affected: " . $mysqli->affected_rows . PHP_EOL;
