<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper {
        display: none;
    }
    </style>
    <?php
    exit('You are not authorized');
}

$paymentId = isset($_GET['paymentid']) ? intval($_GET['paymentid']) : 0;
$isEdit = ($paymentId > 0);

$formData = array(
    'title' => '',
    'subtitle' => '',
    'attributes' => '',
    'status' => 1,
    'p_show' => 1,
    'img' => ''
);

$toastType = '';
$toastMessage = '';

if($isEdit) {
    $paymentResult = $mysqli->query("SELECT * FROM tbl_payment_list WHERE id=".$paymentId." LIMIT 1");
    if($paymentResult && $paymentResult->num_rows > 0) {
        $row = $paymentResult->fetch_assoc();
        $formData['title'] = $row['title'];
        $formData['subtitle'] = $row['subtitle'];
        $formData['attributes'] = $row['attributes'];
        $formData['status'] = intval($row['status']);
        $formData['p_show'] = intval($row['p_show']);
        $formData['img'] = $row['img'];
    } else {
        $isEdit = false;
        $paymentId = 0;
        $toastType = 'error';
        $toastMessage = 'Payment Gateway not found. You can create a new one.';
    }
}

if(isset($_POST['savepayment'])) {
    $title = trim(mysqli_real_escape_string($mysqli, $_POST['cname'] ?? ''));
    $subtitle = trim(mysqli_real_escape_string($mysqli, $_POST['ptitle'] ?? ''));
    $attributes = trim(mysqli_real_escape_string($mysqli, $_POST['p_attr'] ?? ''));
    $status = isset($_POST['status']) ? intval($_POST['status']) : 0;
    $pShow = isset($_POST['p_show']) ? intval($_POST['p_show']) : 0;

    if($status !== 1) {
        $status = 0;
    }

    if($pShow !== 1) {
        $pShow = 0;
    }

    $newImagePath = '';
    $hasUploadedImage = (isset($_FILES['cat_img']) && !empty($_FILES['cat_img']['name']) && $_FILES['cat_img']['error'] === 0);

    if($hasUploadedImage) {
        $targetDir = 'images/payment/';
        if(!is_dir($targetDir)) {
            @mkdir($targetDir, 0777, true);
        }

        $temp = explode('.', $_FILES['cat_img']['name']);
        $extension = strtolower(end($temp));
        $newFileName = round(microtime(true)) . '_' . mt_rand(100, 999) . '.' . $extension;
        $targetFile = $targetDir . basename($newFileName);

        if(move_uploaded_file($_FILES['cat_img']['tmp_name'], $targetFile)) {
            $newImagePath = $targetFile;
        } else {
            $toastType = 'error';
            $toastMessage = 'Unable to upload payment gateway image.';
        }
    }

    if($title === '') {
        $toastType = 'error';
        $toastMessage = 'Payment Gateway Name is required.';
    }

    if($toastType === '') {
        if($isEdit) {
            if($newImagePath !== '') {
                $stmt = $mysqli->prepare("UPDATE tbl_payment_list SET title=?, subtitle=?, attributes=?, status=?, p_show=?, img=? WHERE id=? LIMIT 1");
                if($stmt) {
                    $stmt->bind_param('sssiisi', $title, $subtitle, $attributes, $status, $pShow, $newImagePath, $paymentId);
                    $saved = $stmt->execute();
                    $stmt->close();
                } else {
                    $saved = false;
                }
            } else {
                $stmt = $mysqli->prepare("UPDATE tbl_payment_list SET title=?, subtitle=?, attributes=?, status=?, p_show=? WHERE id=? LIMIT 1");
                if($stmt) {
                    $stmt->bind_param('sssiii', $title, $subtitle, $attributes, $status, $pShow, $paymentId);
                    $saved = $stmt->execute();
                    $stmt->close();
                } else {
                    $saved = false;
                }
            }

            if(!empty($saved)) {
                $toastType = 'success';
                $toastMessage = 'Payment Gateway updated successfully.';
                $formData['title'] = $title;
                $formData['subtitle'] = $subtitle;
                $formData['attributes'] = $attributes;
                $formData['status'] = $status;
                $formData['p_show'] = $pShow;
                if($newImagePath !== '') {
                    $formData['img'] = $newImagePath;
                }
            } else {
                $toastType = 'error';
                $toastMessage = 'Failed to update Payment Gateway.';
            }
        } else {
            if($newImagePath === '') {
                $toastType = 'error';
                $toastMessage = 'Payment Gateway Image is required for new entry.';
            } else {
                $stmt = $mysqli->prepare("INSERT INTO tbl_payment_list (title, subtitle, attributes, status, p_show, img) VALUES (?, ?, ?, ?, ?, ?)");
                if($stmt) {
                    $stmt->bind_param('sssiis', $title, $subtitle, $attributes, $status, $pShow, $newImagePath);
                    $saved = $stmt->execute();
                    $stmt->close();
                } else {
                    $saved = false;
                }

                if(!empty($saved)) {
                    $toastType = 'success';
                    $toastMessage = 'Payment Gateway added successfully.';
                    $formData['title'] = '';
                    $formData['subtitle'] = '';
                    $formData['attributes'] = '';
                    $formData['status'] = 1;
                    $formData['p_show'] = 1;
                    $formData['img'] = '';
                } else {
                    $toastType = 'error';
                    $toastMessage = 'Failed to add Payment Gateway.';
                }
            }
        }
    }
}
?>
<body>

    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title"><?php echo $isEdit ? 'Update Payment Gateway' : 'Add Payment Gateway'; ?></h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">
                                <form method="POST" enctype="multipart/form-data">
                                    <div class="form-group">
                                        <label>Payment Gateway Name</label>
                                        <input type="text" class="form-control" placeholder="Enter Payment Gateway Name" value="<?php echo htmlspecialchars($formData['title']); ?>" name="cname" required>
                                    </div>

                                    <div class="form-group">
                                        <label>Payment Gateway SubTitle</label>
                                        <input type="text" class="form-control" placeholder="Enter Payment Gateway SubTitle" value="<?php echo htmlspecialchars($formData['subtitle']); ?>" name="ptitle" required>
                                    </div>

                                    <div class="form-group">
                                        <label>Payment Gateway Image<?php echo $isEdit ? ' (Leave empty to keep existing image)' : ''; ?></label>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input" <?php echo $isEdit ? '' : 'required'; ?>>
                                            <label class="custom-file-label">Choose image file</label>
                                        </div>
                                        <?php if($isEdit && $formData['img'] !== '') { ?>
                                            <br><br>
                                            <img src="<?php echo htmlspecialchars($formData['img']); ?>" width="100" alt="Payment Gateway">
                                        <?php } ?>
                                    </div>

                                    <div class="form-group">
                                        <label>Payment Gateway Attributes<?php if($isEdit && $paymentId == 3){ echo ' (1 for Live Paypal and 0 for Sandbox Paypal)'; } ?></label>
                                        <input type="text" class="form-control" id="p_attr" value="<?php echo htmlspecialchars($formData['attributes']); ?>" name="p_attr" required>
                                    </div>

                                    <div class="form-group">
                                        <label>Payment Gateway Status</label>
                                        <select name="status" class="form-control">
                                            <option value="1" <?php if($formData['status'] == 1){ echo 'selected'; } ?>>Publish</option>
                                            <option value="0" <?php if($formData['status'] == 0){ echo 'selected'; } ?>>UnPublish</option>
                                        </select>
                                    </div>

                                    <div class="form-group">
                                        <label>Show On Wallet?</label>
                                        <select name="p_show" class="form-control">
                                            <option value="1" <?php if($formData['p_show'] == 1){ echo 'selected'; } ?>>Yes</option>
                                            <option value="0" <?php if($formData['p_show'] == 0){ echo 'selected'; } ?>>No</option>
                                        </select>
                                    </div>

                                    <button type="submit" name="savepayment" class="btn btn-primary"><?php echo $isEdit ? 'Update Payment Gateway' : 'Add Payment Gateway'; ?></button>
                                    <a href="paymentlist.php" class="btn btn-secondary">Back to Payment List</a>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <script>
    $('#p_attr').tagsinput('items');
    </script>

    <?php if($toastType !== '' && $toastMessage !== '') { ?>
    <script type="text/javascript">
    $(document).ready(function() {
        toastr.<?php echo $toastType; ?>("<?php echo htmlspecialchars($toastMessage, ENT_QUOTES); ?>", "Payment Gateway Section", {
            timeOut: 5000,
            closeButton: true,
            debug: false,
            newestOnTop: true,
            progressBar: true,
            preventDuplicates: true,
            onclick: null,
            showDuration: "300",
            hideDuration: "1000",
            extendedTimeOut: "1000",
            showEasing: "swing",
            hideEasing: "linear",
            showMethod: "fadeIn",
            hideMethod: "fadeOut",
            tapToDismiss: false
        });

        <?php if($toastType === 'success') { ?>
        setTimeout(function() {
            window.location.href = "paymentlist.php";
        }, 1500);
        <?php } ?>
    });
    </script>
    <?php } ?>

</body>
</html>
