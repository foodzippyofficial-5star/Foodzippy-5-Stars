<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] === 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}

$is_edit = isset($_GET['id']) && intval($_GET['id']) > 0;
$edit_id = $is_edit ? intval($_GET['id']) : 0;
$data    = [];

if ($is_edit) {
    $res = $mysqli->query("SELECT * FROM tbl_razorpay_offer WHERE id = $edit_id LIMIT 1");
    if ($res && $res->num_rows > 0) {
        $data = $res->fetch_assoc();
    } else {
        header('Location: list_razorpay_offer.php');
        exit;
    }
}
?>
<body>
<?php include 'include/nav_header.php'; ?>
<?php include 'include/header.php'; ?>
<?php include 'include/sidebar.php'; ?>

<div class="content-body">
    <div class="container-fluid">

        <div class="fz-page-header">
            <div>
                <h4><?php echo $is_edit ? 'Edit Razorpay Offer' : 'Add Razorpay Offer'; ?></h4>
                <p><?php echo $is_edit ? 'Update offer details' : 'Create a new Razorpay offer'; ?></p>
            </div>
            <a href="list_razorpay_offer.php" class="btn-fz-outline">← Back to List</a>
        </div>

        <div class="row">
            <div class="col-12">
                <div class="fz-card">
                    <div class="fz-card-body">

                        <form method="post" autocomplete="off">

                            <!-- Row 1: Title | Offer ID | Status -->
                            <div class="row">
                                <div class="col-lg-6 col-12">
                                    <div class="form-group">
                                        <label class="fz-form-label">Title <span class="text-danger">*</span></label>
                                        <input type="text" class="fz-form-control" name="title"
                                            value="<?php echo htmlspecialchars($data['title'] ?? '', ENT_QUOTES, 'UTF-8'); ?>"
                                            placeholder="e.g. Razorpay 10% Instant Discount" required>
                                    </div>
                                </div>
                                <div class="col-lg-4 col-12">
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer ID <span class="text-danger">*</span></label>
                                        <input type="text" class="fz-form-control" name="offer_id"
                                            value="<?php echo htmlspecialchars($data['offer_id'] ?? '', ENT_QUOTES, 'UTF-8'); ?>"
                                            placeholder="offer_xxxxxxxxxxxxxxxx" required style="font-family:monospace;">
                                        <small class="text-muted">Copy from Razorpay Dashboard → Offers</small>
                                    </div>
                                </div>
                                <div class="col-lg-2 col-12">
                                    <div class="form-group">
                                        <label class="fz-form-label">Status <span class="text-danger">*</span></label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1" <?php echo (!isset($data['status']) || $data['status'] == 1) ? 'selected' : ''; ?>>Active</option>
                                            <option value="0" <?php echo (isset($data['status']) && $data['status'] == 0) ? 'selected' : ''; ?>>Inactive</option>
                                        </select>
                                    </div>
                                </div>
                            </div>

                            <!-- Row 2: Discount | Max Discount | Payment Method -->
                            <div class="row">
                                <div class="col-lg-4 col-12">
                                    <div class="form-group">
                                        <label class="fz-form-label">Discount (%)</label>
                                        <div class="input-group">
                                            <input type="number" class="form-control" name="discount"
                                                value="<?php echo htmlspecialchars($data['discount'] ?? '', ENT_QUOTES, 'UTF-8'); ?>"
                                                placeholder="e.g. 10"
                                                min="0" max="100" step="0.01"
                                                style="border-color:#e0e0e0;">
                                            <div class="input-group-append">
                                                <span class="input-group-text" style="background:#f4f4f8; border-color:#e0e0e0; font-weight:600;">%</span>
                                            </div>
                                        </div>
                                        <small class="text-muted">Discount percentage on the order</small>
                                    </div>
                                </div>
                                <div class="col-lg-4 col-12">
                                    <div class="form-group">
                                        <label class="fz-form-label">Max Discount (₹)</label>
                                        <div class="input-group">
                                            <div class="input-group-prepend">
                                                <span class="input-group-text" style="background:#f4f4f8; border-color:#e0e0e0; font-weight:600;">₹</span>
                                            </div>
                                            <input type="number" class="form-control" name="max_discount"
                                                value="<?php echo htmlspecialchars($data['max_discount'] ?? '', ENT_QUOTES, 'UTF-8'); ?>"
                                                placeholder="e.g. 50"
                                                min="0" step="0.01"
                                                style="border-color:#e0e0e0;">
                                        </div>
                                        <small class="text-muted">Maximum discount cap in rupees</small>
                                    </div>
                                </div>
                                <div class="col-lg-4 col-12">
                                    <div class="form-group">
                                        <label class="fz-form-label">Payment Method</label>
                                        <select name="payment_method" class="fz-form-control">
                                            <option value="">-- Select Method --</option>
                                            <?php
                                            $methods = ['All Methods', 'UPI', 'Credit Card', 'Debit Card', 'Net Banking', 'Wallet', 'EMI'];
                                            foreach ($methods as $m) {
                                                $sel = (isset($data['payment_method']) && $data['payment_method'] === $m) ? 'selected' : '';
                                                echo "<option value=\"$m\" $sel>$m</option>";
                                            }
                                            ?>
                                        </select>
                                        <small class="text-muted">Applicable payment method for this offer</small>
                                    </div>
                                </div>
                            </div>

                            <!-- Row 3: Description full width -->
                            <div class="form-group">
                                <label class="fz-form-label">Description</label>
                                <textarea class="fz-form-control" name="description" rows="4"
                                    placeholder="Describe the offer — eligibility, minimum order amount, validity, terms and conditions..."
                                    style="resize:vertical;"><?php echo htmlspecialchars($data['description'] ?? '', ENT_QUOTES, 'UTF-8'); ?></textarea>
                            </div>

                            <hr style="border-color:#f0f0f0; margin:20px 0;">

                            <div class="d-flex align-items-center" style="gap:12px;">
                                <button type="submit"
                                    name="<?php echo $is_edit ? 'edit_offer' : 'add_offer'; ?>"
                                    class="btn-fz-primary">
                                    <i class="fa fa-<?php echo $is_edit ? 'save' : 'plus'; ?> mr-1"></i>
                                    <?php echo $is_edit ? 'Update Offer' : 'Add Offer'; ?>
                                </button>
                                <a href="list_razorpay_offer.php" class="btn btn-outline-secondary" style="border-radius:8px;">
                                    Cancel
                                </a>
                                <?php if ($is_edit) { ?>
                                <a href="add_razorpay_offer.php" class="btn btn-outline-primary ml-auto" style="border-radius:8px;">
                                    <i class="fa fa-plus mr-1"></i> Add New
                                </a>
                                <?php } ?>
                            </div>

                        </form>

                    </div>
                </div>
            </div>
        </div>

    </div>
</div>

<?php include 'include/eatgft.php'; ?>

<?php
// ── ADD ───────────────────────────────────────────────────────────────────
if (isset($_POST['add_offer'])) {
    $title          = trim(mysqli_real_escape_string($mysqli, $_POST['title']));
    $offer_id       = trim(mysqli_real_escape_string($mysqli, $_POST['offer_id']));
    $description    = trim(mysqli_real_escape_string($mysqli, $_POST['description'] ?? ''));
    $discount       = $_POST['discount'] !== '' ? floatval($_POST['discount']) : 'NULL';
    $max_discount   = $_POST['max_discount'] !== '' ? floatval($_POST['max_discount']) : 'NULL';
    $payment_method = trim(mysqli_real_escape_string($mysqli, $_POST['payment_method'] ?? ''));
    $status         = intval($_POST['status']);

    if ($title === '' || $offer_id === '') {
        $toast_type = 'error';
        $toast_msg  = 'Title and Offer ID are required.';
    } else {
        $discount_val     = is_numeric($discount)     ? $discount     : 'NULL';
        $max_discount_val = is_numeric($max_discount) ? $max_discount : 'NULL';
        $pm_val           = $payment_method !== ''    ? "'$payment_method'" : 'NULL';

        $q = $mysqli->query(
            "INSERT INTO tbl_razorpay_offer
                (title, offer_id, description, discount, max_discount, payment_method, status)
             VALUES
                ('$title', '$offer_id', '$description', $discount_val, $max_discount_val, $pm_val, $status)"
        );
        if ($q) {
            $toast_type = 'success';
            $toast_msg  = 'Razorpay offer added successfully!';
            $redirect   = 'list_razorpay_offer.php';
        } else {
            $toast_type = 'error';
            $toast_msg  = 'Database error: ' . $mysqli->error;
        }
    }
}

// ── EDIT ──────────────────────────────────────────────────────────────────
if (isset($_POST['edit_offer'])) {
    $title          = trim(mysqli_real_escape_string($mysqli, $_POST['title']));
    $offer_id       = trim(mysqli_real_escape_string($mysqli, $_POST['offer_id']));
    $description    = trim(mysqli_real_escape_string($mysqli, $_POST['description'] ?? ''));
    $discount       = $_POST['discount'] !== '' ? floatval($_POST['discount']) : null;
    $max_discount   = $_POST['max_discount'] !== '' ? floatval($_POST['max_discount']) : null;
    $payment_method = trim(mysqli_real_escape_string($mysqli, $_POST['payment_method'] ?? ''));
    $status         = intval($_POST['status']);

    if ($title === '' || $offer_id === '') {
        $toast_type = 'error';
        $toast_msg  = 'Title and Offer ID are required.';
    } else {
        $discount_val     = $discount !== null     ? $discount     : 'NULL';
        $max_discount_val = $max_discount !== null ? $max_discount : 'NULL';
        $pm_val           = $payment_method !== '' ? "'$payment_method'" : 'NULL';

        $q = $mysqli->query(
            "UPDATE tbl_razorpay_offer
             SET title          = '$title',
                 offer_id       = '$offer_id',
                 description    = '$description',
                 discount       = $discount_val,
                 max_discount   = $max_discount_val,
                 payment_method = $pm_val,
                 status         = $status
             WHERE id = $edit_id"
        );
        if ($q) {
            $toast_type = 'success';
            $toast_msg  = 'Razorpay offer updated successfully!';
            $redirect   = 'list_razorpay_offer.php';
        } else {
            $toast_type = 'error';
            $toast_msg  = 'Database error: ' . $mysqli->error;
        }
    }
}

if (isset($toast_msg)) { ?>
<script>
$(document).ready(function () {
    toastr.<?php echo $toast_type; ?>(
        "<?php echo addslashes($toast_msg); ?>",
        "Razorpay Offer",
        { timeOut: 4000, closeButton: true, progressBar: true, tapToDismiss: false }
    );
    <?php if (isset($redirect)) { ?>
    setTimeout(function () { window.location.href = "<?php echo $redirect; ?>"; }, 2500);
    <?php } ?>
});
</script>
<?php } ?>

</body>
</html>
