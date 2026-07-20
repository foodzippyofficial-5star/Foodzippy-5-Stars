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
?>

<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
    
    <div class="content-body">
        <div class="container-fluid">
            
            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>Restaurant Facilities</h4>
                        <p class="mb-0">Manage all facilities</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item active">Facility List</li>
                    </ol>
                </div>
            </div>
            
            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>Facility List</h4>
                            <p>View and manage all facilities</p>
                        </div>
                        <a href="add_facility.php" class="btn-fz-primary">
                            <i class="fa fa-plus"></i> Add New Facility
                        </a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table id="example" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Facility Icon</th>
                                            <th>Facility Name</th>
                                            <th>Restaurant</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT f.*, 
                                            COALESCE(f.restaurant_id, (SELECT rd.id FROM rest_details rd WHERE FIND_IN_SET(f.id, rd.facility_ids) > 0 ORDER BY rd.id ASC LIMIT 1)) as mapped_restaurant_id,
                                            COALESCE(rf.title, (SELECT rd.title FROM rest_details rd WHERE FIND_IN_SET(f.id, rd.facility_ids) > 0 ORDER BY rd.id ASC LIMIT 1)) as mapped_restaurant_title
                                            FROM tbl_facility f
                                            LEFT JOIN rest_details rf ON rf.id = f.restaurant_id
                                            ORDER BY f.id DESC");
                                        $i = 0;
                                        while($row = $stmt->fetch_assoc()) {
                                            $i = $i + 1;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            
                                            <td class="align-middle">
                                                <img src="<?php echo $row['img']; ?>" width="60" height="60" class="rounded border p-1"/>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <strong><?php echo $row['title']; ?></strong>
                                            </td>

                                            <td class="align-middle">
                                                <?php if(intval($row['mapped_restaurant_id']) > 0) { ?>
                                                    <span class="badge badge-info"><?php echo htmlspecialchars($row['mapped_restaurant_title']); ?> (ID: <?php echo intval($row['mapped_restaurant_id']); ?>)</span>
                                                <?php } else { ?>
                                                    <span class="badge badge-secondary">Not Mapped</span>
                                                <?php } ?>
                                            </td>
                                            
                                            <?php if($row['status'] == 1) { ?>
                                            <td><div class="badge light badge-success">Active</div></td>
                                            <?php } else { ?>
                                            <td><div class="badge light badge-danger">Inactive</div></td>
                                            <?php } ?>
                                            
                                            <td>
                                                <a href="add_facility.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1" title="Edit">
                                                    <i class="fa fa-edit"></i>
                                                </a>
                                                <a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp" title="Delete" onclick="return confirm('Are you sure you want to delete this facility?')">
                                                    <i class="fa fa-trash"></i>
                                                </a>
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
    // DELETE FACILITY
    if(isset($_GET['did'])) {
        $id = $_GET['did'];
        
        $table = "tbl_facility";
        $where = "where id=".$id;
        
        $h = new Resteggy();
        $check = $h->RestDeleteData($where, $table);
        
        if($check == 1) {
    ?>
    <script type="text/javascript">
        $(document).ready(function() {
            toastr.error("Facility Deleted Successfully!", "Facility Section", {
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
            setTimeout(function(){ 
                window.location.href="list_facility.php";
            }, 3000);
        });
    </script>
    <?php 
        }
    }
    ?>
    
</body>
</html>
