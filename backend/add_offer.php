<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$rid = $sdata['id'];

function ensureVendorOfferPercentageColumn($mysqli)
{
    $check = $mysqli->query("SHOW COLUMNS FROM tbl_offers LIKE 'offer_percentage'");
    if(!$check || $check->num_rows == 0) {
        $mysqli->query("ALTER TABLE tbl_offers ADD COLUMN offer_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00 AFTER description");
    }
}

function hasActiveAdminRestaurantOfferConflict($mysqli, $restaurant_id)
{
    $restaurant_id = intval($restaurant_id);
    if($restaurant_id <= 0) {
        return false;
    }

    $q = $mysqli->query("SELECT id FROM tbl_offer_popup WHERE banner_type='restaurant' AND status=1 AND restaurant_id={$restaurant_id} LIMIT 1");
    return ($q && $q->num_rows > 0);
}

function hasActiveVendorOfferConflict($mysqli, $restaurant_id, $exclude_offer_id = 0)
{
    $restaurant_id = intval($restaurant_id);
    $exclude_offer_id = intval($exclude_offer_id);
    if($restaurant_id <= 0) {
        return false;
    }

    $where_exclude = $exclude_offer_id > 0 ? " AND id <> {$exclude_offer_id}" : "";
    $q = $mysqli->query("SELECT id FROM tbl_offers WHERE rest_id={$restaurant_id} AND status=1 AND offer_percentage > 0 {$where_exclude} LIMIT 1");
    return ($q && $q->num_rows > 0);
}

ensureVendorOfferPercentageColumn($mysqli);

$data = [];
if(isset($_GET['id']))
{
    $id = $_GET['id'];
    $stmt = $mysqli->query("SELECT * FROM `tbl_offers` WHERE id=".$id." AND rest_id=".$rid);
    $data = $stmt->fetch_assoc();
}

$vendor_offer_form_blocked = hasActiveAdminRestaurantOfferConflict($mysqli, $rid);
?>

<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
    
    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12">
                    <div class="fz-page-header">
                        <div>
                            <h4><?php echo isset($_GET['id']) ? 'Edit' : 'Add'; ?> Offer</h4>
                            <p><?php echo isset($_GET['id']) ? 'Update the offer details' : 'Create a new offer'; ?></p>
                        </div>
                        <a href="list_offer.php" class="btn-fz-outline">← Back</a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <?php if($vendor_offer_form_blocked): ?>
                                <div class="alert alert-warning mb-3">Admin already added offer</div>
                            <?php endif; ?>
                            <form method="post" enctype="multipart/form-data">
                                <fieldset <?php echo $vendor_offer_form_blocked ? 'disabled' : ''; ?>>
                                <div class="row">
                                    <div class="form-group col-md-6">
                                        <label class="text-danger">*</label> Offer Title
                                        <input type="text" name="title" class="fz-form-control" 
                                               value="<?php echo $data['title'] ?? ''; ?>" required>
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label">Offer Image <?php echo !isset($_GET['id']) ? '(Required)' : ''; ?></label>
                                        <input type="file" name="offer_img" class="fz-form-control" accept="image/*" 
                                               <?php echo !isset($_GET['id']) ? 'required' : ''; ?>>
                                        <?php if(isset($data['image']) && $data['image']): ?>
                                            <div class="mt-2">
                                                <img src="../<?php echo $data['image']; ?>" width="150" height="100" class="img-thumbnail">
                                            </div>
                                        <?php endif; ?>
                                    </div>
                                    
                                    <div class="form-group col-md-12">
                                        <label class="text-danger">*</label> Description
                                        <textarea name="description" class="fz-form-control" rows="4" required><?php echo $data['description'] ?? ''; ?></textarea>
                                    </div>

                                    <div class="form-group col-md-6">
                                        <label class="text-danger">*</label> Offer (%)
                                        <input type="number" name="offer_percentage" class="fz-form-control" min="1" max="100" step="0.01"
                                               value="<?php echo isset($data['offer_percentage']) ? rtrim(rtrim(number_format((float)$data['offer_percentage'], 2, '.', ''), '0'), '.') : ''; ?>"
                                               placeholder="Enter Offer Percentage" required>
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label">Start Date</label>
                                        <input type="date" name="start_date" class="fz-form-control" value="<?php echo $data['start_date'] ?? ''; ?>">
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label">End Date</label>
                                        <input type="date" name="end_date" class="fz-form-control" value="<?php echo $data['end_date'] ?? ''; ?>">
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="text-danger">*</label> Status
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1" <?php echo (isset($data['status']) && $data['status']==1) ? 'selected' : ''; ?>>Active</option>
                                            <option value="0" <?php echo (isset($data['status']) && $data['status']==0) ? 'selected' : ''; ?>>Inactive</option>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group col-12">
                                        <button type="submit" name="<?php echo isset($_GET['id']) ? 'edit_offer' : 'add_offer'; ?>" class="btn-fz-primary">
                                            <?php echo isset($_GET['id']) ? 'Update' : 'Add'; ?> Offer
                                        </button>
                                        <a href="list_offer.php" class="btn-fz-outline">Cancel</a>
                                    </div>
                                </div>
                                </fieldset>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

<?php include 'include/eatgft.php';?>

<?php
// ADD OFFER
if(isset($_POST['add_offer']))
{
    if(hasActiveAdminRestaurantOfferConflict($mysqli, $rid)) {
        echo "<script>alert('Admin already added offer'); window.location.href='add_offer.php';</script>";
        exit;
    }

    $title = $mysqli->real_escape_string($_POST['title']);
    $description = $mysqli->real_escape_string($_POST['description']);
    $offer_percentage = isset($_POST['offer_percentage']) ? floatval($_POST['offer_percentage']) : 0;
    $start_date = !empty($_POST['start_date']) ? $_POST['start_date'] : NULL;
    $end_date = !empty($_POST['end_date']) ? $_POST['end_date'] : NULL;
    $status = $_POST['status'];

    if($offer_percentage <= 0 || $offer_percentage > 100) {
        echo "<script>alert('Offer percentage must be between 1 and 100.'); window.location.href='add_offer.php';</script>";
        exit;
    }

    if(intval($status) === 1 && hasActiveVendorOfferConflict($mysqli, $rid, 0)) {
        echo "<script>alert('Vendor already added offer'); window.location.href='add_offer.php';</script>";
        exit;
    }
    
    // IMAGE UPLOAD
    $imgpath = '';
    if(!empty($_FILES['offer_img']['name']))
    {
        $target_dir = __DIR__ . "/images/offers/";
        if(!file_exists($target_dir) && !mkdir($target_dir, 0777, true)) {
            echo "<script>alert('Unable to create images/offers directory. Please check server permissions.');</script>";
        }
        
        $file_extension = strtolower(pathinfo($_FILES["offer_img"]["name"], PATHINFO_EXTENSION));
        $allowed = ['jpg','jpeg','png','gif'];
        
        if(in_array($file_extension, $allowed))
        {
            $newfilename = $rid.'_'.time().'.'.$file_extension;
            $target_file = $target_dir.$newfilename;
            
            if(move_uploaded_file($_FILES["offer_img"]["tmp_name"], $target_file))
            {
                $imgpath = "images/offers/".$newfilename;
            }
            else
            {
                echo "<script>alert('Image upload failed! Check folder permissions.');</script>";
            }
        }
    }
    
    // INSERT DATA
    $table = "tbl_offers";
    $field_values = ["rest_id", "title", "description", "offer_percentage", "status"];
    $data_values = [$rid, $title, $description, $offer_percentage, $status];
    
    // Add start_date if provided
    if($start_date !== NULL) {
        $field_values[] = "start_date";
        $data_values[] = $start_date;
    }
    
    // Add end_date if provided
    if($end_date !== NULL) {
        $field_values[] = "end_date";
        $data_values[] = $end_date;
    }
    
    if($imgpath)
    {
        $field_values[] = "image";
        $data_values[] = $imgpath;
    }
    
    $h = new Resteggy();
    $check = $h->restinsertdata($field_values, $data_values, $table);
    
    if($check == 1)
    {
        echo "<script>
            toastr.success('Offer Added Successfully!!');
            setTimeout(() => { window.location.href='list_offer.php'; }, 2000);
        </script>";
    }
}

// EDIT OFFER
if(isset($_POST['edit_offer']))
{
    if(hasActiveAdminRestaurantOfferConflict($mysqli, $rid)) {
        echo "<script>alert('Admin already added offer'); window.location.href='add_offer.php?id=".intval($_GET['id'])."';</script>";
        exit;
    }

    $title = $mysqli->real_escape_string($_POST['title']);
    $description = $mysqli->real_escape_string($_POST['description']);
    $offer_percentage = isset($_POST['offer_percentage']) ? floatval($_POST['offer_percentage']) : 0;
    $start_date = !empty($_POST['start_date']) ? $_POST['start_date'] : NULL;
    $end_date = !empty($_POST['end_date']) ? $_POST['end_date'] : NULL;
    $status = $_POST['status'];

    if($offer_percentage <= 0 || $offer_percentage > 100) {
        echo "<script>alert('Offer percentage must be between 1 and 100.'); window.location.href='add_offer.php?id=".intval($_GET['id'])."';</script>";
        exit;
    }

    if(intval($status) === 1 && hasActiveVendorOfferConflict($mysqli, $rid, intval($_GET['id'] ?? 0))) {
        echo "<script>alert('Vendor already added offer'); window.location.href='add_offer.php?id=".intval($_GET['id'])."';</script>";
        exit;
    }
    
    $target_dir = __DIR__ . "/images/offers/";
    
    if(!empty($_FILES['offer_img']['name']))
    {
        // Delete old image
        $old_image_path = __DIR__ . "/" . ltrim($data['image'] ?? '', '/');
        if(!empty($data['image']) && file_exists($old_image_path))
        {
            unlink($old_image_path);
        }
        
        // Upload new image
        $file_extension = strtolower(pathinfo($_FILES["offer_img"]["name"], PATHINFO_EXTENSION));
        $allowed = ['jpg','jpeg','png','gif'];
        
        if(in_array($file_extension, $allowed))
        {
            $newfilename = $rid.'_'.time().'.'.$file_extension;
            $target_file = $target_dir.$newfilename;
            
            if(move_uploaded_file($_FILES["offer_img"]["tmp_name"], $target_file))
            {
                $field = [
                    'title' => $title,
                    'description' => $description,
                    'offer_percentage' => number_format($offer_percentage, 2, '.', ''),
                    'image' => "images/offers/$newfilename",
                    'start_date' => $start_date,
                    'end_date' => $end_date,
                    'status' => $status
                ];
            }
            else
            {
                echo "<script>alert('Image upload failed! Please check images/offers write permissions.');</script>";
            }
        }
    }
    else
    {
        $field = [
            'title' => $title,
            'description' => $description,
            'offer_percentage' => number_format($offer_percentage, 2, '.', ''),
            'start_date' => $start_date,
            'end_date' => $end_date,
            'status' => $status
        ];
    }
    
    $table = "tbl_offers";
    $where = "WHERE id={$_GET['id']} AND rest_id=$rid";
    $h = new Resteggy();
    $check = $h->RestupdateData($field, $table, $where);
    
    if($check == 1)
    {
        echo "<script>
            toastr.success('Offer Updated Successfully!!');
            setTimeout(() => { window.location.href='list_offer.php'; }, 2000);
        </script>";
    }
}
?>
</body>
</html>
