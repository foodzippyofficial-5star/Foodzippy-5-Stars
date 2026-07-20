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
                        <h4>Membership Coupons</h4>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">Coupons</li>
                    </ol>
                </div>
            </div>

            <!-- Add Coupon -->
            <div class="row">
                <div class="col-xl-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>Add Membership Coupon</h4>
                            <p>Create and manage membership coupons</p>
                        </div>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <form method="post">
                                <div class="row">
                                    <div class="form-group col-md-2">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Coupon Code</label>
                                        <input type="text" class="form-control text-uppercase" name="coupon_code" placeholder="PLUS50" required>
                                    </div>

                                    <div class="form-group col-md-2">
                                        <label class="fz-form-label">Plan (Optional)</label>
                                        <select class="fz-form-control" name="plan_id">
                                            <option value="">All Plans</option>
                                            <?php
                                            $plans = $mysqli->query("SELECT id, plan_name FROM membership_plans WHERE status = 1");
                                            while($plan = $plans->fetch_assoc()) {
                                                echo '<option value="'.$plan['id'].'">'.$plan['plan_name'].'</option>';
                                            }
                                            ?>
                                        </select>
                                    </div>

                                    <div class="form-group col-md-2">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Type</label>
                                        <select class="fz-form-control" name="discount_type" required>
                                            <option value="fixed">Fixed (₹)</option>
                                            <option value="percentage">Percentage (%)</option>
                                        </select>
                                    </div>

                                    <div class="form-group col-md-2">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Value</label>
                                        <input type="number" step="0.01" class="fz-form-control" name="discount_value" required>
                                    </div>

                                    <div class="form-group col-md-2">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Valid From</label>
                                        <input type="date" class="fz-form-control" name="valid_from" required>
                                    </div>

                                    <div class="form-group col-md-2">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Valid To</label>
                                        <input type="date" class="fz-form-control" name="valid_to" required>
                                    </div>
                                </div>
                                <div class="row">
                                    <div class="col-md-12 text-right">
                                        <button type="submit" name="add_coupon" class="btn-fz-primary" style="min-width:140px; padding:10px 24px;">
                                            <i class="fa fa-plus"></i> Add Coupon
                                        </button>
                                    </div>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Coupons List -->
            <div class="row">
                <div class="col-12">
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <h4 class="mb-3">All Coupons</h4>
                            <div class="table-responsive">
                                <table class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Coupon Code</th>
                                            <th>Plan</th>
                                            <th>Discount</th>
                                            <th>Valid Period</th>
                                            <th>Status</th>
                                            <th>Actions</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $coupons = $mysqli->query("
                                            SELECT mc.*, mp.plan_name 
                                            FROM membership_coupons mc
                                            LEFT JOIN membership_plans mp ON mc.plan_id = mp.id
                                            ORDER BY mc.created_at DESC
                                        ");
                                        
                                        while($coupon = $coupons->fetch_assoc()) {
                                            $is_expired = (strtotime($coupon['valid_to']) < time());
                                        ?>
                                        <tr>
                                            <td>
                                                <strong class="badge badge-primary" style="font-size: 14px;">
                                                    <?php echo $coupon['coupon_code']; ?>
                                                </strong>
                                            </td>
                                            <td><?php echo $coupon['plan_name'] ?? 'All Plans'; ?></td>
                                            <td>
                                                <?php if($coupon['discount_type'] == 'percentage') { ?>
                                                    <span class="badge badge-warning"><?php echo $coupon['discount_value']; ?>% OFF</span>
                                                <?php } else { ?>
                                                    <span class="badge badge-success">₹<?php echo $coupon['discount_value']; ?> OFF</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <?php echo date('d M Y', strtotime($coupon['valid_from'])); ?> 
                                                <br>to<br>
                                                <?php echo date('d M Y', strtotime($coupon['valid_to'])); ?>
                                            </td>
                                            <td>
                                                <?php if($is_expired) { ?>
                                                    <span class="badge badge-danger">Expired</span>
                                                <?php } elseif($coupon['status'] == 1) { ?>
                                                    <span class="badge badge-success">Active</span>
                                                <?php } else { ?>
                                                    <span class="badge badge-secondary">Inactive</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <button class="btn-fz-danger btn-xs" onclick="deleteCoupon(<?php echo $coupon['id']; ?>)">
                                                    <i class="fa fa-trash"></i>
                                                </button>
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

    <?php 
    if(isset($_POST['add_coupon'])) {
        $coupon_code = strtoupper(mysqli_real_escape_string($mysqli, $_POST['coupon_code']));
        $plan_id = !empty($_POST['plan_id']) ? intval($_POST['plan_id']) : null;
        $discount_type = mysqli_real_escape_string($mysqli, $_POST['discount_type']);
        $discount_value = floatval($_POST['discount_value']);
        $valid_from = mysqli_real_escape_string($mysqli, $_POST['valid_from']);
        $valid_to = mysqli_real_escape_string($mysqli, $_POST['valid_to']);
        
        $insert = $mysqli->prepare("INSERT INTO membership_coupons (plan_id, coupon_code, discount_type, discount_value, valid_from, valid_to, status) VALUES (?, ?, ?, ?, ?, ?, 1)");
        $insert->bind_param("issdss", $plan_id, $coupon_code, $discount_type, $discount_value, $valid_from, $valid_to);
        
        if($insert->execute()) {
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Coupon created successfully!", "Success");
                setTimeout(function(){ location.reload(); }, 1500);
            });
            </script>
            <?php
        } else {
            ?>
            <script>
            $(document).ready(function() {
                toastr.error("Coupon code already exists!", "Error");
            });
            </script>
            <?php
        }
    }
    ?>

    <script>
    function deleteCoupon(id) {
        if(confirm('Delete this coupon?')) {
            $.post('api/delete_coupon.php', {id: id}, function(response) {
                if(response.ResponseCode == '200') {
                    toastr.success('Coupon deleted!');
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
