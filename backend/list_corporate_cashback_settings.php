<?php 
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

?>
<style>
    #example.cashback-settings-table {
        border-collapse: separate;
        border-spacing: 0;
    }

    #example.cashback-settings-table thead th {
        padding: 14px 16px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
    }

    #example.cashback-settings-table tbody td {
        padding: 12px 16px !important;
        vertical-align: middle;
    }

    .cashback-edit-btn {
        min-width: 92px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        gap: 6px;
        border-radius: 18px;
        font-weight: 600;
        padding: 7px 14px;
    }
</style>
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
                            <div class="table-responsive">
                                <table id="example" class="table table-striped cashback-settings-table">
                                    <thead>
                                        <tr>
                                            <th>Setting ID</th>
                                            <th>Cashback Amount (Rs.)</th>
                                            <th>Status</th>
                                            <th>Last Updated</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM tbl_corporate_cashback_settings");
                                        while($row = $stmt->fetch_assoc()) {
                                            ?>
                                            <tr>
                                                <td><?php echo $row['id']; ?></td>
                                                <td><strong>Rs. <?php echo number_format($row['cashback_amount'], 2); ?></strong></td>
                                                <td>
                                                    <?php if($row['is_active'] == 1) { ?>
                                                        <div class="badge light badge-success">Active</div>
                                                    <?php } else { ?>
                                                        <div class="badge light badge-danger">Inactive</div>
                                                    <?php } ?>
                                                </td>
                                                <td><?php echo date('d-m-Y H:i:s', strtotime($row['updated_at'])); ?></td>
                                                <td>
                                                    <a href="add_corporate_cashback_settings.php" class="btn btn-primary shadow cashback-edit-btn" title="Edit Settings">
                                                        <i class="fa fa-edit"></i>
                                                        Edit
                                                    </a>
                                                </td>
                                            </tr>
                                            <?php 
                                        }
                                        ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Verified Emails - Corporate Cashback</h4>
                            <p class="text-muted">Emails that have successfully completed OTP verification and received cashback</p>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="verifiedTable" class="table table-striped">
                                    <thead>
                                        <tr>
                                            <th>Sr. No.</th>
                                            <th>User Email</th>
                                            <th>OTP Status</th>
                                            <th>Verified Date & Time</th>
                                            <th>Created Date</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $verified_stmt = $mysqli->query("SELECT * FROM tbl_corporate_cashback_otp WHERE is_verified=1 ORDER BY verified_at DESC");
                                        $i = 0;
                                        if ($verified_stmt && $verified_stmt->num_rows > 0) {
                                            while($row = $verified_stmt->fetch_assoc()) {
                                                $i++;
                                                ?>
                                                <tr>
                                                    <td><?php echo $i; ?></td>
                                                    <td><strong><?php echo htmlspecialchars($row['email']); ?></strong></td>
                                                    <td><div class="badge light badge-success">Verified</div></td>
                                                    <td><?php echo date('d-m-Y H:i:s', strtotime($row['verified_at'])); ?></td>
                                                    <td><?php echo date('d-m-Y H:i:s', strtotime($row['created_at'])); ?></td>
                                                </tr>
                                                <?php 
                                            }
                                        } else {
                                            ?>
                                            <tr>
                                                <td colspan="5" class="text-center text-muted">No verified emails yet</td>
                                            </tr>
                                            <?php 
                                        }
                                        ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Pending OTP Requests</h4>
                            <p class="text-muted">Emails waiting for OTP verification</p>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="pendingTable" class="table table-striped">
                                    <thead>
                                        <tr>
                                            <th>Sr. No.</th>
                                            <th>User Email</th>
                                            <th>OTP Attempts</th>
                                            <th>Expires At</th>
                                            <th>Requested Date</th>
                                            <th>Status</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $pending_stmt = $mysqli->query("SELECT * FROM tbl_corporate_cashback_otp WHERE is_verified=0 ORDER BY created_at DESC");
                                        $j = 0;
                                        if ($pending_stmt && $pending_stmt->num_rows > 0) {
                                            while($row = $pending_stmt->fetch_assoc()) {
                                                $j++;
                                                $is_expired = strtotime($row['expires_at']) < time();
                                                $status_badge = $is_expired ? 'badge-danger' : 'badge-warning';
                                                $status_text = $is_expired ? 'Expired' : 'Pending';
                                                ?>
                                                <tr>
                                                    <td><?php echo $j; ?></td>
                                                    <td><strong><?php echo htmlspecialchars($row['email']); ?></strong></td>
                                                    <td>
                                                        <span class="badge badge-info"><?php echo $row['attempts']; ?>/5</span>
                                                    </td>
                                                    <td><?php echo date('d-m-Y H:i:s', strtotime($row['expires_at'])); ?></td>
                                                    <td><?php echo date('d-m-Y H:i:s', strtotime($row['created_at'])); ?></td>
                                                    <td><div class="badge light <?php echo $status_badge; ?>"><?php echo $status_text; ?></div></td>
                                                </tr>
                                                <?php 
                                            }
                                        } else {
                                            ?>
                                            <tr>
                                                <td colspan="6" class="text-center text-muted">No pending requests</td>
                                            </tr>
                                            <?php 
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
    <!-- Content body end -->

    <?php include 'include/eatgft.php';?>

</body>
</html>
