<?php
/**
 * DIRECT MIGRATION RUNNER
 * Access: http://localhost/web.foodzippy.co/run_migration_now.php
 * This will immediately add columns to subscription_products table
 */

require 'db.php';

header('Content-Type: text/html; charset=utf-8');

echo "<!DOCTYPE html><html><head><title>Running Migration...</title>";
echo "<style>body{font-family:Arial;padding:20px;background:#f5f5f5;}.box{background:white;padding:20px;border-radius:8px;max-width:800px;margin:20px auto;box-shadow:0 2px 4px rgba(0,0,0,0.1);}.success{color:green;padding:10px;background:#e8f5e9;margin:10px 0;}.error{color:red;padding:10px;background:#ffebee;margin:10px 0;}.info{color:blue;padding:10px;background:#e3f2fd;margin:10px 0;}pre{background:#f5f5f5;padding:10px;overflow:auto;}</style>";
echo "</head><body><div class='box'>";

echo "<h1>🚀 Adding Subscription Earning Columns</h1>";

// Check if table exists
$table_check = $mysqli->query("SHOW TABLES LIKE 'subscription_products'");
if(!$table_check || $table_check->num_rows == 0) {
    echo "<div class='error'><strong>❌ ERROR:</strong> Table 'subscription_products' does not exist!</div>";
    echo "</div></body></html>";
    exit;
}

echo "<div class='success'>✅ Table 'subscription_products' found</div>";

// Define all columns with their SQL
$columns_to_add = [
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
];

echo "<h2>Adding Columns:</h2>";
echo "<table border='1' cellpadding='8' cellspacing='0' style='width:100%;border-collapse:collapse;'>";
echo "<tr><th>Column Name</th><th>Status</th><th>Details</th></tr>";

$added = 0;
$exists = 0;
$errors = [];

foreach($columns_to_add as $col_name => $col_definition) {
    echo "<tr><td><strong>{$col_name}</strong></td>";
    
    // Check if column already exists
    $check = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE '{$col_name}'");
    
    if($check && $check->num_rows > 0) {
        echo "<td style='color:orange;'>⚠ EXISTS</td><td>Already in table</td>";
        $exists++;
    } else {
        // Add the column
        $sql = "ALTER TABLE subscription_products ADD COLUMN {$col_name} {$col_definition}";
        $result = $mysqli->query($sql);
        
        if($result) {
            echo "<td style='color:green;'>✅ ADDED</td><td>Success</td>";
            $added++;
        } else {
            echo "<td style='color:red;'>❌ FAILED</td><td>" . htmlspecialchars($mysqli->error) . "</td>";
            $errors[] = "Column '{$col_name}': " . $mysqli->error;
        }
    }
    echo "</tr>";
    flush();
}

echo "</table>";

// Add index
echo "<h2>Adding Performance Index:</h2>";
$index_check = $mysqli->query("SHOW INDEX FROM subscription_products WHERE Key_name = 'idx_rider_earning'");
if($index_check && $index_check->num_rows > 0) {
    echo "<div class='info'>⚠ Index 'idx_rider_earning' already exists</div>";
} else {
    $index_sql = "ALTER TABLE subscription_products ADD INDEX idx_rider_earning (delivery_boy_id, delivery_status, total_delivery_distance_km)";
    if($mysqli->query($index_sql)) {
        echo "<div class='success'>✅ Index 'idx_rider_earning' created successfully</div>";
    } else {
        echo "<div class='error'>❌ Failed to create index: " . htmlspecialchars($mysqli->error) . "</div>";
        $errors[] = "Index creation: " . $mysqli->error;
    }
}

// Show summary
echo "<h2>📊 Migration Summary:</h2>";
echo "<div class='info'>";
echo "<strong>Total columns processed:</strong> " . count($columns_to_add) . "<br>";
echo "<strong>✅ Added:</strong> {$added}<br>";
echo "<strong>⚠ Already existed:</strong> {$exists}<br>";
echo "<strong>❌ Errors:</strong> " . count($errors) . "<br>";
echo "</div>";

if(count($errors) > 0) {
    echo "<h3>❌ Errors Encountered:</h3>";
    echo "<div class='error'>";
    foreach($errors as $err) {
        echo htmlspecialchars($err) . "<br>";
    }
    echo "</div>";
}

// Verify columns now exist
echo "<h2>🔍 Verification:</h2>";
$verify = $mysqli->query("DESCRIBE subscription_products");
$found_columns = [];
if($verify) {
    while($row = $verify->fetch_assoc()) {
        if(array_key_exists($row['Field'], $columns_to_add)) {
            $found_columns[] = $row['Field'];
        }
    }
}

echo "<div class='info'>";
echo "<strong>Columns found in table:</strong> " . count($found_columns) . " / " . count($columns_to_add) . "<br>";
echo "</div>";

if(count($found_columns) == count($columns_to_add)) {
    echo "<div class='success'>";
    echo "<h2>✅ MIGRATION COMPLETED SUCCESSFULLY!</h2>";
    echo "<p>All " . count($columns_to_add) . " columns are now in the subscription_products table.</p>";
    echo "<p><strong>You can now:</strong></p>";
    echo "<ul>";
    echo "<li>✅ Use km-based earning calculations for subscription orders</li>";
    echo "<li>✅ View rider earnings with accurate distance data</li>";
    echo "<li>✅ Process payouts based on actual km traveled</li>";
    echo "</ul>";
    echo "</div>";
    
    echo "<p><a href='test_subscription_earning_calculation.php' style='padding:10px 20px;background:#4CAF50;color:white;text-decoration:none;border-radius:4px;'>Test Earning Calculation</a> ";
    echo "<a href='dboy_earning_report.php' style='padding:10px 20px;background:#2196F3;color:white;text-decoration:none;border-radius:4px;margin-left:10px;'>View Earning Report</a></p>";
} else {
    echo "<div class='error'>";
    echo "<h2>⚠ MIGRATION INCOMPLETE</h2>";
    echo "<p>Some columns are missing. Check errors above.</p>";
    echo "</div>";
}

// Show current table structure
echo "<h2>📋 Current Table Structure (subscription_products):</h2>";
echo "<pre>";
$structure = $mysqli->query("DESCRIBE subscription_products");
if($structure) {
    while($row = $structure->fetch_assoc()) {
        if(array_key_exists($row['Field'], $columns_to_add)) {
            echo "<strong style='color:green;'>" . str_pad($row['Field'], 35) . " " . $row['Type'] . " " . $row['Default'] . "</strong>\n";
        }
    }
}
echo "</pre>";

echo "</div></body></html>";
?>
