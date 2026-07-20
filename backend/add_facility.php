<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper {
        display:none;
    }
    </style>
    <?php 
    exit('You are not authorized'); 
}

function csvToUniqueIntArray($csv)
{
    $ids = array();
    $parts = explode(',', (string)$csv);
    foreach($parts as $part)
    {
        $id = intval(trim($part));
        if($id > 0 && !in_array($id, $ids, true))
        {
            $ids[] = $id;
        }
    }
    return $ids;
}

function restaurantExists($mysqli, $restaurantId)
{
    $restaurantId = intval($restaurantId);
    if($restaurantId <= 0) {
        return false;
    }

    $check = $mysqli->query("SELECT id FROM rest_details WHERE id=".$restaurantId." LIMIT 1");
    return ($check && $check->num_rows > 0);
}

function getMappedRestaurantIdByFacility($mysqli, $facilityId)
{
    $facilityId = intval($facilityId);
    if($facilityId <= 0) {
        return 0;
    }

    $facilityRow = $mysqli->query("SELECT restaurant_id FROM tbl_facility WHERE id=".$facilityId." LIMIT 1");
    if($facilityRow && $facilityRow->num_rows > 0) {
        $f = $facilityRow->fetch_assoc();
        if(intval($f['restaurant_id']) > 0) {
            return intval($f['restaurant_id']);
        }
    }

    $q = $mysqli->query("SELECT id FROM rest_details WHERE FIND_IN_SET('".$facilityId."', facility_ids) > 0 ORDER BY id ASC LIMIT 1");
    if($q && $q->num_rows > 0) {
        $row = $q->fetch_assoc();
        return intval($row['id']);
    }

    return 0;
}

function removeFacilityFromAllRestaurants($mysqli, $facilityId)
{
    $facilityId = intval($facilityId);
    if($facilityId <= 0) {
        return;
    }

    $rows = $mysqli->query("SELECT id, facility_ids FROM rest_details WHERE FIND_IN_SET('".$facilityId."', facility_ids) > 0");
    if(!$rows) {
        return;
    }

    while($rest = $rows->fetch_assoc())
    {
        $current = csvToUniqueIntArray($rest['facility_ids']);
        $updated = array();
        foreach($current as $value)
        {
            if($value !== $facilityId) {
                $updated[] = $value;
            }
        }

        $updatedCsv = implode(',', $updated);
        $updateStmt = $mysqli->prepare("UPDATE rest_details SET facility_ids=? WHERE id=? LIMIT 1");
        if($updateStmt) {
            $restId = intval($rest['id']);
            $updateStmt->bind_param("si", $updatedCsv, $restId);
            $updateStmt->execute();
            $updateStmt->close();
        }
    }
}

function addFacilityToRestaurant($mysqli, $restaurantId, $facilityId)
{
    $restaurantId = intval($restaurantId);
    $facilityId = intval($facilityId);

    if($restaurantId <= 0 || $facilityId <= 0) {
        return false;
    }

    $restQ = $mysqli->query("SELECT facility_ids FROM rest_details WHERE id=".$restaurantId." LIMIT 1");
    if(!$restQ || $restQ->num_rows === 0) {
        return false;
    }

    $rest = $restQ->fetch_assoc();
    $ids = csvToUniqueIntArray($rest['facility_ids']);
    if(!in_array($facilityId, $ids, true)) {
        $ids[] = $facilityId;
    }

    $updatedCsv = implode(',', $ids);
    $updateStmt = $mysqli->prepare("UPDATE rest_details SET facility_ids=? WHERE id=? LIMIT 1");
    if(!$updateStmt) {
        return false;
    }

    $updateStmt->bind_param("si", $updatedCsv, $restaurantId);
    $ok = $updateStmt->execute();
    $updateStmt->close();

    return $ok;
}

function syncFacilityRestaurantMapping($mysqli, $facilityId, $restaurantId)
{
    $facilityId = intval($facilityId);
    $restaurantId = intval($restaurantId);

    if($facilityId <= 0 || $restaurantId <= 0) {
        return false;
    }

    $facilityUpdateStmt = $mysqli->prepare("UPDATE tbl_facility SET restaurant_id=? WHERE id=? LIMIT 1");
    if(!$facilityUpdateStmt) {
        return false;
    }

    $facilityUpdateStmt->bind_param("ii", $restaurantId, $facilityId);
    $facilitySaved = $facilityUpdateStmt->execute();
    $facilityUpdateStmt->close();

    if(!$facilitySaved) {
        return false;
    }

    removeFacilityFromAllRestaurants($mysqli, $facilityId);
    return addFacilityToRestaurant($mysqli, $restaurantId, $facilityId);
}

$is_edit = (isset($_GET['id']) && intval($_GET['id']) > 0);
$edit_id = $is_edit ? intval($_GET['id']) : 0;
$data = array();
$selected_restaurant_id = 0;

if($is_edit)
{
    $facilityQuery = $mysqli->query("SELECT * FROM tbl_facility WHERE id=".$edit_id." LIMIT 1");
    if($facilityQuery && $facilityQuery->num_rows > 0)
    {
        $data = $facilityQuery->fetch_assoc();
        $selected_restaurant_id = getMappedRestaurantIdByFacility($mysqli, $edit_id);
    }
    else
    {
        $is_edit = false;
        $edit_id = 0;
        $data = array();
    }
}

$restaurants = array();
$restaurantsQ = $mysqli->query("SELECT id, title, status FROM rest_details ORDER BY title ASC");
if($restaurantsQ)
{
    while($rest = $restaurantsQ->fetch_assoc())
    {
        $restaurants[] = $rest;
    }
}

$toast_message = '';
$toast_type = '';
$redirect_to_list = false;
?>

<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
    
    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12 col-lg-12">
                    <div class="fz-page-header">
                        <div>
                            <h4><?php echo $is_edit ? 'Edit Facility' : 'Add New Facility'; ?></h4>
                            <p><?php echo $is_edit ? 'Update facility details' : 'Create a new facility'; ?></p>
                        </div>
                        <a href="list_facility.php" class="btn-fz-outline">← Back</a>
                    </div>
                    <div class="fz-card">
                        <div class="card-body">
                            <div class="basic-form">
                                <?php 
                                if($is_edit) {
                                ?>
                                
                                <!-- EDIT FORM -->
                                <form method="post" enctype="multipart/form-data">
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Facility Title *</label>
                                        <input type="text" name="title" class="fz-form-control" value="<?php echo htmlspecialchars($data['title']); ?>" placeholder="e.g., Rooftop Seating" required>
                                    </div>

                                    <div class="form-group">
                                        <label class="fz-form-label">Select Restaurant *</label>
                                        <select name="restaurant_id" class="fz-form-control" required>
                                            <option value="">Select Restaurant</option>
                                            <?php foreach($restaurants as $rest) { ?>
                                                <option value="<?php echo intval($rest['id']); ?>" <?php if(intval($selected_restaurant_id) === intval($rest['id'])) { echo 'selected'; } ?>>
                                                    <?php echo htmlspecialchars($rest['title']); ?><?php if(intval($rest['status']) !== 1) { echo ' (Inactive)'; } ?>
                                                </option>
                                            <?php } ?>
                                        </select>
                                    </div>
                                    
                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Facility Icon</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="facility_img" class="custom-file-input">
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Current Icon</label><br>
                                        <img src="<?php echo htmlspecialchars($data['img']); ?>" width="100px" class="border p-2 rounded"/>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Status *</label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1" <?php if($data['status'] == 1) echo 'selected'; ?>>Active</option>
                                            <option value="0" <?php if($data['status'] == 0) echo 'selected'; ?>>Inactive</option>
                                        </select>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="edit_facility" class="btn-fz-primary mb-2">
                                            <i class="la la-check"></i> Update Facility
                                        </button>
                                        <a href="list_facility.php" class="btn btn-secondary mb-2">
                                            <i class="la la-times"></i> Cancel
                                        </a>
                                    </div>
                                </form>
                                
                                <?php } else { ?>
                                
                                <!-- ADD FORM -->
                                <form method="post" enctype="multipart/form-data">
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Facility Title *</label>
                                        <input type="text" name="title" class="fz-form-control" placeholder="e.g., WiFi, Parking, Rooftop Seating" required>
                                    </div>

                                    <div class="form-group">
                                        <label class="fz-form-label">Select Restaurant *</label>
                                        <select name="restaurant_id" class="fz-form-control" required>
                                            <option value="">Select Restaurant</option>
                                            <?php foreach($restaurants as $rest) { ?>
                                                <option value="<?php echo intval($rest['id']); ?>">
                                                    <?php echo htmlspecialchars($rest['title']); ?><?php if(intval($rest['status']) !== 1) { echo ' (Inactive)'; } ?>
                                                </option>
                                            <?php } ?>
                                        </select>
                                    </div>
                                    
                                    <div class="input-group mb-3">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Facility Icon</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="facility_img" class="custom-file-input" required>
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Status *</label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1">Active</option>
                                            <option value="0">Inactive</option>
                                        </select>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="add_facility" class="btn-fz-primary mb-2">
                                            <i class="la la-plus"></i> Add Facility
                                        </button>
                                        <a href="list_facility.php" class="btn btn-secondary mb-2">
                                            <i class="la la-times"></i> Cancel
                                        </a>
                                    </div>
                                </form>
                                
                                <?php } ?>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
    
    <?php 
    // ADD FACILITY
    if(isset($_POST['add_facility'])) {
        $title = trim($_POST['title']);
        $status = intval($_POST['status']);
        $restaurant_id = intval($_POST['restaurant_id']);

        if($title === '') {
            $toast_message = "Facility title is required!";
            $toast_type = "error";
        }
        else if($restaurant_id <= 0 || !restaurantExists($mysqli, $restaurant_id)) {
            $toast_message = "Please select a valid restaurant!";
            $toast_type = "error";
        }
        else if(empty($_FILES['facility_img']['name'])) {
            $toast_message = "Facility icon is required!";
            $toast_type = "error";
        }
        else {
            $target_dir = "images/facility/";
            if(!file_exists($target_dir)) {
                mkdir($target_dir, 0777, true);
            }
            
            $temp = explode(".", $_FILES["facility_img"]["name"]);
            $newfilename = round(microtime(true)) . '.' . end($temp);
            $target_file = $target_dir . basename($newfilename);
            
            if(!move_uploaded_file($_FILES["facility_img"]["tmp_name"], $target_file)) {
                $toast_message = "Facility icon upload failed!";
                $toast_type = "error";
            }
            else {
                $insertStmt = $mysqli->prepare("INSERT INTO tbl_facility (title, img, status, restaurant_id) VALUES (?, ?, ?, ?)");
                if($insertStmt) {
                    $insertStmt->bind_param("ssii", $title, $target_file, $status, $restaurant_id);
                    $insert_ok = $insertStmt->execute();
                    $new_facility_id = intval($mysqli->insert_id);
                    $insertStmt->close();

                    if($insert_ok && $new_facility_id > 0 && syncFacilityRestaurantMapping($mysqli, $new_facility_id, $restaurant_id)) {
                        $toast_message = "Facility Added Successfully!";
                        $toast_type = "success";
                        $redirect_to_list = true;
                    } else {
                        $toast_message = "Facility was added but restaurant mapping failed. Please edit and try again.";
                        $toast_type = "error";
                    }
                } else {
                    $toast_message = "Unable to add facility right now!";
                    $toast_type = "error";
                }
            }
        }
    }
    
    // EDIT FACILITY
    if(isset($_POST['edit_facility'])) {
        $title = trim($_POST['title']);
        $status = intval($_POST['status']);
        $restaurant_id = intval($_POST['restaurant_id']);
        $facility_id = $edit_id;

        if($facility_id <= 0) {
            $toast_message = "Invalid facility selected!";
            $toast_type = "error";
        }
        else if($title === '') {
            $toast_message = "Facility title is required!";
            $toast_type = "error";
        }
        else if($restaurant_id <= 0 || !restaurantExists($mysqli, $restaurant_id)) {
            $toast_message = "Please select a valid restaurant!";
            $toast_type = "error";
        }
        else {
            $update_ok = false;

            if(!empty($_FILES["facility_img"]["name"])) {
                $target_dir = "images/facility/";
                if(!file_exists($target_dir)) {
                    mkdir($target_dir, 0777, true);
                }

                $temp = explode(".", $_FILES["facility_img"]["name"]);
                $newfilename = round(microtime(true)) . '.' . end($temp);
                $target_file = $target_dir . basename($newfilename);

                if(move_uploaded_file($_FILES["facility_img"]["tmp_name"], $target_file)) {
                    $updateStmt = $mysqli->prepare("UPDATE tbl_facility SET title=?, img=?, status=?, restaurant_id=? WHERE id=? LIMIT 1");
                    if($updateStmt) {
                        $updateStmt->bind_param("ssiii", $title, $target_file, $status, $restaurant_id, $facility_id);
                        $update_ok = $updateStmt->execute();
                        $updateStmt->close();
                    }
                }
            }
            else {
                $updateStmt = $mysqli->prepare("UPDATE tbl_facility SET title=?, status=?, restaurant_id=? WHERE id=? LIMIT 1");
                if($updateStmt) {
                    $updateStmt->bind_param("siii", $title, $status, $restaurant_id, $facility_id);
                    $update_ok = $updateStmt->execute();
                    $updateStmt->close();
                }
            }

            if($update_ok && syncFacilityRestaurantMapping($mysqli, $facility_id, $restaurant_id)) {
                $toast_message = "Facility Updated Successfully!";
                $toast_type = "success";
                $redirect_to_list = true;
            } else {
                $toast_message = "Unable to update facility. Please try again!";
                $toast_type = "error";
            }
        }
    }

    if($toast_message !== '') {
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            toastr.<?php echo ($toast_type === 'success') ? 'success' : 'error'; ?>("<?php echo $toast_message; ?>", "Facility Section", {
                timeOut: 5e3,
                closeButton: !0,
                debug: !1,
                newestOnTop: !0,
                progressBar: !0,
                preventDuplicates: !0,
                onclick: null,
                showDuration: "300",
                hideDuration: "1000",
                extendedTimeOut: "1000",
                showEasing: "swing",
                hideEasing: "linear",
                showMethod: "fadeIn",
                hideMethod: "fadeOut",
                tapToDismiss: !1
            });
            <?php if($redirect_to_list) { ?>
            setTimeout(function(){ 
                window.location.href="list_facility.php";
            }, 3000);
            <?php } ?>
        });
    </script>
    <?php
    }
    ?>
    
</body>
</html>
