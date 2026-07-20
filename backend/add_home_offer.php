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
                    <h4><?php echo isset($_GET['id']) ? 'Edit Home Offer' : 'Add Home Offer'; ?></h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_home_offer.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                                <?php 
                                if(isset($_GET['id']))
                                {
                                    $data = $mysqli->query("select * from tbl_home_offer where id=".$_GET['id']."")->fetch_assoc();
                                ?>
                                <form method="post" enctype="multipart/form-data">
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Title</label>
                                        <input type="text" class="fz-form-control" name="title" value="<?php echo $data['title'];?>" placeholder="Enter Offer Title" required>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Subtitle</label>
                                        <input type="text" class="fz-form-control" name="subtitle" value="<?php echo $data['subtitle'];?>" placeholder="Enter Offer Subtitle">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Discount Text (e.g., "50% OFF", "Buy 1 Get 1")</label>
                                        <input type="text" class="fz-form-control" name="discount_text" value="<?php echo $data['discount_text'];?>" placeholder="Enter Discount Text">
                                    </div>
                                    
                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Offer Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input">
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    <div class="form-group">
                                        <img src="<?php echo $data['offer_img'];?>" width="200px" height="80px"/>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Type</label>
                                        <select name="offer_type" id="offer_type" class="fz-form-control" required>
                                            <option value="None" <?php if($data['offer_type'] == 'None'){echo 'selected';}?>>None (Just Display)</option>
                                            <option value="Restaurant" <?php if($data['offer_type'] == 'Restaurant'){echo 'selected';}?>>Link to Restaurant</option>
                                            <option value="Category" <?php if($data['offer_type'] == 'Category'){echo 'selected';}?>>Link to Category</option>
                                            <option value="External" <?php if($data['offer_type'] == 'External'){echo 'selected';}?>>External Link</option>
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
                                            <option value="<?php echo $row['id'];?>" <?php if($data['offer_type'] == 'Restaurant' && $data['type_id'] == $row['id']){echo 'selected';}?>><?php echo $row['title'];?></option>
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
                                            <option value="<?php echo $row['id'];?>" <?php if($data['offer_type'] == 'Category' && $data['type_id'] == $row['id']){echo 'selected';}?>><?php echo $row['cat_name'];?></option>
                                            <?php } ?>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group" id="external_section" style="display:none;">
                                        <label class="fz-form-label">External Link URL</label>
                                        <input type="url" class="fz-form-control" name="external_link" value="<?php echo $data['external_link'];?>" placeholder="https://example.com">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Display Order</label>
                                        <input type="number" class="fz-form-control" name="display_order" value="<?php echo $data['display_order'];?>" placeholder="Enter Display Order (Lower = Higher Priority)" required>
                                        <small class="text-muted">Lower number = Higher priority (e.g., 1 will show first)</small>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Status</label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Active</option>
                                            <option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>Inactive</option>
                                        </select>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="edit_offer" class="btn-fz-primary mb-2">Update Offer</button>
                                    </div>
                                </form>
                                <?php } else { ?>
                                <form method="post" enctype="multipart/form-data">
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Title</label>
                                        <input type="text" class="fz-form-control" name="title" placeholder="Enter Offer Title" required>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Subtitle</label>
                                        <input type="text" class="fz-form-control" name="subtitle" placeholder="Enter Offer Subtitle">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Discount Text (e.g., "50% OFF", "Buy 1 Get 1")</label>
                                        <input type="text" class="fz-form-control" name="discount_text" placeholder="Enter Discount Text">
                                    </div>
                                    
                                    <div class="input-group mb-3">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Offer Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input" required>
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Type</label>
                                        <select name="offer_type" id="offer_type_add" class="fz-form-control" required>
                                            <option value="None">None (Just Display)</option>
                                            <option value="Restaurant">Link to Restaurant</option>
                                            <option value="Category">Link to Category</option>
                                            <option value="External">External Link</option>
                                        </select>
                                    </div>
                                    
                                    <div class="form-group" id="restaurant_section_add" style="display:none;">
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
                                        <input type="number" class="fz-form-control" name="display_order" value="0" placeholder="Enter Display Order" required>
                                        <small class="text-muted">Lower number = Higher priority (e.g., 1 will show first)</small>
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label">Offer Status</label>
                                        <select name="status" class="fz-form-control" required>
                                            <option value="1">Active</option>
                                            <option value="0">Inactive</option>
                                        </select>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="add_offer" class="btn-fz-primary mb-2">Add Offer</button>
                                    </div>
                </form>
                <?php } ?>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
    
    <?php 
    if(isset($_POST['add_offer']))
    {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $subtitle = mysqli_real_escape_string($mysqli, $_POST['subtitle']);
        $discount_text = mysqli_real_escape_string($mysqli, $_POST['discount_text']);
        $status = $_POST['status'];
        $offer_type = $_POST['offer_type'];
        $display_order = $_POST['display_order'];
        
        $type_id = 0;
        $external_link = NULL;
        
        if($offer_type == 'Restaurant')
        {
            $type_id = $_POST['type_id_restaurant'];
        }
        else if($offer_type == 'Category')
        {
            $type_id = $_POST['type_id_category'];
        }
        else if($offer_type == 'External')
        {
            $external_link = mysqli_real_escape_string($mysqli, $_POST['external_link']);
        }
        
        $target_dir = "images/offer/";
        if(!is_dir($target_dir)) {
            mkdir($target_dir, 0777, true);
        }
        
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);
        
        move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
        
        $table="tbl_home_offer";
        $field_values=array("title","subtitle","discount_text","offer_img","offer_type","type_id","external_link","status","display_order");
        $data_values=array("$title","$subtitle","$discount_text","$target_file","$offer_type","$type_id","$external_link","$status","$display_order");
        
        $h = new Resteggy();
        $check = $h->restinsertdata($field_values,$data_values,$table);
        
        if($check == 1)
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.success("Offer Added Successfully!!", "Home Offer Section", {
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
                window.location.href="list_home_offer.php";
            },3000);
          });
        </script>
        <?php 
        }
    }
    ?>
    
    <?php 
    if(isset($_POST['edit_offer']))
    {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $subtitle = mysqli_real_escape_string($mysqli, $_POST['subtitle']);
        $discount_text = mysqli_real_escape_string($mysqli, $_POST['discount_text']);
        $status = $_POST['status'];
        $offer_type = $_POST['offer_type'];
        $display_order = $_POST['display_order'];
        
        $type_id = 0;
        $external_link = NULL;
        
        if($offer_type == 'Restaurant')
        {
            $type_id = $_POST['type_id_restaurant'];
        }
        else if($offer_type == 'Category')
        {
            $type_id = $_POST['type_id_category'];
        }
        else if($offer_type == 'External')
        {
            $external_link = mysqli_real_escape_string($mysqli, $_POST['external_link']);
        }
        
        $target_dir = "images/offer/";
        if(!is_dir($target_dir)) {
            mkdir($target_dir, 0777, true);
        }
        
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);
        
        if($_FILES["cat_img"]["name"] != '')
        {       
            move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
            
            $table="tbl_home_offer";
            $field = array('title'=>$title,'subtitle'=>$subtitle,'discount_text'=>$discount_text,'offer_img'=>$target_file,'offer_type'=>$offer_type,'type_id'=>$type_id,'external_link'=>$external_link,'status'=>$status,'display_order'=>$display_order);
            $where = "where id=".$_GET['id']."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
        }
        else 
        {
            $table="tbl_home_offer";
            $field = array('title'=>$title,'subtitle'=>$subtitle,'discount_text'=>$discount_text,'offer_type'=>$offer_type,'type_id'=>$type_id,'external_link'=>$external_link,'status'=>$status,'display_order'=>$display_order);
            $where = "where id=".$_GET['id']."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
        }
        
        if($check == 1)
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.success("Offer Updated Successfully!!", "Home Offer Section", {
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
                window.location.href="list_home_offer.php";
            },3000);
          });
        </script>
        <?php 
        }
    }
    ?>
    
    <script>
    $(document).ready(function() {
        // Edit mode - Show/hide sections based on selected offer type
        <?php if(isset($_GET['id'])) { ?>
        var offerType = $('#offer_type').val();
        toggleSections(offerType);
        <?php } ?>
        
        // Offer type change handler - Edit mode
        $('#offer_type').change(function() {
            var selectedType = $(this).val();
            toggleSections(selectedType);
        });
        
        // Offer type change handler - Add mode
        $('#offer_type_add').change(function() {
            var selectedType = $(this).val();
            toggleSectionsAdd(selectedType);
        });
        
        function toggleSections(type) {
            $('#restaurant_section').hide();
            $('#category_section').hide();
            $('#external_section').hide();
            
            if(type == 'Restaurant') {
                $('#restaurant_section').show();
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
            
            if(type == 'Restaurant') {
                $('#restaurant_section_add').show();
            } else if(type == 'Category') {
                $('#category_section_add').show();
            } else if(type == 'External') {
                $('#external_section_add').show();
            }
        }
    });
    </script>
    
</body>
</html>
