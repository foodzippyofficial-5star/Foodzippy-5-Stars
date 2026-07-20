<?php
/**
 * Migration: Add delivery_boy_id to subscription_orders table
 * Purpose: Track which delivery boy is assigned to subscription deliveries
 * 
 * Run this once to add required columns
 */

require_once 'include/restconfig.php';

header('Content-Type: application/json');

try {
    // Check if columns already exist
    $check = $mysqli->query("SHOW COLUMNS FROM subscription_orders LIKE 'delivery_boy_id'");
    if($check->num_rows > 0) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Column 'delivery_boy_id' already exists"
        ]);
        exit;
    }

    // Add columns for delivery tracking
    $migrations = [
        "ALTER TABLE subscription_orders ADD COLUMN delivery_boy_id INT(11) DEFAULT 0 AFTER rest_id",
        "ALTER TABLE subscription_orders ADD COLUMN delivery_status VARCHAR(50) DEFAULT 'pending' AFTER status COMMENT 'pending, completed, cancelled'",
        "ALTER TABLE subscription_orders ADD COLUMN delivery_date DATE AFTER end_date",
        "ALTER TABLE subscription_orders ADD COLUMN last_delivery_date DATE AFTER delivery_date"
    ];

    foreach($migrations as $sql) {
        if(!$mysqli->query($sql)) {
            throw new Exception("Migration failed: " . $mysqli->error);
        }
    }

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Database migration completed successfully",
        "columns_added" => [
            "delivery_boy_id",
            "delivery_status",
            "delivery_date",
            "last_delivery_date"
        ]
    ]);

} catch(Exception $e) {
    http_response_code(500);
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Migration error: " . $e->getMessage()
    ]);
}
?>
