<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}

// Auto-create table if not exists
$mysqli->query("CREATE TABLE IF NOT EXISTS tbl_popup_banner (
    id          INT(11) AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    banner_img  VARCHAR(500) NOT NULL DEFAULT '',
    banner_type ENUM('general','link_to_restaurant') NOT NULL DEFAULT 'general',
    rest_id     INT(11) NOT NULL DEFAULT 0,
    status      TINYINT(1) NOT NULL DEFAULT 1,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

// AJAX delete handler
if(isset($_POST['action']) && $_POST['action'] === 'delete_popup_banner' && isset($_POST['id'])) {
    header('Content-Type: application/json');
    $del_id = intval($_POST['id']);
    if($del_id <= 0) { echo json_encode(['success' => false, 'message' => 'Invalid ID']); exit; }
    $row = $mysqli->query("SELECT banner_img FROM tbl_popup_banner WHERE id = $del_id")->fetch_assoc();
    if($row && !empty($row['banner_img']) && file_exists($row['banner_img'])) {
        @unlink($row['banner_img']);
    }
    $del = $mysqli->query("DELETE FROM tbl_popup_banner WHERE id = $del_id");
    if($del) { echo json_encode(['success' => true,  'message' => 'Pop Up Banner deleted successfully']); }
    else      { echo json_encode(['success' => false, 'message' => 'Delete failed: ' . $mysqli->error]); }
    exit;
}
?>
<body>
<?php include 'include/nav_header.php';?>
<?php include 'include/header.php';?>
<?php include 'include/sidebar.php';?>

<div class="content-body">
    <div class="container-fluid">
        <div class="fz-page-header">
            <div>
                <h4>Pop Up Banner List</h4>
                <p>Manage all popup banners shown in the app</p>
            </div>
            <a href="add_popup_banner.php" class="btn-fz-primary"><i class="fa fa-plus"></i> Add Pop Up Banner</a>
        </div>

        <div class="fz-card">
            <div class="fz-card-body">
                <style>
                    .popup-banner-img { width:120px; height:80px; object-fit:cover; border-radius:8px; border:1px solid #eee; }
                    .popup-table thead th { white-space:nowrap; font-weight:600; vertical-align:middle; }
                    .popup-table tbody td { vertical-align:middle; }
                    .popup-table tbody td.action-col { white-space:nowrap; width:160px; min-width:160px; }
                </style>
                <div class="table-responsive">
                    <table id="popupTable" class="table table-striped table-hover popup-table w-100">
                        <thead>
                            <tr>
                                <th>Sr No.</th>
                                <th>Banner Image</th>
                                <th>Title</th>
                                <th>Banner Type</th>
                                <th>Linked Restaurant</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <?php
                        $stmt = $mysqli->query("
                            SELECT pb.*, rd.title AS rest_name
                            FROM tbl_popup_banner pb
                            LEFT JOIN rest_details rd ON rd.id = pb.rest_id AND pb.rest_id > 0
                            ORDER BY pb.id DESC
                        ");
                        $i = 0;
                        if($stmt && $stmt->num_rows > 0):
                            while($row = $stmt->fetch_assoc()):
                                $i++;
                        ?>
                        <tr>
                            <td><?php echo $i; ?></td>
                            <td>
                                <?php if(!empty($row['banner_img'])) { ?>
                                    <img src="<?php echo htmlspecialchars($row['banner_img'], ENT_QUOTES, 'UTF-8'); ?>"
                                         class="popup-banner-img" alt="Popup Banner"
                                         onerror="this.style.display='none'">
                                <?php } else { ?>
                                    <div class="popup-banner-img d-flex align-items-center justify-content-center text-muted"
                                         style="font-size:11px; border:1px dashed #ddd;">No image</div>
                                <?php } ?>
                            </td>
                            <td><strong><?php echo htmlspecialchars($row['title'], ENT_QUOTES, 'UTF-8'); ?></strong></td>
                            <td>
                                <?php if($row['banner_type'] === 'link_to_restaurant') { ?>
                                    <div class="fz-badge-info">Link to Restaurant</div>
                                <?php } else { ?>
                                    <div class="fz-badge-secondary">General</div>
                                <?php } ?>
                            </td>
                            <td>
                                <?php if($row['banner_type'] === 'link_to_restaurant' && !empty($row['rest_name'])) { ?>
                                    <span style="font-size:13px; font-weight:500;">
                                        <?php echo htmlspecialchars($row['rest_name'], ENT_QUOTES, 'UTF-8'); ?>
                                    </span>
                                    <br><small class="text-muted">ID: <?php echo intval($row['rest_id']); ?></small>
                                <?php } else { ?>
                                    <span class="text-muted" style="font-size:12px;">—</span>
                                <?php } ?>
                            </td>
                            <td>
                                <?php if($row['status'] == 1) { ?>
                                    <div class="fz-badge-success">Active</div>
                                <?php } else { ?>
                                    <div class="fz-badge-danger">Inactive</div>
                                <?php } ?>
                            </td>
                            <td class="action-col">
                                <a href="add_popup_banner.php?id=<?php echo intval($row['id']); ?>"
                                   class="btn btn-primary btn-sm shadow"
                                   style="border-radius:20px; padding:5px 14px; font-weight:600; margin-right:5px;">
                                    <i class="fa fa-edit"></i> Edit
                                </a>
                                <button class="btn btn-danger btn-sm shadow popup-delete-btn"
                                    data-id="<?php echo intval($row['id']); ?>"
                                    data-name="<?php echo htmlspecialchars($row['title'], ENT_QUOTES, 'UTF-8'); ?>"
                                    style="border-radius:20px; padding:5px 14px; font-weight:600;">
                                    <i class="fa fa-trash"></i> Delete
                                </button>
                            </td>
                        </tr>
                        <?php endwhile; else: ?>
                        <tr><td colspan="7" class="text-center text-muted py-4">No popup banners found. <a href="add_popup_banner.php">Add one</a>.</td></tr>
                        <?php endif; ?>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- Delete Confirmation Modal -->
<div class="modal fade" id="deletePopupBannerModal" tabindex="-1" role="dialog" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered" role="document">
        <div class="modal-content">
            <div class="modal-header" style="background:#fff3cd; border-bottom:1px solid #ffc107;">
                <h5 class="modal-title" style="color:#856404; font-weight:700;">Delete Pop Up Banner</h5>
                <button type="button" class="close" data-dismiss="modal"><span>&times;</span></button>
            </div>
            <div class="modal-body" style="padding:24px;">
                <p style="font-size:15px; margin:0;">
                    Are you sure you want to delete <strong id="deletePopupBannerName" style="color:#d63384;"></strong>?
                </p>
                <p class="text-danger mt-2 mb-0" style="font-size:13px;">
                    This action cannot be undone. The banner image will also be removed.
                </p>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-dismiss="modal">Cancel</button>
                <button type="button" class="btn btn-danger" id="confirmDeletePopupBannerBtn">Yes, Delete</button>
            </div>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php';?>

<script>
$(document).ready(function() {

    $('#popupTable').DataTable({
        destroy:    true,
        paging:     true,
        pageLength: 25,
        lengthMenu: [10, 25, 50, 100],
        searching:  true,
        ordering:   true,
        info:       true,
        language: {
            info:        'Showing _START_–_END_ of _TOTAL_ banners',
            infoEmpty:   'No banners found',
            zeroRecords: 'No matching banners found'
        }
    });

    // Delete button → show modal
    $(document).on('click', '.popup-delete-btn', function() {
        var id   = $(this).data('id');
        var name = $(this).data('name');
        $('#deletePopupBannerName').text(name);
        $('#confirmDeletePopupBannerBtn').data('id', id);
        $('#deletePopupBannerModal').modal('show');
    });

    // Confirm delete → AJAX
    $('#confirmDeletePopupBannerBtn').on('click', function() {
        var id  = $(this).data('id');
        var btn = $(this);
        btn.prop('disabled', true).text('Deleting...');

        $.ajax({
            url:      'list_popup_banner.php',
            type:     'POST',
            data:     { action: 'delete_popup_banner', id: id },
            dataType: 'json',
            success: function(res) {
                $('#deletePopupBannerModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                if(res.success) {
                    $('#popupTable').DataTable().row($('.popup-delete-btn[data-id="' + id + '"]').closest('tr')).remove().draw(false);
                    toastr.success(res.message, 'Pop Up Banner', { timeOut: 4000, closeButton: true, progressBar: true });
                } else {
                    toastr.error(res.message, 'Error', { timeOut: 5000, closeButton: true, progressBar: true });
                }
            },
            error: function() {
                $('#deletePopupBannerModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                toastr.error('Server error. Please try again.', 'Error');
            }
        });
    });

});
</script>

</body>
</html>
