<?php 
include 'include/main_header.php';

$plan_id = isset($_GET['id']) ? intval($_GET['id']) : 0;

if($plan_id == 0) {
    header('Location: list_membership_plans.php');
    exit;
}

// Get plan details
$plan = $mysqli->query("SELECT * FROM membership_plans WHERE id = $plan_id")->fetch_assoc();

if(!$plan) {
    header('Location: list_membership_plans.php');
    exit;
}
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
                        <h4>Edit Membership Plan</h4>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="list_membership_plans.php">Membership Plans</a></li>
                        <li class="breadcrumb-item active">Edit Plan</li>
                    </ol>
                </div>
            </div>

            <div class="row">
                <div class="col-xl-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Plan Details</h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">
                                <form method="post" enctype="multipart/form-data">
                                    <div class="row">
                                        <!-- Plan Name -->
                                        <div class="form-group col-md-6">
                                            <label><span class="text-danger">*</span> Plan Name</label>
                                            <input type="text" class="form-control" name="plan_name" value="<?php echo htmlspecialchars($plan['plan_name']); ?>" required>
                                        </div>

                                        <!-- Plan Subtitle -->
                                        <div class="form-group col-md-6">
                                            <label>Plan Subtitle</label>
                                            <input type="text" class="form-control" name="plan_subtitle" value="<?php echo htmlspecialchars($plan['plan_subtitle']); ?>">
                                        </div>

                                        <!-- Duration -->
                                        <div class="form-group col-md-4">
                                            <label><span class="text-danger">*</span> Duration (Months)</label>
                                            <select class="form-control" name="duration_months" required>
                                                <option value="">Select Duration</option>
                                                <option value="1" <?php echo ($plan['duration_months'] == 1) ? 'selected' : ''; ?>>1 Month</option>
                                                <option value="3" <?php echo ($plan['duration_months'] == 3) ? 'selected' : ''; ?>>3 Months</option>
                                                <option value="6" <?php echo ($plan['duration_months'] == 6) ? 'selected' : ''; ?>>6 Months</option>
                                                <option value="12" <?php echo ($plan['duration_months'] == 12) ? 'selected' : ''; ?>>12 Months</option>
                                            </select>
                                        </div>

                                        <!-- Original Price -->
                                        <div class="form-group col-md-4">
                                            <label><span class="text-danger">*</span> Original Price (₹)</label>
                                            <input type="number" step="0.01" class="form-control" name="original_price" id="original_price" value="<?php echo $plan['original_price']; ?>" required oninput="calculateSavings()">
                                        </div>

                                        <!-- Offer Price -->
                                        <div class="form-group col-md-4">
                                            <label><span class="text-danger">*</span> Offer Price (₹)</label>
                                            <input type="number" step="0.01" class="form-control" name="offer_price" id="offer_price" value="<?php echo $plan['offer_price']; ?>" required oninput="calculateSavings()">
                                        </div>

                                        <!-- Savings (Auto-calculated) -->
                                        <div class="form-group col-md-4">
                                            <label>Savings (₹)</label>
                                            <input type="number" step="0.01" class="form-control" name="savings" id="savings" value="<?php echo $plan['savings']; ?>" readonly>
                                        </div>

                                        <!-- Status -->
                                        <div class="form-group col-md-4">
                                            <label>Status</label>
                                            <select class="form-control" name="status">
                                                <option value="1" <?php echo ($plan['status'] == 1) ? 'selected' : ''; ?>>Active</option>
                                                <option value="0" <?php echo ($plan['status'] == 0) ? 'selected' : ''; ?>>Inactive</option>
                                            </select>
                                        </div>

                                        <!-- Sort Order -->
                                        <div class="form-group col-md-4">
                                            <label>Sort Order</label>
                                            <input type="number" class="form-control" name="sort_order" value="<?php echo $plan['sort_order']; ?>">
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-gift"></i> Discount Settings</h5>

                                    <div class="row">
                                        <!-- Free Delivery -->
                                        <div class="form-group col-md-4">
                                            <label>Free Delivery</label>
                                            <select class="form-control" name="free_delivery">
                                                <option value="1" <?php echo ($plan['free_delivery'] == 1) ? 'selected' : ''; ?>>Yes</option>
                                                <option value="0" <?php echo ($plan['free_delivery'] == 0) ? 'selected' : ''; ?>>No</option>
                                            </select>
                                        </div>

                                        <!-- Min Order Amount -->
                                        <div class="form-group col-md-4">
                                            <label>Min Order for Free Delivery (₹)</label>
                                            <input type="number" step="0.01" class="form-control" name="min_order_amount" value="<?php echo $plan['min_order_amount']; ?>">
                                        </div>

                                        <!-- No Surge Fee -->
                                        <div class="form-group col-md-4">
                                            <label>No Surge Fee</label>
                                            <select class="form-control" name="no_surge_fee">
                                                <option value="1" <?php echo ($plan['no_surge_fee'] == 1) ? 'selected' : ''; ?>>Yes</option>
                                                <option value="0" <?php echo ($plan['no_surge_fee'] == 0) ? 'selected' : ''; ?>>No</option>
                                            </select>
                                        </div>

                                        <!-- Discount Percentage -->
                                        <div class="form-group col-md-6">
                                            <label>Discount Percentage (%)</label>
                                            <input type="number" step="0.01" class="form-control" name="discount_percentage" value="<?php echo $plan['discount_percentage']; ?>">
                                            <small class="text-muted">e.g., 30 for 30% discount</small>
                                        </div>

                                        <!-- Max Discount -->
                                        <div class="form-group col-md-6">
                                            <label>Max Discount Cap (₹)</label>
                                            <input type="number" step="0.01" class="form-control" name="max_discount" value="<?php echo $plan['max_discount']; ?>">
                                            <small class="text-muted">Maximum discount limit</small>
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-utensils"></i> Pre-book Offer (Dine-in)</h5>

                                    <div class="row">
                                        <!-- Prebook Title -->
                                        <div class="form-group col-md-6">
                                            <label>Pre-book Offer Title</label>
                                            <input type="text" class="form-control" name="prebook_offer_title" value="<?php echo htmlspecialchars($plan['prebook_offer_title']); ?>">
                                        </div>

                                        <!-- Prebook Discount -->
                                        <div class="form-group col-md-6">
                                            <label>Pre-book Discount (%)</label>
                                            <input type="number" step="0.01" class="form-control" name="prebook_discount" value="<?php echo $plan['prebook_discount']; ?>">
                                        </div>

                                        <!-- Current Prebook Image -->
                                        <?php if(!empty($plan['prebook_image'])) { ?>
                                        <div class="form-group col-md-12">
                                            <label>Current Pre-book Banner</label><br>
                                            <img src="<?php echo $plan['prebook_image']; ?>" alt="Banner" style="max-width: 300px; border: 1px solid #ddd; border-radius: 5px;">
                                        </div>
                                        <?php } ?>

                                        <!-- Prebook Image -->
                                        <div class="form-group col-md-12">
                                            <label>Pre-book Banner Image <?php echo !empty($plan['prebook_image']) ? '(Change)' : ''; ?></label>
                                            <input type="file" class="form-control" name="prebook_image" accept="image/*">
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-ticket-alt"></i> Coupon Settings</h5>

                                    <div class="row">
                                        <!-- Has Coupon -->
                                        <div class="form-group col-md-6">
                                            <label>Show Coupon Section</label>
                                            <select class="form-control" name="has_coupon">
                                                <option value="1" <?php echo ($plan['has_coupon'] == 1) ? 'selected' : ''; ?>>Yes</option>
                                                <option value="0" <?php echo ($plan['has_coupon'] == 0) ? 'selected' : ''; ?>>No</option>
                                            </select>
                                        </div>

                                        <!-- Coupon Text -->
                                        <div class="form-group col-md-6">
                                            <label>Coupon Section Text</label>
                                            <input type="text" class="form-control" name="coupon_text" value="<?php echo htmlspecialchars($plan['coupon_text']); ?>">
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-palette"></i> Display Settings</h5>

                                    <div class="row">
                                        <!-- Color Start -->
                                        <div class="form-group col-md-6">
                                            <label>Gradient Color Start</label>
                                            <input type="color" class="form-control" name="color_start" value="<?php echo $plan['color_start']; ?>">
                                        </div>

                                        <!-- Color End -->
                                        <div class="form-group col-md-6">
                                            <label>Gradient Color End</label>
                                            <input type="color" class="form-control" name="color_end" value="<?php echo $plan['color_end']; ?>">
                                        </div>

                                        <!-- Current Icon -->
                                        <?php if(!empty($plan['icon'])) { ?>
                                        <div class="form-group col-md-12">
                                            <label>Current Icon</label><br>
                                            <img src="<?php echo $plan['icon']; ?>" alt="Icon" style="max-width: 100px; border: 1px solid #ddd; border-radius: 5px;">
                                        </div>
                                        <?php } ?>

                                        <!-- Icon -->
                                        <div class="form-group col-md-12">
                                            <label>Plan Icon <?php echo !empty($plan['icon']) ? '(Change)' : ''; ?></label>
                                            <input type="file" class="form-control" name="icon" accept="image/*">
                                        </div>

                                        <!-- Color Preview -->
                                        <div class="form-group col-md-12">
                                            <label>Color Preview</label>
                                            <div id="color-preview" style="height: 80px; border-radius: 10px; display: flex; align-items: center; justify-content: center; color: white; font-size: 24px; font-weight: bold;">
                                                <?php echo htmlspecialchars($plan['plan_name']); ?>
                                            </div>
                                        </div>
                                    </div>

                                    <div class="col-12">
                                        <button type="submit" name="update_plan" class="btn btn-primary mb-2">
                                            <i class="fa fa-save"></i> Update Plan
                                        </button>
                                        <a href="list_membership_plans.php" class="btn btn-secondary mb-2">
                                            <i class="fa fa-arrow-left"></i> Cancel
                                        </a>
                                        <a href="manage_benefits.php?plan_id=<?php echo $plan_id; ?>" class="btn btn-info mb-2">
                                            <i class="fa fa-list"></i> Manage Benefits
                                        </a>
                                    </div>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php 
    if(isset($_POST['update_plan'])) {
        $plan_name = mysqli_real_escape_string($mysqli, $_POST['plan_name']);
        $plan_subtitle = mysqli_real_escape_string($mysqli, $_POST['plan_subtitle']);
        $duration_months = intval($_POST['duration_months']);
        $original_price = floatval($_POST['original_price']);
        $offer_price = floatval($_POST['offer_price']);
        $savings = floatval($_POST['savings']);
        
        $free_delivery = intval($_POST['free_delivery']);
        $min_order_amount = floatval($_POST['min_order_amount']);
        $discount_percentage = !empty($_POST['discount_percentage']) ? floatval($_POST['discount_percentage']) : null;
        $max_discount = !empty($_POST['max_discount']) ? floatval($_POST['max_discount']) : null;
        $no_surge_fee = intval($_POST['no_surge_fee']);
        
        $prebook_offer_title = mysqli_real_escape_string($mysqli, $_POST['prebook_offer_title']);
        $prebook_discount = !empty($_POST['prebook_discount']) ? floatval($_POST['prebook_discount']) : null;
        
        $has_coupon = intval($_POST['has_coupon']);
        $coupon_text = mysqli_real_escape_string($mysqli, $_POST['coupon_text']);
        
        $color_start = mysqli_real_escape_string($mysqli, $_POST['color_start']);
        $color_end = mysqli_real_escape_string($mysqli, $_POST['color_end']);
        $status = intval($_POST['status']);
        $sort_order = intval($_POST['sort_order']);
        
        // Handle prebook image upload
        $prebook_image = $plan['prebook_image'];
        if(!empty($_FILES['prebook_image']['name'])) {
            // Create directory if not exists
            if(!is_dir('images/membership')) {
                mkdir('images/membership', 0777, true);
            }
            $prebook_image = 'images/membership/' . time() . '_prebook_' . $_FILES['prebook_image']['name'];
            move_uploaded_file($_FILES['prebook_image']['tmp_name'], $prebook_image);
            
            // Delete old image
            if(!empty($plan['prebook_image']) && file_exists($plan['prebook_image'])) {
                unlink($plan['prebook_image']);
            }
        }
        
        // Handle icon upload
        $icon = $plan['icon'];
        if(!empty($_FILES['icon']['name'])) {
            // Create directory if not exists
            if(!is_dir('images/membership')) {
                mkdir('images/membership', 0777, true);
            }
            $icon = 'images/membership/' . time() . '_icon_' . $_FILES['icon']['name'];
            move_uploaded_file($_FILES['icon']['tmp_name'], $icon);
            
            // Delete old icon
            if(!empty($plan['icon']) && file_exists($plan['icon'])) {
                unlink($plan['icon']);
            }
        }
        
        $update = $mysqli->prepare("UPDATE membership_plans SET
            plan_name = ?, plan_subtitle = ?, duration_months = ?, original_price = ?, offer_price = ?, savings = ?,
            free_delivery = ?, min_order_amount = ?, discount_percentage = ?, max_discount = ?, no_surge_fee = ?,
            prebook_offer_title = ?, prebook_discount = ?, prebook_image = ?,
            has_coupon = ?, coupon_text = ?, color_start = ?, color_end = ?, icon = ?, status = ?, sort_order = ?
            WHERE id = ?");

        $update->bind_param("ssidddidddssdssiisssiii",
            $plan_name, $plan_subtitle, $duration_months, $original_price, $offer_price, $savings,
            $free_delivery, $min_order_amount, $discount_percentage, $max_discount, $no_surge_fee,
            $prebook_offer_title, $prebook_discount, $prebook_image,
            $has_coupon, $coupon_text, $color_start, $color_end, $icon, $status, $sort_order,
            $plan_id
        );
        
        if($update->execute()) {
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Membership Plan Updated Successfully!", "Success");
                setTimeout(function(){ window.location.href="list_membership_plans.php"}, 2000);
            });
            </script>
            <?php
        } else {
            ?>
            <script>
            $(document).ready(function() {
                toastr.error("Failed to update plan!", "Error");
            });
            </script>
            <?php
        }
    }
    ?>

    <script>
    function calculateSavings() {
        const original = parseFloat(document.getElementById('original_price').value) || 0;
        const offer = parseFloat(document.getElementById('offer_price').value) || 0;
        const savings = original - offer;
        document.getElementById('savings').value = savings.toFixed(2);
    }

    // Update color preview
    function updateColorPreview() {
        const colorStart = $('input[name="color_start"]').val();
        const colorEnd = $('input[name="color_end"]').val();
        $('#color-preview').css('background', `linear-gradient(135deg, ${colorStart} 0%, ${colorEnd} 100%)`);
    }

    $(document).ready(function() {
        // Initial color preview
        updateColorPreview();
        
        // Update preview on color change
        $('input[name="color_start"], input[name="color_end"]').on('change', updateColorPreview);
    });
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
