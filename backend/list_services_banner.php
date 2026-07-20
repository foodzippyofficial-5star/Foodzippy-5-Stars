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
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
    
    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div><h4>Services Banner List</h4><p>Manage your banners</p></div>
                <a href="add_services_banner.php" class="btn-fz-primary">+ Add New Banner</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <div class="table-responsive">
                        <table id="example" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Banner Image</th>
                                            <th>Service Type</th>
                                            <th>Banner Type</th>
                                            <th>Zippy Cafe</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM `tbl_services_banner`");
                                        $i = 0;
                                        while($row = $stmt->fetch_assoc())
                                        {
                                            $i = $i + 1;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td class="align-middle">
                                                <img src="<?php echo $row['img']; ?>" width="250" height="100"/>
                                            </td>
                                            <td class="align-middle">
                                                <span class="fz-badge-info"><?php echo $row['service_type']; ?></span>
                                            </td>
                                            <td class="align-middle">
                                                <?php 
                                                if($row['type'] == 'Flash') {
                                                    echo '<span class="fz-badge-warning">Flash</span>';
                                                } elseif($row['type'] == 'High Protein') {
                                                    echo '<span class="fz-badge-success">High Protein</span>';
                                                } else {
                                                    echo '<span class="badge badge-primary">Main</span>';
                                                }
                                                ?>
                                            </td>
                                            <td class="align-middle">
                                                <?php if(isset($row['is_zippy_cafe']) && $row['is_zippy_cafe'] == 1) { ?>
                                                    <div class="fz-badge-info">Yes</div>
                                                <?php } else { ?>
                                                    <div class="fz-badge-secondary">No</div>
                                                <?php } ?>
                                            </td>
                                            <?php if($row['status'] == 1) { ?>
                                            <td><div class="badge light badge-success">Publish</div></td>
                                            <?php } else { ?>
                                            <td><div class="badge light badge-danger">Unpublish</div></td>
                                            <?php } ?>
                                            <td>
                                                <a href="add_services_banner.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1"><i class="fa fa-edit"></i></a>
                                                <a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp"><i class="fa fa-trash"></i></a>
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

    <?php include 'include/eatgft.php';?>
    
    <?php 
    if(isset($_GET['did']))
    {
        $id = $_GET['did'];
        $table="tbl_services_banner";
        $where = "where id=".$id."";
        $h = new Resteggy();
        $check = $h->RestDeleteData($where,$table);
        
        if($check == 1)
        {
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            toastr.error("Services Banner Deleted Successfully!!", "Services Banner Section", {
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
        });
    </script>
    <?php 
        }
    }
    ?>
</body>
</html>
