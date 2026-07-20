<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

// Get restaurant ID from session
$restaurant_id = $sdata['id'];

// Fetch existing settings
$settings_query = $mysqli->query("SELECT * FROM tbl_dine_settings WHERE rest_id = ".$restaurant_id."");
if($settings_query->num_rows > 0) {
    $settings = $settings_query->fetch_assoc();
} else {
    // Default values
    $settings = array(
        'is_dine_booking_enabled' => 1,
        'lunch_start_time' => '12:00:00',
        'lunch_end_time' => '15:30:00',
        'lunch_per_guest_amount' => 299.00,
        'dinner_start_time' => '19:00:00',
        'dinner_end_time' => '23:00:00',
        'dinner_per_guest_amount' => 499.00,
        'max_guests_per_booking' => 10,
        'advance_booking_days' => 30,
        'min_booking_hours' => 2,
        'allow_cancellation' => 1,
        'cancellation_hours' => 4,
        'require_advance_payment' => 1,
        'advance_payment_percent' => 50.00,
        'tax_percent' => 5.00
    );
}

// Handle form submission
if(isset($_POST['save_settings'])) {
    $is_dine_booking_enabled = isset($_POST['is_dine_booking_enabled']) ? 1 : 0;
    $lunch_start_time = $mysqli->real_escape_string($_POST['lunch_start_time']);
    $lunch_end_time = $mysqli->real_escape_string($_POST['lunch_end_time']);
    $lunch_per_guest_amount = floatval($_POST['lunch_per_guest_amount']);
    $dinner_start_time = $mysqli->real_escape_string($_POST['dinner_start_time']);
    $dinner_end_time = $mysqli->real_escape_string($_POST['dinner_end_time']);
    $dinner_per_guest_amount = floatval($_POST['dinner_per_guest_amount']);
    $max_guests_per_booking = intval($_POST['max_guests_per_booking']);
    $advance_booking_days = intval($_POST['advance_booking_days']);
    $min_booking_hours = intval($_POST['min_booking_hours']);
    $allow_cancellation = isset($_POST['allow_cancellation']) ? 1 : 0;
    $cancellation_hours = intval($_POST['cancellation_hours']);
    $require_advance_payment = isset($_POST['require_advance_payment']) ? 1 : 0;
    $advance_payment_percent = floatval($_POST['advance_payment_percent']);
    $tax_percent = floatval($_POST['tax_percent']);
    
    // Check if settings exist
    $check = $mysqli->query("SELECT id FROM tbl_dine_settings WHERE rest_id = ".$restaurant_id."");
    
    if($check->num_rows > 0) {
        // Update
        $update = $mysqli->query("UPDATE tbl_dine_settings SET 
            is_dine_booking_enabled = ".$is_dine_booking_enabled.",
            lunch_start_time = '".$lunch_start_time."',
            lunch_end_time = '".$lunch_end_time."',
            lunch_per_guest_amount = ".$lunch_per_guest_amount.",
            dinner_start_time = '".$dinner_start_time."',
            dinner_end_time = '".$dinner_end_time."',
            dinner_per_guest_amount = ".$dinner_per_guest_amount.",
            max_guests_per_booking = ".$max_guests_per_booking.",
            advance_booking_days = ".$advance_booking_days.",
            min_booking_hours = ".$min_booking_hours.",
            allow_cancellation = ".$allow_cancellation.",
            cancellation_hours = ".$cancellation_hours.",
            require_advance_payment = ".$require_advance_payment.",
            advance_payment_percent = ".$advance_payment_percent.",
            tax_percent = ".$tax_percent."
            WHERE rest_id = ".$restaurant_id."");
        
        if($update) {
            $success_msg = "Settings updated successfully!";
        }
    } else {
        // Insert
        $insert = $mysqli->query("INSERT INTO tbl_dine_settings 
            (rest_id, is_dine_booking_enabled, lunch_start_time, lunch_end_time, lunch_per_guest_amount, 
            dinner_start_time, dinner_end_time, dinner_per_guest_amount, max_guests_per_booking, 
            advance_booking_days, min_booking_hours, allow_cancellation, cancellation_hours, 
            require_advance_payment, advance_payment_percent, tax_percent) 
            VALUES 
            (".$restaurant_id.", ".$is_dine_booking_enabled.", '".$lunch_start_time."', '".$lunch_end_time."', ".$lunch_per_guest_amount.", 
            '".$dinner_start_time."', '".$dinner_end_time."', ".$dinner_per_guest_amount.", ".$max_guests_per_booking.", 
            ".$advance_booking_days.", ".$min_booking_hours.", ".$allow_cancellation.", ".$cancellation_hours.", 
            ".$require_advance_payment.", ".$advance_payment_percent.", ".$tax_percent.")");
        
        if($insert) {
            $success_msg = "Settings saved successfully!";
            // Refresh settings
            $settings_query = $mysqli->query("SELECT * FROM tbl_dine_settings WHERE rest_id = ".$restaurant_id."");
            $settings = $settings_query->fetch_assoc();
        }
    }
}
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            
            <!-- Page Header -->
            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>Dine-In Booking Settings</h4>
                        <p class="mb-0">Configure your table booking settings</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">Dine-In Settings</li>
                    </ol>
                </div>
            </div>

            <?php if(isset($success_msg)) { ?>
            <div class="alert alert-success alert-dismissible fade show">
                <svg viewBox="0 0 24 24" width="24" height="24" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round" class="mr-2"><polyline points="9 11 12 14 22 4"></polyline><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"></path></svg>
                <strong>Success!</strong> <?php echo $success_msg; ?>
                <button type="button" class="close h-100" data-dismiss="alert" aria-label="Close"><span><i class="mdi mdi-close"></i></span></button>
            </div>
            <?php } ?>

            <form method="POST">
                <div class="row">
                    
                    <!-- General Settings -->
                    <div class="col-xl-6 col-lg-6">
                        <div class="card">
                            <div class="card-header">
                                <h4 class="card-title">General Settings</h4>
                            </div>
                            <div class="card-body">
                                
                                <div class="form-group">
                                    <div class="custom-control custom-switch">
                                        <input type="checkbox" class="custom-control-input" id="is_dine_booking_enabled" name="is_dine_booking_enabled" <?php echo $settings['is_dine_booking_enabled'] ? 'checked' : ''; ?>>
                                        <label class="custom-control-label" for="is_dine_booking_enabled">
                                            <strong>Enable Dine-In Booking</strong>
                                        </label>
                                    </div>
                                    <small class="text-muted">Allow customers to book tables online</small>
                                </div>

                                <div class="form-group">
                                    <label>Maximum Guests Per Booking <span class="text-danger">*</span></label>
                                    <input type="number" class="form-control" name="max_guests_per_booking" value="<?php echo $settings['max_guests_per_booking']; ?>" required>
                                    <small class="text-muted">Maximum number of people allowed in single booking</small>
                                </div>

                                <div class="form-group">
                                    <label>Advance Booking Days <span class="text-danger">*</span></label>
                                    <input type="number" class="form-control" name="advance_booking_days" value="<?php echo $settings['advance_booking_days']; ?>" required>
                                    <small class="text-muted">How many days in advance customers can book</small>
                                </div>

                                <div class="form-group">
                                    <label>Minimum Booking Hours <span class="text-danger">*</span></label>
                                    <input type="number" class="form-control" name="min_booking_hours" value="<?php echo $settings['min_booking_hours']; ?>" required>
                                    <small class="text-muted">Minimum hours before the booking time</small>
                                </div>

                            </div>
                        </div>
                    </div>

                    <!-- Lunch Settings -->
                    <div class="col-xl-6 col-lg-6">
                        <div class="card">
                            <div class="card-header bg-warning">
                                <h4 class="card-title text-white"><i class="la la-sun"></i> Lunch Settings</h4>
                            </div>
                            <div class="card-body">
                                
                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label>Start Time <span class="text-danger">*</span></label>
                                            <input type="time" class="form-control" name="lunch_start_time" value="<?php echo $settings['lunch_start_time']; ?>" required>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label>End Time <span class="text-danger">*</span></label>
                                            <input type="time" class="form-control" name="lunch_end_time" value="<?php echo $settings['lunch_end_time']; ?>" required>
                                        </div>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label>Per Guest Amount (₹) <span class="text-danger">*</span></label>
                                    <div class="input-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">₹</span>
                                        </div>
                                        <input type="number" step="0.01" class="form-control" name="lunch_per_guest_amount" value="<?php echo $settings['lunch_per_guest_amount']; ?>" required>
                                    </div>
                                    <small class="text-muted">Price per person for lunch</small>
                                </div>

                            </div>
                        </div>
                    </div>

                    <!-- Dinner Settings -->
                    <div class="col-xl-6 col-lg-6">
                        <div class="card">
                            <div class="card-header bg-primary">
                                <h4 class="card-title text-white"><i class="la la-moon"></i> Dinner Settings</h4>
                            </div>
                            <div class="card-body">
                                
                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label>Start Time <span class="text-danger">*</span></label>
                                            <input type="time" class="form-control" name="dinner_start_time" value="<?php echo $settings['dinner_start_time']; ?>" required>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label>End Time <span class="text-danger">*</span></label>
                                            <input type="time" class="form-control" name="dinner_end_time" value="<?php echo $settings['dinner_end_time']; ?>" required>
                                        </div>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label>Per Guest Amount (₹) <span class="text-danger">*</span></label>
                                    <div class="input-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">₹</span>
                                        </div>
                                        <input type="number" step="0.01" class="form-control" name="dinner_per_guest_amount" value="<?php echo $settings['dinner_per_guest_amount']; ?>" required>
                                    </div>
                                    <small class="text-muted">Price per person for dinner</small>
                                </div>

                            </div>
                        </div>
                    </div>

                    <!-- Payment & Cancellation -->
                    <div class="col-xl-6 col-lg-6">
                        <div class="card">
                            <div class="card-header bg-success">
                                <h4 class="card-title text-white"><i class="la la-rupee"></i> Payment & Cancellation</h4>
                            </div>
                            <div class="card-body">
                                
                                <div class="form-group">
                                    <label>Tax Percentage (%) <span class="text-danger">*</span></label>
                                    <div class="input-group">
                                        <input type="number" step="0.01" class="form-control" name="tax_percent" value="<?php echo $settings['tax_percent']; ?>" required>
                                        <div class="input-group-append">
                                            <span class="input-group-text">%</span>
                                        </div>
                                    </div>
                                    <small class="text-muted">GST/Tax percentage on booking</small>
                                </div>

                                <div class="form-group">
                                    <div class="custom-control custom-switch">
                                        <input type="checkbox" class="custom-control-input" id="require_advance_payment" name="require_advance_payment" <?php echo $settings['require_advance_payment'] ? 'checked' : ''; ?>>
                                        <label class="custom-control-label" for="require_advance_payment">
                                            <strong>Require Advance Payment</strong>
                                        </label>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label>Advance Payment Percentage (%) <span class="text-danger">*</span></label>
                                    <div class="input-group">
                                        <input type="number" step="0.01" class="form-control" name="advance_payment_percent" value="<?php echo $settings['advance_payment_percent']; ?>" required>
                                        <div class="input-group-append">
                                            <span class="input-group-text">%</span>
                                        </div>
                                    </div>
                                    <small class="text-muted">Percentage of total amount to be paid in advance</small>
                                </div>

                                <hr>

                                <div class="form-group">
                                    <div class="custom-control custom-switch">
                                        <input type="checkbox" class="custom-control-input" id="allow_cancellation" name="allow_cancellation" <?php echo $settings['allow_cancellation'] ? 'checked' : ''; ?>>
                                        <label class="custom-control-label" for="allow_cancellation">
                                            <strong>Allow Cancellation</strong>
                                        </label>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label>Free Cancellation Hours <span class="text-danger">*</span></label>
                                    <input type="number" class="form-control" name="cancellation_hours" value="<?php echo $settings['cancellation_hours']; ?>" required>
                                    <small class="text-muted">Hours before booking time for free cancellation</small>
                                </div>

                            </div>
                        </div>
                    </div>

                    <!-- Action Buttons -->
                    <div class="col-12">
                        <div class="card">
                            <div class="card-body text-center">
                                <button type="submit" name="save_settings" class="btn btn-primary btn-lg px-5">
                                    <i class="la la-save"></i> Save Settings
                                </button>
                                <a href="dine_bookings.php" class="btn btn-info btn-lg px-5 ml-2">
                                    <i class="la la-list"></i> View Bookings
                                </a>
                            </div>
                        </div>
                    </div>

                </div>
            </form>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
