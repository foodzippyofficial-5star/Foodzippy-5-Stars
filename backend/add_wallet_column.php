<?php
/**
 * Add Wallet Column to tbl_customer Table
 * Run this script ONCE to add wallet functionality
 * Date: February 18, 2026
 */

require 'include/restconfig.php';

echo "<h2>Adding Wallet Column to tbl_customer Table</h2>";
echo "<hr>";

// Check if column already exists
$check_sql = "SELECT COLUMN_NAME 
              FROM INFORMATION_SCHEMA.COLUMNS 
              WHERE TABLE_NAME = 'tbl_customer' 
              AND COLUMN_NAME = 'wallet'";

$result = $mysqli->query($check_sql);

if($result && $result->num_rows > 0) {
    echo "<div style='color: orange; padding: 10px; border: 2px solid orange; border-radius: 5px; margin: 10px 0;'>";
    echo "<strong>⚠️ Column Already Exists!</strong><br>";
    echo "The 'wallet' column already exists in 'tbl_customer' table.<br>";
    echo "No action needed.";
    echo "</div>";
} else {
    // Add wallet column
    $add_column_sql = "ALTER TABLE `tbl_customer` 
                       ADD COLUMN `wallet` DECIMAL(10,2) DEFAULT 0.00 NOT NULL 
                       AFTER `address`";
    
    if ($mysqli->query($add_column_sql) === TRUE) {
        echo "<div style='color: green; padding: 10px; border: 2px solid green; border-radius: 5px; margin: 10px 0;'>";
        echo "<strong>✅ SUCCESS!</strong><br>";
        echo "Column 'wallet' added to 'tbl_customer' table successfully!<br><br>";
        echo "<strong>Column Details:</strong><br>";
        echo "• Name: wallet<br>";
        echo "• Type: DECIMAL(10,2)<br>";
        echo "• Default: 0.00<br>";
        echo "• Position: After 'address' column<br>";
        echo "</div>";
        
        // Add index for better performance
        $add_index_sql = "ALTER TABLE `tbl_customer` ADD INDEX `idx_wallet` (`wallet`)";
        if ($mysqli->query($add_index_sql) === TRUE) {
            echo "<div style='color: green; padding: 10px; border: 2px solid green; border-radius: 5px; margin: 10px 0;'>";
            echo "<strong>✅ Index Added!</strong><br>";
            echo "Index 'idx_wallet' created for better performance.";
            echo "</div>";
        }
        
    } else {
        echo "<div style='color: red; padding: 10px; border: 2px solid red; border-radius: 5px; margin: 10px 0;'>";
        echo "<strong>❌ ERROR!</strong><br>";
        echo "Error: " . $mysqli->error;
        echo "</div>";
    }
}

// Display current table structure
echo "<h3>Current tbl_customer Table Structure:</h3>";
echo "<table border='1' cellpadding='10' cellspacing='0' style='border-collapse: collapse; margin: 10px 0;'>";
echo "<tr style='background-color: #f2f2f2;'>
        <th>Column Name</th>
        <th>Data Type</th>
        <th>Default</th>
        <th>Nullable</th>
      </tr>";

$describe_sql = "DESCRIBE tbl_customer";
$describe_result = $mysqli->query($describe_sql);

while($row = $describe_result->fetch_assoc()) {
    $highlight = ($row['Field'] == 'wallet') ? 'style="background-color: #90EE90;"' : '';
    echo "<tr $highlight>";
    echo "<td><strong>" . $row['Field'] . "</strong></td>";
    echo "<td>" . $row['Type'] . "</td>";
    echo "<td>" . ($row['Default'] ?? 'NULL') . "</td>";
    echo "<td>" . $row['Null'] . "</td>";
    echo "</tr>";
}

echo "</table>";

// Count customers
$count_result = $mysqli->query("SELECT COUNT(*) as total FROM tbl_customer");
$count = $count_result->fetch_assoc()['total'];

echo "<div style='background-color: #e3f2fd; padding: 10px; border-radius: 5px; margin: 10px 0;'>";
echo "<strong>ℹ️ Customer Statistics:</strong><br>";
echo "Total customers in database: <strong>" . $count . "</strong><br>";
echo "All customers will have wallet balance = 0.00 initially";
echo "</div>";

echo "<hr>";
echo "<div style='color: red; padding: 10px; border: 2px solid red; border-radius: 5px; margin: 10px 0;'>";
echo "<strong>🔒 IMPORTANT SECURITY:</strong><br>";
echo "Please <strong>DELETE THIS FILE</strong> (add_wallet_column.php) after successful execution!<br>";
echo "Keep the SQL file (add_wallet_to_customer.sql) for documentation purposes.";
echo "</div>";

$mysqli->close();
?>
