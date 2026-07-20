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
                            <h4 class="card-title">SBI Bank Cashback Settings</h4>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="example" class="table table-striped cashback-settings-table">
                                    <thead>
                                        <tr>
                                            <th>Setting ID</th>
                                            <th>Cashback Type</th>
                                            <th>Cashback Amount</th>
                                            <th>Min. Amount</th>
                                            <th>Status</th>
                                            <th>Last Updated</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM tbl_sbi_cashback_settings");
                                        while($row = $stmt->fetch_assoc()) {
                                            $cashback_display = '';
                                            if ($row['cashback_type'] == 'fixed') {
                                                $cashback_display = 'Fixed: Rs. ' . number_format($row['cashback_amount'], 2);
                                            } else {
                                                $cashback_display = 'Percentage: ' . number_format($row['cashback_percentage'], 2) . '%';
                                            }
                                            ?>
                                            <tr>
                                                <td><?php echo $row['id']; ?></td>
                                                <td><span class="badge badge-primary"><?php echo ucfirst($row['cashback_type']); ?></span></td>
                                                <td><strong><?php echo $cashback_display; ?></strong></td>
                                                <td>Rs. <?php echo number_format($row['min_amount'], 2); ?></td>
                                                <td>
                                                    <?php if($row['is_active'] == 1) { ?>
                                                        <div class="badge light badge-success">Active</div>
                                                    <?php } else { ?>
                                                        <div class="badge light badge-danger">Inactive</div>
                                                    <?php } ?>
                                                </td>
                                                <td><?php echo date('d-m-Y H:i:s', strtotime($row['updated_at'])); ?></td>
                                                <td>
                                                    <a href="add_sbi_cashback_settings.php" class="btn btn-primary shadow cashback-edit-btn" title="Edit Settings">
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
                            <h4 class="card-title">SBI Cashback Transactions</h4>
                            <p class="text-muted">All money added through SBI Bank Cashback with payment details</p>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="transactionTable" class="table table-striped">
                                    <thead>
                                        <tr>
                                            <th>Sr. No.</th>
                                            <th>User ID</th>
                                            <th>Amount Added</th>
                                            <th>Cashback</th>
                                            <th>Total Credited</th>
                                            <th>Transaction ID</th>
                                            <th>Payment Status</th>
                                            <th>Wallet Status</th>
                                            <th>Date & Time</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $transaction_stmt = $mysqli->query("SELECT * FROM tbl_sbi_cashback_transactions ORDER BY created_at DESC");
                                        $i = 0;
                                        if ($transaction_stmt && $transaction_stmt->num_rows > 0) {
                                            while($row = $transaction_stmt->fetch_assoc()) {
                                                $i++;
                                                $total = $row['amount'] + $row['cashback_amount'];
                                                $payment_badge = '';
                                                if ($row['payment_status'] == 'completed') {
                                                    $payment_badge = '<div class="badge light badge-success">Completed</div>';
                                                } elseif ($row['payment_status'] == 'pending') {
                                                    $payment_badge = '<div class="badge light badge-warning">Pending</div>';
                                                } else {
                                                    $payment_badge = '<div class="badge light badge-danger">Failed</div>';
                                                }
                                                
                                                $wallet_badge = $row['wallet_credited'] == 1 ? '<div class="badge light badge-success">Credited</div>' : '<div class="badge light badge-warning">Pending</div>';
                                                ?>
                                                <tr>
                                                    <td><?php echo $i; ?></td>
                                                    <td><strong><?php echo $row['uid']; ?></strong></td>
                                                    <td>Rs. <?php echo number_format($row['amount'], 2); ?></td>
                                                    <td>Rs. <?php echo number_format($row['cashback_amount'], 2); ?></td>
                                                    <td><strong>Rs. <?php echo number_format($total, 2); ?></strong></td>
                                                    <td>
                                                        <code><?php echo htmlspecialchars(substr($row['transaction_id'], 0, 15)); ?>...</code>
                                                    </td>
                                                    <td><?php echo $payment_badge; ?></td>
                                                    <td><?php echo $wallet_badge; ?></td>
                                                    <td><?php echo date('d-m-Y H:i:s', strtotime($row['created_at'])); ?></td>
                                                </tr>
                                                <?php 
                                            }
                                        } else {
                                            ?>
                                            <tr>
                                                <td colspan="9" class="text-center text-muted">No transactions yet</td>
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
                            <h4 class="card-title">📊 Statistics Summary</h4>
                        </div>
                        <div class="card-body">
                            <div class="row">
                                <?php 
                                // Total transactions
                                $total_stmt = $mysqli->query("SELECT COUNT(*) as count, SUM(amount) as total_amount, SUM(cashback_amount) as total_cashback FROM tbl_sbi_cashback_transactions WHERE payment_status='completed'");
                                $total_row = $total_stmt->fetch_assoc();
                                
                                // Completed transactions
                                $completed_stmt = $mysqli->query("SELECT COUNT(*) as count FROM tbl_sbi_cashback_transactions WHERE payment_status='completed'");
                                $completed_row = $completed_stmt->fetch_assoc();
                                
                                // Pending transactions
                                $pending_stmt = $mysqli->query("SELECT COUNT(*) as count FROM tbl_sbi_cashback_transactions WHERE payment_status='pending'");
                                $pending_row = $pending_stmt->fetch_assoc();
                                
                                // Failed transactions
                                $failed_stmt = $mysqli->query("SELECT COUNT(*) as count FROM tbl_sbi_cashback_transactions WHERE payment_status='failed'");
                                $failed_row = $failed_stmt->fetch_assoc();
                                ?>
                                
                                <div class="col-md-3">
                                    <div class="card bg-light">
                                        <div class="card-body text-center">
                                            <h5>Total Transactions</h5>
                                            <h2 class="text-primary"><?php echo $total_row['count'] ?? 0; ?></h2>
                                            <p>Completed Payments</p>
                                        </div>
                                    </div>
                                </div>

                                <div class="col-md-3">
                                    <div class="card bg-light">
                                        <div class="card-body text-center">
                                            <h5>Total Amount Added</h5>
                                            <h2 class="text-success">Rs. <?php echo number_format($total_row['total_amount'] ?? 0, 2); ?></h2>
                                            <p>User Wallet Deposits</p>
                                        </div>
                                    </div>
                                </div>

                                <div class="col-md-3">
                                    <div class="card bg-light">
                                        <div class="card-body text-center">
                                            <h5>Total Cashback Given</h5>
                                            <h2 class="text-info">Rs. <?php echo number_format($total_row['total_cashback'] ?? 0, 2); ?></h2>
                                            <p>Cashback Credited</p>
                                        </div>
                                    </div>
                                </div>

                                <div class="col-md-3">
                                    <div class="card bg-light">
                                        <div class="card-body text-center">
                                            <h5>Payment Status</h5>
                                            <h3>
                                                <span class="badge badge-success"><?php echo $completed_row['count']; ?> Completed</span>
                                                <br><br>
                                                <span class="badge badge-warning"><?php echo $pending_row['count']; ?> Pending</span>
                                                <br><br>
                                                <span class="badge badge-danger"><?php echo $failed_row['count']; ?> Failed</span>
                                            </h3>
                                        </div>
                                    </div>
                                </div>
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
