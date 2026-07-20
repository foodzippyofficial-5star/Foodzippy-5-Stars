<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant')
{
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$rid = $sdata['id'];

function normalize_offer_image_path($path)
{
    $path = trim((string)$path);
    if($path === '') {
        return '';
    }

    $path = str_replace('\\', '/', $path);
    $path = preg_replace('#^(\.\./)+#', '', $path);
    return ltrim($path, '/');
}
?>

<style>
#example tbody tr td {
    vertical-align: top !important;
    padding-top: 18px !important;
    padding-bottom: 18px !important;
}
#example tbody tr td:nth-child(2) {
    padding-top: 10px !important;
}
#example tbody tr td:last-child {
    padding-top: 14px !important;
    white-space: nowrap;
}
</style>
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
                            <h4>Offers List</h4>
                            <p>View and manage all your offers</p>
                        </div>
                        <a href="add_offer.php" class="btn-fz-primary">
                            <i class="fa fa-plus"></i> Add Offer
                        </a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table id="example" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Image</th>
                                            <th>Title</th>
                                            <th>Offer (%)</th>
                                            <th>Description</th>
                                            <th>Start Date</th>
                                            <th>End Date</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM `tbl_offers` WHERE rest_id=".$rid." ORDER BY id DESC");
                                        $i = 0;
                                        while($row = $stmt->fetch_assoc())
                                        {
                                            $i++;
                                            $is_expired = false;
                                            if($row['end_date'] && $row['end_date'] < date('Y-m-d'))
                                            {
                                                $is_expired = true;
                                            }
                                        ?>
                                        <tr <?php if($is_expired) echo 'style="background-color: #ffebee;"'; ?>>
                                            <td><?php echo $i; ?></td>
                                            <td class="align-middle">
                                                <?php if(empty($row['image'])): ?>
                                                    <span class="badge badge-secondary">No Image</span>
                                                <?php else: ?>
                                                    <img src="<?php echo htmlspecialchars(normalize_offer_image_path($row['image'])); ?>" 
                                                         width="100" height="70" 
                                                         class="img-thumbnail rounded"
                                                         onerror="this.style.display='none'; this.nextElementSibling.style.display='block';"
                                                         onload="this.nextElementSibling.style.display='none';">
                                                    <span class="badge badge-secondary d-none">No Image</span>
                                                <?php endif; ?>
                                            </td>
                                            <td class="align-middle">
                                                <strong><?php echo htmlspecialchars($row['title']); ?></strong>
                                                <?php if($is_expired): ?>
                                                    <br><span class="badge badge-danger">Expired</span>
                                                <?php endif; ?>
                                            </td>
                                            <td class="align-middle"><?php echo isset($row['offer_percentage']) ? rtrim(rtrim(number_format((float)$row['offer_percentage'], 2, '.', ''), '0'), '.').'%' : '-'; ?></td>
                                            <td class="align-middle">
                                                <?php 
                                                $desc = htmlspecialchars($row['description']);
                                                echo strlen($desc) > 100 ? substr($desc, 0, 100).'...' : $desc;
                                                ?>
                                            </td>
                                            <td><?php echo $row['start_date'] ? date('d M Y', strtotime($row['start_date'])) : '-'; ?></td>
                                            <td><?php echo $row['end_date'] ? date('d M Y', strtotime($row['end_date'])) : '-'; ?></td>
                                            <td class="align-middle">
                                                <?php if($row['status'] == 1): ?>
                                                    <span class="badge badge-success">Active</span>
                                                <?php else: ?>
                                                    <span class="badge badge-danger">Inactive</span>
                                                <?php endif; ?>
                                            </td>
                                            <td>
                                                <a href="add_offer.php?id=<?php echo $row['id']; ?>" 
                                                   class="btn-fz-primary btn-xs mr-1" title="Edit">
                                                    <i class="fa fa-edit"></i>
                                                </a>
                                                <a href="?did=<?php echo $row['id']; ?>" 
                                                   class="btn-fz-danger btn-xs" 
                                                   onclick="return confirm('Are you sure?')"
                                                   title="Delete">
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
if(isset($_GET['did']))
{
    $id = $_GET['did'];
    
    // Delete image file first
    $offer = $mysqli->query("SELECT image FROM tbl_offers WHERE id=$id AND rest_id=$rid")->fetch_assoc();
    $image_relative = normalize_offer_image_path($offer['image'] ?? '');
    $image_absolute = __DIR__ . '/' . $image_relative;
    if($image_relative !== '' && file_exists($image_absolute))
    {
        unlink($image_absolute);
    }
    
    $table = "tbl_offers";
    $where = "WHERE id=$id AND rest_id=$rid";
    $h = new Resteggy();
    $check = $h->RestDeleteData($where, $table);
    
    if($check == 1)
    {
?>
<script>
$(document).ready(function() {
    toastr.success("Offer Deleted Successfully!!", "Offer Section", {
        timeOut: 5e3, closeButton: true, progressBar: true, newestOnTop: true
    });
    setTimeout(function(){ window.location.href="list_offer.php"; }, 3000);
});
</script>
<?php 
    }
}
?>
</body>
</html>
