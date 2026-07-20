<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized'); 
}

$data = [];
if(isset($_GET['id']))
{
    $id = $_GET['id'];
    $stmt = $mysqli->query("SELECT * FROM `tbl_services_banner` WHERE id=".$id);
    $data = $stmt->fetch_assoc();
}

function normalizeServiceType($serviceType)
{
    return strtolower(trim((string)$serviceType));
}

function isValidServicesBannerType($serviceType, $bannerType)
{
    $serviceType = normalizeServiceType($serviceType);
    $bannerType = trim((string)$bannerType);

    if($serviceType === 'food delivery') {
        return in_array($bannerType, array('Flash', 'High Protein','Main'), true);
    }

    return $bannerType === 'Main';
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
                    <h4><?php echo isset($_GET['id']) ? 'Edit' : 'Add'; ?> Services Banner</h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_services_banner.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <form method="post" enctype="multipart/form-data">
                                <div class="row">
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Banner Image</label>
                                        <input type="file" name="banner_img" class="fz-form-control" <?php echo !isset($_GET['id']) ? 'required' : ''; ?>>
                                        <?php if(isset($data['img']) && !empty($data['img'])) { ?>
                                        <img src="<?php echo $data['img']; ?>" width="200" height="100" class="mt-2">
                                        <?php } ?>
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Service Type</label>
                                        <select name="service_type" class="fz-form-control" id="service_type" required>
                                            <option value="">Select Service</option>
                                            <option value="Dine-In" <?php echo (isset($data['service_type']) && $data['service_type'] == 'Dine-In') ? 'selected' : ''; ?>>Dine-In</option>
                                            <option value="Take-Away" <?php echo (isset($data['service_type']) && $data['service_type'] == 'Take-Away') ? 'selected' : ''; ?>>Take-Away</option>
                                            <option value="Food Delivery" <?php echo (isset($data['service_type']) && $data['service_type'] == 'Food Delivery') ? 'selected' : ''; ?>>Food Delivery</option>
                                            <option value="Subscription" <?php echo (isset($data['service_type']) && $data['service_type'] == 'Subscription') ? 'selected' : ''; ?>>Subscription</option>
                                            <option value="Drive-Thru" <?php echo (isset($data['service_type']) && $data['service_type'] == 'Drive-Thru') ? 'selected' : ''; ?>>Drive-Thru</option>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Banner Type</label>
                                        <select name="type" class="fz-form-control" id="banner_type" required>
                                            <option value="">Select Type</option>
                                            <option value="Flash" <?php echo (isset($data['type']) && $data['type'] == 'Flash') ? 'selected' : ''; ?>>Flash</option>
                                            <option value="High Protein" <?php echo (isset($data['type']) && $data['type'] == 'High Protein') ? 'selected' : ''; ?>>High Protein</option>
                                            <option value="Main" <?php echo (isset($data['type']) && $data['type'] == 'Main') ? 'selected' : ''; ?>>Main</option>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Status</label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1" <?php echo (isset($data['status']) && $data['status'] == 1) ? 'selected' : ''; ?>>Publish</option>
                                            <option value="0" <?php echo (isset($data['status']) && $data['status'] == 0) ? 'selected' : ''; ?>>Unpublish</option>
                                        </select>
                                    </div>

                                    <div class="form-group col-md-6">
                                        <label class="fz-form-label">Zippy Cafe Banner</label>
                                        <select name="is_zippy_cafe" class="fz-form-control">
                                            <option value="0" <?php echo (!isset($data['is_zippy_cafe']) || $data['is_zippy_cafe'] == 0) ? 'selected' : ''; ?>>No (Normal Banner)</option>
                                            <option value="1" <?php echo (isset($data['is_zippy_cafe']) && $data['is_zippy_cafe'] == 1) ? 'selected' : ''; ?>>Yes (Zippy Cafe Banner)</option>
                                        </select>
                                        <small class="text-muted">Select "Yes" to show this banner only in the Zippy Cafe section of the app.</small>
                                    </div>

                                    <div class="form-group col-12">
                                        <button type="submit" name="submit_banner" class="btn-fz-primary">Submit</button>
                                        <a href="list_services_banner.php" class="btn-fz-outline">Cancel</a>
                                    </div>
                                </div>
                            </form>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
    
    <?php
    if(isset($_POST['submit_banner']))
    {
        $service_type  = $_POST['service_type'];
        $type          = $_POST['type'];
        $status        = $_POST['status'];
        $is_zippy_cafe = isset($_POST['is_zippy_cafe']) ? intval($_POST['is_zippy_cafe']) : 0;
        $validation_error = '';

        $allowed_service_types = array('Dine-In', 'Take-Away', 'Food Delivery', 'Subscription', 'Drive-Thru');
        if(!in_array($service_type, $allowed_service_types, true))
        {
            $validation_error = 'Please select a valid service type!';
        }
        else if(!isValidServicesBannerType($service_type, $type))
        {
            if(normalizeServiceType($service_type) === 'food delivery') {
                $validation_error = 'For Food Delivery, banner type must be Flash ,Main or High Protein!';
            } else {
                $validation_error = 'For this service type, banner type must be Main!';
            }
        }
        
        $target_path = "images/services_banner/";
        if (!file_exists($target_path)) {
            mkdir($target_path, 0777, true);
        }
        
        $imgpath = $target_path . uniqid() . basename($_FILES['banner_img']['name']);

        if($validation_error == '')
        {
            if(isset($_GET['id']))
            {
                // Update
                $id = $_GET['id'];
                if(!empty($_FILES['banner_img']['name']))
                {
                    move_uploaded_file($_FILES['banner_img']['tmp_name'], $imgpath);
                    $stmt = $mysqli->prepare("UPDATE `tbl_services_banner` SET `img`=?, `service_type`=?, `type`=?, `status`=?, `is_zippy_cafe`=? WHERE id=?");
                    $stmt->bind_param("sssiii", $imgpath, $service_type, $type, $status, $is_zippy_cafe, $id);
                }
                else
                {
                    $stmt = $mysqli->prepare("UPDATE `tbl_services_banner` SET `service_type`=?, `type`=?, `status`=?, `is_zippy_cafe`=? WHERE id=?");
                    $stmt->bind_param("ssiii", $service_type, $type, $status, $is_zippy_cafe, $id);
                }
                $stmt->execute();
                $message = "Services Banner Updated Successfully!!";
            }
            else
            {
                // Insert
                move_uploaded_file($_FILES['banner_img']['tmp_name'], $imgpath);
                $stmt = $mysqli->prepare("INSERT INTO `tbl_services_banner`(`img`, `service_type`, `type`, `status`, `is_zippy_cafe`) VALUES (?,?,?,?,?)");
                $stmt->bind_param("sssii", $imgpath, $service_type, $type, $status, $is_zippy_cafe);
                $stmt->execute();
                $message = "Services Banner Added Successfully!!";
            }
        }
        else
        {
            $message = $validation_error;
        }
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            <?php if($validation_error == '') { ?>
            toastr.success("<?php echo $message; ?>", "Services Banner Section", {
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
            })
            setTimeout(function(){ 
                window.location.href="list_services_banner.php"
            },3000);
            <?php } else { ?>
            toastr.error("<?php echo $message; ?>", "Validation Error", {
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
            <?php } ?>
        });
    </script>
    <?php
    }
    ?>

    <script>
    $(document).ready(function() {
        var $serviceType = $('#service_type');
        var $bannerType = $('#banner_type');
        var initialBannerType = <?php echo json_encode(isset($data['type']) ? $data['type'] : ''); ?>;

        function getAllowedTypes(serviceType) {
            if((serviceType || '').toLowerCase() === 'food delivery') {
                return [
                    { value: 'Flash', label: 'Flash' },
                    { value: 'High Protein', label: 'High Protein' },
                    { value: 'Main', label: 'Main' }
                ];
            }

            if(serviceType) {
                return [
                    { value: 'Main', label: 'Main' }
                ];
            }

            return [];
        }

        function refreshBannerTypeOptions(preferredType) {
            var serviceType = $serviceType.val();
            var allowedTypes = getAllowedTypes(serviceType);

            $bannerType.empty();

            if(allowedTypes.length === 0) {
                $bannerType.append('<option value="">Select Type</option>');
                $bannerType.val('');
                return;
            }

            for(var i = 0; i < allowedTypes.length; i++) {
                var item = allowedTypes[i];
                $bannerType.append('<option value="' + item.value + '">' + item.label + '</option>');
            }

            var isPreferredAllowed = false;
            for(var j = 0; j < allowedTypes.length; j++) {
                if(allowedTypes[j].value === preferredType) {
                    isPreferredAllowed = true;
                    break;
                }
            }

            if(isPreferredAllowed) {
                $bannerType.val(preferredType);
            } else {
                $bannerType.val(allowedTypes[0].value);
            }
        }

        refreshBannerTypeOptions(initialBannerType);

        $serviceType.on('change', function() {
            refreshBannerTypeOptions('');
        });

        $('form').on('submit', function(e) {
            var serviceType = ($serviceType.val() || '').toLowerCase();
            var bannerType = $bannerType.val() || '';
            var valid = true;

            if(serviceType === 'food delivery') {
           valid = (bannerType === 'Flash' || bannerType === 'High Protein' || bannerType === 'Main');
                if(!valid) {
                    toastr.error('For Food Delivery, banner type must be Flash or High Protein!', 'Validation Error');
                }
            } else if(serviceType !== '') {
                valid = (bannerType === 'Main');
                if(!valid) {
                    toastr.error('For this service type, banner type must be Main!', 'Validation Error');
                }
            }

            if(!valid) {
                e.preventDefault();
                return false;
            }
        });
    });
    </script>
</body>
</html>
