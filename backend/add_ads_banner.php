<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}

// Create upload directory if missing
$upload_dir = 'images/ads_banner/';
if(!is_dir($upload_dir)) { mkdir($upload_dir, 0755, true); }

$banner_types = [
    'home'         => 'Home',
    'flash'        => 'Flash',
    'high-protein' => 'High Protein',
    'cart'         => 'Cart',
];

$is_edit = isset($_GET['id']) && intval($_GET['id']) > 0;
$edit_id = $is_edit ? intval($_GET['id']) : 0;
$data = [];
if($is_edit) {
    $res = $mysqli->query("SELECT * FROM tbl_ads_banner WHERE id = $edit_id");
    if($res && $res->num_rows > 0) {
        $data = $res->fetch_assoc();
    } else {
        header('Location: list_ads_banner.php');
        exit;
    }
}
?>
<body>
<?php include 'include/nav_header.php';?>
<?php include 'include/header.php';?>
<?php include 'include/sidebar.php';?>

<div class="content-body">
    <div class="container-fluid">
        <div class="fz-page-header">
            <div>
                <h4><?php echo $is_edit ? 'Edit Ads Banner' : 'Add Ads Banner'; ?></h4>
                <p>Fill in the banner details</p>
            </div>
            <a href="list_ads_banner.php" class="btn-fz-outline">← Back to List</a>
        </div>

        <div class="fz-card">
            <div class="fz-card-body">
                <form method="post" enctype="multipart/form-data">

                    <div class="form-group">
                        <label class="fz-form-label">Banner Title <span class="text-danger">*</span></label>
                        <input type="text" class="fz-form-control" name="title"
                            value="<?php echo htmlspecialchars((string)($data['title'] ?? ''), ENT_QUOTES, 'UTF-8'); ?>"
                            placeholder="Enter banner title" required>
                    </div>

                    <div class="form-group">
                        <label class="fz-form-label">Upload Banner Image <?php echo !$is_edit ? '<span class="text-danger">*</span>' : ''; ?></label>
                        <input type="file" class="fz-form-control" name="banner_img" accept="image/*" <?php echo !$is_edit ? 'required' : ''; ?>>
                        <small class="text-muted">Recommended: 1200×400px or 3:1 ratio, JPG/PNG/WebP</small>
                        <?php if($is_edit && !empty($data['banner_img'])) { ?>
                        <div class="mt-2">
                            <img src="<?php echo htmlspecialchars($data['banner_img'], ENT_QUOTES, 'UTF-8'); ?>"
                                 alt="Current Banner" style="max-width:300px; height:100px; object-fit:cover; border-radius:8px; border:1px solid #e0e0e0;">
                            <div class="text-muted mt-1" style="font-size:12px;">Current image — leave file empty to keep it</div>
                        </div>
                        <?php } ?>
                    </div>

                    <div class="form-group">
                        <label class="fz-form-label">Banner Type <span class="text-danger">*</span></label>
                        <select name="banner_type" class="fz-form-control" required>
                            <?php foreach($banner_types as $val => $label) { ?>
                            <option value="<?php echo $val; ?>" <?php echo (isset($data['banner_type']) && $data['banner_type'] === $val) ? 'selected' : ''; ?>>
                                <?php echo $label; ?>
                            </option>
                            <?php } ?>
                        </select>
                        <small class="text-muted">App developer can filter banners by this type to display in the right section</small>
                    </div>

                    <div class="form-group">
                        <label class="fz-form-label">Display Order <span class="text-danger">*</span></label>
                        <input type="number" class="fz-form-control" name="display_order"
                            value="<?php echo isset($data['display_order']) ? intval($data['display_order']) : 1; ?>"
                            placeholder="Enter display order" min="1" step="1" required style="max-width:200px;">
                        <small class="text-muted">Lower number = shown first (1 is highest priority)</small>
                    </div>

                    <div class="form-group">
                        <label class="fz-form-label">Zippy Cafe Banner</label>
                        <select name="is_zippy_cafe" class="fz-form-control" style="max-width:200px;">
                            <option value="0" <?php echo (!isset($data['is_zippy_cafe']) || $data['is_zippy_cafe'] == 0) ? 'selected' : ''; ?>>No (Normal Banner)</option>
                            <option value="1" <?php echo (isset($data['is_zippy_cafe']) && $data['is_zippy_cafe'] == 1) ? 'selected' : ''; ?>>Yes (Zippy Cafe Banner)</option>
                        </select>
                        <small class="text-muted">Select "Yes" to show this banner only in the Zippy Cafe section of the app.</small>
                    </div>

                    <div class="form-group">
                        <label class="fz-form-label">Banner Status <span class="text-danger">*</span></label>
                        <select name="status" class="fz-form-control" required style="max-width:200px;">
                            <option value="1" <?php echo (!isset($data['status']) || $data['status'] == 1) ? 'selected' : ''; ?>>Active</option>
                            <option value="0" <?php echo (isset($data['status']) && $data['status'] == 0) ? 'selected' : ''; ?>>Inactive</option>
                        </select>
                    </div>

                    <div class="col-12 pl-0">
                        <button type="submit" name="<?php echo $is_edit ? 'edit_banner' : 'add_banner'; ?>" class="btn-fz-primary mb-2">
                            <?php echo $is_edit ? 'Update Banner' : 'Add Banner'; ?>
                        </button>
                    </div>

                </form>
            </div>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php';?>

<?php
// ── ADD ──────────────────────────────────────────────────────────────────────
if(isset($_POST['add_banner'])) {
    $title         = mysqli_real_escape_string($mysqli, trim($_POST['title']));
    $banner_type   = mysqli_real_escape_string($mysqli, $_POST['banner_type']);
    $display_order = max(1, intval($_POST['display_order']));
    $status        = intval($_POST['status']);
    $is_zippy_cafe = isset($_POST['is_zippy_cafe']) ? intval($_POST['is_zippy_cafe']) : 0;

    if(empty($title)) {
        $msg_type = 'error'; $msg = 'Banner title is required.';
    } elseif(empty($_FILES['banner_img']['name'])) {
        $msg_type = 'error'; $msg = 'Please upload a banner image.';
    } else {
        $ext = strtolower(pathinfo($_FILES['banner_img']['name'], PATHINFO_EXTENSION));
        $allowed = ['jpg','jpeg','png','webp','gif'];
        if(!in_array($ext, $allowed)) {
            $msg_type = 'error'; $msg = 'Invalid image format. Allowed: JPG, PNG, WebP, GIF.';
        } else {
            $newfilename = 'ads_' . round(microtime(true)) . '_' . rand(100,999) . '.' . $ext;
            $target_file = $upload_dir . $newfilename;
            if(move_uploaded_file($_FILES['banner_img']['tmp_name'], $target_file)) {
                $q = $mysqli->query("INSERT INTO tbl_ads_banner (title, banner_img, banner_type, display_order, status, is_zippy_cafe)
                    VALUES ('$title', '$target_file', '$banner_type', $display_order, $status, $is_zippy_cafe)");
                if($q) { $msg_type = 'success'; $msg = 'Ads Banner added successfully!'; $redirect = 'list_ads_banner.php'; }
                else    { $msg_type = 'error';   $msg = 'Database error: ' . $mysqli->error; }
            } else {
                $msg_type = 'error'; $msg = 'Failed to upload image. Check folder permissions.';
            }
        }
    }
}

// ── EDIT ─────────────────────────────────────────────────────────────────────
if(isset($_POST['edit_banner'])) {
    $title         = mysqli_real_escape_string($mysqli, trim($_POST['title']));
    $banner_type   = mysqli_real_escape_string($mysqli, $_POST['banner_type']);
    $display_order = max(1, intval($_POST['display_order']));
    $status        = intval($_POST['status']);
    $is_zippy_cafe = isset($_POST['is_zippy_cafe']) ? intval($_POST['is_zippy_cafe']) : 0;

    if(empty($title)) {
        $msg_type = 'error'; $msg = 'Banner title is required.';
    } else {
        if(!empty($_FILES['banner_img']['name'])) {
            $ext = strtolower(pathinfo($_FILES['banner_img']['name'], PATHINFO_EXTENSION));
            $allowed = ['jpg','jpeg','png','webp','gif'];
            if(!in_array($ext, $allowed)) {
                $msg_type = 'error'; $msg = 'Invalid image format. Allowed: JPG, PNG, WebP, GIF.';
                goto output_script;
            }
            $newfilename = 'ads_' . round(microtime(true)) . '_' . rand(100,999) . '.' . $ext;
            $target_file = $upload_dir . $newfilename;
            if(!move_uploaded_file($_FILES['banner_img']['tmp_name'], $target_file)) {
                $msg_type = 'error'; $msg = 'Failed to upload image.';
                goto output_script;
            }
            $img_sql = ", banner_img = '$target_file'";
        } else {
            $img_sql = '';
        }
        $q = $mysqli->query("UPDATE tbl_ads_banner SET
            title = '$title', banner_type = '$banner_type',
            display_order = $display_order, status = $status,
            is_zippy_cafe = $is_zippy_cafe
            $img_sql WHERE id = $edit_id");
        if($q) { $msg_type = 'success'; $msg = 'Ads Banner updated successfully!'; $redirect = 'list_ads_banner.php'; }
        else    { $msg_type = 'error';   $msg = 'Database error: ' . $mysqli->error; }
    }
}

output_script:
if(isset($msg)) { ?>
<script>
$(document).ready(function() {
    toastr.<?php echo $msg_type; ?>("<?php echo addslashes($msg); ?>", "Ads Banner", {
        timeOut: 4000, closeButton: true, progressBar: true, tapToDismiss: false
    });
    <?php if(isset($redirect)) { ?>
    setTimeout(function() { window.location.href = "<?php echo $redirect; ?>"; }, 3000);
    <?php } ?>
});
</script>
<?php } ?>

</body>
</html>
