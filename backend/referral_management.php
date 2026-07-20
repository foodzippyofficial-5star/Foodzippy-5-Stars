<?php
include 'include/main_header.php';
if($_SESSION['ltype'] == 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized');
}

// Ensure redirect_link column exists
$check_column = $mysqli->query("SHOW COLUMNS FROM tbl_referral_settings LIKE 'redirect_link'");
if($check_column->num_rows == 0) {
    $mysqli->query("ALTER TABLE tbl_referral_settings ADD COLUMN redirect_link VARCHAR(500) DEFAULT 'referral_offer' AFTER referral_enabled");
}
?>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <!-- Settings Card -->
            <div class="row mb-4">
                <div class="col-xl-12">
                    <div class="card shadow-sm">
                        <div class="card-header bg-purple text-white">
                            <h4 class="card-title mb-0"><i class="fa fa-cog"></i> Referral Settings & Configuration</h4>
                            <small class="text-white-50">Manage cashback amounts for referral program</small>
                        </div>
                        <div class="card-body">
                            <?php
                            $settings = $mysqli->query("SELECT scredit, rcredit, referral_enabled, max_referral_per_user, redirect_link FROM tbl_referral_settings WHERE id=1")->fetch_assoc();
                            if(!$settings) {
                                // Create default if doesn't exist
                                $mysqli->query("INSERT INTO tbl_referral_settings (id, scredit, rcredit, referral_enabled, max_referral_per_user, redirect_link) VALUES (1, 4, 100, 1, 1, 'referral_offer')");
                                $settings = array('scredit' => 4, 'rcredit' => 100, 'referral_enabled' => 1, 'max_referral_per_user' => 1, 'redirect_link' => 'referral_offer');
                            }
                            ?>
                            <form method="post" class="row">
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="font-weight-bold"><span class="text-danger">*</span> New User Signup Bonus (₹)</label>
                                        <div class="input-group">
                                            <div class="input-group-prepend">
                                                <span class="input-group-text"><i class="fa fa-rupee"></i></span>
                                            </div>
                                            <input type="number" class="form-control form-control-lg"
                                                   placeholder="e.g., 4"
                                                   value="<?php echo $settings['scredit'];?>" name="scredit" required>
                                        </div>
                                        <small class="form-text text-muted d-block mt-2">
                                            <i class="fa fa-info-circle"></i> Amount credited to new user's wallet when they apply a referral code.
                                        </small>
                                    </div>
                                </div>
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="font-weight-bold"><span class="text-danger">*</span> Referrer Cashback Amount (₹)</label>
                                        <div class="input-group">
                                            <div class="input-group-prepend">
                                                <span class="input-group-text"><i class="fa fa-rupee"></i></span>
                                            </div>
                                            <input type="number" class="form-control form-control-lg"
                                                   placeholder="e.g., 100"
                                                   value="<?php echo $settings['rcredit'];?>" name="rcredit" required>
                                        </div>
                                        <small class="form-text text-muted d-block mt-2">
                                            <i class="fa fa-info-circle"></i> Amount credited to referrer's wallet when their referred user completes first order.
                                        </small>
                                    </div>
                                </div>
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="font-weight-bold"><span class="text-danger">*</span> Redirect Link</label>
                                        <div class="input-group">
                                            <div class="input-group-prepend">
                                                <span class="input-group-text"><i class="fa fa-link"></i></span>
                                            </div>
                                            <input type="text" class="form-control form-control-lg"
                                                   placeholder="e.g., referral_offer or https://example.com/offers"
                                                   value="<?php echo htmlspecialchars($settings['redirect_link'] ?? 'referral_offer');?>" name="redirect_link" required>
                                        </div>
                                        <small class="form-text text-muted d-block mt-2">
                                            <i class="fa fa-info-circle"></i> This link will be returned in the API response for mobile app navigation.
                                        </small>
                                    </div>
                                </div>
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="font-weight-bold">Enable Referral Program</label>
                                        <div class="custom-control custom-switch">
                                            <input type="checkbox" class="custom-control-input" id="referral_enabled" name="referral_enabled" value="1"
                                                   <?php echo ($settings['referral_enabled'] == 1) ? 'checked' : ''; ?>>
                                            <label class="custom-control-label" for="referral_enabled">
                                                Referral program is currently <strong><?php echo ($settings['referral_enabled'] == 1) ? 'ENABLED' : 'DISABLED'; ?></strong>
                                            </label>
                                        </div>
                                        <small class="form-text text-muted d-block mt-2">
                                            <i class="fa fa-info-circle"></i> Toggle to enable/disable the entire referral program.
                                        </small>
                                    </div>
                                </div>
                                <div class="col-12 mt-3">
                                    <button type="submit" name="save_referral_settings" class="btn btn-purple btn-lg">
                                        <i class="fa fa-save"></i> Save Settings
                                    </button>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Statistics Card -->
            <div class="row mb-4">
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="card shadow-sm border-0">
                        <div class="card-body text-center py-4">
                            <h3 class="text-success mb-2"><i class="fa fa-link fa-2x"></i></h3>
                            <h2 class="text-success mb-0"><?php
                                $total = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_referral")->fetch_assoc();
                                echo $total['cnt'];
                            ?></h2>
                            <p class="text-muted mb-0 mt-1">Total Referrals</p>
                        </div>
                    </div>
                </div>
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="card shadow-sm border-0">
                        <div class="card-body text-center py-4">
                            <h3 class="text-success mb-2"><i class="fa fa-check fa-2x"></i></h3>
                            <h2 class="text-success mb-0"><?php
                                $paid = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_referral WHERE cashback_status='paid'")->fetch_assoc();
                                echo $paid['cnt'];
                            ?></h2>
                            <p class="text-muted mb-0 mt-1">Paid Referrals</p>
                        </div>
                    </div>
                </div>
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="card shadow-sm border-0">
                        <div class="card-body text-center py-4">
                            <h3 class="text-success mb-2"><i class="fa fa-clock-o fa-2x"></i></h3>
                            <h2 class="text-success mb-0"><?php
                                $pending = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_referral WHERE cashback_status='pending'")->fetch_assoc();
                                echo $pending['cnt'];
                            ?></h2>
                            <p class="text-muted mb-0 mt-1">Pending Referrals</p>
                        </div>
                    </div>
                </div>
                <div class="col-xl-3 col-lg-6 mb-3">
                    <div class="card shadow-sm border-0">
                        <div class="card-body text-center py-4">
                            <h3 class="text-success mb-2"><i class="fa fa-rupee fa-2x"></i></h3>
                            <h2 class="text-success mb-0">₹<?php
                                $amount = $mysqli->query("SELECT SUM(cashback_amount) as total FROM tbl_referral WHERE cashback_status='paid'")->fetch_assoc();
                                echo number_format($amount['total'] ?? 0);
                            ?></h2>
                            <p class="text-muted mb-0 mt-1">Total Paid Amount</p>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Referral Data Table -->
            <div class="row">
                <div class="col-xl-12">
                    <div class="card shadow-sm">
                        <div class="card-header bg-light d-flex justify-content-between align-items-center border-bottom-2">
                            <div>
                                <h4 class="card-title mb-0"><i class="fa fa-users"></i> Users Who Benefited From Referral</h4>
                            </div>
                            <div class="btn-group btn-group-sm">
                                <a href="?filter=all" class="btn btn-success <?php echo (!isset($_GET['filter']) || $_GET['filter'] == 'all') ? 'active' : 'btn-outline-success'; ?>">
                                    <i class="fa fa-list"></i> All
                                </a>
                                <a href="?filter=paid" class="btn btn-success <?php echo (isset($_GET['filter']) && $_GET['filter'] == 'paid') ? 'active' : 'btn-outline-success'; ?>">
                                    <i class="fa fa-check"></i> Paid
                                </a>
                                <a href="?filter=pending" class="btn btn-success <?php echo (isset($_GET['filter']) && $_GET['filter'] == 'pending') ? 'active' : 'btn-outline-success'; ?>">
                                    <i class="fa fa-clock-o"></i> Pending
                                </a>
                            </div>
                        </div>
                        <div class="card-body p-0">
                            <div class="table-responsive">
                                <table class="table table-hover mb-0">
                                    <thead class="bg-light">
                                        <tr>
                                            <th style="width: 5%;">#</th>
                                            <th style="width: 15%;">User Name</th>
                                            <th style="width: 12%;">Mobile</th>
                                            <th style="width: 15%;">Referred By</th>
                                            <th style="width: 12%;">Code Used</th>
                                            <th style="width: 13%;">Applied Date</th>
                                            <th style="width: 10%;">Status</th>
                                            <th style="width: 10%;">Amount</th>
                                            <th style="width: 13%;">Paid Date</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $filter = isset($_GET['filter']) && in_array($_GET['filter'], ['paid', 'pending']) ? $_GET['filter'] : 'all';
                                        $where = ($filter == 'all') ? "" : "WHERE r.cashback_status='" . $filter . "'";

                                        $query = $mysqli->query("
                                            SELECT
                                                r.id,
                                                r.referrer_uid,
                                                r.referred_uid,
                                                r.referral_code,
                                                r.cashback_status,
                                                r.applied_date,
                                                r.cashback_date,
                                                r.cashback_amount,
                                                u_referred.name as referred_name,
                                                u_referred.mobile as referred_mobile,
                                                u_referrer.name as referrer_name
                                            FROM tbl_referral r
                                            JOIN tbl_user u_referred ON r.referred_uid = u_referred.id
                                            JOIN tbl_user u_referrer ON r.referrer_uid = u_referrer.id
                                            " . $where . "
                                            ORDER BY r.applied_date DESC
                                        ");

                                        if($query && $query->num_rows > 0) {
                                            $counter = 1;
                                            while($row = $query->fetch_assoc()) {
                                                $status_badge = ($row['cashback_status'] == 'paid')
                                                    ? '<span class="badge badge-success"><i class="fa fa-check"></i> Paid</span>'
                                                    : '<span class="badge badge-warning"><i class="fa fa-hourglass-half"></i> Pending</span>';

                                                echo '<tr>';
                                                echo '<td><strong>' . $counter . '</strong></td>';
                                                echo '<td><strong class="text-dark">' . htmlspecialchars($row['referred_name']) . '</strong></td>';
                                                echo '<td><a href="tel:' . htmlspecialchars($row['referred_mobile']) . '">' . htmlspecialchars($row['referred_mobile']) . '</a></td>';
                                                echo '<td><span class="text-primary">' . htmlspecialchars($row['referrer_name']) . '</span></td>';
                                                echo '<td><code class="bg-light px-2 py-1 rounded">' . htmlspecialchars($row['referral_code']) . '</code></td>';
                                                echo '<td><small>' . date('d-m-Y<br>H:i', strtotime($row['applied_date'])) . '</small></td>';
                                                echo '<td>' . $status_badge . '</td>';
                                                echo '<td><strong class="text-success">₹' . htmlspecialchars($row['cashback_amount']) . '</strong></td>';
                                                echo '<td><small>' . ($row['cashback_date'] ? date('d-m-Y<br>H:i', strtotime($row['cashback_date'])) : '<span class="text-muted">-</span>') . '</small></td>';
                                                echo '</tr>';
                                                $counter++;
                                            }
                                        } else {
                                            echo '<tr><td colspan="9" class="text-center text-muted py-5"><i class="fa fa-inbox fa-3x mb-3 d-block opacity-50"></i>No referral records found</td></tr>';
                                        }
                                        ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <style>
        .border-bottom-2 {
            border-bottom: 2px solid #dee2e6 !important;
        }
        .table-responsive {
            border-radius: 0;
            min-height: 200px;
        }
        .card {
            border: none;
            border-radius: 8px;
            transition: box-shadow 0.3s ease;
        }
        .card:hover {
            box-shadow: 0 4px 12px rgba(0,0,0,0.1) !important;
        }
        .opacity-50 {
            opacity: 0.5;
        }
        code {
            background-color: #f5f5f5;
            padding: 2px 6px;
            border-radius: 3px;
            color: #e74c3c;
            font-size: 12px;
        }
        .table {
            width: 100%;
            border-collapse: collapse;
        }
        .table thead th {
            background-color: #f8f9fa;
            border-bottom: 2px solid #dee2e6;
            padding: 12px 8px;
            font-weight: 600;
            text-align: left;
        }
        .table tbody tr:hover {
            background-color: #f9f9f9;
        }
        .table td {
            padding: 12px 8px;
            border-bottom: 1px solid #dee2e6;
            white-space: normal;
            word-wrap: break-word;
            vertical-align: middle;
        }
        .bg-purple {
            background-color: #8b5cf6 !important;
        }
        .text-purple {
            color: #8b5cf6 !important;
        }
        .btn-purple {
            background-color: #8b5cf6;
            border-color: #8b5cf6;
            color: white;
        }
        .btn-purple:hover {
            background-color: #7c3aed;
            border-color: #7c3aed;
            color: white;
        }
        .btn-outline-purple {
            color: #8b5cf6;
            border-color: #8b5cf6;
        }
        .btn-outline-purple:hover {
            background-color: #8b5cf6;
            border-color: #8b5cf6;
            color: white;
        }
        .btn-purple.active {
            background-color: #8b5cf6;
            border-color: #8b5cf6;
            color: white;
        }
        .custom-control-input:checked ~ .custom-control-label::before {
            background-color: #8b5cf6;
            border-color: #8b5cf6;
        }
        .custom-control-input:checked ~ .custom-control-label::after {
            background-color: #8b5cf6;
        }
        .custom-switch .custom-control-label::before {
            border-radius: .25rem;
        }
        .custom-switch .custom-control-input:checked ~ .custom-control-label::before {
            background-color: #8b5cf6;
        }
    </style>

    <?php
    if(isset($_POST['save_referral_settings'])) {
        $scredit = intval($_POST['scredit']);
        $rcredit = intval($_POST['rcredit']);
        $referral_enabled = isset($_POST['referral_enabled']) ? 1 : 0;
        $redirect_link = isset($_POST['redirect_link']) ? trim($_POST['redirect_link']) : 'referral_offer';
        $redirect_link = $mysqli->real_escape_string($redirect_link);

        if($scredit < 0 || $rcredit < 0) {
            echo '<script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Amount cannot be negative!", "Error", {timeOut: 5000});
            });
            </script>';
        } else {
            // Update from dedicated tbl_referral_settings
            $result = $mysqli->query("UPDATE tbl_referral_settings SET scredit=" . $scredit . ", rcredit=" . $rcredit . ", referral_enabled=" . $referral_enabled . ", redirect_link='" . $redirect_link . "' WHERE id=1");

            if($result) {
                echo '<script type="text/javascript">
                $(document).ready(function() {
                    toastr.success("✅ Referral Settings Updated Successfully!", "Success", {
                        timeOut: 5000,
                        closeButton: true,
                        progressBar: true
                    });
                    setTimeout(function(){
                        window.location.href="referral_management.php"
                    }, 1500);
                });
                </script>';
            } else {
                echo '<script type="text/javascript">
                $(document).ready(function() {
                    toastr.error("❌ Error updating settings: ' . $mysqli->error . '", "Error", {timeOut: 5000});
                });
                </script>';
            }
        }
    }
    ?>
</body>
</html>
