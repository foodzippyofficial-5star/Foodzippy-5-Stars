<?php 
include 'include/main_header.php';
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>Add Membership Plan</h4>
                            <p>Create a new membership plan with pricing and benefits</p>
                        </div>
                        <a href="list_membership_plans.php" class="btn-fz-outline">← Back</a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="basic-form">
                                <form method="post" enctype="multipart/form-data">
                                    <div class="row">
                                        <!-- Plan Name -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Plan Name</label>
                                            <input type="text" class="fz-form-control" name="plan_name" placeholder="Plus, Gold, Premium" required>
                                        </div>

                                        <!-- Plan Subtitle -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Plan Subtitle</label>
                                            <input type="text" class="fz-form-control" name="plan_subtitle" placeholder="Unlimited Benefits and Savings">
                                        </div>

                                        <!-- Duration -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Duration (Months)</label>
                                            <select class="fz-form-control" name="duration_months" required>
                                                <option value="">Select Duration</option>
                                                <option value="1">1 Month</option>
                                                <option value="3">3 Months</option>
                                                <option value="6">6 Months</option>
                                                <option value="12">12 Months</option>
                                            </select>
                                        </div>

                                        <!-- Original Price -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Original Price (₹)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="original_price" id="original_price" placeholder="399" required oninput="calculateSavings()">
                                        </div>

                                        <!-- Offer Price -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Offer Price (₹)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="offer_price" id="offer_price" placeholder="9" required oninput="calculateSavings()">
                                        </div>

                                        <!-- Savings (Auto-calculated) -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label">Savings (₹)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="savings" id="savings" readonly>
                                        </div>

                                        <!-- Status -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label">Status</label>
                                            <select class="fz-form-control" name="status">
                                                <option value="1">Active</option>
                                                <option value="0">Inactive</option>
                                            </select>
                                        </div>

                                        <!-- Sort Order -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label">Sort Order</label>
                                            <input type="number" class="fz-form-control" name="sort_order" value="0">
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-gift"></i> Discount Settings</h5>

                                    <div class="row">
                                        <!-- Free Delivery -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label">Free Delivery</label>
                                            <select class="fz-form-control" name="free_delivery">
                                                <option value="1">Yes</option>
                                                <option value="0">No</option>
                                            </select>
                                        </div>

                                        <!-- Min Order Amount -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label">Min Order for Free Delivery (₹)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="min_order_amount" value="149.00">
                                        </div>

                                        <!-- No Surge Fee -->
                                        <div class="form-group col-md-4">
                                            <label class="fz-form-label">No Surge Fee</label>
                                            <select class="fz-form-control" name="no_surge_fee">
                                                <option value="1">Yes</option>
                                                <option value="0">No</option>
                                            </select>
                                        </div>

                                        <!-- Discount Percentage -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Discount Percentage (%)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="discount_percentage" placeholder="30">
                                            <small class="text-muted">e.g., 30 for 30% discount</small>
                                        </div>

                                        <!-- Max Discount -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Max Discount Cap (₹)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="max_discount" placeholder="100">
                                            <small class="text-muted">Maximum discount limit</small>
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-utensils"></i> Pre-book Offer (Dine-in)</h5>

                                    <div class="row">
                                        <!-- Prebook Title -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Pre-book Offer Title</label>
                                            <input type="text" class="fz-form-control" name="prebook_offer_title" placeholder="Pre-book offers on dine-in">
                                        </div>

                                        <!-- Prebook Discount -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Pre-book Discount (%)</label>
                                            <input type="number" step="0.01" class="fz-form-control" name="prebook_discount" placeholder="50">
                                        </div>

                                        <!-- Prebook Image -->
                                        <div class="form-group col-md-12">
                                            <label class="fz-form-label">Pre-book Banner Image</label>
                                            <input type="file" class="fz-form-control" name="prebook_image" accept="image/*">
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-ticket-alt"></i> Coupon Settings</h5>

                                    <div class="row">
                                        <!-- Has Coupon -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Show Coupon Section</label>
                                            <select class="fz-form-control" name="has_coupon">
                                                <option value="1">Yes</option>
                                                <option value="0">No</option>
                                            </select>
                                        </div>

                                        <!-- Coupon Text -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Coupon Section Text</label>
                                            <input type="text" class="fz-form-control" name="coupon_text" placeholder="Redeem Swiggy One Membership Coupon">
                                        </div>
                                    </div>

                                    <hr>
                                    <h5 class="h5_set"><i class="fas fa-palette"></i> Display Settings</h5>

                                    <div class="row">
                                        <!-- Color Start -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Gradient Color Start</label>
                                            <input type="color" class="fz-form-control" name="color_start" value="#FF5722">
                                        </div>

                                        <!-- Color End -->
                                        <div class="form-group col-md-6">
                                            <label class="fz-form-label">Gradient Color End</label>
                                            <input type="color" class="fz-form-control" name="color_end" value="#FFA726">
                                        </div>

                                        <!-- Icon -->
                                        <div class="form-group col-md-12">
                                            <label class="fz-form-label">Plan Icon</label>
                                            <input type="file" class="fz-form-control" name="icon" accept="image/*">
                                        </div>
                                    </div>

                                    <div class="col-12">
                                        <button type="submit" name="add_plan" class="btn-fz-primary mb-2">Create Plan</button>
                                        <a href="list_membership_plans.php" class="btn-fz-outline mb-2">Cancel</a>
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
    if(isset($_POST['add_plan'])) {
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
        $prebook_image = null;
        if(!empty($_FILES['prebook_image']['name'])) {
            $prebook_image = 'images/membership/' . time() . '_prebook_' . $_FILES['prebook_image']['name'];
            move_uploaded_file($_FILES['prebook_image']['tmp_name'], $prebook_image);
        }
        
        // Handle icon upload
        $icon = null;
        if(!empty($_FILES['icon']['name'])) {
            $icon = 'images/membership/' . time() . '_icon_' . $_FILES['icon']['name'];
            move_uploaded_file($_FILES['icon']['tmp_name'], $icon);
        }
        
        $insert = $mysqli->prepare("INSERT INTO membership_plans 
            (plan_name, plan_subtitle, duration_months, original_price, offer_price, savings,
             free_delivery, min_order_amount, discount_percentage, max_discount, no_surge_fee,
             prebook_offer_title, prebook_discount, prebook_image,
             has_coupon, coupon_text, color_start, color_end, icon, status, sort_order)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
        
        $insert->bind_param("ssidddiiddissdsssssii",
            $plan_name, $plan_subtitle, $duration_months, $original_price, $offer_price, $savings,
            $free_delivery, $min_order_amount, $discount_percentage, $max_discount, $no_surge_fee,
            $prebook_offer_title, $prebook_discount, $prebook_image,
            $has_coupon, $coupon_text, $color_start, $color_end, $icon, $status, $sort_order
        );
        
        if($insert->execute()) {
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Membership Plan Created Successfully!", "Success");
                setTimeout(function(){ window.location.href="list_membership_plans.php"}, 2000);
            });
            </script>
            <?php
        } else {
            ?>
            <script>
            $(document).ready(function() {
                toastr.error("Failed to create plan!", "Error");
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
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
