<?php
include 'include/main_header.php';
if($_SESSION['ltype'] == 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized');
}
?>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Referral Management</h4>
                        </div>
                        <div class="card-body">
                            <?php
                            $data = $mysqli->query("select scredit, rcredit from tbl_setting where id=1")->fetch_assoc();
                            ?>

                            <!-- Settings Section -->
                            <div class="row mb-4">
                                <div class="col-12">
                                    <h5 class="h5_set"><i class="fa fa-cog fa-spin"></i> Referral Settings</h5>
                                </div>
                                <div class="col-6">
                                    <form method="post">
                                        <div class="form-group">
                                            <label><span class="text-danger">*</span> New User Signup Bonus (₹)</label>
                                            <input type="number" class="form-control" placeholder="Amount user gets when they signup with a referral code" value="<?php echo $data['scredit'];?>" name="scredit" required>
                                            <small class="form-text text-muted">Amount credited to new user's wallet when they apply a referral code</small>
                                        </div>
                                    </form>
                                </div>
                                <div class="col-6">
                                    <form method="post">
                                        <div class="form-group">
                                            <label><span class="text-danger">*</span> Referrer Cashback Amount (₹)</label>
                                            <input type="number" class="form-control" placeholder="Amount referrer gets on first order of referred user" value="<?php echo $data['rcredit'];?>" name="rcredit" required>
                                            <small class="form-text text-muted">Amount credited to referrer's wallet when their referred user completes first order</small>
                                        </div>
                                    </form>
                                </div>
                                <div class="col-12">
                                    <form method="post">
                                        <input type="hidden" name="scredit" value="<?php echo $data['scredit'];?>">
                                        <input type="hidden" name="rcredit" value="<?php echo $data['rcredit'];?>">
                                        <button type="submit" name="edit_referral_settings" class="btn btn-primary">Update Settings</button>
                                    </form>
                                </div>
                            </div>

                            <hr>

                            <!-- Referral List Section -->
                            <div class="row">
                                <div class="col-12">
                                    <h5 class="h5_set"><i class="fa fa-users"></i> Users Who Used Referral Benefit</h5>
                                </div>
                            </div>

                            <div class="table-responsive">
                                <table class="table table-bordered table-striped table-hover">
                                    <thead class="table-light">
                                        <tr>
                                            <th>User Name</th>
                                            <th>Mobile</th>
                                            <th>Referral Code Used</th>
                                            <th>Date Applied</th>
                                            <th>Status</th>
                                            <th>Cashback Amount</th>
                                            <th>Cashback Date</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $referrals = $mysqli->query("SELECT r.*, u.name, u.mobile FROM tbl_referral r JOIN tbl_user u ON r.referred_uid = u.id ORDER BY r.applied_date DESC");
                                        if($referrals && $referrals->num_rows > 0) {
                                            while($row = $referrals->fetch_assoc()) {
                                                $status_badge = ($row['cashback_status'] == 'paid') ? '<span class="badge badge-success">Paid</span>' : '<span class="badge badge-warning">Pending</span>';
                                                echo '<tr>';
                                                echo '<td>'.htmlspecialchars($row['name']).'</td>';
                                                echo '<td>'.htmlspecialchars($row['mobile']).'</td>';
                                                echo '<td><code>'.htmlspecialchars($row['referral_code']).'</code></td>';
                                                echo '<td>'.date('d-m-Y H:i', strtotime($row['applied_date'])).'</td>';
                                                echo '<td>'.$status_badge.'</td>';
                                                echo '<td>₹'.htmlspecialchars($row['cashback_amount']).'</td>';
                                                echo '<td>'.($row['cashback_date'] ? date('d-m-Y H:i', strtotime($row['cashback_date'])) : '-').'</td>';
                                                echo '</tr>';
                                            }
                                        } else {
                                            echo '<tr><td colspan="7" class="text-center text-muted">No referral records found</td></tr>';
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

    <?php
    if(isset($_POST['edit_referral_settings'])) {
        $scredit = intval($_POST['scredit']);
        $rcredit = intval($_POST['rcredit']);

        $mysqli->query("UPDATE tbl_setting SET scredit=".$scredit.", rcredit=".$rcredit." WHERE id=1");

        if($mysqli->error) {
            echo '<script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Error updating settings: '.$mysqli->error.'", "Error", {timeOut: 5000});
            });
            </script>';
        } else {
            echo '<script type="text/javascript">
            $(document).ready(function() {
                toastr.success("Referral Settings Updated Successfully!!", "Settings", {
                    timeOut: 5000,
                    closeButton: true,
                    progressBar: true
                });
                setTimeout(function(){
                    window.location.href="referral.php"
                }, 2000);
            });
            </script>';
        }
    }
    ?>
</body>
</html>
