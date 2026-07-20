<?php
require dirname(__FILE__) . '/include/restconfig.php';

header('Content-Type: text/plain');

$checkColumn = $mysqli->query("SHOW COLUMNS FROM tbl_facility LIKE 'restaurant_id'");
if(!$checkColumn) {
    echo "Failed to check restaurant_id column: " . $mysqli->error . PHP_EOL;
    exit;
}

if($checkColumn->num_rows == 0) {
    $addColumn = $mysqli->query("ALTER TABLE tbl_facility ADD COLUMN restaurant_id INT(11) NULL DEFAULT NULL AFTER status");
    if(!$addColumn) {
        echo "Failed to add restaurant_id column: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Column restaurant_id added successfully." . PHP_EOL;
} else {
    echo "Column restaurant_id already exists." . PHP_EOL;
}

$checkIndex = $mysqli->query("SHOW INDEX FROM tbl_facility WHERE Key_name = 'idx_tbl_facility_restaurant_id'");
if(!$checkIndex) {
    echo "Failed to check index: " . $mysqli->error . PHP_EOL;
    exit;
}

if($checkIndex->num_rows == 0) {
    $addIndex = $mysqli->query("ALTER TABLE tbl_facility ADD INDEX idx_tbl_facility_restaurant_id (restaurant_id)");
    if(!$addIndex) {
        echo "Failed to add index idx_tbl_facility_restaurant_id: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Index idx_tbl_facility_restaurant_id added successfully." . PHP_EOL;
} else {
    echo "Index idx_tbl_facility_restaurant_id already exists." . PHP_EOL;
}

$facilities = $mysqli->query("SELECT id, restaurant_id FROM tbl_facility ORDER BY id ASC");
if(!$facilities) {
    echo "Failed to read facilities for backfill: " . $mysqli->error . PHP_EOL;
    exit;
}

$backfilled = 0;
while($facility = $facilities->fetch_assoc()) {
    $facilityId = intval($facility['id']);
    $restaurantId = intval($facility['restaurant_id']);

    if($facilityId <= 0 || $restaurantId > 0) {
        continue;
    }

    $mapped = $mysqli->query("SELECT id FROM rest_details WHERE FIND_IN_SET('".$facilityId."', facility_ids) > 0 ORDER BY id ASC LIMIT 1");
    if($mapped && $mapped->num_rows > 0) {
        $mappedRow = $mapped->fetch_assoc();
        $mappedRestaurantId = intval($mappedRow['id']);

        if($mappedRestaurantId > 0) {
            $updateStmt = $mysqli->prepare("UPDATE tbl_facility SET restaurant_id=? WHERE id=? LIMIT 1");
            if($updateStmt) {
                $updateStmt->bind_param("ii", $mappedRestaurantId, $facilityId);
                if($updateStmt->execute()) {
                    $backfilled++;
                }
                $updateStmt->close();
            }
        }
    }
}

echo "Backfill complete. Facilities updated: " . $backfilled . PHP_EOL;
