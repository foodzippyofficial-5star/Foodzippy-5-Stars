<?php
/**
 * CHECK DATABASE STRUCTURE - NO CHANGES MADE
 * Access: http://localhost/web.foodzippy.co/check_subscription_table.php
 * This just displays current table structure without modifying anything
 */

require 'db.php';

header('Content-Type: text/html; charset=utf-8');
?>
<!DOCTYPE html>
<html>
<head>
    <title>Check Subscription Products Table</title>
    <style>
        body { font-family: Arial, sans-serif; padding: 20px; background: #f5f5f5; }
        .container { max-width: 1200px; margin: 0 auto; background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }
        h1 { color: #333; }
        table { width: 100%; border-collapse: collapse; margin: 20px 0; }
        th, td { padding: 10px; text-align: left; border: 1px solid #ddd; }
        th { background: #f5f5f5; font-weight: bold; }
        .found { background: #e8f5e9; color: green; }
        .missing { background: #ffebee; color: red; }
        .success { color: green; padding: 10px; background: #e8f5e9; margin: 10px 0; }
        .error { color: red; padding: 10px; background: #ffebee; margin: 10px 0; }
        .info { color: blue; padding: 10px; background: #e3f2fd; margin: 10px 0; }
        .btn { padding: 12px 24px; background: #4CAF50; color: white; border: none; border-radius: 4px; cursor: pointer; text-decoration: none; display: inline-block; font-size: 16px; margin: 5px; }
        .btn-danger { background: #f44336; }
        .btn-primary { background: #2196F3; }
    </style>
</head>
<body>
    <div class="container">
        <h1>🔍 Database Table Structure Check</h1>
        <p><strong>Note:</strong> This page only displays information. It does NOT modify your database.</p>
        
        <?php
        // Check if table exists
        $table_check = $mysqli->query("SHOW TABLES LIKE 'subscription_products'");
        
        if(!$table_check || $table_check->num_rows == 0) {
            echo "<div class='error'><strong>❌ ERROR:</strong> Table 'subscription_products' does not exist in your database!</div>";
            echo "<p>Database: <strong>" . $mysqli->get_server_info() . "</strong></p>";
            exit;
        }
        
        echo "<div class='success'>✅ Table 'subscription_products' exists</div>";
        
        // Required columns for km-based earning
        $required_columns = [
            'rider_to_rest_distance_km' => 'DECIMAL(10,3)',
            'rest_to_user_distance_km' => 'DECIMAL(10,3)',
            'total_delivery_distance_km' => 'DECIMAL(10,3)',
            'rider_to_rest_duration_sec' => 'INT(11)',
            'rest_to_user_duration_sec' => 'INT(11)',
            'total_delivery_duration_sec' => 'INT(11)',
            'rider_per_km_rate' => 'DECIMAL(10,2)',
            'rider_base_fare' => 'DECIMAL(10,2)',
            'rider_distance_earning' => 'DECIMAL(10,2)',
            'earning_calculation_method' => 'VARCHAR(50)',
            'calculated_at' => 'DATETIME'
        ];
        
        // Get all columns from table
        $current_columns = [];
        $result = $mysqli->query("DESCRIBE subscription_products");
        if($result) {
            while($row = $result->fetch_assoc()) {
                $current_columns[$row['Field']] = [
                    'type' => $row['Type'],
                    'null' => $row['Null'],
                    'key' => $row['Key'],
                    'default' => $row['Default'],
                    'extra' => $row['Extra']
                ];
            }
        }
        
        echo "<h2>📋 Required Columns for KM-Based Earning:</h2>";
        echo "<table>";
        echo "<tr><th>Column Name</th><th>Expected Type</th><th>Status</th><th>Current Type</th><th>Default</th></tr>";
        
        $found_count = 0;
        $missing_count = 0;
        
        foreach($required_columns as $col_name => $expected_type) {
            echo "<tr>";
            echo "<td><strong>{$col_name}</strong></td>";
            echo "<td>{$expected_type}</td>";
            
            if(array_key_exists($col_name, $current_columns)) {
                echo "<td class='found'>✅ EXISTS</td>";
                echo "<td>{$current_columns[$col_name]['type']}</td>";
                echo "<td>" . ($current_columns[$col_name]['default'] ?? 'NULL') . "</td>";
                $found_count++;
            } else {
                echo "<td class='missing'>❌ MISSING</td>";
                echo "<td colspan='2'>Not found in table</td>";
                $missing_count++;
            }
            echo "</tr>";
        }
        
        echo "</table>";
        
        // Summary
        echo "<h2>📊 Summary:</h2>";
        echo "<div class='info'>";
        echo "<strong>Total required columns:</strong> " . count($required_columns) . "<br>";
        echo "<strong>✅ Found:</strong> {$found_count}<br>";
        echo "<strong>❌ Missing:</strong> {$missing_count}<br>";
        echo "</div>";
        
        if($missing_count > 0) {
            echo "<div class='error'>";
            echo "<h3>⚠ Columns are Missing!</h3>";
            echo "<p><strong>The subscription km-based earning system will NOT work until you add these columns.</strong></p>";
            echo "<p><strong>Action Required:</strong> Run the migration to add missing columns.</p>";
            echo "</div>";
            
            echo "<p>";
            echo "<a href='run_migration_now.php' class='btn'>🚀 RUN MIGRATION NOW</a>";
            echo "<a href='run_subscription_earning_migration.php' class='btn btn-primary'>Visual Migration Tool</a>";
            echo "</p>";
        } else {
            echo "<div class='success'>";
            echo "<h3>✅ All Required Columns Exist!</h3>";
            echo "<p>The subscription km-based earning system is ready to use.</p>";
            echo "</div>";
            
            echo "<p>";
            echo "<a href='test_subscription_earning_calculation.php' class='btn'>Test Earning Calculation</a>";
            echo "<a href='dboy_earning_report.php' class='btn btn-primary'>View Earning Report</a>";
            echo "</p>";
        }
        
        // Show full table structure
        echo "<h2>📄 Complete Table Structure (subscription_products):</h2>";
        echo "<table>";
        echo "<tr><th>Column Name</th><th>Type</th><th>Null</th><th>Key</th><th>Default</th><th>Extra</th></tr>";
        
        foreach($current_columns as $col_name => $col_info) {
            $is_required = array_key_exists($col_name, $required_columns);
            $row_class = $is_required ? " class='found'" : "";
            
            echo "<tr{$row_class}>";
            echo "<td><strong>{$col_name}</strong></td>";
            echo "<td>{$col_info['type']}</td>";
            echo "<td>{$col_info['null']}</td>";
            echo "<td>{$col_info['key']}</td>";
            echo "<td>" . ($col_info['default'] ?? 'NULL') . "</td>";
            echo "<td>{$col_info['extra']}</td>";
            echo "</tr>";
        }
        
        echo "</table>";
        echo "<p><small><strong>Total columns in table:</strong> " . count($current_columns) . "</small></p>";
        
        // Check index
        echo "<h2>🔍 Performance Indexes:</h2>";
        $indexes = $mysqli->query("SHOW INDEX FROM subscription_products");
        if($indexes) {
            echo "<table>";
            echo "<tr><th>Key Name</th><th>Column Name</th><th>Index Type</th></tr>";
            $idx_rider_earning_exists = false;
            while($idx = $indexes->fetch_assoc()) {
                echo "<tr>";
                echo "<td>{$idx['Key_name']}</td>";
                echo "<td>{$idx['Column_name']}</td>";
                echo "<td>{$idx['Index_type']}</td>";
                echo "</tr>";
                
                if($idx['Key_name'] == 'idx_rider_earning') {
                    $idx_rider_earning_exists = true;
                }
            }
            echo "</table>";
            
            if($idx_rider_earning_exists) {
                echo "<div class='success'>✅ Performance index 'idx_rider_earning' exists</div>";
            } else {
                echo "<div class='info'>⚠ Performance index 'idx_rider_earning' not found (will be created during migration)</div>";
            }
        }
        
        // Show database info
        echo "<h2>ℹ️ Database Information:</h2>";
        echo "<div class='info'>";
        echo "<strong>MySQL Version:</strong> " . $mysqli->server_info . "<br>";
        echo "<strong>Database Name:</strong> " . $mysqli->query("SELECT DATABASE()")->fetch_row()[0] . "<br>";
        echo "<strong>Connection:</strong> ✅ Active<br>";
        echo "</div>";
        ?>
    </div>
</body>
</html>
