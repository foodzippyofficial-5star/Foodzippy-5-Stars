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
?>

<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
    
    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>Menu Images List</h4>
                            <p>Manage all your menu images</p>
                        </div>
                        <a href="add_menu_image.php" class="btn-fz-primary">
                            <i class="fa fa-plus"></i> Add Menu Image
                        </a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table id="example" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Menu Image</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM `tbl_menu_images` WHERE rest_id=".$rid." ORDER BY id DESC");
                                        $i = 0;
                                        while($row = $stmt->fetch_assoc())
                                        {
                                            $i = $i + 1;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td class="align-middle">
                                                <?php if($row['image'] == ''){echo 'No Image';}else {?>
                                                <img src="<?php echo $row['image'];?>" width="250" height="150"/>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <a href="add_menu_image.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1"><i class="fa fa-edit"></i></a>
                                                <a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp" onclick="return confirm('Are you sure you want to delete this menu image?');"><i class="fa fa-trash"></i></a>
                                            </td>
                                        </tr>
                                        <?php } ?> 
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
    
    <?php 
    if(isset($_GET['did']))
    {
        $id = $_GET['did'];
        $table="tbl_menu_images";
        $where = "where id=".$id." and rest_id=".$rid."";
        $h = new Resteggy();
        $check = $h->RestDeleteData($where,$table);
        
        if($check == 1)
        {
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            toastr.error("Menu Image Deleted Successfully!!", "Menu Image Section", {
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
</body>
</html>
