<?php
include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}

// AJAX delete handler
if(isset($_POST['action']) && $_POST['action'] === 'delete_ads_banner' && isset($_POST['id'])) {
    header('Content-Type: application/json');
    $del_id = intval($_POST['id']);
    if($del_id <= 0) { echo json_encode(['success' => false, 'message' => 'Invalid ID']); exit; }
    // Remove old image file
    $row = $mysqli->query("SELECT banner_img FROM tbl_ads_banner WHERE id = $del_id")->fetch_assoc();
    if($row && !empty($row['banner_img']) && file_exists($row['banner_img'])) {
        @unlink($row['banner_img']);
    }
    $del = $mysqli->query("DELETE FROM tbl_ads_banner WHERE id = $del_id");
    if($del) { echo json_encode(['success' => true,  'message' => 'Banner deleted successfully']); }
    else      { echo json_encode(['success' => false, 'message' => 'Delete failed: ' . $mysqli->error]); }
    exit;
}

$type_labels = [
    'home'         => ['label' => 'Home',         'class' => 'fz-badge-info'],
    'flash'        => ['label' => 'Flash',         'class' => 'fz-badge-warning'],
    'high-protein' => ['label' => 'High Protein',  'class' => 'fz-badge-purple'],
    'cart'         => ['label' => 'Cart',          'class' => 'fz-badge-success'],
];
?>
<body>
<?php include 'include/nav_header.php';?>
<?php include 'include/header.php';?>
<?php include 'include/sidebar.php';?>

<div class="content-body">
    <div class="container-fluid">
        <div class="fz-page-header">
            <div>
                <h4>Ads Banner List</h4>
                <p>Manage all ads banners</p>
            </div>
            <a href="add_ads_banner.php" class="btn-fz-primary"><i class="fa fa-plus"></i> Add Banner</a>
        </div>

        <div class="fz-card">
            <div class="fz-card-body">
                <style>
                    .ads-table { border-collapse:separate; border-spacing:0; }
                    .ads-banner-img { width:180px; height:70px; object-fit:cover; border-radius:8px; border:1px solid #eee; }
                    .ads-table thead th { padding:16px 22px !important; white-space:nowrap; font-weight:600; letter-spacing:0.2px; vertical-align:middle; }
                    .ads-table tbody td { padding:16px 22px !important; vertical-align:middle !important; }
                    .ads-table th:nth-child(1), .ads-table td:nth-child(1) { min-width:70px; }
                    .ads-table th:nth-child(2), .ads-table td:nth-child(2) { min-width:220px; }
                    .ads-table th:nth-child(3), .ads-table td:nth-child(3) { min-width:150px; }
                    .ads-table th:nth-child(4), .ads-table td:nth-child(4) { min-width:150px; }
                    .ads-table th:nth-child(5), .ads-table td:nth-child(5) { min-width:150px; }
                    .ads-table th:nth-child(6), .ads-table td:nth-child(6) { min-width:120px; }
                    .ads-table th:nth-child(7), .ads-table td:nth-child(7) { min-width:120px; }
                    .ads-table tbody td.action-col { white-space:nowrap; width:130px; min-width:130px; }
                    .ads-table tbody td .fz-cell-center { display:inline-flex; align-items:center; }
                </style>
                <div class="table-responsive">
                    <table id="example" class="table table-striped table-hover ads-table w-100">
                        <thead>
                            <tr>
                                <th>Sr No.</th>
                                <th>Banner Image</th>
                                <th>Title</th>
                                <th>Banner Type</th>
                                <th>Display Order</th>
                                <th>Zippy Cafe</th>
                                <th>Status</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <?php
                        $stmt = $mysqli->query("SELECT * FROM tbl_ads_banner ORDER BY display_order ASC, id DESC");
                        $i = 0;
                        while($row = $stmt->fetch_assoc()) {
                            $i++;
                            $type_key = $row['banner_type'];
                            $type_info = isset($type_labels[$type_key]) ? $type_labels[$type_key] : ['label' => ucfirst($type_key), 'class' => 'fz-badge-secondary'];
                        ?>
                        <tr>
                            <td><?php echo $i; ?></td>
                            <td>
                                <?php if(!empty($row['banner_img'])) { ?>
                                    <img src="<?php echo htmlspecialchars($row['banner_img'], ENT_QUOTES, 'UTF-8'); ?>"
                                         class="ads-banner-img" alt="Ads Banner"
                                         onerror="this.style.display='none'">
                                <?php } else { ?>
                                    <div class="ads-banner-img d-flex align-items-center justify-content-center text-muted" style="font-size:11px; border:1px dashed #ddd;">No image</div>
                                <?php } ?>
                            </td>
                            <td><strong><?php echo htmlspecialchars($row['title'], ENT_QUOTES, 'UTF-8'); ?></strong></td>
                            <td><div class="<?php echo $type_info['class']; ?>"><?php echo $type_info['label']; ?></div></td>
                            <td><div class="fz-badge-secondary"><?php echo intval($row['display_order']); ?></div></td>
                            <td>
                                <?php if(isset($row['is_zippy_cafe']) && $row['is_zippy_cafe'] == 1) { ?>
                                    <div class="fz-badge-info">Yes</div>
                                <?php } else { ?>
                                    <div class="fz-badge-secondary">No</div>
                                <?php } ?>
                            </td>
                            <td>
                                <?php if($row['status'] == 1) { ?>
                                    <span class="fz-badge-success">Active</span>
                                <?php } else { ?>
                                    <span class="fz-badge-danger">Inactive</span>
                                <?php } ?>
                            </td>
                            <td class="action-col">
                                <div class="fz-cell-center" style="gap:6px;">
                                    <a href="add_ads_banner.php?id=<?php echo intval($row['id']); ?>"
                                       class="btn-fz-primary btn-xs sharp" title="Edit">
                                        <i class="fa fa-edit"></i>
                                    </a>
                                    <button class="btn-fz-danger btn-xs sharp ads-delete-btn" title="Delete"
                                        data-id="<?php echo intval($row['id']); ?>"
                                        data-name="<?php echo htmlspecialchars($row['title'], ENT_QUOTES, 'UTF-8'); ?>">
                                        <i class="fa fa-trash"></i>
                                    </button>
                                </div>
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

<!-- Delete Confirmation Modal -->
<div class="modal fade" id="deleteAdsBannerModal" tabindex="-1" role="dialog" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered" role="document">
        <div class="modal-content">
            <div class="modal-header" style="background:#fff3cd; border-bottom:1px solid #ffc107;">
                <h5 class="modal-title" style="color:#856404; font-weight:700;">⚠️ Delete Ads Banner</h5>
                <button type="button" class="close" data-dismiss="modal"><span>&times;</span></button>
            </div>
            <div class="modal-body" style="padding:24px;">
                <p style="font-size:15px; margin:0;">
                    Are you sure you want to delete <strong id="deleteAdsBannerName" style="color:#d63384;"></strong>?
                </p>
                <p class="text-danger mt-2 mb-0" style="font-size:13px;">
                    ⚠ This action cannot be undone. The banner image will also be removed.
                </p>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-dismiss="modal">Cancel</button>
                <button type="button" class="btn btn-danger" id="confirmDeleteAdsBannerBtn">Yes, Delete</button>
            </div>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php';?>

<script>
$(document).ready(function() {

    var table = $('#example').DataTable({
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
    $(document).on('click', '.ads-delete-btn', function() {
        var id   = $(this).data('id');
        var name = $(this).data('name');
        $('#deleteAdsBannerName').text(name);
        $('#confirmDeleteAdsBannerBtn').data('id', id);
        $('#deleteAdsBannerModal').modal('show');
    });

    // Confirm delete → AJAX
    $('#confirmDeleteAdsBannerBtn').on('click', function() {
        var id  = $(this).data('id');
        var btn = $(this);
        btn.prop('disabled', true).text('Deleting...');

        $.ajax({
            url:      'list_ads_banner.php',
            type:     'POST',
            data:     { action: 'delete_ads_banner', id: id },
            dataType: 'json',
            success: function(res) {
                $('#deleteAdsBannerModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                if(res.success) {
                    table.row($('.ads-delete-btn[data-id="' + id + '"]').closest('tr')).remove().draw(false);
                    toastr.success(res.message, 'Ads Banner', { timeOut: 4000, closeButton: true, progressBar: true });
                } else {
                    toastr.error(res.message, 'Error', { timeOut: 5000, closeButton: true, progressBar: true });
                }
            },
            error: function() {
                $('#deleteAdsBannerModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                toastr.error('Server error. Please try again.', 'Error');
            }
        });
    });

});
</script>

</body>
</html>
