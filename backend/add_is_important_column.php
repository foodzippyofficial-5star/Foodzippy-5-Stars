<?php
// Script to add is_important column to rest_details table
require 'include/restconfig.php';

// Add is_important column to rest_details table
$alter_query = "ALTER TABLE `rest_details` ADD `is_important` INT(1) NOT NULL DEFAULT '0' AFTER `is_popular`";

if($mysqli->query($alter_query)) {
    echo "✅ SUCCESS: is_important column added successfully to rest_details table<br>";
} else {
    if($mysqli->errno == 1060) {
        echo "ℹ️  INFO: is_important column already exists in rest_details table<br>";
    } else {
        echo "❌ ERROR: " . $mysqli->error . "<br>";
    }
}

echo "<br>Migration completed!";
?>
