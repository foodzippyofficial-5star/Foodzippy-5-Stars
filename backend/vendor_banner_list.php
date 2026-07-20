<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$restaurant_id = $sdata['id'];

// Handle delete
if(isset($_GET['delete'])) {
    $del_id = intval($_GET['delete']);
    $row = $mysqli->query("SELECT img FROM vendor_banners WHERE id=".$del_id." AND rest_id=".$restaurant_id."")->fetch_assoc();
    if($row) {
        if(!empty($row['img']) && file_exists($row['img'])) {
            unlink($row['img']);
        }
        $mysqli->query("DELETE FROM vendor_banners WHERE id=".$del_id." AND rest_id=".$restaurant_id."");
    }
    header("Location: vendor_banner_list.php?deleted=1");
    exit;
}
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">

            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Banner List</h4>
                            <a href="vendor_banner.php" class="btn btn-primary btn-sm">+ Add Banner</a>
                        </div>
                        <div class="card-body">

                            <?php if(isset($_GET['deleted'])): ?>
                                <div class="alert alert-success alert-dismissible fade show">
                                    Banner deleted successfully.
                                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                                </div>
                            <?php endif; ?>

                            <style>
                                #example td { vertical-align: middle !important; }
                            </style>
                            <div class="table-responsive">
                                <table id="example" class="display" style="min-width:845px">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Banner Image</th>
                                            <th>Title</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM vendor_banners WHERE rest_id=".$restaurant_id." ORDER BY id DESC");
                                        $i = 0;
                                        if($stmt->num_rows == 0): ?>
                                            <tr>
                                                <td colspan="5" class="text-center text-muted">No banner added yet. <a href="vendor_banner.php">Add one now</a>.</td>
                                            </tr>
                                        <?php else:
                                        while($row = $stmt->fetch_assoc()) {
                                            $i++;
                                        ?>
                                        <tr>
                                            <td class="align-middle"><?php echo $i; ?></td>
                                            <td class="align-middle">
                                                <img src="<?php echo htmlspecialchars($row['img']); ?>" width="150" height="60" style="object-fit:cover; border-radius:4px;">
                                            </td>
                                            <td class="align-middle"><?php echo htmlspecialchars($row['title']); ?></td>
                                            <td class="align-middle">
                                                <?php if($row['status'] == 1): ?>
                                                    <span class="badge badge-success">Published</span>
                                                <?php else: ?>
                                                    <span class="badge badge-danger">Unpublished</span>
                                                <?php endif; ?>
                                            </td>
                                            <td class="align-middle">
                                                <a href="vendor_banner.php?id=<?php echo $row['id']; ?>" class="btn btn-primary btn-sm">
                                                    <i class="fa fa-edit"></i> Edit
                                                </a>
                                                <a href="vendor_banner_list.php?delete=<?php echo $row['id']; ?>" class="btn btn-danger btn-sm"
                                                    onclick="return confirm('Are you sure you want to delete this banner?');">
                                                    <i class="fa fa-trash"></i> Delete
                                                </a>
                                            </td>
                                        </tr>
                                        <?php } endif; ?>
                                    </tbody>
                                </table>
                            </div>

                        </div>
                    </div>
                </div>
            </div>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

</body>
</html>
