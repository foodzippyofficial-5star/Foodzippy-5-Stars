<?php
include 'include/main_header.php';

// ── AJAX: Delete ──────────────────────────────────────────────────────────
if (isset($_POST['action']) && $_POST['action'] === 'delete' && isset($_POST['id'])) {
    header('Content-Type: application/json');
    if ($_SESSION['ltype'] === 'Restaurant') {
        echo json_encode(['success' => false, 'message' => 'Unauthorized']); exit;
    }
    $del_id = intval($_POST['id']);
    if ($del_id <= 0) { echo json_encode(['success' => false, 'message' => 'Invalid ID']); exit; }
    $q = $mysqli->query("DELETE FROM tbl_razorpay_offer WHERE id = $del_id");
    echo $q
        ? json_encode(['success' => true,  'message' => 'Offer deleted successfully'])
        : json_encode(['success' => false, 'message' => 'Delete failed: ' . $mysqli->error]);
    exit;
}

// ── AJAX: Toggle Status ───────────────────────────────────────────────────
if (isset($_POST['action']) && $_POST['action'] === 'toggle_status' && isset($_POST['id'])) {
    header('Content-Type: application/json');
    if ($_SESSION['ltype'] === 'Restaurant') {
        echo json_encode(['success' => false, 'message' => 'Unauthorized']); exit;
    }
    $tog_id     = intval($_POST['id']);
    $new_status = intval($_POST['status']) === 1 ? 0 : 1;
    $q = $mysqli->query("UPDATE tbl_razorpay_offer SET status = $new_status WHERE id = $tog_id");
    echo $q
        ? json_encode(['success' => true, 'new_status' => $new_status,
                        'label' => $new_status ? 'Active' : 'Inactive'])
        : json_encode(['success' => false, 'message' => $mysqli->error]);
    exit;
}

if ($_SESSION['ltype'] === 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?><style>.loader-wrapper{display:none;}</style><?php
    exit('You are not authorized');
}
?>
<body>
<?php include 'include/nav_header.php'; ?>
<?php include 'include/header.php'; ?>
<?php include 'include/sidebar.php'; ?>

<div class="content-body">
    <div class="container-fluid">

        <div class="fz-page-header">
            <div>
                <h4>Razorpay Offers</h4>
                <p>Manage Razorpay Dashboard offers</p>
            </div>
            <a href="add_razorpay_offer.php" class="btn-fz-primary">
                <i class="fa fa-plus"></i> Add Offer
            </a>
        </div>

        <div class="fz-card">
            <div class="fz-card-body">
                <style>
                    .rp-table thead th { white-space: nowrap; font-weight: 600; vertical-align: middle; }
                    .rp-table tbody td { vertical-align: middle; }
                    .rp-desc-cell     { max-width: 260px; }
                    .rp-desc-text     { display: -webkit-box; -webkit-line-clamp: 2;
                                        -webkit-box-orient: vertical; overflow: hidden;
                                        color: #666; font-size: 13px; }
                    .rp-offer-id      { font-family: monospace; font-size: 13px;
                                        background: #f4f4f8; padding: 3px 8px;
                                        border-radius: 4px; color: #5c3aff; }
                </style>

                <div class="table-responsive">
                    <table id="example" class="table table-striped table-hover rp-table w-100">
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Title</th>
                                <th>Offer ID</th>
                                <th>Description</th>
                                <th>Status</th>
                                <th>Created</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <?php
                        $stmt = $mysqli->query(
                            "SELECT * FROM tbl_razorpay_offer ORDER BY id DESC"
                        );
                        while ($row = $stmt->fetch_assoc()):
                            $safe_title = htmlspecialchars($row['title'],    ENT_QUOTES, 'UTF-8');
                            $safe_oid   = htmlspecialchars($row['offer_id'], ENT_QUOTES, 'UTF-8');
                            $safe_desc  = htmlspecialchars($row['description'] ?? '', ENT_QUOTES, 'UTF-8');
                        ?>
                        <tr id="row-<?php echo $row['id']; ?>">
                            <td><?php echo intval($row['id']); ?></td>

                            <td><strong><?php echo $safe_title; ?></strong></td>

                            <td>
                                <span class="rp-offer-id"><?php echo $safe_oid; ?></span>
                            </td>

                            <td class="rp-desc-cell">
                                <div class="rp-desc-text">
                                    <?php echo $safe_desc !== '' ? $safe_desc : '<span class="text-muted">—</span>'; ?>
                                </div>
                            </td>

                            <td>
                                <button
                                    class="btn btn-sm rp-status-btn <?php echo $row['status'] ? 'btn-success' : 'btn-secondary'; ?>"
                                    data-id="<?php echo intval($row['id']); ?>"
                                    data-status="<?php echo intval($row['status']); ?>"
                                    style="border-radius:20px; padding:4px 14px; font-weight:600; min-width:80px;">
                                    <?php echo $row['status'] ? 'Active' : 'Inactive'; ?>
                                </button>
                            </td>

                            <td class="text-muted" style="font-size:13px;">
                                <?php echo date('d M Y', strtotime($row['created_at'])); ?>
                            </td>

                            <td>
                                <div class="d-flex" style="gap:6px; flex-wrap:nowrap;">
                                    <a href="add_razorpay_offer.php?id=<?php echo intval($row['id']); ?>"
                                       class="btn btn-primary btn-sm shadow"
                                       style="border-radius:20px; padding:6px 14px; font-weight:600; min-width:60px;">
                                        <i class="fa fa-edit mr-1"></i> Edit
                                    </a>
                                    <button
                                        class="btn btn-danger btn-sm shadow rp-delete-btn"
                                        data-id="<?php echo intval($row['id']); ?>"
                                        data-name="<?php echo $safe_title; ?>"
                                        style="border-radius:20px; padding:6px 14px; font-weight:600; min-width:74px;">
                                        <i class="fa fa-trash mr-1"></i> Delete
                                    </button>
                                </div>
                            </td>
                        </tr>
                        <?php endwhile; ?>
                        </tbody>
                    </table>
                </div>

            </div>
        </div>

    </div>
</div>

<!-- Delete Confirmation Modal -->
<div class="modal fade" id="deleteModal" tabindex="-1" role="dialog" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered" role="document">
        <div class="modal-content">
            <div class="modal-header" style="background:#fff3cd; border-bottom:1px solid #ffc107;">
                <h5 class="modal-title" style="color:#856404; font-weight:700;">
                    ⚠️ Delete Razorpay Offer
                </h5>
                <button type="button" class="close" data-dismiss="modal"><span>&times;</span></button>
            </div>
            <div class="modal-body" style="padding:24px;">
                <p style="font-size:15px; margin:0;">
                    Are you sure you want to delete
                    <strong id="deleteOfferName" style="color:#d63384;"></strong>?
                </p>
                <p class="text-danger mt-2 mb-0" style="font-size:13px;">
                    ⚠ This action cannot be undone.
                </p>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-dismiss="modal">Cancel</button>
                <button type="button" class="btn btn-danger" id="confirmDeleteBtn">Yes, Delete</button>
            </div>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php'; ?>

<script>
$(document).ready(function () {

    var table = $('#example').DataTable({
        destroy:    true,
        paging:     true,
        pageLength: 25,
        lengthMenu: [10, 25, 50, 100],
        searching:  true,
        ordering:   true,
        info:       true,
        language: {
            info:        'Showing _START_–_END_ of _TOTAL_ offers',
            infoEmpty:   'No offers found',
            zeroRecords: 'No matching offers found'
        }
    });

    // ── Status toggle ───────────────────────────────────────────────────
    $(document).on('click', '.rp-status-btn', function () {
        var btn    = $(this);
        var id     = btn.data('id');
        var status = btn.data('status');

        btn.prop('disabled', true);

        $.ajax({
            url:      'list_razorpay_offer.php',
            type:     'POST',
            data:     { action: 'toggle_status', id: id, status: status },
            dataType: 'json',
            success: function (res) {
                btn.prop('disabled', false);
                if (res.success) {
                    btn.data('status', res.new_status);
                    btn.text(res.label);
                    if (res.new_status === 1) {
                        btn.removeClass('btn-secondary').addClass('btn-success');
                    } else {
                        btn.removeClass('btn-success').addClass('btn-secondary');
                    }
                    toastr.success('Status updated to ' + res.label, 'Razorpay Offer',
                        { timeOut: 3000, closeButton: true, progressBar: true });
                } else {
                    toastr.error(res.message || 'Failed to update status.', 'Error');
                }
            },
            error: function () {
                btn.prop('disabled', false);
                toastr.error('Server error. Please try again.', 'Error');
            }
        });
    });

    // ── Delete button → show modal ──────────────────────────────────────
    $(document).on('click', '.rp-delete-btn', function () {
        var id   = $(this).data('id');
        var name = $(this).data('name');
        $('#deleteOfferName').text(name);
        $('#confirmDeleteBtn').data('id', id);
        $('#deleteModal').modal('show');
    });

    // ── Confirm delete → AJAX ───────────────────────────────────────────
    $('#confirmDeleteBtn').on('click', function () {
        var id  = $(this).data('id');
        var btn = $(this);
        btn.prop('disabled', true).text('Deleting...');

        $.ajax({
            url:      'list_razorpay_offer.php',
            type:     'POST',
            data:     { action: 'delete', id: id },
            dataType: 'json',
            success: function (res) {
                $('#deleteModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                if (res.success) {
                    table.row($('.rp-delete-btn[data-id="' + id + '"]').closest('tr'))
                         .remove().draw(false);
                    toastr.success(res.message, 'Razorpay Offer',
                        { timeOut: 4000, closeButton: true, progressBar: true });
                } else {
                    toastr.error(res.message, 'Error',
                        { timeOut: 5000, closeButton: true, progressBar: true });
                }
            },
            error: function () {
                $('#deleteModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                toastr.error('Server error. Please try again.', 'Error');
            }
        });
    });

});
</script>

</body>
</html>
