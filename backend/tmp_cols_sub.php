<?php
require 'include/restconfig.php';
$res = $mysqli->query("SHOW COLUMNS FROM subscription_orders");
$cols = [];
while($r=$res->fetch_assoc()){ $cols[] = $r['Field']; }
echo json_encode($cols, JSON_PRETTY_PRINT);
?>
