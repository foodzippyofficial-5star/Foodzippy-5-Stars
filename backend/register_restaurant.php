<?php 
include 'include/main_header.php';

// Admin-only check
if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$success_msg = '';
$error_msg = '';

// Check if table exists
$table_check = $mysqli->query("SHOW TABLES LIKE 'tbl_register_restaurant'")->num_rows;
if($table_check == 0) {
    $error_msg = "Database table 'tbl_register_restaurant' not found. Please run the migration script.";
}

// Fetch current value
$current_data = $mysqli->query("SELECT register_link FROM tbl_register_restaurant WHERE id=1");
if(!$current_data) {
    $error_msg = "Database error: " . $mysqli->error;
    $register_link = '';
} else {
    $row = $current_data->fetch_assoc();
    $register_link = $row['register_link'] ?? '';
}

// Handle form submit
if(isset($_POST['save_register_link'])) {
    $register_link = $mysqli->real_escape_string(trim($_POST['register_link']));

    $update_query = "UPDATE tbl_register_restaurant SET register_link='".$register_link."' WHERE id=1";
    $result = $mysqli->query($update_query);
    
    if(!$result) {
        $error_msg = "Failed to save: " . $mysqli->error;
    } else {
        // Re-fetch to confirm
        $current_data = $mysqli->query("SELECT register_link FROM tbl_register_restaurant WHERE id=1");
        if($current_data) {
            $row = $current_data->fetch_assoc();
            $register_link = $row['register_link'] ?? '';
            $success_msg = "Restaurant registration link saved successfully!";
        } else {
            $error_msg = "Saved but unable to verify: " . $mysqli->error;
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
            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Register as Restaurant</h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">

                                <?php if($success_msg): ?>
                                    <div class="alert alert-success alert-dismissible fade show">
                                        <?php echo $success_msg; ?>
                                        <button type="button" class="close" data-dismiss="alert">&times;</button>
                                    </div>
                                <?php endif; ?>

                                <?php if($error_msg): ?>
                                    <div class="alert alert-danger alert-dismissible fade show">
                                        <?php echo $error_msg; ?>
                                        <button type="button" class="close" data-dismiss="alert">&times;</button>
                                    </div>
                                <?php endif; ?>

                                <form method="post">

                                    <h5 class="h5_set"><i class="fa fa-building"></i> Restaurant Registration Form Link</h5>

                                    <div class="form-group">
                                        <label>Link</label>
                                        <input type="url" class="form-control" name="register_link"
                                            placeholder="https://example.com/register-restaurant"
                                            value="<?php echo htmlspecialchars($register_link); ?>">
                                        <small class="text-muted">
                                            This link will be shown in the app, allowing users to register as a restaurant partner. 
                                            Paste a Google Form link, web form URL, or any external registration link.
                                        </small>
                                    </div>

                                    <div class="col-12">
                                        <button type="submit" name="save_register_link" class="btn btn-primary mb-2">Save Link</button>
                                    </div>

                                </form>

                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

</body>
</html>
