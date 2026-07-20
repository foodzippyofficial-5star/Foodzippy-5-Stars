<?php
require 'include/restconfig.php';
$row = $mysqli->query("SELECT * FROM subscription_orders WHERE id=8 LIMIT 1")->fetch_assoc();
echo json_encode($row, JSON_PRETTY_PRINT);
?>
