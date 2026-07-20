<?php
require 'include/main_header.php';
require_once 'include/delivery_distance_earning_helper.php';

header('Content-type: text/html; charset=utf-8');
?>
<!DOCTYPE html>
<html>
<head>
    <title>Delivery Boy Distance Earning Test</title>
    <style>
        body { font-family: monospace; padding: 20px; background: #f5f5f5; }
        .box { background: #fff; border: 1px solid #ddd; border-radius: 6px; padding: 20px; margin-bottom: 20px; }
        .success { color: green; font-weight: bold; }
        .error   { color: red; font-weight: bold; }
        .warn    { color: orange; font-weight: bold; }
        table { border-collapse: collapse; width: 100%; }
        th, td { border: 1px solid #ccc; padding: 8px 12px; text-align: left; }
        th { background: #4a4a8a; color: #fff; }
        tr:nth-child(even) { background: #f9f9f9; }
        pre { background: #1e1e1e; color: #d4d4d4; padding: 15px; border-radius: 4px; overflow-x: auto; }
        h2 { margin-top: 0; }
        .badge-ok   { background: #28a745; color: #fff; padding: 2px 8px; border-radius: 4px; }
        .badge-fail { background: #dc3545; color: #fff; padding: 2px 8px; border-radius: 4px; }
    </style>
</head>
<body>

<?php
// ── Step 1: Show current earning config ──────────────────────────────────────
$config = $mysqli->query("SELECT * FROM tbl_dboy_earning_config ORDER BY id ASC LIMIT 1")->fetch_assoc();
?>

<div class="box">
    <h2>⚙️ Delivery Boy Earning Config</h2>
    <?php if (!$config): ?>
        <p class="error">❌ tbl_dboy_earning_config table is empty — per KM rate and base fare not set!</p>
    <?php else: ?>
    <table>
        <tr><th>Setting</th><th>Value</th></tr>
        <tr><td>Per KM Rate</td><td><?php echo $config['dboy_per_km_rate']; ?> ₹/km <?php echo $config['dboy_per_km_rate'] == 0 ? '<span class="badge-fail">0 — earning will always be 0!</span>' : '<span class="badge-ok">OK</span>'; ?></td></tr>
        <tr><td>Base Fare</td>  <td><?php echo $config['dboy_base_fare']; ?> ₹ <?php echo $config['dboy_base_fare'] == 0 ? '<span class="warn">(no base fare)</span>' : '<span class="badge-ok">OK</span>'; ?></td></tr>
    </table>
    <?php endif; ?>
</div>

<?php
// ── Step 2: Show recent completed orders ─────────────────────────────────────
$orders = $mysqli->query("
    SELECT o.id, o.rid, o.rest_id, o.o_status, o.lats, o.longs, o.rlats, o.rlongs,
           o.total_delivery_distance_km, o.rider_distance_earning,
           r.title as rider_name, rd.title as rest_name
    FROM tbl_order o
    LEFT JOIN tbl_rider r  ON r.id  = o.rid
    LEFT JOIN rest_details rd ON rd.id = o.rest_id
    WHERE o.o_status = 'Completed' AND o.rid > 0
    ORDER BY o.id DESC
    LIMIT 10
");
?>
<div class="box">
    <h2>📦 Recent Completed Orders (with rider)</h2>
    <table>
        <tr>
            <th>Order ID</th><th>Rider</th><th>Restaurant</th><th>User lats</th><th>User longs</th>
            <th>Rider lats (rlats)</th><th>Rider longs (rlongs)</th>
            <th>Saved Distance KM</th><th>Saved Earning ₹</th><th>Action</th>
        </tr>
        <?php while ($o = $orders->fetch_assoc()): ?>
        <tr>
            <td><?php echo $o['id']; ?></td>
            <td><?php echo htmlspecialchars($o['rider_name'] ?? 'N/A'); ?></td>
            <td><?php echo htmlspecialchars($o['rest_name'] ?? 'N/A'); ?></td>
            <td><?php echo $o['lats'] ?: '<span class="error">EMPTY</span>'; ?></td>
            <td><?php echo $o['longs'] ?: '<span class="error">EMPTY</span>'; ?></td>
            <td><?php echo $o['rlats'] ?: '<span class="error">EMPTY</span>'; ?></td>
            <td><?php echo $o['rlongs'] ?: '<span class="error">EMPTY</span>'; ?></td>
            <td><?php echo $o['total_delivery_distance_km']; ?></td>
            <td><?php echo $o['rider_distance_earning']; ?></td>
            <td><a href="?test_order_id=<?php echo $o['id']; ?>">▶ Test</a></td>
        </tr>
        <?php endwhile; ?>
    </table>
</div>

<?php
// ── Step 3: Run distance calculation for selected order ───────────────────────
$test_order_id = isset($_GET['test_order_id']) ? intval($_GET['test_order_id']) : 0;
$save_result   = isset($_GET['save']) && $_GET['save'] == '1';

if ($test_order_id > 0):
    $orderRow = $mysqli->query("SELECT * FROM tbl_order WHERE id = {$test_order_id} LIMIT 1")->fetch_assoc();

    if (!$orderRow):
?>
<div class="box"><p class="error">❌ Order ID <?php echo $test_order_id; ?> not found.</p></div>
<?php
    else:
        ensureDeliveryDistanceEarningColumns($mysqli);
        $result = computeOrderDistanceEarning($mysqli, $orderRow);
?>
<div class="box">
    <h2>🧪 Test Result — Order #<?php echo $test_order_id; ?></h2>

    <p><strong>Inputs used:</strong></p>
    <table>
        <tr><th>Field</th><th>Value</th></tr>
        <tr><td>Rider ID</td><td><?php echo $orderRow['rid']; ?></td></tr>
        <tr><td>Restaurant ID</td><td><?php echo $orderRow['rest_id']; ?></td></tr>
        <tr><td>Rider start (rlats / rlongs)</td><td><?php echo $orderRow['rlats']; ?> / <?php echo $orderRow['rlongs']; ?></td></tr>
        <tr><td>User delivery (lats / longs)</td><td><?php echo $orderRow['lats']; ?> / <?php echo $orderRow['longs']; ?></td></tr>
        <?php
        $rest = $mysqli->query("SELECT lats, longs FROM rest_details WHERE id={$orderRow['rest_id']} LIMIT 1")->fetch_assoc();
        ?>
        <tr><td>Restaurant (lats / longs)</td><td><?php echo $rest['lats'] ?? 'N/A'; ?> / <?php echo $rest['longs'] ?? 'N/A'; ?></td></tr>
    </table>

    <br>
    <p><strong>Calculation Result:</strong>
        <?php if ($result['ok']): ?>
            <span class="badge-ok">✅ SUCCESS</span>
        <?php else: ?>
            <span class="badge-fail">❌ FAILED — <?php echo htmlspecialchars($result['error']); ?></span>
        <?php endif; ?>
    </p>

    <table>
        <tr><th>Field</th><th>Value</th></tr>
        <tr><td>Rider → Restaurant distance</td><td><?php echo $result['rider_to_rest_distance_km']; ?> km</td></tr>
        <tr><td>Restaurant → User distance</td><td><?php echo $result['rest_to_user_distance_km']; ?> km</td></tr>
        <tr><td>Total delivery distance</td><td><?php echo $result['total_delivery_distance_km']; ?> km</td></tr>
        <tr><td>Rider → Restaurant duration</td><td><?php echo $result['rider_to_rest_duration_sec']; ?> sec</td></tr>
        <tr><td>Restaurant → User duration</td><td><?php echo $result['rest_to_user_duration_sec']; ?> sec</td></tr>
        <tr><td>Per KM Rate</td><td>₹<?php echo $result['per_km_rate']; ?></td></tr>
        <tr><td>Base Fare</td><td>₹<?php echo $result['base_fare']; ?></td></tr>
        <tr><td><strong>Calculated Earning</strong></td><td><strong>₹<?php echo $result['earning']; ?></strong></td></tr>
        <tr><td>Error</td><td><?php echo $result['error'] ?: '—'; ?></td></tr>
    </table>

    <br>
    <?php if (!$save_result): ?>
        <a href="?test_order_id=<?php echo $test_order_id; ?>&save=1"
           style="background:#28a745;color:#fff;padding:10px 20px;border-radius:4px;text-decoration:none;"
           onclick="return confirm('This will UPDATE tbl_order with the calculated values. Proceed?')">
            💾 Save to Database (UPDATE tbl_order)
        </a>
        &nbsp;
        <a href="?test_order_id=<?php echo $test_order_id; ?>"
           style="background:#6c757d;color:#fff;padding:10px 20px;border-radius:4px;text-decoration:none;">
            🔄 Re-run (no save)
        </a>
    <?php else:
        $saved = saveOrderDistanceEarning($mysqli, $test_order_id, $result);
        if ($saved):
    ?>
        <p class="success">✅ Saved to database successfully! Check tbl_order id=<?php echo $test_order_id; ?></p>
    <?php else: ?>
        <p class="error">❌ Failed to save to database.</p>
    <?php endif; ?>
    <?php endif; ?>

    <br><br>
    <p><strong>Raw JSON result:</strong></p>
    <pre><?php echo json_encode($result, JSON_PRETTY_PRINT); ?></pre>
</div>
<?php
    endif;
endif;
?>

</body>
</html>
