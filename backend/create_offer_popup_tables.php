<?php
require 'restconfig.php';

// Create offer_popup table
$sql1 = "CREATE TABLE IF NOT EXISTS `tbl_offer_popup` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `banner_title` varchar(255) NOT NULL,
  `banner_type` enum('restaurant','external') NOT NULL DEFAULT 'restaurant',
  `restaurant_id` int(11) DEFAULT NULL,
  `external_link` text DEFAULT NULL,
  `offer_text` varchar(500) NOT NULL,
  `banner_img` text NOT NULL,
  `status` int(1) NOT NULL DEFAULT '1',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

// Create user offer tracking table
$sql2 = "CREATE TABLE IF NOT EXISTS `tbl_offer_popup_clicks` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `offer_id` int(11) NOT NULL,
  `clicked_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `unique_user_offer` (`user_id`, `offer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

$success = 0;

if ($mysqli->query($sql1) === TRUE) {
    echo "✅ Table 'tbl_offer_popup' created successfully!<br>";
    $success++;
} else {
    echo "❌ Error creating tbl_offer_popup: " . $mysqli->error . "<br>";
}

if ($mysqli->query($sql2) === TRUE) {
    echo "✅ Table 'tbl_offer_popup_clicks' created successfully!<br>";
    $success++;
} else {
    echo "❌ Error creating tbl_offer_popup_clicks: " . $mysqli->error . "<br>";
}

if($success == 2) {
    echo "<br><strong style='color: green;'>✅ All tables created successfully!</strong><br>";
    echo "<strong style='color: red;'>⚠️ IMPORTANT: Please delete this file (create_offer_popup_tables.php) for security reasons.</strong>";
}

$mysqli->close();
?>
