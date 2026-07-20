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
                    <h4><?php echo isset($_GET['id']) ? 'Edit Cashback Banner' : 'Add Cashback Banner'; ?></h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_cashback_banner.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                                <?php
                                if(isset($_GET['id']))
                                {
                                    $data = $mysqli->query("select * from tbl_cashback_banner where id=".$_GET['id']."")->fetch_assoc();
                                ?>
                                <form method="post" enctype="multipart/form-data">

                                    <div class="form-group">
                                        <label class="fz-form-label">Banner Name</label>
                                        <input type="text" class="fz-form-control" name="banner_name" value="<?php echo $data['banner_name'];?>" placeholder="Enter Banner Name" required>
                                    </div>

                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Banner Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="banner_img" class="custom-file-input">
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>
                                    <div class="form-group">
                                        <img src="<?php echo $data['banner_img'];?>" width="200px" height="80px"/>
                                    </div>

                                    <div class="form-group">
                                        <label class="fz-form-label">Cashback Type (Category)</label>
                                        <select name="cashback_type" class="fz-form-control" required>
                                            <option value="">Select Category</option>
                                            <option value="Student" <?php if($data['cashback_type'] == 'Student'){echo 'selected';}?>>Student</option>
                                            <option value="Corporate" <?php if($data['cashback_type'] == 'Corporate'){echo 'selected';}?>>Corporate</option>
                                        </select>
                                    </div>

                                    <div class="form-group">
                                        <label class="fz-form-label">Status</label>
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
                                        <label class="fz-form-label">Banner Name</label>
                                        <input type="text" class="fz-form-control" name="banner_name" placeholder="Enter Banner Name" required>
                                    </div>

                                    <div class="input-group mb-3">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Banner Image</span>
                                        </div>
                                        <div class="custom-file">
                                            <input type="file" name="banner_img" class="custom-file-input" required>
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
                                    </div>

                                    <div class="form-group">
                                        <label class="fz-form-label">Cashback Type (Category)</label>
                                        <select name="cashback_type" class="fz-form-control" required>
                                            <option value="">Select Category</option>
                                            <option value="Student">Student</option>
                                            <option value="Corporate">Corporate</option>
                                        </select>
                                    </div>

                                    <div class="form-group">
                                        <label class="fz-form-label">Status</label>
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
        $banner_name = mysqli_real_escape_string($mysqli, $_POST['banner_name']);
        $cashback_type = mysqli_real_escape_string($mysqli, $_POST['cashback_type']);
        $status = $_POST['status'];

        $target_dir = "images/cashback_banner/";
        if (!is_dir($target_dir)) {
            mkdir($target_dir, 0777, true);
        }

        $temp = explode(".", $_FILES["banner_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);

        move_uploaded_file($_FILES["banner_img"]["tmp_name"], $target_file);

        $table="tbl_cashback_banner";
        $field_values=array("banner_name","banner_img","cashback_type","status");
        $data_values=array("$banner_name","$target_file","$cashback_type","$status");

        $h = new Resteggy();
        $check = $h->restinsertdata($field_values,$data_values,$table);

        if($check == 1)
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.success("Cashback Banner Add Successfully!!", "Cashback Banner Section", {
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
                window.location.href="list_cashback_banner.php";
            },3000);
          });
        </script>
        <?php
        }
    }
    ?>

    <?php
    if(isset($_POST['edit_banner']))
    {
        $banner_name = mysqli_real_escape_string($mysqli, $_POST['banner_name']);
        $cashback_type = mysqli_real_escape_string($mysqli, $_POST['cashback_type']);
        $status = $_POST['status'];

        $target_dir = "images/cashback_banner/";
        if (!is_dir($target_dir)) {
            mkdir($target_dir, 0777, true);
        }

        if($_FILES["banner_img"]["name"] != '')
        {
            $temp = explode(".", $_FILES["banner_img"]["name"]);
            $newfilename = round(microtime(true)) . '.' . end($temp);
            $target_file = $target_dir . basename($newfilename);
            move_uploaded_file($_FILES["banner_img"]["tmp_name"], $target_file);

            $table="tbl_cashback_banner";
            $field = array('banner_name'=>$banner_name,'banner_img'=>$target_file,'cashback_type'=>$cashback_type,'status'=>$status);
            $where = "where id=".$_GET['id']."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
        }
        else
        {
            $table="tbl_cashback_banner";
            $field = array('banner_name'=>$banner_name,'cashback_type'=>$cashback_type,'status'=>$status);
            $where = "where id=".$_GET['id']."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
        }

        if($check == 1)
        {
        ?>
        <script type="text/javascript">
            $(document).ready(function() {
                toastr.success("Cashback Banner Update Successfully!!", "Cashback Banner Section", {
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
                        window.location.href="list_cashback_banner.php";
                },3000);
            });
        </script>
        <?php
        }
    }
    ?>

</body>

</html>
