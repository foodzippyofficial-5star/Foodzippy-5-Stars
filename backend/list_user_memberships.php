<?php 
include 'include/main_header.php';
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>User Memberships</h4>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">User Memberships</li>
                    </ol>
                </div>
            </div>

            <!-- Statistics -->
            <div class="row">
                <?php 
                $total = $mysqli->query("SELECT COUNT(*) as total FROM user_memberships")->fetch_assoc()['total'];
                $active = $mysqli->query("SELECT COUNT(*) as active FROM user_memberships WHERE status = 'active' AND end_date >= CURDATE()")->fetch_assoc()['active'];
                $expired = $mysqli->query("SELECT COUNT(*) as expired FROM user_memberships WHERE status = 'expired' OR end_date < CURDATE()")->fetch_assoc()['expired'];
                $revenue = $mysqli->query("SELECT SUM(paid_amount) as revenue FROM user_memberships WHERE status = 'active'")->fetch_assoc()['revenue'];
                ?>
                <div class="col-md-3">
                    <div class="card bg-primary text-white">
                        <div class="card-body">
                            <h3 class="text-white"><?php echo $total; ?></h3>
                            <p class="mb-0">Total Memberships</p>
                        </div>
                    </div>
                </div>
                <div class="col-md-3">
                    <div class="card bg-success text-white">
                        <div class="card-body">
                            <h3 class="text-white"><?php echo $active; ?></h3>
                            <p class="mb-0">Active Memberships</p>
                        </div>
                    </div>
                </div>
                <div class="col-md-3">
                    <div class="card bg-danger text-white">
                        <div class="card-body">
                            <h3 class="text-white"><?php echo $expired; ?></h3>
                            <p class="mb-0">Expired</p>
                        </div>
                    </div>
                </div>
                <div class="col-md-3">
                    <div class="card bg-info text-white">
                        <div class="card-body">
                            <h3 class="text-white">₹<?php echo number_format($revenue ?? 0, 2); ?></h3>
                            <p class="mb-0">Total Revenue</p>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Memberships List -->
            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>All User Memberships</h4>
                            <p>View and manage user memberships</p>
                        </div>
                        <div class="btn-group">
                            <a href="?filter=all" class="btn btn-sm btn-<?php echo (!isset($_GET['filter']) || $_GET['filter'] == 'all') ? 'fz-primary' : 'outline-primary'; ?>">All</a>
                            <a href="?filter=active" class="btn btn-sm btn-<?php echo (isset($_GET['filter']) && $_GET['filter'] == 'active') ? 'success' : 'outline-success'; ?>">Active</a>
                            <a href="?filter=expired" class="btn btn-sm btn-<?php echo (isset($_GET['filter']) && $_GET['filter'] == 'expired') ? 'danger' : 'outline-danger'; ?>">Expired</a>
                        </div>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>#</th>
                                            <th>User</th>
                                            <th>Plan</th>
                                            <th>Duration</th>
                                            <th>Amount</th>
                                            <th>Payment</th>
                                            <th>Status</th>
                                            <th>Actions</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $filter_sql = '';
                                        if(isset($_GET['filter'])) {
                                            if($_GET['filter'] == 'active') {
                                                $filter_sql = " AND um.status = 'active' AND um.end_date >= CURDATE()";
                                            } elseif($_GET['filter'] == 'expired') {
                                                $filter_sql = " AND (um.status = 'expired' OR um.end_date < CURDATE())";
                                            }
                                        }
                                        
                                        $memberships = $mysqli->query("
                                            SELECT um.*, 
                                                u.name as user_name, 
                                                u.mobile as user_mobile,
                                                mp.plan_name
                                            FROM user_memberships um
                                            LEFT JOIN tbl_user u ON um.user_id = u.id
                                            LEFT JOIN membership_plans mp ON um.plan_id = mp.id
                                            WHERE 1=1 $filter_sql
                                            ORDER BY um.created_at DESC
                                        ");
                                        
                                        while($membership = $memberships->fetch_assoc()) {
                                            $is_expired = (strtotime($membership['end_date']) < time());
                                        ?>
                                        <tr>
                                            <td><?php echo $membership['id']; ?></td>
                                            <td>
                                                <strong><?php echo htmlspecialchars($membership['user_name']); ?></strong><br>
                                                <small class="text-muted"><?php echo $membership['user_mobile']; ?></small>
                                            </td>
                                            <td>
                                                <span class="badge badge-primary"><?php echo $membership['plan_name']; ?></span>
                                            </td>
                                            <td>
                                                <?php echo date('d M Y', strtotime($membership['start_date'])); ?><br>
                                                <small>to</small><br>
                                                <?php echo date('d M Y', strtotime($membership['end_date'])); ?>
                                            </td>
                                            <td>
                                                <strong class="text-success">₹<?php echo number_format($membership['paid_amount'], 2); ?></strong>
                                            </td>
                                            <td>
                                                <span class="badge badge-dark"><?php echo strtoupper($membership['payment_method']); ?></span><br>
                                                <small><?php echo $membership['transaction_no']; ?></small>
                                            </td>
                                            <td>
                                                <?php if($is_expired) { ?>
                                                    <span class="badge badge-danger">Expired</span>
                                                <?php } elseif($membership['status'] == 'active') { ?>
                                                    <span class="badge badge-success">Active</span>
                                                <?php } elseif($membership['status'] == 'cancelled') { ?>
                                                    <span class="badge badge-warning">Cancelled</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <?php if($membership['status'] == 'active' && !$is_expired) { ?>
                                                <button class="btn-fz-danger btn-xs" onclick="cancelMembership(<?php echo $membership['id']; ?>)">
                                                    <i class="fa fa-times"></i> Cancel
                                                </button>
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

    <script>
    function cancelMembership(id) {
        if(confirm('Cancel this membership?')) {
            $.post('api/cancel_membership.php', {id: id}, function(response) {
                if(response.ResponseCode == '200') {
                    toastr.success('Membership cancelled!');
                    setTimeout(function(){ location.reload(); }, 1500);
                } else {
                    toastr.error(response.ResponseMsg);
                }
            }, 'json');
        }
    }
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
