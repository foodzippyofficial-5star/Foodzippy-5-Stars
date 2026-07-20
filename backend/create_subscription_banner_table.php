<?php
/**
 * Create Subscription Banner Table
 * Run this file once to create the subscription banner table
 */

include 'include/restconfig.php';

// Create subscription banner table
$sql = "CREATE TABLE IF NOT EXISTS `tbl_subscription_banner` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `title` varchar(255) NOT NULL,
  `subtitle` varchar(255) DEFAULT NULL,
  `banner_img` text NOT NULL,
  `banner_type` enum('Restaurant','External') NOT NULL DEFAULT 'Restaurant',
  `type_id` int(11) DEFAULT 0,
  `external_link` text DEFAULT NULL,
  `bg_color` varchar(20) DEFAULT '#FF6B6B',
  `status` int(11) NOT NULL DEFAULT 1,
  `display_order` int(11) DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

if ($mysqli->query($sql) === TRUE) {
    echo "✅ Table 'tbl_subscription_banner' created successfully!<br>";
} else {
    echo "❌ Error creating table: " . $mysqli->error . "<br>";
}

// Insert sample data
$sample_sql = "INSERT INTO `tbl_subscription_banner` (`title`, `subtitle`, `banner_img`, `banner_type`, `type_id`, `external_link`, `bg_color`, `status`, `display_order`) VALUES
('Weekend Special', 'Get 20% off on subscriptions', 'images/banner/sample1.jpg', 'Restaurant', 1, NULL, '#FF6B6B', 1, 1),
('New Launch', 'Try our new subscription plans', 'images/banner/sample2.jpg', 'External', 0, 'https://example.com', '#4ECDC4', 1, 2);";

if ($mysqli->query($sample_sql) === TRUE) {
    echo "✅ Sample data inserted successfully!<br>";
} else {
    echo "⚠️ Note: " . $mysqli->error . "<br>";
}

echo "<br><h3>🎉 Setup Complete!</h3>";
echo "<p>Next steps:</p>";
echo "<ul>";
echo "<li>Go to <a href='list_subscription_banner.php'>Subscription Banner List</a></li>";
echo "<li>Or <a href='add_subscription_banner.php'>Add New Subscription Banner</a></li>";
echo "</ul>";

$mysqli->close();
?>
