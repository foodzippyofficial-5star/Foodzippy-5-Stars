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
                <div><h4>Cashback Banners</h4><p>Manage your cashback banners</p></div>
                <a href="add_cashback_banner.php" class="btn-fz-primary">+ Add</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <div class="table-responsive">
                        <table class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>ID</th>
                                            <th>Banner Name</th>
                                            <th>Image</th>
                                            <th>Category</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $banners = $mysqli->query("SELECT * FROM tbl_cashback_banner ORDER BY id DESC");
                                        if($banners->num_rows > 0)
                                        {
                                            while($banner = $banners->fetch_assoc())
                                            {
                                                ?>
                                                <tr>
                                                    <td><?php echo $banner['id']; ?></td>
                                                    <td><?php echo $banner['banner_name']; ?></td>
                                                    <td><img src="<?php echo $banner['banner_img']; ?>" width="80px" height="40px" alt="Banner"></td>
                                                    <td>
                                                        <span class="badge <?php echo ($banner['cashback_type'] == 'Student') ? 'badge-primary' : 'badge-success'; ?>">
                                                            <?php echo $banner['cashback_type']; ?>
                                                        </span>
                                                    </td>
                                                    <td>
                                                        <span class="badge <?php echo ($banner['status'] == 1) ? 'badge-success' : 'badge-danger'; ?>">
                                                            <?php echo ($banner['status'] == 1) ? 'Active' : 'Inactive'; ?>
                                                        </span>
                                                    </td>
                                                    <td>
                                                        <a href="add_cashback_banner.php?id=<?php echo $banner['id']; ?>" class="btn-fz-primary btn-sm">Edit</a>
                                                        <a href="?delete=<?php echo $banner['id']; ?>" onclick="return confirm('Are you sure?');" class="btn-fz-danger btn-sm">Delete</a>
                                                    </td>
                                                </tr>
                                                <?php
                                            }
                                        }
                                        else
                                        {
                                            ?>
                                            <tr>
                                                <td colspan="6" class="text-center">No cashback banners found</td>
                                            </tr>
                                            <?php
                                        }
                                        ?>
                                    </tbody>
                            </table>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <?php
    if(isset($_GET['delete']))
    {
        $id = intval($_GET['delete']);
        $delete_result = $mysqli->query("DELETE FROM tbl_cashback_banner WHERE id=$id");

        if($delete_result)
        {
        ?>
        <script type="text/javascript">
            $(document).ready(function() {
                toastr.success("Cashback Banner Deleted Successfully!!", "Cashback Banner Section", {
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
