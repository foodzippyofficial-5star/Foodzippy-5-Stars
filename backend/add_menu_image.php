<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper { display:none; }
    </style>
    <?php 
    exit('You are not authorized'); 
}

$rid = $sdata['id']; // Restaurant ID from session

$data = [];
if(isset($_GET['id']))
{
    $id = $_GET['id'];
    $stmt = $mysqli->query("SELECT * FROM `tbl_menu_images` WHERE id=".$id." AND rest_id=".$rid);
    $data = $stmt->fetch_assoc();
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
                    <div class="fz-page-header">
                        <div>
                            <h4><?php echo isset($_GET['id']) ? 'Edit' : 'Add'; ?> Menu Image</h4>
                            <p><?php echo isset($_GET['id']) ? 'Update the menu image' : 'Upload a new menu image'; ?></p>
                        </div>
                        <a href="list_menu_image.php" class="btn-fz-outline">← Back</a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="basic-form">
                                <?php if(isset($_GET['id'])) { ?>
                                <form method="post" enctype="multipart/form-data">
                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Menu Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="menu_img" class="custom-file-input">
                                            <label class="custom-file-label fz-form-label">Choose file</label>
                                        </div>
                                    </div>
                                    <div class="form-group">
                                        <img src="<?php echo $data['image'];?>" width="200px" height="150px"/>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="edit_menu_image" class="btn-fz-primary mb-2">Update Menu Image</button>
                                        <a href="list_menu_image.php" class="btn-fz-outline mb-2">Cancel</a>
                                    </div>
                                </form>
                                <?php } else { ?>
                                <form method="post" enctype="multipart/form-data">
                                    <div class="input-group mb-3">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Menu Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="menu_img" class="custom-file-input" required>
                                            <label class="custom-file-label fz-form-label">Choose file</label>
                                        </div>
                                    </div>
                                    
                                    <div class="col-12">
                                        <button type="submit" name="add_menu_image" class="btn-fz-primary mb-2">Add Menu Image</button>
                                        <a href="list_menu_image.php" class="btn-fz-outline mb-2">Cancel</a>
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
    if(isset($_POST['add_menu_image']))
    {
        $target_dir = "images/menu_images/";
        if (!file_exists($target_dir)) {
            mkdir($target_dir, 0777, true);
        }
        
        $temp = explode(".", $_FILES["menu_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);
        
        move_uploaded_file($_FILES["menu_img"]["tmp_name"], $target_file);
        
        $table="tbl_menu_images";
        $field_values=array("rest_id","image");
        $data_values=array("$rid","$target_file");
        
        $h = new Resteggy();
        $check = $h->restinsertdata($field_values,$data_values,$table);
        
        if($check == 1)
        {
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            toastr.success("Menu Image Added Successfully!!", "Menu Image Section", {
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
                window.location.href="list_menu_image.php"
            },3000);
        });
    </script>
    <?php 
        }
    }
    ?>
    
    <?php 
    if(isset($_POST['edit_menu_image']))
    {
        $target_dir = "images/menu_images/";
        $temp = explode(".", $_FILES["menu_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);
        
        if($_FILES["menu_img"]["name"] != '')
        {
            move_uploaded_file($_FILES["menu_img"]["tmp_name"], $target_file);
            
            $table="tbl_menu_images";
            $field = array('image'=>$target_file);
            $where = "where id=".$_GET['id']." and rest_id=".$rid."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
            
            if($check == 1)
            {
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            toastr.success("Menu Image Updated Successfully!!", "Menu Image Section", {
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
                window.location.href="list_menu_image.php"
            },3000);
        });
    </script>
    <?php 
            }
        }
    }
    ?>
</body>
</html>
