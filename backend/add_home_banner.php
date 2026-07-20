<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper
    {
        display:none;
    }
    </style>
    <?php 
    exit('You are not authorized'); 
}
?>

<body>
    <?php include 'include/nav_header.php';?>
    
    <!--**********************************
        Header start
    ***********************************-->
    <?php include 'include/header.php';?>
    <!--**********************************
        Header end ti-comment-alt
    ***********************************-->

    <!--**********************************
        Sidebar start
    ***********************************-->
    <?php include 'include/sidebar.php';?>
    <!--**********************************
        Sidebar end
    ***********************************-->
    
    <!--**********************************
        Content body start
    ***********************************-->
    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div>
                    <h4><?php echo isset($_GET['id']) ? 'Edit Home Banner' : 'Add Home Banner'; ?></h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_home_banner.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <?php
                    if(isset($_GET['id']))
                    {
                        $data = $mysqli->query("select * from tbl_home_banner where id=".$_GET['id']."")->fetch_assoc();
                    ?>
                    <form method="post" enctype="multipart/form-data">

                        <div class="form-group">
                            <label class="fz-form-label">Banner Title</label>
                            <input type="text" class="fz-form-control" name="title" value="<?php echo isset($data['title']) ? $data['title'] : ''; ?>" placeholder="Enter Banner Title" required>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Banner Subtitle</label>
                            <input type="text" class="fz-form-control" name="subtitle" value="<?php echo isset($data['subtitle']) ? $data['subtitle'] : ''; ?>" placeholder="Enter Banner Subtitle">
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Upload Banner Image</label>
                            <input type="file" name="cat_img" class="fz-form-control">
                        </div>
                        <div class="form-group">
                            <img src="<?php echo isset($data['banner_img']) ? $data['banner_img'] : ''; ?>" width="200px" height="80px"/>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Banner Type</label>
                            <select name="banner_type" id="banner_type" class="fz-form-control" required>
                            <option value="None" <?php if(isset($data['banner_type']) && $data['banner_type'] == 'None'){echo 'selected';}?>>None (Just Display)</option>
                            <option value="Restaurant" <?php if(isset($data['banner_type']) && $data['banner_type'] == 'Restaurant'){echo 'selected';}?>>Link to Restaurant</option>
                            <option value="Category" <?php if(isset($data['banner_type']) && $data['banner_type'] == 'Category'){echo 'selected';}?>>Link to Category</option>
                            <option value="External" <?php if(isset($data['banner_type']) && $data['banner_type'] == 'External'){echo 'selected';}?>>External Link</option>
                        </select>
                        </div>

                        <div class="form-group" id="restaurant_section" style="display:none;">
                            <label class="fz-form-label">Select Restaurant</label>
                            <select name="type_id_restaurant" class="fz-form-control" id="type_id_restaurant">
                            <option value="0">Select Restaurant</option>
                            <?php
                            $karar = $mysqli->query("select id,title from rest_details where status=1");
                            while($row = $karar->fetch_assoc())
                            {
                            ?>
                            <option value="<?php echo $row['id'];?>" <?php if(isset($data['banner_type']) && $data['banner_type'] == 'Restaurant' && isset($data['type_id']) && $data['type_id'] == $row['id']){echo 'selected';}?>><?php echo $row['title'];?></option>
                            <?php } ?>
                        </select>
                        </div>

                        <div class="form-group" id="category_section" style="display:none;">
                            <label class="fz-form-label">Select Category</label>
                            <select name="type_id_category" class="fz-form-control">
                            <option value="0">Select Category</option>
                            <?php
                            $karar = $mysqli->query("select id,cat_name from tbl_category where cat_status=1");
                            while($row = $karar->fetch_assoc())
                            {
                            ?>
                            <option value="<?php echo $row['id'];?>" <?php if(isset($data['banner_type']) && $data['banner_type'] == 'Category' && isset($data['type_id']) && $data['type_id'] == $row['id']){echo 'selected';}?>><?php echo $row['cat_name'];?></option>
                            <?php } ?>
                        </select>
                        </div>

                        <div class="form-group" id="external_section" style="display:none;">
                            <label class="fz-form-label">External Link URL</label>
                            <input type="url" class="fz-form-control" name="external_link" value="<?php echo isset($data['external_link']) ? $data['external_link'] : ''; ?>" placeholder="https://example.com">
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Display Order</label>
                            <input type="number" class="fz-form-control" name="display_order" value="<?php echo isset($data['display_order']) ? $data['display_order'] : '1'; ?>" placeholder="Enter Display Order (Lower = Higher Priority)" min="1" step="1" required>
                            <small class="text-muted">Lower number = Higher priority (e.g., 1 will show first)</small>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Zippy Cafe Banner</label>
                            <select name="is_zippy_cafe" class="fz-form-control">
                                <option value="0" <?php if(isset($data['is_zippy_cafe']) && $data['is_zippy_cafe'] == 0){echo 'selected';}?>>No (Normal Banner)</option>
                                <option value="1" <?php if(isset($data['is_zippy_cafe']) && $data['is_zippy_cafe'] == 1){echo 'selected';}?>>Yes (Zippy Cafe Banner)</option>
                            </select>
                            <small class="text-muted">Select "Yes" to show this banner only in the Zippy Cafe section of the app.</small>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Banner Status</label>
                            <select name="status" class="fz-form-control" required>
                                <option value="1" <?php if(isset($data['status']) && $data['status'] == 1){echo 'selected';}?>>Active</option>
                                <option value="0" <?php if(isset($data['status']) && $data['status'] == 0){echo 'selected';}?>>Inactive</option>
                            </select>
                        </div>

                        <div class="col-12">
                            <button type="submit" name="edit_banner" class="btn-fz-primary mb-2">Update Banner</button>
                        </div>
                    </form>
                    <?php } else { ?>
                    <form method="post" enctype="multipart/form-data">

                        <div class="form-group">
                            <label class="fz-form-label">Banner Title</label>
                            <input type="text" class="fz-form-control" name="title" placeholder="Enter Banner Title" required>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Banner Subtitle</label>
                            <input type="text" class="fz-form-control" name="subtitle" placeholder="Enter Banner Subtitle">
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Upload Banner Image</label>
                            <input type="file" name="cat_img" class="fz-form-control" required>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Banner Type</label>
                            <select name="banner_type" id="banner_type_add" class="fz-form-control" required>
                            <option value="None">None (Just Display)</option>
                            <option value="Restaurant">Link to Restaurant</option>
                            <option value="Category">Link to Category</option>
                            <option value="External">External Link</option>
                        </select>
                        </div>

                        <div class="form-group" id="restaurant_section_add" style="display:none;">
                            <label class="fz-form-label">Select Restaurant</label>
                            <select name="type_id_restaurant" class="fz-form-control" id="type_id_restaurant_add">
                                <option value="0">Select Restaurant</option>
                                <?php
                                $karar = $mysqli->query("select id,title from rest_details where status=1");
                                while($row = $karar->fetch_assoc())
                                {
                                ?>
                                <option value="<?php echo $row['id'];?>"><?php echo $row['title'];?></option>
                                <?php } ?>
                            </select>
                        </div>

                        <div class="form-group" id="category_section_add" style="display:none;">
                            <label class="fz-form-label">Select Category</label>
                            <select name="type_id_category" class="fz-form-control">
                                <option value="0">Select Category</option>
                                <?php
                                $karar = $mysqli->query("select id,cat_name from tbl_category where cat_status=1");
                                while($row = $karar->fetch_assoc())
                                {
                                ?>
                                <option value="<?php echo $row['id'];?>"><?php echo $row['cat_name'];?></option>
                                <?php } ?>
                            </select>
                        </div>

                        <div class="form-group" id="external_section_add" style="display:none;">
                            <label class="fz-form-label">External Link URL</label>
                            <input type="url" class="fz-form-control" name="external_link" placeholder="https://example.com">
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Display Order</label>
                            <input type="number" class="fz-form-control" name="display_order" value="1" placeholder="Enter Display Order" min="1" step="1" required>
                            <small class="text-muted">Lower number = Higher priority (e.g., 1 will show first)</small>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Zippy Cafe Banner</label>
                            <select name="is_zippy_cafe" class="fz-form-control">
                                <option value="0">No (Normal Banner)</option>
                                <option value="1">Yes (Zippy Cafe Banner)</option>
                            </select>
                            <small class="text-muted">Select "Yes" to show this banner only in the Zippy Cafe section of the app.</small>
                        </div>

                        <div class="form-group">
                            <label class="fz-form-label">Banner Status</label>
                            <select name="status" class="fz-form-control" required>
                                <option value="1">Active</option>
                                <option value="0">Inactive</option>
                            </select>
                        </div>

                        <div class="col-12">
                            <button type="submit" name="add_banner" class="btn-fz-primary mb-2">Add Banner</button>
                        </div>
                    </form>
                    <?php } ?>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
    
    <?php 
    if(isset($_POST['add_banner']))
    {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $subtitle = mysqli_real_escape_string($mysqli, $_POST['subtitle']);
        $status = $_POST['status'];
        $banner_type = $_POST['banner_type'];
        $display_order = isset($_POST['display_order']) ? intval($_POST['display_order']) : 1;
        if($display_order < 1)
        {
            $display_order = 1;
        }
        $is_zippy_cafe = isset($_POST['is_zippy_cafe']) ? intval($_POST['is_zippy_cafe']) : 0;
        $validation_error = '';

        $type_id = 0;
        $external_link = NULL;

        if($banner_type == 'Restaurant')
        {
            $type_id = isset($_POST['type_id_restaurant']) ? intval($_POST['type_id_restaurant']) : 0;
            if($type_id <= 0)
            {
                $validation_error = 'Please select any restaurant first!';
            }
        }
        else if($banner_type == 'Category')
        {
            $type_id = $_POST['type_id_category'];
        }
        else if($banner_type == 'External')
        {
            $external_link = mysqli_real_escape_string($mysqli, $_POST['external_link']);
        }
        if($validation_error != '')
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.error("<?php echo $validation_error; ?>", "Validation Error", {
                timeOut: 5e3,
                closeButton: !0,
                progressBar: !0,
                tapToDismiss: !1
            });
          });
        </script>
        <?php
        }
        else
        {
            $target_dir = "images/banner/";
            $temp = explode(".", $_FILES["cat_img"]["name"]);
            $newfilename = round(microtime(true)) . '.' . end($temp);
            $target_file = $target_dir . basename($newfilename);

            move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);

            $table="tbl_home_banner";
            $field_values=array("title","subtitle","banner_img","banner_type","type_id","external_link","status","display_order","is_zippy_cafe");
            $data_values=array("$title","$subtitle","$target_file","$banner_type","$type_id","$external_link","$status","$display_order","$is_zippy_cafe");
            
            $h = new Resteggy();
            $check = $h->restinsertdata($field_values,$data_values,$table);
            
            if($check == 1)
            {
            ?>
            <script type="text/javascript">
              $(document).ready(function() {
                toastr.success("Banner Add Successfully!!", "Home Banner Section", {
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
                    window.location.href="list_home_banner.php";
                },3000);
              });
            </script>
            <?php 
            }
        }
    }
    ?>
    
    <?php 
    if(isset($_POST['edit_banner']))
    {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $subtitle = mysqli_real_escape_string($mysqli, $_POST['subtitle']);
        $status = $_POST['status'];
        $banner_type = $_POST['banner_type'];
        $display_order = isset($_POST['display_order']) ? intval($_POST['display_order']) : 1;
        if($display_order < 1)
        {
            $display_order = 1;
        }
        $is_zippy_cafe = isset($_POST['is_zippy_cafe']) ? intval($_POST['is_zippy_cafe']) : 0;
        $validation_error = '';

        $type_id = 0;
        $external_link = NULL;

        if($banner_type == 'Restaurant')
        {
            $type_id = isset($_POST['type_id_restaurant']) ? intval($_POST['type_id_restaurant']) : 0;
            if($type_id <= 0)
            {
                $validation_error = 'Please select any restaurant first!';
            }
        }
        else if($banner_type == 'Category')
        {
            $type_id = $_POST['type_id_category'];
        }
        else if($banner_type == 'External')
        {
            $external_link = mysqli_real_escape_string($mysqli, $_POST['external_link']);
        }

        $target_dir = "images/banner/";
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);

                if($validation_error != '')
                {
                ?>
                <script type="text/javascript">
                    $(document).ready(function() {
                        toastr.error("<?php echo $validation_error; ?>", "Validation Error", {
                                timeOut: 5e3,
                                closeButton: !0,
                                progressBar: !0,
                                tapToDismiss: !1
                        });
                    });
                </script>
                <?php
                }
                else
                {
                        if($_FILES["cat_img"]["name"] != '')
                        {
                                move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);

                                $table="tbl_home_banner";
                                $field = array('title'=>$title,'subtitle'=>$subtitle,'banner_img'=>$target_file,'banner_type'=>$banner_type,'type_id'=>$type_id,'external_link'=>$external_link,'status'=>$status,'display_order'=>$display_order,'is_zippy_cafe'=>$is_zippy_cafe);
                                $where = "where id=".$_GET['id']."";
                                $h = new Resteggy();
                                $check = $h->RestupdateData($field,$table,$where);
                        }
                        else
                        {
                                $table="tbl_home_banner";
                                $field = array('title'=>$title,'subtitle'=>$subtitle,'banner_type'=>$banner_type,'type_id'=>$type_id,'external_link'=>$external_link,'status'=>$status,'display_order'=>$display_order,'is_zippy_cafe'=>$is_zippy_cafe);
                                $where = "where id=".$_GET['id']."";
                                $h = new Resteggy();
                                $check = $h->RestupdateData($field,$table,$where);
                        }
            
                        if($check == 1)
                        {
                        ?>
                        <script type="text/javascript">
                            $(document).ready(function() {
                                toastr.success("Banner Update Successfully!!", "Home Banner Section", {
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
                                        window.location.href="list_home_banner.php";
                                },3000);
                            });
                        </script>
                        <?php 
                        }
                }
    }
    ?>
    
    <script>
    $(document).ready(function() {
        // Edit mode - Show/hide sections based on selected banner type
        <?php if(isset($_GET['id'])) { ?>
        var bannerType = $('#banner_type').val();
        toggleSections(bannerType);
        <?php } ?>
        
        // Banner type change handler - Edit mode
        $('#banner_type').change(function() {
            var selectedType = $(this).val();
            toggleSections(selectedType);
        });
        
        // Banner type change handler - Add mode
        $('#banner_type_add').change(function() {
            var selectedType = $(this).val();
            toggleSectionsAdd(selectedType);
        });
        
        function toggleSections(type) {
            $('#restaurant_section').hide();
            $('#category_section').hide();
            $('#external_section').hide();

            $('#type_id_restaurant').prop('required', false);
            
            if(type == 'Restaurant') {
                $('#restaurant_section').show();
                $('#type_id_restaurant').prop('required', true);
            } else if(type == 'Category') {
                $('#category_section').show();
            } else if(type == 'External') {
                $('#external_section').show();
            }
        }
        
        function toggleSectionsAdd(type) {
            $('#restaurant_section_add').hide();
            $('#category_section_add').hide();
            $('#external_section_add').hide();

            $('#type_id_restaurant_add').prop('required', false);
            
            if(type == 'Restaurant') {
                $('#restaurant_section_add').show();
                $('#type_id_restaurant_add').prop('required', true);
            } else if(type == 'Category') {
                $('#category_section_add').show();
            } else if(type == 'External') {
                $('#external_section_add').show();
            }
        }

        $('form').on('submit', function(e) {
            var isEditForm = $('#banner_type').length > 0;
            var selectedType = isEditForm ? $('#banner_type').val() : $('#banner_type_add').val();

            if(selectedType == 'Restaurant') {
                var selectedRestaurant = isEditForm ? $('#type_id_restaurant').val() : $('#type_id_restaurant_add').val();
                if(!selectedRestaurant || selectedRestaurant == '0') {
                    e.preventDefault();
                    toastr.error('Please select any restaurant first!', 'Validation Error', {
                        timeOut: 5e3,
                        closeButton: !0,
                        progressBar: !0,
                        tapToDismiss: !1
                    });
                    return false;
                }
            }
        });
    });
    </script>
    
</body>
</html>
