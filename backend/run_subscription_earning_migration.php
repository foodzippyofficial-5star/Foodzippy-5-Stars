<?php
/**
 * Run this file once to add subscription earning columns
 * Access: http://localhost/web.foodzippy.co/run_subscription_earning_migration.php
 */

require 'db.php';
require 'include/subscription_distance_earning_helper.php';

header('Content-Type: text/html; charset=utf-8');
?>
<!DOCTYPE html>
<html>
<head>
    <title>Subscription Earning Migration</title>
    <style>
        body { font-family: Arial, sans-serif; padding: 20px; background: #f5f5f5; }
        .container { max-width: 800px; margin: 0 auto; background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }
        h1 { color: #333; }
        .success { color: green; padding: 10px; background: #e8f5e9; border-left: 4px solid green; margin: 10px 0; }
        .error { color: red; padding: 10px; background: #ffebee; border-left: 4px solid red; margin: 10px 0; }
        .info { color: blue; padding: 10px; background: #e3f2fd; border-left: 4px solid blue; margin: 10px 0; }
        table { width: 100%; border-collapse: collapse; margin: 20px 0; }
        th, td { padding: 8px; text-align: left; border-bottom: 1px solid #ddd; }
        th { background: #f5f5f5; font-weight: bold; }
        .column-exists { color: orange; }
        .column-added { color: green; }
    </style>
</head>
<body>
    <div class="container">
        <h1>🚀 Subscription Earning KM-Based Migration</h1>
        <p>This script adds distance and earning columns to <strong>subscription_products</strong> table.</p>
        
        <?php
        echo "<div class='info'><strong>Starting migration...</strong></div>";
        
        // Check if table exists
        $table_check = $mysqli->query("SHOW TABLES LIKE 'subscription_products'");
        if(!$table_check || $table_check->num_rows == 0) {
            echo "<div class='error'>❌ Table 'subscription_products' does not exist!</div>";
            exit;
        }
        
        echo "<div class='success'>✅ Table 'subscription_products' found</div>";
        
        // Define columns to add
        $columns = array(
            'rider_to_rest_distance_km' => "DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT 'Distance from rider to restaurant in KM'",
            'rest_to_user_distance_km' => "DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT 'Distance from restaurant to user in KM'",
            'total_delivery_distance_km' => "DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT 'Total delivery distance in KM'",
            'rider_to_rest_duration_sec' => "INT(11) NOT NULL DEFAULT 0 COMMENT 'Travel time from rider to restaurant in seconds'",
            'rest_to_user_duration_sec' => "INT(11) NOT NULL DEFAULT 0 COMMENT 'Travel time from restaurant to user in seconds'",
            'total_delivery_duration_sec' => "INT(11) NOT NULL DEFAULT 0 COMMENT 'Total delivery duration in seconds'",
            'rider_per_km_rate' => "DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Per KM rate used for this delivery'",
            'rider_base_fare' => "DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Base fare used for this delivery'",
            'rider_distance_earning' => "DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Final earning based on KM traveled'",
            'earning_calculation_method' => "VARCHAR(50) DEFAULT 'km_based' COMMENT 'Method used: km_based or legacy'",
            'calculated_at' => "DATETIME DEFAULT NULL COMMENT 'When distance earning was calculated'"
        );
        
        echo "<h2>Column Status:</h2>";
        echo "<table>";
        echo "<tr><th>Column Name</th><th>Status</th><th>Action</th></tr>";
        
        $added_count = 0;
        $existing_count = 0;
        $errors = array();
        
        foreach($columns as $column_name => $column_definition) {
            $check = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE '{$column_name}'");
            
            if($check && $check->num_rows > 0) {
                echo "<tr><td>{$column_name}</td><td class='column-exists'>⚠ Already exists</td><td>Skipped</td></tr>";
                $existing_count++;
            } else {
                $alter_sql = "ALTER TABLE subscription_products ADD COLUMN {$column_name} {$column_definition}";
                $result = $mysqli->query($alter_sql);
                
                if($result) {
                    echo "<tr><td>{$column_name}</td><td class='column-added'>✅ Added</td><td>Success</td></tr>";
                    $added_count++;
                } else {
                    echo "<tr><td>{$column_name}</td><td class='error'>❌ Failed</td><td>{$mysqli->error}</td></tr>";
                    $errors[] = "Failed to add {$column_name}: " . $mysqli->error;
                }
            }
        }
        
        echo "</table>";
        
        // Add index
        echo "<h2>Adding Index:</h2>";
        $index_check = $mysqli->query("SHOW INDEX FROM subscription_products WHERE Key_name = 'idx_rider_earning'");
        if(!$index_check || $index_check->num_rows == 0) {
            $index_sql = "ALTER TABLE subscription_products ADD INDEX idx_rider_earning (delivery_boy_id, delivery_status, total_delivery_distance_km)";
            if($mysqli->query($index_sql)) {
                echo "<div class='success'>✅ Index 'idx_rider_earning' created successfully</div>";
            } else {
                echo "<div class='error'>❌ Failed to create index: {$mysqli->error}</div>";
            }
        } else {
            echo "<div class='info'>⚠ Index 'idx_rider_earning' already exists</div>";
        }
        
        // Summary
        echo "<h2>Migration Summary:</h2>";
        echo "<div class='info'>";
        echo "<strong>Total columns:</strong> " . count($columns) . "<br>";
        echo "<strong>Added:</strong> {$added_count}<br>";
        echo "<strong>Already existed:</strong> {$existing_count}<br>";
        echo "<strong>Errors:</strong> " . count($errors) . "<br>";
        echo "</div>";
        
        if(count($errors) > 0) {
            echo "<h3>Errors:</h3>";
            foreach($errors as $error) {
                echo "<div class='error'>{$error}</div>";
            }
        }
        
        if($added_count > 0 || $existing_count == count($columns)) {
            echo "<div class='success'><h2>✅ Migration completed successfully!</h2></div>";
            echo "<p><strong>Next step:</strong> The subscription earning calculation is now ready to use.</p>";
        } else {
            echo "<div class='error'><h2>❌ Migration completed with errors</h2></div>";
        }
        
        echo "<p><a href='dboy_earning_report.php'>Go to Earning Report</a></p>";
        ?>
    </div>
</body>
</html>
