<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$restaurant_id = $sdata['id'];

// Only load banner if ?id= is passed (edit mode)
// Otherwise, show empty form for adding new banner
$existing_banner = null;
if(isset($_GET['id'])) {
    $edit_id = intval($_GET['id']);
    $bq = $mysqli->query("SELECT * FROM vendor_banners WHERE id=".$edit_id." AND rest_id=".$restaurant_id."");
    $existing_banner = ($bq->num_rows > 0) ? $bq->fetch_assoc() : null;
}

$success_msg = '';
$error_msg = '';

// Handle form submit
if(isset($_POST['save_vendor_banner'])) {
    $title  = $mysqli->real_escape_string(trim($_POST['title']));
    $status = intval($_POST['status']);

    if(empty($title)) {
        $error_msg = "Banner Title is required.";
    } else {
        $target_file = $existing_banner ? $existing_banner['img'] : '';

        // Handle image upload
        if(!empty($_FILES['banner_img']['name'])) {
            $target_dir = "images/vendor_banners/";
            $ext = pathinfo($_FILES['banner_img']['name'], PATHINFO_EXTENSION);
            $newfilename = 'vbanner_' . $restaurant_id . '_' . round(microtime(true)) . '.' . $ext;
            $target_file = $target_dir . $newfilename;

            // Check PHP file upload error code
            $fileError = isset($_FILES['banner_img']['error']) ? intval($_FILES['banner_img']['error']) : 0;
            if($fileError !== UPLOAD_ERR_OK) {
                $phpErrMsg = '';
                switch($fileError) {
                    case UPLOAD_ERR_INI_SIZE: $phpErrMsg = 'The uploaded file exceeds upload_max_filesize.'; break;
                    case UPLOAD_ERR_FORM_SIZE: $phpErrMsg = 'The uploaded file exceeds the MAX_FILE_SIZE directive that was specified in the HTML form.'; break;
                    case UPLOAD_ERR_PARTIAL: $phpErrMsg = 'The uploaded file was only partially uploaded.'; break;
                    case UPLOAD_ERR_NO_FILE: $phpErrMsg = 'No file was uploaded.'; break;
                    case UPLOAD_ERR_NO_TMP_DIR: $phpErrMsg = 'Missing a temporary folder.'; break;
                    case UPLOAD_ERR_CANT_WRITE: $phpErrMsg = 'Failed to write file to disk.'; break;
                    case UPLOAD_ERR_EXTENSION: $phpErrMsg = 'A PHP extension stopped the file upload.'; break;
                    default: $phpErrMsg = 'Unknown upload error code: '.$fileError; break;
                }
                $error_msg = 'Image upload error: ' . $phpErrMsg;
                $target_file = $existing_banner ? $existing_banner['img'] : '';
            } else {
                $allowed = ['jpg','jpeg','png','gif','webp'];
                if(!in_array(strtolower($ext), $allowed)) {
                    $error_msg = "Invalid image type. Allowed: jpg, jpeg, png, gif, webp.";
                    $target_file = $existing_banner ? $existing_banner['img'] : '';
                } else {
                    // Ensure target directory exists and is writable
                    if(!is_dir($target_dir)) {
                        @mkdir($target_dir, 0755, true);
                    }
                    $dirWritable = is_writable($target_dir);
                    if(!is_dir($target_dir) || !$dirWritable) {
                        $error_msg = 'Upload directory not available or not writable: ' . $target_dir . ' (exists=' . (is_dir($target_dir)?'1':'0') . ', writable=' . ($dirWritable? '1':'0') . ')';
                        $target_file = $existing_banner ? $existing_banner['img'] : '';
                    } else {
                        // Attempt move
                        if(!is_uploaded_file($_FILES['banner_img']['tmp_name']) || !move_uploaded_file($_FILES['banner_img']['tmp_name'], $target_file)) {
                            $error_msg = "Failed to move uploaded file. tmp_name: " . ($_FILES['banner_img']['tmp_name'] ?? 'n/a') . "; upload_max_filesize=" . ini_get('upload_max_filesize') . "; post_max_size=" . ini_get('post_max_size');
                            $target_file = $existing_banner ? $existing_banner['img'] : '';
                        }
                    }
                }
            }
        }

        if(empty($error_msg)) {
            if($existing_banner) {
                // Update existing
                $mysqli->query("UPDATE vendor_banners SET title='".$title."', img='".$target_file."', status=".$status." WHERE id=".$existing_banner['id']." AND rest_id=".$restaurant_id."");
                $success_msg = "Banner updated successfully!";
            } else {
                // Insert new
                if(empty($target_file)) {
                    $error_msg = "Please upload a banner image.";
                } else {
                    $mysqli->query("INSERT INTO vendor_banners (rest_id, title, img, status) VALUES (".$restaurant_id.", '".$title."', '".$target_file."', ".$status.")");
                    $success_msg = "Banner saved successfully!";
                }
            }

            if(empty($error_msg)) {
                // Refresh
                $bq2 = $mysqli->query("SELECT * FROM vendor_banners WHERE rest_id=".$restaurant_id." ORDER BY id DESC LIMIT 1");
                $existing_banner = ($bq2->num_rows > 0) ? $bq2->fetch_assoc() : null;
            }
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
                            <h4 class="card-title">
                                <?php echo $existing_banner ? 'Edit Home Banner' : 'Add Home Banner'; ?>
                            </h4>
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

                            <form method="post" enctype="multipart/form-data">

                                <div class="form-group">
                                    <label>Banner Title</label>
                                    <input type="text" class="form-control" name="title" placeholder="Enter banner title"
                                        value="<?php echo htmlspecialchars($existing_banner['title'] ?? ''); ?>" required>
                                </div>

                                <div class="form-group">
                                    <label>Banner Image</label>
                                    <?php if($existing_banner && !empty($existing_banner['img'])): ?>
                                        <div class="mb-2">
                                            <img src="<?php echo htmlspecialchars($existing_banner['img']); ?>" width="200px" height="80px">
                                            <p class="text-muted small mt-1">Current image. Upload a new one to replace it.</p>
                                        </div>
                                    <?php endif; ?>
                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Banner Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" class="custom-file-input" name="banner_img" accept="image/*"
                                                <?php echo !$existing_banner ? 'required' : ''; ?>>
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label>Banner Status</label>
                                    <select name="status" class="form-control" required>
                                        <option value="1" <?php echo (($existing_banner['status'] ?? 1) == 1) ? 'selected' : ''; ?>>Publish</option>
                                        <option value="0" <?php echo (($existing_banner['status'] ?? 1) == 0) ? 'selected' : ''; ?>>Unpublish</option>
                                    </select>
                                </div>

                                <div class="col-12">
                                    <button type="submit" name="save_vendor_banner" class="btn btn-primary mb-2">
                                        <?php echo $existing_banner ? 'Update Banner' : 'Add Banner'; ?>
                                    </button>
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

    <script>
    document.querySelector('.custom-file-input').addEventListener('change', function(e) {
        var fileName = e.target.files[0] ? e.target.files[0].name : 'Choose file';
        e.target.nextElementSibling.innerText = fileName;
    });
    </script>

</body>
</html>
