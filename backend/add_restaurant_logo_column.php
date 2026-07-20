<?php
require 'restconfig.php';

// Add rlogo column to rest_details table
$sql = "ALTER TABLE rest_details ADD rlogo TEXT NULL AFTER rimg";

if ($mysqli->query($sql) === TRUE) {
    echo "SUCCESS: Column 'rlogo' added to 'rest_details' table successfully!<br>";
    echo "Table: rest_details<br>";
    echo "Column: rlogo<br>";
    echo "Type: TEXT<br>";
    echo "<br><strong style='color: red;'>IMPORTANT: Please delete this file (add_restaurant_logo_column.php) after successful execution for security reasons.</strong>";
} else {
    if ($mysqli->errno == 1060) {
        echo "Column 'rlogo' already exists in 'rest_details' table.";
    } else {
        echo "Error: " . $mysqli->error;
    }
}

$mysqli->close();
?>
