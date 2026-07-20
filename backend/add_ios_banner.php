<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized');
}

// Auto-create table
$mysqli->query("CREATE TABLE IF NOT EXISTS `tbl_ios_banner` (
    `id`           INT(11)      NOT NULL AUTO_INCREMENT,
    `img`          VARCHAR(500) NOT NULL,
    `service_type` VARCHAR(100) NOT NULL,
    `type`         VARCHAR(50)  NOT NULL,
    `header_color` VARCHAR(20)  NOT NULL DEFAULT '#FFFFFF',
    `tap_bg_color` VARCHAR(20)  NOT NULL DEFAULT '#F5F5F5',
    `status`       TINYINT(1)   NOT NULL DEFAULT 1,
    `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

$data = [];
if(isset($_GET['id'])) {
    $id = intval($_GET['id']);
    $data = $mysqli->query("SELECT * FROM `tbl_ios_banner` WHERE id=$id LIMIT 1")->fetch_assoc();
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
                    <h4><?php echo isset($_GET['id']) ? 'Edit' : 'Add'; ?> iOS Service Banner</h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_ios_banner.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <form method="post" enctype="multipart/form-data">
                        <div class="row">

                            <!-- Banner Image -->
                            <div class="form-group col-md-6">
                                <label class="fz-form-label"><span class="text-danger">*</span> Banner Image</label>
                                <input type="file" name="banner_img" class="fz-form-control" accept="image/*" <?php echo !isset($_GET['id']) ? 'required' : ''; ?>>
                                <?php if(!empty($data['img'])) { ?>
                                <img src="<?php echo $data['img']; ?>" width="200" height="100" class="mt-2 d-block rounded">
                                <?php } ?>
                            </div>

                            <!-- Service Type -->
                            <div class="form-group col-md-6">
                                <label class="fz-form-label"><span class="text-danger">*</span> Service Type</label>
                                <select name="service_type" class="fz-form-control" required>
                                    <option value="">Select Service</option>
                                    <option value="Dine-In"       <?php echo (($data['service_type'] ?? '') == 'Dine-In')       ? 'selected' : ''; ?>>Dine-In</option>
                                    <option value="Take-Away"     <?php echo (($data['service_type'] ?? '') == 'Take-Away')     ? 'selected' : ''; ?>>Take-Away</option>
                                    <option value="Food Delivery" <?php echo (($data['service_type'] ?? '') == 'Food Delivery') ? 'selected' : ''; ?>>Food Delivery</option>
                                    <option value="Subscription"  <?php echo (($data['service_type'] ?? '') == 'Subscription')  ? 'selected' : ''; ?>>Subscription</option>
                                    <option value="Drive-Thru"   <?php echo (($data['service_type'] ?? '') == 'Drive-Thru')    ? 'selected' : ''; ?>>Drive-Thru</option>
                                </select>
                            </div>

                            <!-- Banner Type -->
                            <div class="form-group col-md-6">
                                <label class="fz-form-label"><span class="text-danger">*</span> Banner Type</label>
                                <select name="type" class="fz-form-control" required>
                                    <option value="">Select Type</option>
                                    <option value="Flash"        <?php echo (($data['type'] ?? '') == 'Flash')        ? 'selected' : ''; ?>>Flash</option>
                                    <option value="High Protein" <?php echo (($data['type'] ?? '') == 'High Protein') ? 'selected' : ''; ?>>High Protein</option>
                                    <option value="Main"         <?php echo (($data['type'] ?? '') == 'Main')         ? 'selected' : ''; ?>>Main</option>
                                </select>
                            </div>

                            <!-- Status -->
                            <div class="form-group col-md-6">
                                <label class="fz-form-label"><span class="text-danger">*</span> Status</label>
                                <select name="status" class="fz-form-control" required>
                                    <option value="1" <?php echo (($data['status'] ?? 1) == 1) ? 'selected' : ''; ?>>Publish</option>
                                    <option value="0" <?php echo (($data['status'] ?? 1) == 0) ? 'selected' : ''; ?>>Unpublish</option>
                                </select>
                            </div>

                            <!-- jscolor CDN -->
                            <script src="https://cdnjs.cloudflare.com/ajax/libs/jscolor/2.5.1/jscolor.min.js"></script>

                            <!-- Header Colour Code -->
                            <div class="form-group col-md-6">
                                <label class="fz-form-label"><span class="text-danger">*</span> Header Colour Code</label>
                                <small class="text-muted d-block mb-1">Click the box to open colour picker — hex code auto-fills as you select</small>
                                <div style="display:flex;align-items:center;gap:10px;">
                                    <input
                                        type="text"
                                        id="header_color"
                                        name="header_color"
                                        value="<?php echo ltrim(htmlspecialchars($data['header_color'] ?? 'FFFFFF'), '#'); ?>"
                                        class="jscolor fz-form-control"
                                        data-jscolor="{
                                            format:'hex',
                                            uppercase:true,
                                            previewSize:32,
                                            borderRadius:6,
                                            shadow:true,
                                            onInput:'updatePreview()'
                                        }"
                                        style="width:180px;font-family:monospace;font-size:15px;letter-spacing:1px;"
                                        placeholder="FFFFFF"
                                    >
                                    <div id="header_color_swatch" style="
                                        width:44px;height:42px;border-radius:8px;
                                        background:#<?php echo ltrim(htmlspecialchars($data['header_color'] ?? 'FFFFFF'), '#'); ?>;
                                        border:1px solid #ddd;flex-shrink:0;">
                                    </div>
                                </div>
                            </div>

                            <!-- Tap Background Colour -->
                            <div class="form-group col-md-6">
                                <label class="fz-form-label"><span class="text-danger">*</span> Tap Background Colour</label>
                                <small class="text-muted d-block mb-1">Click the box to open colour picker — hex code auto-fills as you select</small>
                                <div style="display:flex;align-items:center;gap:10px;">
                                    <input
                                        type="text"
                                        id="tap_bg_color"
                                        name="tap_bg_color"
                                        value="<?php echo ltrim(htmlspecialchars($data['tap_bg_color'] ?? 'F5F5F5'), '#'); ?>"
                                        class="jscolor fz-form-control"
                                        data-jscolor="{
                                            format:'hex',
                                            uppercase:true,
                                            previewSize:32,
                                            borderRadius:6,
                                            shadow:true,
                                            onInput:'updatePreview()'
                                        }"
                                        style="width:180px;font-family:monospace;font-size:15px;letter-spacing:1px;"
                                        placeholder="F5F5F5"
                                    >
                                    <div id="tap_bg_color_swatch" style="
                                        width:44px;height:42px;border-radius:8px;
                                        background:#<?php echo ltrim(htmlspecialchars($data['tap_bg_color'] ?? 'F5F5F5'), '#'); ?>;
                                        border:1px solid #ddd;flex-shrink:0;">
                                    </div>
                                </div>
                            </div>

                            <!-- Colour Preview -->
                            <div class="col-12 mb-3">
                                <label class="fz-form-label">Live Colour Preview</label>
                                <div id="color_preview" style="
                                    height:64px;border-radius:10px;
                                    background:#<?php echo ltrim(htmlspecialchars($data['header_color'] ?? 'FFFFFF'), '#'); ?>;
                                    border:1px solid #ddd;display:flex;align-items:center;
                                    padding:0 20px;transition:background 0.15s;">
                                    <span id="preview_tap_label" style="
                                        background:#<?php echo ltrim(htmlspecialchars($data['tap_bg_color'] ?? 'F5F5F5'), '#'); ?>;
                                        border-radius:6px;padding:6px 22px;
                                        font-size:13px;font-weight:600;transition:background 0.15s;">
                                        Tap Area
                                    </span>
                                </div>
                            </div>

                            <!-- Submit -->
                            <div class="form-group col-12">
                                <button type="submit" name="submit_banner" class="btn-fz-primary">Submit</button>
                                <a href="list_ios_banner.php" class="btn-fz-outline">Cancel</a>
                            </div>

                        </div>
                    </form>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <?php
    if(isset($_POST['submit_banner'])) {
        $service_type = trim($_POST['service_type']);
        $type         = trim($_POST['type']);
        $status       = intval($_POST['status']);
        $header_color = preg_replace('/[^#0-9a-fA-F]/', '', $_POST['header_color']);
        $tap_bg_color = preg_replace('/[^#0-9a-fA-F]/', '', $_POST['tap_bg_color']);

        if(empty($header_color)) $header_color = '#FFFFFF';
        if(empty($tap_bg_color)) $tap_bg_color = '#F5F5F5';

        $target_path = "images/ios_banner/";
        if(!file_exists($target_path)) mkdir($target_path, 0777, true);

        $validation_error = '';
        if(empty($service_type)) $validation_error = 'Please select a service type!';
        else if(empty($type))    $validation_error = 'Please select a banner type!';

        if($validation_error == '') {
            if(isset($_GET['id'])) {
                $id = intval($_GET['id']);
                if(!empty($_FILES['banner_img']['name'])) {
                    $imgpath = $target_path . uniqid() . '_' . basename($_FILES['banner_img']['name']);
                    move_uploaded_file($_FILES['banner_img']['tmp_name'], $imgpath);
                    $stmt = $mysqli->prepare("UPDATE `tbl_ios_banner` SET img=?,service_type=?,type=?,header_color=?,tap_bg_color=?,status=? WHERE id=?");
                    $stmt->bind_param("sssssii", $imgpath, $service_type, $type, $header_color, $tap_bg_color, $status, $id);
                } else {
                    $stmt = $mysqli->prepare("UPDATE `tbl_ios_banner` SET service_type=?,type=?,header_color=?,tap_bg_color=?,status=? WHERE id=?");
                    $stmt->bind_param("ssssii", $service_type, $type, $header_color, $tap_bg_color, $status, $id);
                }
                $stmt->execute();
                $message = "iOS Banner Updated Successfully!!";
            } else {
                $imgpath = $target_path . uniqid() . '_' . basename($_FILES['banner_img']['name']);
                move_uploaded_file($_FILES['banner_img']['tmp_name'], $imgpath);
                $stmt = $mysqli->prepare("INSERT INTO `tbl_ios_banner`(img,service_type,type,header_color,tap_bg_color,status) VALUES(?,?,?,?,?,?)");
                $stmt->bind_param("sssssi", $imgpath, $service_type, $type, $header_color, $tap_bg_color, $status);
                $stmt->execute();
                $message = "iOS Banner Added Successfully!!";
            }
        } else {
            $message = $validation_error;
        }
    ?>
    <script>
    $(document).ready(function() {
        <?php if($validation_error == '') { ?>
        toastr.success("<?php echo $message; ?>", "iOS Banner", { timeOut:5e3,closeButton:!0,progressBar:!0,preventDuplicates:!0,tapToDismiss:!1 });
        setTimeout(function(){ window.location.href="list_ios_banner.php"; }, 3000);
        <?php } else { ?>
        toastr.error("<?php echo $message; ?>", "Validation Error", { timeOut:5e3,closeButton:!0,progressBar:!0,preventDuplicates:!0 });
        <?php } ?>
    });
    </script>
    <?php } ?>

    <script>
    // Called by jscolor onInput — updates swatches + live preview in real time
    function updatePreview() {
        var hVal = document.getElementById('header_color').value;
        var tVal = document.getElementById('tap_bg_color').value;

        var hColor = '#' + hVal.replace('#', '');
        var tColor = '#' + tVal.replace('#', '');

        document.getElementById('header_color_swatch').style.background = hColor;
        document.getElementById('tap_bg_color_swatch').style.background  = tColor;
        document.getElementById('color_preview').style.background         = hColor;
        document.getElementById('preview_tap_label').style.background     = tColor;
    }

    // Also prepend # to the stored value before form submit so PHP receives #RRGGBB
    document.querySelector('form').addEventListener('submit', function() {
        var h = document.getElementById('header_color');
        var t = document.getElementById('tap_bg_color');
        if(h.value && h.value[0] !== '#') h.value = '#' + h.value;
        if(t.value && t.value[0] !== '#') t.value = '#' + t.value;
    });
    </script>
</body>
</html>
