<?php 
include 'include/main_header.php';
if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$success_msg = '';

// Fetch current value
$row = $mysqli->query("SELECT * FROM tbl_address_manager WHERE id=1")->fetch_assoc();

// Handle form submit
if(isset($_POST['save_address_link'])) {
    $link = mysqli_real_escape_string($mysqli, trim($_POST['add_address_link']));
    $mysqli->query("UPDATE tbl_address_manager SET add_address_link='".$link."' WHERE id=1");
    $row = $mysqli->query("SELECT * FROM tbl_address_manager WHERE id=1")->fetch_assoc();
    $success_msg = "Address link saved successfully!";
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
                            <h4 class="card-title">Address Manager</h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">

                                <?php if($success_msg): ?>
                                    <div class="alert alert-success alert-dismissible fade show">
                                        <?php echo $success_msg; ?>
                                        <button type="button" class="close" data-dismiss="alert">&times;</button>
                                    </div>
                                <?php endif; ?>

                                <form method="post">

                                    <h5 class="h5_set"><i class="fa fa-map-marker"></i> Add Address from Someone Else</h5>

                                    <div class="form-group">
                                        <label>Link</label>
                                        <input type="url" class="form-control" name="add_address_link"
                                            placeholder="https://example.com/add-address-form"
                                            value="<?php echo htmlspecialchars($row['add_address_link'] ?? ''); ?>">
                                        <small class="text-muted">
                                            This link will be shown in the app's Address Manager, allowing users to add an address for someone else. 
                                            Paste a Google Form link, web form URL, or any external link.
                                        </small>
                                    </div>

                                    <div class="col-12">
                                        <button type="submit" name="save_address_link" class="btn btn-primary mb-2">Save Link</button>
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
