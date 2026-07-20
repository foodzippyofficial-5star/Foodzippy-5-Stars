<?php include 'include/main_header.php';
require 'include/delivery_distance_earning_helper.php';

ensureDeliveryDistanceEarningColumns($mysqli);

if(isset($_POST['save_dboy_earning_settings'])) {
    $dboy_per_km_rate = number_format((float)($_POST['dboy_per_km_rate'] ?? 0), 2, '.', '');
    $dboy_base_fare = number_format((float)($_POST['dboy_base_fare'] ?? 0), 2, '.', '');

    $configRow = $mysqli->query("SELECT id FROM tbl_dboy_earning_config ORDER BY id ASC LIMIT 1")->fetch_assoc();
    if($configRow) {
        $configId = intval($configRow['id']);
        $update = $mysqli->query("UPDATE tbl_dboy_earning_config SET dboy_per_km_rate='{$dboy_per_km_rate}', dboy_base_fare='{$dboy_base_fare}' WHERE id={$configId} LIMIT 1");
    } else {
        $update = $mysqli->query("INSERT INTO tbl_dboy_earning_config (dboy_per_km_rate, dboy_base_fare) VALUES ('{$dboy_per_km_rate}', '{$dboy_base_fare}')");
    }

    if($update) {
        echo "<script>alert('Delivery Boy earning settings updated successfully.'); window.location.href='dboy_earning_settings.php';</script>";
        exit;
    } else {
        echo "<script>alert('Error: " . addslashes($mysqli->error) . "');</script>";
    }
}

$current = $mysqli->query("SELECT dboy_per_km_rate, dboy_base_fare FROM tbl_dboy_earning_config ORDER BY id ASC LIMIT 1")->fetch_assoc();
?>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Delivery Boy Earning Settings</h4>
                        </div>
                        <div class="card-body">
                            <!-- <p class="text-muted">Configure distance-based earning formula: <strong>(total_distance_km x per_km_rate) + base_fare</strong></p> -->
                            <!-- <p class="text-muted">Google Routes API key is loaded from environment variable <strong>GOOGLE_ROUTES_API_KEY</strong> or <strong>include/delivery_routes_config.php</strong> (not saved in database).</p> -->

                            <form method="post">
                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label><strong>Per KM Rate</strong></label>
                                            <input type="number" step="0.01" min="0" class="form-control" name="dboy_per_km_rate" value="<?php echo htmlspecialchars($current['dboy_per_km_rate'] ?? '0.00'); ?>" required>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label><strong>Base Fare</strong></label>
                                            <input type="number" step="0.01" min="0" class="form-control" name="dboy_base_fare" value="<?php echo htmlspecialchars($current['dboy_base_fare'] ?? '0.00'); ?>" required>
                                        </div>
                                    </div>
                                </div>

                                <button type="submit" name="save_dboy_earning_settings" class="btn btn-primary">
                                    <i class="fa fa-save"></i> Save Settings
                                </button>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
</body>
</html>
