<?php 
include 'include/main_header.php';

// Handle payout approval/rejection
if(isset($_GET['action']) && isset($_GET['id'])) {
    $payout_id = intval($_GET['id']);
    $action = $_GET['action'];
    
    $payout = $mysqli->query("SELECT * FROM payout_ride_setting WHERE id={$payout_id}")->fetch_assoc();
    
    if(!$payout) {
        echo '<script>alert("Payout not found"); window.location.href="list_dboy_payout_request.php";</script>';
        exit;
    }
    
    if($action === 'approve') {
        $approved_by = isset($_SESSION['uname']) ? mysqli_real_escape_string($mysqli, $_SESSION['uname']) : 'Admin';
        $update = $mysqli->query("UPDATE payout_ride_setting SET status='completed', p_by='{$approved_by}' WHERE id={$payout_id}");
        if($update) {
            echo '<script>alert("Payout approved successfully"); window.location.href="list_dboy_payout_request.php";</script>';
        }
    } elseif($action === 'reject') {
        $reason = isset($_GET['reason']) ? mysqli_real_escape_string($mysqli, $_GET['reason']) : 'Admin rejection';
        $approved_by = isset($_SESSION['uname']) ? mysqli_real_escape_string($mysqli, $_SESSION['uname']) : 'Admin';
        $update = $mysqli->query("UPDATE payout_ride_setting SET status='rejected', p_by='{$approved_by}', proof='{$reason}' WHERE id={$payout_id}");
        if($update) {
            echo '<script>alert("Payout rejected successfully"); window.location.href="list_dboy_payout_request.php";</script>';
        }
    }
}

function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
}
?>
<body>
    <?php include 'include/nav_header.php';?>
    <!--**********************************
        Header start
    ***********************************-->
    <?php include 'include/header.php';?>
    <!--**********************************
        Header end
    ***********************************-->

    <!--**********************************
        Sidebar start
    ***********************************-->
    <?php include 'include/sidebar.php';?>
    <!--**********************************
        Sidebar end
    ***********************************-->

    <!--**********************************
        Content body start
    ***********************************-->
    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>Delivery Boy Payout Requests</h4>
                            <p>Manage payout requests from delivery boys</p>
                        </div>
                        <a href="add_dboy_payout_request.php" class="btn-fz-primary">
                            <i class="fa fa-plus"></i> New Payout Request
                        </a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <!-- Filter Section -->
                            <div class="row mb-3">
                                <div class="col-md-12">
                                    <form method="GET" class="form-inline">
                                        <div class="form-group mr-3">
                                            <label for="status" class="mr-2">Status:</label>
                                            <select class="form-control" id="status" name="status" onchange="this.form.submit()">
                                                <option value="">All</option>
                                                <option value="pending" <?php echo (isset($_GET['status']) && $_GET['status'] === 'pending') ? 'selected' : ''; ?>>Pending</option>
                                                <option value="completed" <?php echo (isset($_GET['status']) && $_GET['status'] === 'completed') ? 'selected' : ''; ?>>Completed</option>
                                                <option value="rejected" <?php echo (isset($_GET['status']) && $_GET['status'] === 'rejected') ? 'selected' : ''; ?>>Rejected</option>
                                            </select>
                                        </div>
                                        <a href="list_dboy_payout_request.php" class="btn btn-secondary">Reset</a>
                                    </form>
                                </div>
                            </div>

                            <div class="table-responsive">
                                <table class="table table-striped" id="example">
                                    <thead>
                                        <tr style="background:#f8f9fa;">
                                            <th>Sr No.</th>
                                            <th>Request ID</th>
                                            <th>Delivery Boy</th>
                                            <th>Amount</th>
                                            <th>Payment Method</th>
                                            <th>Request Date</th>
                                            <th>Status</th>
                                            <th>Approved By</th>
                                            <th>Approval Date</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $status_filter = '';
                                        if(isset($_GET['status']) && !empty($_GET['status'])) {
                                            $status = mysqli_real_escape_string($mysqli, $_GET['status']);
                                            $status_filter = " AND prs.status='{$status}'";
                                        }
                                        
                                        $payouts = $mysqli->query("
                                            SELECT prs.*, tr.title as rider_name 
                                            FROM payout_ride_setting prs
                                            LEFT JOIN tbl_rider tr ON prs.rid = tr.id
                                            WHERE 1=1 {$status_filter}
                                            ORDER BY prs.r_date DESC
                                        ");
                                        
                                        $i = 0;
                                        while($payout = $payouts->fetch_assoc()) {
                                            $i++;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td><strong><?php echo isset($payout['rid_request_id']) ? $payout['rid_request_id'] : 'N/A'; ?></strong></td>
                                            <td><?php echo $payout['rider_name']; ?></td>
                                            <td><strong class="text-success"><?php echo number_format(floatval($payout['amt']), 2) . ' ' . $set['currency']; ?></strong></td>
                                            <td><?php echo !empty($payout['payment_method']) ? $payout['payment_method'] : (!empty($payout['p_by']) ? $payout['p_by'] : '-'); ?></td>
                                            <td><?php echo date("M d, Y h:i A", strtotime($payout['r_date'])); ?></td>
                                            <td>
                                                <?php 
                                                if($payout['status'] === 'pending') {
                                                    echo '<span class="badge badge-warning" style="padding:8px 15px;">⏳ Pending</span>';
                                                } elseif($payout['status'] === 'completed') {
                                                    echo '<span class="badge badge-success" style="padding:8px 15px;">✓ Completed</span>';
                                                } elseif($payout['status'] === 'rejected') {
                                                    echo '<span class="badge badge-danger" style="padding:8px 15px;">✗ Rejected</span>';
                                                } else {
                                                    echo '<span class="badge badge-secondary" style="padding:8px 15px;">'.ucfirst($payout['status']).'</span>';
                                                }
                                                ?>
                                            </td>
                                            <td><?php echo !empty($payout['p_by']) ? '<span class="badge badge-info">'.$payout['p_by'].'</span>' : '<span class="text-muted">-</span>'; ?></td>
                                            <td><?php echo !empty($payout['p_date']) ? date("M d, Y h:i A", strtotime($payout['p_date'])) : (!empty($payout['r_date']) ? date("M d, Y h:i A", strtotime($payout['r_date'])) : '-'); ?></td>
                                            <td>
                                                <?php if($payout['status'] === 'pending') { ?>
                                                    <button class="btn btn-sm btn-success" onclick="approvePayout(<?php echo $payout['id']; ?>)"><i class="fa fa-check"></i> Approve</button>
                                                    <button class="btn btn-sm btn-danger" onclick="rejectPayout(<?php echo $payout['id']; ?>)"><i class="fa fa-times"></i> Reject</button>
                                                <?php } else { ?>
                                                    <button class="btn btn-sm btn-info" onclick="viewDetails(<?php echo $payout['id']; ?>)"><i class="fa fa-eye"></i> View</button>
                                                <?php } ?>
                                            </td>
                                        </tr>
                                        <?php } ?>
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

    <script>
    function approvePayout(id) {
        if(confirm('Are you sure you want to approve this payout?')) {
            window.location.href = 'list_dboy_payout_request.php?action=approve&id=' + id;
        }
    }
    
    function rejectPayout(id) {
        var reason = prompt('Enter rejection reason:');
        if(reason) {
            window.location.href = 'list_dboy_payout_request.php?action=reject&id=' + id + '&reason=' + encodeURIComponent(reason);
        }
    }

    function viewDetails(id) {
        // navigate to the detail view page
        window.location.href = 'view_dboy_payout_request.php?id=' + id;
    }
    </script>
</body>
</html>
