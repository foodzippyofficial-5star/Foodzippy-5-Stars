<?php
require 'include/restconfig.php';
$cols = [
    'is_preorder' => 'TINYINT(1) NOT NULL DEFAULT 0',
    'open_time'   => "VARCHAR(10) NOT NULL DEFAULT ''",
    'close_time'  => "VARCHAR(10) NOT NULL DEFAULT ''"
];
foreach($cols as $col => $def) {
    $check = $mysqli->query("SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_NAME='rest_details' AND TABLE_SCHEMA=DATABASE() AND COLUMN_NAME='$col'");
    if($check->num_rows == 0) {
        if($mysqli->query("ALTER TABLE `rest_details` ADD COLUMN `$col` $def")) {
            echo "Added $col\n";
        } else {
            echo "Error adding $col: ".$mysqli->error."\n";
        }
    } else {
        echo "$col already exists\n";
    }
}
// Also add o_status PreOrder support note (it's a VARCHAR so no schema change needed)
echo "Done. tbl_order.o_status supports 'PreOrder' as a new string value - no schema change needed.\n";
