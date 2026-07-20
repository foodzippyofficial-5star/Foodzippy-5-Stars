<?php 
// Handle form submission FIRST - before any HTML output
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    require 'include/restconfig.php';
    
    header('Content-Type: application/json');
    header('Cache-Control: no-cache, must-revalidate');
    
    $cashback_type = isset($_POST['cashback_type']) ? trim($_POST['cashback_type']) : 'fixed';
    $cashback_amount = isset($_POST['cashback_amount']) ? floatval($_POST['cashback_amount']) : 0;
    $cashback_percentage = isset($_POST['cashback_percentage']) ? floatval($_POST['cashback_percentage']) : 0;
    $min_amount = isset($_POST['min_amount']) ? floatval($_POST['min_amount']) : 100;
    $is_active = isset($_POST['is_active']) ? intval($_POST['is_active']) : 1;

    if ($min_amount < 0) {
        echo json_encode([
            "status" => false,
            "message" => "Minimum amount cannot be negative!"
        ]);
        exit;
    }

    // Get current setting ID
    $settings = $mysqli->query("SELECT * FROM tbl_sbi_cashback_settings LIMIT 1");
    $setting = $settings->fetch_assoc();
    
    if (!$setting) {
        echo json_encode([
            "status" => false,
            "message" => "Settings not found!"
        ]);
        exit;
    }

    // Update settings
    $sql = "UPDATE tbl_sbi_cashback_settings SET 
            cashback_type='" . $mysqli->real_escape_string($cashback_type) . "',
            cashback_amount=" . $cashback_amount . ",
            cashback_percentage=" . $cashback_percentage . ",
            min_amount=" . $min_amount . ",
            is_active=" . $is_active . "
            WHERE id=" . $setting['id'];
    
    $result = $mysqli->query($sql);

    if ($result) {
        echo json_encode([
            "status" => true,
            "message" => "SBI Cashback Settings updated successfully!"
        ]);
    } else {
        echo json_encode([
            "status" => false,
            "message" => "Database error: " . $mysqli->error
        ]);
    }
    exit;
}

// Normal page load - continue with includes
include 'include/main_header.php';

// Check if user is restaurant (deny access)
if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper {
        display:none;
    }
    </style>
    <?php 
    exit('You are not authorized'); 
}

// Get settings
$settings = $mysqli->query("SELECT * FROM tbl_sbi_cashback_settings LIMIT 1");
$setting = $settings->fetch_assoc();

if (!$setting) {
    $mysqli->query("INSERT INTO tbl_sbi_cashback_settings (cashback_type, cashback_amount) VALUES ('fixed', 0)");
    $settings = $mysqli->query("SELECT * FROM tbl_sbi_cashback_settings LIMIT 1");
    $setting = $settings->fetch_assoc();
}

?>
<body>

    <?php include 'include/nav_header.php';?>
        
    <!-- Header start -->
    <?php include 'include/header.php';?>
    <!-- Header end -->

    <!-- Sidebar start -->
    <?php include 'include/sidebar.php';?>
    <!-- Sidebar end -->
    
    <!-- Content body start -->
    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">SBI Bank Cashback Settings</h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">
                                <form method="post" onsubmit="return saveSBICashbackSettings()">
                                    <div class="card-body">
                                        
                                        <!-- Razorpay Info -->
                                        <div class="row">
                                            <div class="col-md-12">
                                                <div class="alert alert-info" role="alert">
                                                    <h5 class="alert-heading"><i class="fa fa-info-circle"></i> Razorpay Payment Gateway</h5>
                                                    <p class="mb-0">Razorpay API keys are managed in <strong>Payment Gateway List</strong>. SBI Cashback will use your existing Razorpay configuration.</p>
                                                    <hr>
                                                    <p class="mb-0"><a href="paymentlist.php" class="btn btn-sm btn-primary">Manage Payment Gateways</a></p>
                                                </div>
                                            </div>
                                        </div>

                                        <!-- Cashback Configuration -->
                                        <div class="row">
                                            <div class="col-md-12">
                                                <h5 class="text-primary">💰 Cashback Configuration</h5>
                                                <hr>
                                            </div>
                                        </div>

                                        <div class="row">
                                            <div class="col-md-6 col-lg-6 col-xs-12 col-sm-12">
                                                <div class="form-group">
                                                    <label><span class="text-danger">*</span> Cashback Type</label>
                                                    <select class="form-control" id="cashback_type" onchange="toggleCashbackFields()" required="">
                                                        <option value="fixed" <?php if($setting['cashback_type'] == 'fixed') echo 'selected'; ?>>Fixed Amount</option>
                                                        <option value="percentage" <?php if($setting['cashback_type'] == 'percentage') echo 'selected'; ?>>Percentage</option>
                                                    </select>
                                                </div>
                                            </div>

                                            <div class="col-md-6 col-lg-6 col-xs-12 col-sm-12">
                                                <div class="form-group" id="fixed_amount_field">
                                                    <label><span class="text-danger">*</span> Cashback Amount (Fixed) in Rs.</label>
                                                    <input type="number" 
                                                           class="form-control" 
                                                           id="cashback_amount"
                                                           placeholder="e.g., 50" 
                                                           value="<?php echo $setting['cashback_amount']; ?>" 
                                                           step="0.01"
                                                           min="0">
                                                    <small class="form-text text-muted">Fixed cashback amount for every transaction</small>
                                                </div>

                                                <div class="form-group" id="percentage_field" style="display:none;">
                                                    <label><span class="text-danger">*</span> Cashback Percentage (%)</label>
                                                    <input type="number" 
                                                           class="form-control" 
                                                           id="cashback_percentage"
                                                           placeholder="e.g., 2.5" 
                                                           value="<?php echo $setting['cashback_percentage']; ?>" 
                                                           step="0.01"
                                                           min="0"
                                                           max="100">
                                                    <small class="form-text text-muted">Percentage of added amount as cashback</small>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="row">
                                            <div class="col-md-6 col-lg-6 col-xs-12 col-sm-12">
                                                <div class="form-group">
                                                    <label><span class="text-danger">*</span> Minimum Amount</label>
                                                    <input type="number" 
                                                           class="form-control" 
                                                           id="min_amount"
                                                           placeholder="e.g., 100" 
                                                           value="<?php echo $setting['min_amount']; ?>" 
                                                           step="0.01"
                                                           min="0"
                                                           required="">
                                                    <small class="form-text text-muted">Minimum amount user must add to be eligible for cashback</small>
                                                </div>
                                            </div>

                                            <div class="col-md-6 col-lg-6 col-xs-12 col-sm-12">
                                                <div class="form-group">
                                                    <label><span class="text-danger">*</span> Status</label>
                                                    <select class="form-control" id="is_active" required="">
                                                        <option value="1" <?php if($setting['is_active'] == 1) echo 'selected'; ?>>Active</option>
                                                        <option value="0" <?php if($setting['is_active'] == 0) echo 'selected'; ?>>Inactive</option>
                                                    </select>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="row">
                                            <div class="col-md-12">
                                                <div class="alert alert-info">
                                                    <h5>How it works:</h5>
                                                    <ul>
                                                        <li>User clicks "Add Money" in the app</li>
                                                        <li>Enters amount and initiates Razorpay payment</li>
                                                        <li>After successful payment, amount is added to wallet</li>
                                                        <li>Cashback (as configured) is also credited to wallet</li>
                                                        <li>Total = Added Amount + Cashback Amount</li>
                                                        <li>All transactions are logged and can be viewed here</li>
                                                    </ul>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="row">
                                            <div class="col-md-12">
                                                <button type="submit" class="btn btn-primary">Save Settings</button>
                                                <a href="list_sbi_cashback_settings.php" class="btn btn-secondary">View Transactions</a>
                                            </div>
                                        </div>
                                    </div>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
    <!-- Content body end -->

    <?php include 'include/eatgft.php';?>
    
    <script type="text/javascript">
    function toggleCashbackFields() {
        var cashback_type = document.getElementById('cashback_type').value;
        if (cashback_type == 'fixed') {
            document.getElementById('fixed_amount_field').style.display = 'block';
            document.getElementById('percentage_field').style.display = 'none';
        } else {
            document.getElementById('fixed_amount_field').style.display = 'none';
            document.getElementById('percentage_field').style.display = 'block';
        }
    }

    // Initialize on page load
    document.addEventListener('DOMContentLoaded', function() {
        toggleCashbackFields();
    });

    function saveSBICashbackSettings() {
        var cashback_type = document.getElementById('cashback_type').value;
        var cashback_amount = document.getElementById('cashback_amount').value;
        var cashback_percentage = document.getElementById('cashback_percentage').value;
        var min_amount = document.getElementById('min_amount').value;
        var is_active = document.getElementById('is_active').value;

        if (min_amount < 0) {
            toastr.error("Minimum amount cannot be negative!", "Validation Error");
            return false;
        }

        if (cashback_type == 'fixed' && (!cashback_amount || cashback_amount < 0)) {
            toastr.error("Please enter a valid cashback amount!", "Validation Error");
            return false;
        }

        if (cashback_type == 'percentage' && (!cashback_percentage || cashback_percentage < 0 || cashback_percentage > 100)) {
            toastr.error("Please enter a valid cashback percentage (0-100)!", "Validation Error");
            return false;
        }

        var formData = new FormData();
        formData.append('cashback_type', cashback_type);
        formData.append('cashback_amount', cashback_amount);
        formData.append('cashback_percentage', cashback_percentage);
        formData.append('min_amount', min_amount);
        formData.append('is_active', is_active);

        $.ajax({
            type: "POST",
            url: window.location.href,
            data: formData,
            processData: false,
            contentType: false,
            dataType: 'json',
            success: function(result) {
                if (result.status) {
                    toastr.success(result.message, "Success", {
                        timeOut: 5e3,
                        closeButton: true,
                        debug: false,
                        newestOnTop: true,
                        progressBar: true,
                        preventDuplicates: true,
                        onclick: null,
                        showDuration: "300"
                    });
                    setTimeout(function() {
                        window.location.href = 'list_sbi_cashback_settings.php';
                    }, 2000);
                } else {
                    toastr.error(result.message, "Error", {
                        timeOut: 5e3,
                        closeButton: true
                    });
                }
            },
            error: function(xhr, status, error) {
                toastr.error("An error occurred!", "Error");
                console.log(xhr.responseText);
            }
        });

        return false;
    }
    </script>

</body>
</html>
