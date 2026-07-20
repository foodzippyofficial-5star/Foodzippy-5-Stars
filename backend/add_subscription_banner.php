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

// Ensure page_type column exists in tbl_subscription_banner
$check_column = $mysqli->query("SHOW COLUMNS FROM tbl_subscription_banner LIKE 'page_type'");
if(!$check_column || $check_column->num_rows == 0) {
    $mysqli->query("ALTER TABLE tbl_subscription_banner ADD COLUMN `page_type` VARCHAR(50) DEFAULT 'page1' COMMENT 'Page identifier: page1, page2, page3, etc'");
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
                    <h4><?php echo isset($_GET['id']) ? 'Edit Subscription Banner' : 'Add Subscription Banner'; ?></h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_subscription_banner.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                                <?php 
                                if(isset($_GET['id']))
                                {
                                    $data = $mysqli->query("select * from tbl_subscription_banner where id=".$_GET['id']."")->fetch_assoc();
                                ?>
                                <form method="post" enctype="multipart/form-data">
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Page Type</label>
                                        <select name="page_type" class="fz-form-control" required>
                                            <option value="">-- Select Page --</option>
                                            <option value="page1" <?php if(isset($data['page_type']) && $data['page_type'] == 'page1'){echo 'selected';}?>>Page 1</option>
                                            <option value="page2" <?php if(isset($data['page_type']) && $data['page_type'] == 'page2'){echo 'selected';}?>>Page 2</option>
                                            <option value="page3" <?php if(isset($data['page_type']) && $data['page_type'] == 'page3'){echo 'selected';}?>>Page 3</option>
                                            <option value="page4" <?php if(isset($data['page_type']) && $data['page_type'] == 'page4'){echo 'selected';}?>>Page 4</option>
                                            <option value="page5" <?php if(isset($data['page_type']) && $data['page_type'] == 'page5'){echo 'selected';}?>>Page 5</option>
                                        </select>
                                        <small class="text-muted">Select which page this banner will be displayed on</small>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Title</label>
                                        <input type="text" class="fz-form-control" name="title" value="<?php echo $data['title'];?>" placeholder="Enter Banner Title" required>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Subtitle</label>
                                        <input type="text" class="fz-form-control" name="subtitle" value="<?php echo $data['subtitle'];?>" placeholder="Enter Banner Subtitle">
                                    </div>
                                    
                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Banner Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input">
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    <div class="form-group">
                                        <img src="<?php echo $data['banner_img'];?>" width="200px" height="80px"/>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Type</label>
                                        <select name="banner_type" id="banner_type" class="fz-form-control" required>
                                            <option value="Restaurant" <?php if($data['banner_type'] == 'Restaurant'){echo 'selected';}?>>Link to Restaurant</option>
                                            <option value="External" <?php if($data['banner_type'] == 'External'){echo 'selected';}?>>External Link</option>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group" id="restaurant_section" style="display:none;">
                                        <label class="fz-form-label">Select Restaurant</label>
                                        <select name="type_id_restaurant" class="fz-form-control">
                                            <option value="0">Select Restaurant</option>
                                            <?php 
                                            $karar = $mysqli->query("select id,title from rest_details where status=1");
                                            while($row = $karar->fetch_assoc())
                                            {
                                            ?>
                                            <option value="<?php echo $row['id'];?>" <?php if($data['banner_type'] == 'Restaurant' && $data['type_id'] == $row['id']){echo 'selected';}?>><?php echo $row['title'];?></option>
                                            <?php } ?>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group" id="external_section" style="display:none;">
                                        <label class="fz-form-label">External Link URL</label>
                                        <input type="url" class="fz-form-control" name="external_link" value="<?php echo $data['external_link'];?>" placeholder="https://example.com">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Background Color</label>
                                        <div class="input-group">
                                            <input type="color" class="fz-form-control" id="bg_color" name="bg_color" value="<?php echo $data['bg_color'];?>" style="height: 45px;">
                                            <input type="text" class="fz-form-control" id="bg_color_text" value="<?php echo $data['bg_color'];?>" readonly placeholder="#000000" style="max-width: 120px; margin-left: 10px;">
                                        </div>
                                        <small class="text-muted">Pick a background color for the banner display in app</small>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Status</label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Active</option>
                                            <option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>Inactive</option>
                                        </select>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="edit_banner" class="btn-fz-primary mb-2">Update Banner</button>
                                    </div>
                                </form>
                                <?php } else { ?>
                                <form method="post" enctype="multipart/form-data">
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Page Type</label>
                                        <select name="page_type" class="fz-form-control" required>
                                            <option value="">-- Select Page --</option>
                                            <option value="page1">Page 1</option>
                                            <option value="page2">Page 2</option>
                                            <option value="page3">Page 3</option>
                                            <option value="page4">Page 4</option>
                                            <option value="page5">Page 5</option>
                                        </select>
                                        <small class="text-muted">Select which page this banner will be displayed on</small>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Title</label>
                                        <input type="text" class="fz-form-control" name="title" placeholder="Enter Banner Title" required>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Subtitle</label>
                                        <input type="text" class="fz-form-control" name="subtitle" placeholder="Enter Banner Subtitle">
                                    </div>
                                    
                                    <div class="input-group mb-3">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Banner Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input" required>
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Type</label>
                                        <select name="banner_type" id="banner_type_add" class="fz-form-control" required>
                                            <option value="Restaurant">Link to Restaurant</option>
                                            <option value="External">External Link</option>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group" id="restaurant_section_add" style="display:block;">
                                        <label class="fz-form-label">Select Restaurant</label>
                                        <select name="type_id_restaurant" class="fz-form-control">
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
                                    
                                    <div class="form-group" id="external_section_add" style="display:none;">
                                        <label class="fz-form-label">External Link URL</label>
                                        <input type="url" class="fz-form-control" name="external_link" placeholder="https://example.com">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Background Color</label>
                                        <div class="input-group">
                                            <input type="color" class="fz-form-control" id="bg_color_add" name="bg_color" value="#FF6B6B" style="height: 45px;">
                                            <input type="text" class="fz-form-control" id="bg_color_text_add" value="#FF6B6B" readonly placeholder="#000000" style="max-width: 120px; margin-left: 10px;">
                                        </div>
                                        <small class="text-muted">Pick a background color for the banner display in app</small>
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

    <?php include 'include/eatgft.php';?>

    <?php 
    if(isset($_POST['add_banner']))
    {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $subtitle = mysqli_real_escape_string($mysqli, $_POST['subtitle']);
        $status = $_POST['status'];
        $banner_type = $_POST['banner_type'];
        $bg_color = mysqli_real_escape_string($mysqli, $_POST['bg_color']);
        $page_type = mysqli_real_escape_string($mysqli, $_POST['page_type']);
        
        $type_id = 0;
        $external_link = NULL;
        
        if($banner_type == 'Restaurant')
        {
            $type_id = $_POST['type_id_restaurant'];
        }
        else if($banner_type == 'External')
        {
            $external_link = mysqli_real_escape_string($mysqli, $_POST['external_link']);
        }
        
        $target_dir = "images/banner/";
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);
        
        if(move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file))
        {
            $table="tbl_subscription_banner";
            $field_values=array("title","subtitle","banner_img","banner_type","type_id","external_link","bg_color","status","page_type");
            $data_values=array("$title","$subtitle","$target_file","$banner_type","$type_id","$external_link","$bg_color","$status","$page_type");
            
            $h = new Resteggy();
            $check = $h->restinsertdata($field_values,$data_values,$table);
            
            if($check == 1)
            {
            ?>
            <script type="text/javascript">
              $(document).ready(function() {
                toastr.success("Banner Added Successfully!!", "Subscription Banner", {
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
                    window.location.href="list_subscription_banner.php";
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
        $bg_color = mysqli_real_escape_string($mysqli, $_POST['bg_color']);
        $page_type = mysqli_real_escape_string($mysqli, $_POST['page_type']);
        
        $type_id = 0;
        $external_link = NULL;
        
        if($banner_type == 'Restaurant')
        {
            $type_id = $_POST['type_id_restaurant'];
        }
        else if($banner_type == 'External')
        {
            $external_link = mysqli_real_escape_string($mysqli, $_POST['external_link']);
        }
        
        $target_dir = "images/banner/";
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);
        
        if($_FILES["cat_img"]["name"] != '')
        {       
            move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
            
            $table="tbl_subscription_banner";
            $field = array('title'=>$title,'subtitle'=>$subtitle,'banner_img'=>$target_file,'banner_type'=>$banner_type,'type_id'=>$type_id,'external_link'=>$external_link,'bg_color'=>$bg_color,'status'=>$status,'page_type'=>$page_type);
            $where = "where id=".$_GET['id']."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
        }
        else 
        {
            $table="tbl_subscription_banner";
            $field = array('title'=>$title,'subtitle'=>$subtitle,'banner_type'=>$banner_type,'type_id'=>$type_id,'external_link'=>$external_link,'bg_color'=>$bg_color,'status'=>$status,'page_type'=>$page_type);
            $where = "where id=".$_GET['id']."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
        }
        
        if($check == 1)
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.success("Banner Update Successfully!!", "Subscription Banner Section", {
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
                window.location.href="list_subscription_banner.php";
            },3000);
          });
        </script>
        <?php 
        }
    }
    ?>
    
    <script>
    $(document).ready(function() {
        // Color picker sync - Edit mode
        $('#bg_color').on('input', function() {
            $('#bg_color_text').val($(this).val().toUpperCase());
        });
        
        // Color picker sync - Add mode
        $('#bg_color_add').on('input', function() {
            $('#bg_color_text_add').val($(this).val().toUpperCase());
        });
        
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
            $('#external_section').hide();
            
            if(type == 'Restaurant') {
                $('#restaurant_section').show();
            } else if(type == 'External') {
                $('#external_section').show();
            }
        }
        
        function toggleSectionsAdd(type) {
            $('#restaurant_section_add').hide();
            $('#external_section_add').hide();
            
            if(type == 'Restaurant') {
                $('#restaurant_section_add').show();
            } else if(type == 'External') {
                $('#external_section_add').show();
            }
        }
    });
    </script>
    
</body>
</html>
