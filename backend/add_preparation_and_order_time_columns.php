<?php
require 'include/restconfig.php';

$messages = array();

function addColumnIfMissing($mysqli, $table, $column, $alterSql)
{
    $check = $mysqli->query("SHOW COLUMNS FROM `{$table}` LIKE '{$column}'");
    if(!$check || $check->num_rows == 0) {
        if($mysqli->query($alterSql)) {
            return "SUCCESS: Added `{$column}` to `{$table}`";
        }
        return "ERROR: Failed adding `{$column}` to `{$table}` -> " . $mysqli->error;
    }

    return "INFO: `{$column}` already exists in `{$table}`";
}

$messages[] = addColumnIfMissing(
    $mysqli,
    'menu_item',
    'preparation_time',
    "ALTER TABLE `menu_item` ADD `preparation_time` INT(11) NOT NULL DEFAULT '0' AFTER `price`"
);

$messages[] = addColumnIfMissing(
    $mysqli,
    'tbl_order',
    'estimated_delivery_time',
    "ALTER TABLE `tbl_order` ADD `estimated_delivery_time` INT(11) NOT NULL DEFAULT '0' AFTER `schedule_display_time`"
);

$messages[] = addColumnIfMissing(
    $mysqli,
    'tbl_order',
    'order_end_time',
    "ALTER TABLE `tbl_order` ADD `order_end_time` DATETIME NULL DEFAULT NULL AFTER `estimated_delivery_time`"
);

foreach($messages as $line) {
    echo $line . "<br>";
}

echo "<br>Migration completed.<br>";
echo "<strong style='color:red;'>IMPORTANT: Delete this file after successful execution for security.</strong>";

$mysqli->close();
?>
