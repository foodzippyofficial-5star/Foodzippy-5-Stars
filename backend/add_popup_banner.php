<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}

// Auto-create table if not exists
$mysqli->query("CREATE TABLE IF NOT EXISTS tbl_popup_banner (
    id          INT(11) AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    banner_img  VARCHAR(500) NOT NULL DEFAULT '',
    banner_type ENUM('general','link_to_restaurant') NOT NULL DEFAULT 'general',
    rest_id     INT(11) NOT NULL DEFAULT 0,
    status      TINYINT(1) NOT NULL DEFAULT 1,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

// Upload directory
$upload_dir = 'images/popup_banner/';
if(!is_dir($upload_dir)) { mkdir($upload_dir, 0755, true); }

$is_edit = isset($_GET['id']) && intval($_GET['id']) > 0;
$edit_id = $is_edit ? intval($_GET['id']) : 0;
$data    = [];

if($is_edit) {
    $res = $mysqli->query("SELECT * FROM tbl_popup_banner WHERE id = $edit_id");
    if($res && $res->num_rows > 0) {
        $data = $res->fetch_assoc();
    } else {
        header('Location: list_popup_banner.php');
        exit;
    }
}

// Fetch all active restaurants for the dropdown
$restaurants = [];
$rq = $mysqli->query("SELECT id, title FROM rest_details WHERE rstatus = 1 ORDER BY title ASC");
if($rq && $rq->num_rows > 0) {
    while($rr = $rq->fetch_assoc()) {
        $restaurants[] = $rr;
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
                <h4><?php echo $is_edit ? 'Edit Pop Up Banner' : 'Add Pop Up Banner'; ?></h4>
                <p>Fill in the popup banner details</p>
            </div>
            <a href="list_popup_banner.php" class="btn-fz-outline">← Back to List</a>
        </div>

        <div class="fz-card">
            <div class="fz-card-body">
                <form method="post" enctype="multipart/form-data" id="popupBannerForm">

                    <!-- Banner Title -->
                    <div class="form-group">
                        <label class="fz-form-label">Banner Title <span class="text-danger">*</span></label>
                        <input type="text" class="fz-form-control" name="title"
                            value="<?php echo htmlspecialchars((string)($data['title'] ?? ''), ENT_QUOTES, 'UTF-8'); ?>"
                            placeholder="Enter popup banner title" required>
                    </div>

                    <!-- Banner Image -->
                    <div class="form-group">
                        <label class="fz-form-label">
                            Upload Banner Image
                            <?php echo !$is_edit ? '<span class="text-danger">*</span>' : ''; ?>
                        </label>
                        <input type="file" class="fz-form-control" name="banner_img" id="bannerImgInput"
                            accept="image/*" <?php echo !$is_edit ? 'required' : ''; ?>
                            onchange="previewImage(this)">
                        <small class="text-muted">Recommended: 800×800px or square ratio, JPG/PNG/WebP</small>

                        <!-- Image preview -->
                        <div id="imagePreview" class="mt-2" style="display:none;">
                            <img id="previewImg" src="" alt="Preview"
                                style="max-width:280px; height:180px; object-fit:cover; border-radius:10px; border:1px solid #e0e0e0;">
                            <div class="text-muted mt-1" style="font-size:12px;">New image preview</div>
                        </div>

                        <?php if($is_edit && !empty($data['banner_img'])) { ?>
                        <div class="mt-2" id="currentImageWrap">
                            <img src="<?php echo htmlspecialchars($data['banner_img'], ENT_QUOTES, 'UTF-8'); ?>"
                                 alt="Current Banner"
                                 style="max-width:280px; height:180px; object-fit:cover; border-radius:10px; border:1px solid #e0e0e0;">
                            <div class="text-muted mt-1" style="font-size:12px;">Current image — leave file empty to keep it</div>
                        </div>
                        <?php } ?>
                    </div>

                    <!-- Banner Type -->
                    <div class="form-group">
                        <label class="fz-form-label">Banner Type <span class="text-danger">*</span></label>
                        <select name="banner_type" id="bannerTypeSelect" class="fz-form-control"
                            style="max-width:280px;" required onchange="toggleRestaurantField()">
                            <option value="general"
                                <?php echo (!isset($data['banner_type']) || $data['banner_type'] === 'general') ? 'selected' : ''; ?>>
                                General (No Link)
                            </option>
                            <option value="link_to_restaurant"
                                <?php echo (isset($data['banner_type']) && $data['banner_type'] === 'link_to_restaurant') ? 'selected' : ''; ?>>
                                Link to Restaurant
                            </option>
                        </select>
                        <small class="text-muted">Select "Link to Restaurant" to open a specific restaurant when the banner is tapped.</small>
                    </div>

                    <!-- Restaurant Selector (shown only when Link to Restaurant is selected) -->
                    <div class="form-group" id="restaurantFieldWrap" style="display:none;">
                        <label class="fz-form-label">Select Restaurant <span class="text-danger">*</span></label>
                        <select name="rest_id" id="restIdSelect" class="fz-form-control" style="max-width:400px;">
                            <option value="0">-- Select Restaurant --</option>
                            <?php foreach($restaurants as $r) { ?>
                            <option value="<?php echo intval($r['id']); ?>"
                                <?php echo (isset($data['rest_id']) && intval($data['rest_id']) === intval($r['id'])) ? 'selected' : ''; ?>>
                                <?php echo htmlspecialchars($r['title'], ENT_QUOTES, 'UTF-8'); ?> (ID: <?php echo $r['id']; ?>)
                            </option>
                            <?php } ?>
                        </select>
                        <small class="text-muted">The app will open this restaurant when user taps the banner.</small>
                    </div>

                    <!-- Status -->
                    <div class="form-group">
                        <label class="fz-form-label">Status <span class="text-danger">*</span></label>
                        <select name="status" class="fz-form-control" style="max-width:200px;" required>
                            <option value="1" <?php echo (!isset($data['status']) || $data['status'] == 1) ? 'selected' : ''; ?>>Active</option>
                            <option value="0" <?php echo (isset($data['status']) && $data['status'] == 0) ? 'selected' : ''; ?>>Inactive</option>
                        </select>
                    </div>

                    <div class="col-12 pl-0 mt-3">
                        <button type="submit" name="<?php echo $is_edit ? 'edit_banner' : 'add_banner'; ?>"
                            class="btn-fz-primary mb-2">
                            <?php echo $is_edit ? 'Update Pop Up Banner' : 'Add Pop Up Banner'; ?>
                        </button>
                    </div>

                </form>
            </div>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php';?>

<script>
function toggleRestaurantField() {
    var type = document.getElementById('bannerTypeSelect').value;
    var wrap = document.getElementById('restaurantFieldWrap');
    var sel  = document.getElementById('restIdSelect');
    if(type === 'link_to_restaurant') {
        wrap.style.display = 'block';
        sel.setAttribute('required', 'required');
    } else {
        wrap.style.display = 'none';
        sel.removeAttribute('required');
        sel.value = '0';
    }
}

function previewImage(input) {
    if(input.files && input.files[0]) {
        var reader = new FileReader();
        reader.onload = function(e) {
            document.getElementById('previewImg').src = e.target.result;
            document.getElementById('imagePreview').style.display = 'block';
            var cur = document.getElementById('currentImageWrap');
            if(cur) cur.style.display = 'none';
        };
        reader.readAsDataURL(input.files[0]);
    }
}

// Initialize on page load
$(document).ready(function() {
    toggleRestaurantField();
});
</script>

<?php
// ── ADD ───────────────────────────────────────────────────────────────────────
if(isset($_POST['add_banner'])) {
    $title       = mysqli_real_escape_string($mysqli, trim($_POST['title']));
    $banner_type = in_array($_POST['banner_type'], ['general','link_to_restaurant'])
                    ? $_POST['banner_type'] : 'general';
    $rest_id     = $banner_type === 'link_to_restaurant' ? max(0, intval($_POST['rest_id'])) : 0;
    $status      = intval($_POST['status']);

    if(empty($title)) {
        $msg_type = 'error'; $msg = 'Banner title is required.';
    } elseif(empty($_FILES['banner_img']['name'])) {
        $msg_type = 'error'; $msg = 'Please upload a banner image.';
    } elseif($banner_type === 'link_to_restaurant' && $rest_id <= 0) {
        $msg_type = 'error'; $msg = 'Please select a restaurant.';
    } else {
        $ext     = strtolower(pathinfo($_FILES['banner_img']['name'], PATHINFO_EXTENSION));
        $allowed = ['jpg','jpeg','png','webp','gif'];
        if(!in_array($ext, $allowed)) {
            $msg_type = 'error'; $msg = 'Invalid image format. Allowed: JPG, PNG, WebP, GIF.';
        } else {
            $newfile = 'popup_' . round(microtime(true)) . '_' . rand(100,999) . '.' . $ext;
            $target  = $upload_dir . $newfile;
            if(move_uploaded_file($_FILES['banner_img']['tmp_name'], $target)) {
                $q = $mysqli->query("INSERT INTO tbl_popup_banner
                    (title, banner_img, banner_type, rest_id, status)
                    VALUES ('$title', '$target', '$banner_type', $rest_id, $status)");
                if($q) { $msg_type = 'success'; $msg = 'Pop Up Banner added successfully!'; $redirect = 'list_popup_banner.php'; }
                else    { $msg_type = 'error';   $msg = 'Database error: ' . $mysqli->error; }
            } else {
                $msg_type = 'error'; $msg = 'Failed to upload image. Check folder permissions.';
            }
        }
    }
}

// ── EDIT ──────────────────────────────────────────────────────────────────────
if(isset($_POST['edit_banner'])) {
    $title       = mysqli_real_escape_string($mysqli, trim($_POST['title']));
    $banner_type = in_array($_POST['banner_type'], ['general','link_to_restaurant'])
                    ? $_POST['banner_type'] : 'general';
    $rest_id     = $banner_type === 'link_to_restaurant' ? max(0, intval($_POST['rest_id'])) : 0;
    $status      = intval($_POST['status']);

    if(empty($title)) {
        $msg_type = 'error'; $msg = 'Banner title is required.';
    } elseif($banner_type === 'link_to_restaurant' && $rest_id <= 0) {
        $msg_type = 'error'; $msg = 'Please select a restaurant.';
    } else {
        $img_sql = '';
        if(!empty($_FILES['banner_img']['name'])) {
            $ext     = strtolower(pathinfo($_FILES['banner_img']['name'], PATHINFO_EXTENSION));
            $allowed = ['jpg','jpeg','png','webp','gif'];
            if(!in_array($ext, $allowed)) {
                $msg_type = 'error'; $msg = 'Invalid image format. Allowed: JPG, PNG, WebP, GIF.';
                goto output_script;
            }
            $newfile = 'popup_' . round(microtime(true)) . '_' . rand(100,999) . '.' . $ext;
            $target  = $upload_dir . $newfile;
            if(!move_uploaded_file($_FILES['banner_img']['tmp_name'], $target)) {
                $msg_type = 'error'; $msg = 'Failed to upload image.';
                goto output_script;
            }
            // Remove old image
            $old = $mysqli->query("SELECT banner_img FROM tbl_popup_banner WHERE id=$edit_id")->fetch_assoc();
            if($old && !empty($old['banner_img']) && file_exists($old['banner_img'])) {
                @unlink($old['banner_img']);
            }
            $img_sql = ", banner_img = '$target'";
        }

        $q = $mysqli->query("UPDATE tbl_popup_banner SET
            title = '$title', banner_type = '$banner_type',
            rest_id = $rest_id, status = $status
            $img_sql WHERE id = $edit_id");
        if($q) { $msg_type = 'success'; $msg = 'Pop Up Banner updated successfully!'; $redirect = 'list_popup_banner.php'; }
        else    { $msg_type = 'error';   $msg = 'Database error: ' . $mysqli->error; }
    }
}

output_script:
if(isset($msg)) { ?>
<script>
$(document).ready(function() {
    toastr.<?php echo $msg_type; ?>("<?php echo addslashes($msg); ?>", "Pop Up Banner", {
        timeOut: 4000, closeButton: true, progressBar: true, tapToDismiss: false
    });
    <?php if(isset($redirect)) { ?>
    setTimeout(function() { window.location.href = "<?php echo $redirect; ?>"; }, 2500);
    <?php } ?>
});
</script>
<?php } ?>

</body>
</html>
