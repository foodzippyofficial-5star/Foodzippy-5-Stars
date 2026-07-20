<?php
require dirname(__FILE__) . '/include/restconfig.php';

header('Content-Type: text/plain');

function hasColumn($mysqli, $table, $column)
{
    $tableEsc = $mysqli->real_escape_string($table);
    $columnEsc = $mysqli->real_escape_string($column);
    $res = $mysqli->query("SHOW COLUMNS FROM `".$tableEsc."` LIKE '".$columnEsc."'");
    return ($res && $res->num_rows > 0);
}

function getColumnType($mysqli, $table, $column)
{
    $tableEsc = $mysqli->real_escape_string($table);
    $columnEsc = $mysqli->real_escape_string($column);
    $res = $mysqli->query("SHOW COLUMNS FROM `".$tableEsc."` LIKE '".$columnEsc."'");
    if($res && $res->num_rows > 0)
    {
        $row = $res->fetch_assoc();
        return strtolower($row['Type']);
    }

    return '';
}

// Ensure tbl_porder.odate is DATETIME so time is preserved.
$odateType = getColumnType($mysqli, 'tbl_porder', 'odate');
if($odateType !== '' && strpos($odateType, 'datetime') === false && strpos($odateType, 'timestamp') === false)
{
    $alterOdate = $mysqli->query("ALTER TABLE tbl_porder MODIFY COLUMN odate DATETIME NULL DEFAULT NULL");
    if(!$alterOdate)
    {
        echo "Failed to modify tbl_porder.odate type: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Modified tbl_porder.odate to DATETIME." . PHP_EOL;
}
else
{
    echo "tbl_porder.odate already supports date-time values." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'created_at'))
{
    $addOrderCreatedAt = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN created_at DATETIME NULL DEFAULT NULL AFTER odate");
    if(!$addOrderCreatedAt)
    {
        echo "Failed to add tbl_porder.created_at: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.created_at column." . PHP_EOL;
}
else
{
    echo "tbl_porder.created_at already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'sub_total'))
{
    $addSubTotal = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN sub_total DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER total");
    if(!$addSubTotal)
    {
        echo "Failed to add tbl_porder.sub_total: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.sub_total column." . PHP_EOL;
}
else
{
    echo "tbl_porder.sub_total already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'discount_amount'))
{
    $addDiscount = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER sub_total");
    if(!$addDiscount)
    {
        echo "Failed to add tbl_porder.discount_amount: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.discount_amount column." . PHP_EOL;
}
else
{
    echo "tbl_porder.discount_amount already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'tax_amount'))
{
    $addTax = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN tax_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER discount_amount");
    if(!$addTax)
    {
        echo "Failed to add tbl_porder.tax_amount: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.tax_amount column." . PHP_EOL;
}
else
{
    echo "tbl_porder.tax_amount already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'discount_type'))
{
    $addDiscountType = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN discount_type VARCHAR(20) NOT NULL DEFAULT 'flat' AFTER discount_amount");
    if(!$addDiscountType)
    {
        echo "Failed to add tbl_porder.discount_type: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.discount_type column." . PHP_EOL;
}
else
{
    echo "tbl_porder.discount_type already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'tax_type'))
{
    $addTaxType = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN tax_type VARCHAR(20) NOT NULL DEFAULT 'flat' AFTER tax_amount");
    if(!$addTaxType)
    {
        echo "Failed to add tbl_porder.tax_type: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.tax_type column." . PHP_EOL;
}
else
{
    echo "tbl_porder.tax_type already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'discount_value'))
{
    $addDiscountValue = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN discount_value DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER discount_type");
    if(!$addDiscountValue)
    {
        echo "Failed to add tbl_porder.discount_value: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.discount_value column." . PHP_EOL;
}
else
{
    echo "tbl_porder.discount_value already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder', 'tax_value'))
{
    $addTaxValue = $mysqli->query("ALTER TABLE tbl_porder ADD COLUMN tax_value DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER tax_type");
    if(!$addTaxValue)
    {
        echo "Failed to add tbl_porder.tax_value: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder.tax_value column." . PHP_EOL;
}
else
{
    echo "tbl_porder.tax_value already exists." . PHP_EOL;
}

if(!hasColumn($mysqli, 'tbl_porder_item', 'created_at'))
{
    $addItemCreatedAt = $mysqli->query("ALTER TABLE tbl_porder_item ADD COLUMN created_at DATETIME NULL DEFAULT NULL AFTER product_total");
    if(!$addItemCreatedAt)
    {
        echo "Failed to add tbl_porder_item.created_at: " . $mysqli->error . PHP_EOL;
        exit;
    }
    echo "Added tbl_porder_item.created_at column." . PHP_EOL;
}
else
{
    echo "tbl_porder_item.created_at already exists." . PHP_EOL;
}

$backfillOrders = $mysqli->query("UPDATE tbl_porder SET created_at = odate WHERE created_at IS NULL AND odate IS NOT NULL AND odate != '0000-00-00 00:00:00'");
if(!$backfillOrders)
{
    echo "Failed to backfill tbl_porder.created_at: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder.created_at rows: " . $mysqli->affected_rows . PHP_EOL;

$backfillSubTotal = $mysqli->query("UPDATE tbl_porder SET sub_total = total WHERE sub_total IS NULL OR sub_total = 0");
if(!$backfillSubTotal)
{
    echo "Failed to backfill tbl_porder.sub_total: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder.sub_total rows: " . $mysqli->affected_rows . PHP_EOL;

$backfillDiscountType = $mysqli->query("UPDATE tbl_porder SET discount_type = 'flat' WHERE discount_type IS NULL OR discount_type = ''");
if(!$backfillDiscountType)
{
    echo "Failed to backfill tbl_porder.discount_type: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder.discount_type rows: " . $mysqli->affected_rows . PHP_EOL;

$backfillTaxType = $mysqli->query("UPDATE tbl_porder SET tax_type = 'flat' WHERE tax_type IS NULL OR tax_type = ''");
if(!$backfillTaxType)
{
    echo "Failed to backfill tbl_porder.tax_type: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder.tax_type rows: " . $mysqli->affected_rows . PHP_EOL;

$backfillDiscountValue = $mysqli->query("UPDATE tbl_porder SET discount_value = discount_amount WHERE discount_value IS NULL OR discount_value = 0");
if(!$backfillDiscountValue)
{
    echo "Failed to backfill tbl_porder.discount_value: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder.discount_value rows: " . $mysqli->affected_rows . PHP_EOL;

$backfillTaxValue = $mysqli->query("UPDATE tbl_porder SET tax_value = tax_amount WHERE tax_value IS NULL OR tax_value = 0");
if(!$backfillTaxValue)
{
    echo "Failed to backfill tbl_porder.tax_value: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder.tax_value rows: " . $mysqli->affected_rows . PHP_EOL;

$backfillItems = $mysqli->query("UPDATE tbl_porder_item pi INNER JOIN tbl_porder p ON p.id = pi.order_id SET pi.created_at = p.created_at WHERE pi.created_at IS NULL AND p.created_at IS NOT NULL");
if(!$backfillItems)
{
    echo "Failed to backfill tbl_porder_item.created_at: " . $mysqli->error . PHP_EOL;
    exit;
}
echo "Backfilled tbl_porder_item.created_at rows: " . $mysqli->affected_rows . PHP_EOL;

echo "POS timestamp migration completed successfully." . PHP_EOL;
