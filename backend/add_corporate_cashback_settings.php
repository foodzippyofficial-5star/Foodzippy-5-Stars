<?php 
// Handle form submission FIRST - before any HTML output
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    require 'include/restconfig.php';
    
    header('Content-Type: application/json');
    header('Cache-Control: no-cache, must-revalidate');
    
    $cashback_amount = isset($_POST['cashback_amount']) ? floatval($_POST['cashback_amount']) : 0;
    $is_active = isset($_POST['is_active']) ? intval($_POST['is_active']) : 1;

    if ($cashback_amount < 0) {
        echo json_encode([
            "status" => false,
            "message" => "Cashback amount cannot be negative!"
        ]);
        exit;
    }

    // Get current setting ID
    $settings = $mysqli->query("SELECT * FROM tbl_corporate_cashback_settings LIMIT 1");
    $setting = $settings->fetch_assoc();
    
    if (!$setting) {
        echo json_encode([
            "status" => false,
            "message" => "Settings not found!"
        ]);
        exit;
    }

    // Update settings
    $sql = "UPDATE tbl_corporate_cashback_settings SET cashback_amount=" . $cashback_amount . ", is_active=" . $is_active . " WHERE id=" . $setting['id'];
    
    $result = $mysqli->query($sql);

    if ($result) {
        echo json_encode([
            "status" => true,
            "message" => "Corporate Cashback Settings updated successfully! Amount: Rs. " . number_format($cashback_amount, 2)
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
$settings = $mysqli->query("SELECT * FROM tbl_corporate_cashback_settings LIMIT 1");
$setting = $settings->fetch_assoc();

if (!$setting) {
    // Create default setting if not exists
    $mysqli->query("INSERT INTO tbl_corporate_cashback_settings (cashback_amount, is_active) VALUES (0, 1)");
    $settings = $mysqli->query("SELECT * FROM tbl_corporate_cashback_settings LIMIT 1");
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
                            <h4 class="card-title">Corporate Cashback Settings</h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">
                                <form method="post" onsubmit="return saveCashbackSettings()">
                                    <div class="card-body">
                                        <div class="row">
                                            <div class="col-md-6 col-lg-6 col-xs-12 col-sm-12">
                                                <div class="form-group">
                                                    <label><span class="text-danger">*</span> Cashback Amount (Fixed)</label>
                                                    <input type="number" 
                                                           class="form-control" 
                                                           id="cashback_amount"
                                                           placeholder="Enter cashback amount" 
                                                           value="<?php echo $setting['cashback_amount']; ?>" 
                                                           step="0.01"
                                                           min="0"
                                                           required="">
                                                    <small class="form-text text-muted">This amount will be credited to user's wallet after OTP verification</small>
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
                                                        <li>User enters email and clicks "Get OTP"</li>
                                                        <li>6-digit OTP is generated and sent to email (expires in 5 minutes)</li>
                                                        <li>User verifies OTP</li>
                                                        <li>Amount set above is credited to user's e-wallet</li>
                                                        <li>Same email cannot be used again for cashback</li>
                                                        <li>Configure SMTP in Admin Settings to ensure OTP reaches Gmail inbox</li>
                                                    </ul>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="row">
                                            <div class="col-md-12">
                                                <button type="submit" class="btn btn-primary">Save Settings</button>
                                                <a href="list_corporate_cashback_settings.php" class="btn btn-secondary">Back to List</a>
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
    function saveCashbackSettings() {
        var cashback_amount = document.getElementById('cashback_amount').value;
        var is_active = document.getElementById('is_active').value;

        if (cashback_amount == '' || cashback_amount < 0) {
            toastr.error("Please enter a valid cashback amount!", "Validation Error");
            return false;
        }

        var formData = new FormData();
        formData.append('cashback_amount', cashback_amount);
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
                    toastr.success(result.message, "Corporate Cashback", {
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
                        window.location.href = 'list_corporate_cashback_settings.php';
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
