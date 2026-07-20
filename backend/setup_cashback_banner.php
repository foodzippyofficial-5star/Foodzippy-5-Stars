<?php
require 'include/restconfig.php';

// SQL to create the cashback banner table
$sql = "CREATE TABLE IF NOT EXISTS tbl_cashback_banner (
    id INT AUTO_INCREMENT PRIMARY KEY,
    banner_name VARCHAR(255) NOT NULL,
    banner_img VARCHAR(255) NOT NULL,
    cashback_type ENUM('Student', 'Corporate') NOT NULL,
    status INT DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
)";

if($mysqli->query($sql)) {
    echo "Table 'tbl_cashback_banner' created successfully!";
} else {
    echo "Error creating table: " . $mysqli->error;
}

$mysqli->close();
?>
