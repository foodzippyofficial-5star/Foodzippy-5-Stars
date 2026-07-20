<?php
/**
 * Migration Script: Add 4-Image Upload Columns to rest_details
 * This script safely adds rimg1, rimg2, and rimg3 columns to the rest_details table
 */

include 'include/restconfig.php';

echo "<h3>Restaurant 4-Image Upload System - Database Migration</h3>";
echo "<hr>";

$columns_to_add = array(
    'rimg1' => 'TEXT',
    'rimg2' => 'TEXT',
    'rimg3' => 'TEXT'
);

$table = 'rest_details';
$all_success = true;

foreach($columns_to_add as $column_name => $column_type) {
    // Check if column already exists
    $check_query = "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME='".$table."' AND TABLE_SCHEMA=DATABASE() AND COLUMN_NAME='".$column_name."'";
    $result = $mysqli->query($check_query);
    
    if($result->num_rows > 0) {
        echo "<p style='color: green;'><strong>✓ Column '$column_name' already exists</strong></p>";
    } else {
        // Add column
        $add_query = "ALTER TABLE `".$table."` ADD COLUMN `".$column_name."` ".$column_type." AFTER `rimg`";
        if($mysqli->query($add_query)) {
            echo "<p style='color: green;'><strong>✓ Successfully added column '$column_name'</strong></p>";
        } else {
            echo "<p style='color: red;'><strong>✗ Error adding column '$column_name': ".$mysqli->error."</strong></p>";
            $all_success = false;
        }
    }
}

echo "<hr>";
if($all_success) {
    echo "<p style='color: green; font-weight: bold;'>✓ Migration completed successfully!</p>";
    echo "<p>All 4-image columns are now ready to use:</p>";
    echo "<ul>";
    echo "<li>rimg - Main restaurant image (existing)</li>";
    echo "<li>rimg1 - Restaurant image 1 (NEW)</li>";
    echo "<li>rimg2 - Restaurant image 2 (NEW)</li>";
    echo "<li>rimg3 - Restaurant image 3 (NEW)</li>";
    echo "</ul>";
} else {
    echo "<p style='color: red; font-weight: bold;'>✗ Migration completed with errors. Please check above.</p>";
}

echo "<hr>";
echo "<p><a href='list_rest.php'>Go back to Restaurant List</a></p>";
?>
