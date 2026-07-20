<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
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
                <div><h4>iOS Service Banner List</h4><p>Manage iOS banners</p></div>
                <a href="add_ios_banner.php" class="btn-fz-primary">+ Add New iOS Banner</a>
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
                                    <th>Header Colour</th>
                                    <th>Tap BG Colour</th>
                                    <th>Status</th>
                                    <th>Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                <?php
                                $stmt = $mysqli->query("SELECT * FROM `tbl_ios_banner` ORDER BY id DESC");
                                $i = 0;
                                while($row = $stmt->fetch_assoc()) {
                                    $i++;
                                ?>
                                <tr>
                                    <td><?php echo $i; ?></td>
                                    <td class="align-middle">
                                        <img src="<?php echo htmlspecialchars($row['img']); ?>" width="180" height="80" style="border-radius:6px;object-fit:cover;">
                                    </td>
                                    <td class="align-middle">
                                        <span class="fz-badge-info"><?php echo htmlspecialchars($row['service_type']); ?></span>
                                    </td>
                                    <td class="align-middle">
                                        <?php
                                        if($row['type'] == 'Flash')            echo '<span class="fz-badge-warning">Flash</span>';
                                        elseif($row['type'] == 'High Protein') echo '<span class="fz-badge-success">High Protein</span>';
                                        else                                   echo '<span class="badge badge-primary">Main</span>';
                                        ?>
                                    </td>
                                    <td class="align-middle">
                                        <div style="display:flex;align-items:center;gap:8px;">
                                            <div style="width:28px;height:28px;border-radius:50%;background:<?php echo htmlspecialchars($row['header_color']); ?>;border:1px solid #ddd;"></div>
                                            <code><?php echo htmlspecialchars($row['header_color']); ?></code>
                                        </div>
                                    </td>
                                    <td class="align-middle">
                                        <div style="display:flex;align-items:center;gap:8px;">
                                            <div style="width:28px;height:28px;border-radius:50%;background:<?php echo htmlspecialchars($row['tap_bg_color']); ?>;border:1px solid #ddd;"></div>
                                            <code><?php echo htmlspecialchars($row['tap_bg_color']); ?></code>
                                        </div>
                                    </td>
                                    <td class="align-middle">
                                        <?php if($row['status'] == 1) { ?>
                                        <div class="badge light badge-success">Publish</div>
                                        <?php } else { ?>
                                        <div class="badge light badge-danger">Unpublish</div>
                                        <?php } ?>
                                    </td>
                                    <td class="align-middle">
                                        <a href="add_ios_banner.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1"><i class="fa fa-edit"></i></a>
                                        <a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp" onclick="return confirm('Delete this banner?')"><i class="fa fa-trash"></i></a>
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
    if(isset($_GET['did'])) {
        $id = intval($_GET['did']);
        $mysqli->query("DELETE FROM tbl_ios_banner WHERE id=$id");
    ?>
    <script>
    $(document).ready(function() {
        toastr.error("iOS Banner Deleted Successfully!!", "iOS Banner", { timeOut:5e3,closeButton:!0,progressBar:!0,preventDuplicates:!0,tapToDismiss:!1 });
        setTimeout(function(){ window.location.href="list_ios_banner.php"; }, 3000);
    });
    </script>
    <?php } ?>
</body>
</html>
