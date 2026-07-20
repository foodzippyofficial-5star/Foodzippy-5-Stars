<?php
include 'include/main_header.php';

// AJAX delete handler — runs before any HTML output
if(isset($_POST['action']) && $_POST['action'] === 'delete_rest' && isset($_POST['id'])) {
    header('Content-Type: application/json');
    if($_SESSION['ltype'] === 'Restaurant') {
        echo json_encode(['success' => false, 'message' => 'Unauthorized']);
        exit;
    }
    $del_id = intval($_POST['id']);
    if($del_id <= 0) {
        echo json_encode(['success' => false, 'message' => 'Invalid ID']);
        exit;
    }
    $del = $mysqli->query("DELETE FROM rest_details WHERE id = $del_id");
    if($del) {
        echo json_encode(['success' => true, 'message' => 'Restaurant deleted successfully']);
    } else {
        echo json_encode(['success' => false, 'message' => 'Delete failed: ' . $mysqli->error]);
    }
    exit;
}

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
        <div class="row">
            <div class="col-12">
                <div class="fz-page-header">
                    <div>
                        <h4>Restaurant List</h4>
                        <p>View and manage all restaurants</p>
                    </div>
                    <a href="add_rest.php" class="btn-fz-primary">
                        <i class="fa fa-plus"></i> Add Restaurant
                    </a>
                </div>
                <!-- Search Bar -->
                <div class="fz-card mb-3">
                    <div class="fz-card-body" style="padding: 16px 20px;">
                        <div class="d-flex align-items-center" style="gap: 12px; flex-wrap: wrap;">
                            <div style="flex: 1; min-width: 260px; position: relative;">
                                <span style="position:absolute;left:12px;top:50%;transform:translateY(-50%);color:#999;font-size:16px;">🔍</span>
                                <input
                                    type="text"
                                    id="rest-search-input"
                                    class="form-control"
                                    placeholder="Search by restaurant name, city, landmark..."
                                    autocomplete="off"
                                    style="padding-left: 38px; border-radius: 8px; border: 1.5px solid #e0e0e0; font-size: 14px; height: 42px;"
                                >
                            </div>
                            <select id="rest-status-filter" class="form-control" style="width:150px;height:42px;border-radius:8px;border:1.5px solid #e0e0e0;font-size:14px;">
                                <option value="">All Status</option>
                                <option value="Publish">Publish</option>
                                <option value="Unpublish">Unpublish</option>
                            </select>
                            <button id="rest-search-clear" class="btn btn-outline-secondary" style="height:42px;border-radius:8px;font-size:13px;white-space:nowrap;" title="Clear Search">✕ Clear</button>
                            <span id="rest-result-count" class="text-muted" style="font-size: 13px; white-space: nowrap;"></span>
                        </div>
                    </div>
                </div>

                <div class="fz-card">
                    <div class="fz-card-body">
                        <style>
                            .rest-table thead th {
                                white-space: nowrap;
                                font-weight: 600;
                                vertical-align: middle;
                            }
                            /* This DataTables build uses a background-image sort icon anchored to
                               the far right of the <th> box, which lands far from the label text
                               on wide columns (Restaurant/Images/Action). Replace it with an inline
                               text arrow placed right next to the label via a wrapper span. */
                            .rest-table.dataTable thead th {
                                background-image: none !important;
                                padding-right: 12px !important;
                            }
                            .rest-table.dataTable thead th .col-label {
                                display: inline-flex;
                                align-items: center;
                                gap: 6px;
                            }
                            .rest-table.dataTable thead th.sorting .col-label:after,
                            .rest-table.dataTable thead th.sorting_asc .col-label:after,
                            .rest-table.dataTable thead th.sorting_desc .col-label:after {
                                font-size: 11px;
                                opacity: 0.85;
                            }
                            .rest-table.dataTable thead th.sorting .col-label:after {
                                content: "\21C5"; /* ⇅ */
                            }
                            .rest-table.dataTable thead th.sorting_asc .col-label:after {
                                content: "\25B2"; /* ▲ */
                            }
                            .rest-table.dataTable thead th.sorting_desc .col-label:after {
                                content: "\25BC"; /* ▼ */
                            }
                            .rest-table tbody td {
                                vertical-align: middle;
                            }
                            .rest-name {
                                font-weight: 600;
                                color: #222;
                            }
                            .rest-subtext {
                                display: block;
                                color: #777;
                                font-size: 12px;
                                margin-top: 3px;
                            }
                            .rest-image-main {
                                width: 56px;
                                height: 56px;
                                object-fit: cover;
                                border-radius: 8px;
                                border: 1px solid #eee;
                            }
                            .rest-image-thumb {
                                width: 34px;
                                height: 34px;
                                object-fit: cover;
                                border-radius: 6px;
                                border: 1px solid #eee;
                            }
                            .rest-image-empty {
                                width: 34px;
                                height: 34px;
                                border-radius: 6px;
                                border: 1px dashed #ddd;
                                display: inline-flex;
                                align-items: center;
                                justify-content: center;
                                color: #999;
                                font-size: 10px;
                            }
                            .rest-action-btn {
                                min-width: 74px;
                                border-radius: 20px;
                                padding: 6px 12px;
                                font-weight: 600;
                            }
                        </style>

                        <div class="table-responsive">
                            <table id="example" class="table table-striped table-hover rest-table">
                                <thead>
                                    <tr>
                                        <th><span class="col-label">Sr No.</span></th>
                                        <th><span class="col-label">Restaurant</span></th>
                                        <th><span class="col-label">Images</span></th>
                                        <th><span class="col-label"><i class="fa fa-trophy text-warning"></i> Sponsored</span></th>
                                        <th><span class="col-label"><i class="fa fa-coffee text-info"></i> Zippy Cafe</span></th>
                                        <th><span class="col-label">Status</span></th>
                                        <th><span class="col-label">Action</span></th>
                                    </tr>
                                </thead>
                                <tbody>
                                <?php
                                $stmt = $mysqli->query("SELECT * FROM rest_details ORDER BY list_amount DESC, id ASC");
                                $i = 0;
                                while($row = $stmt->fetch_assoc())
                                {
                                    $i++;
                                    $title = htmlspecialchars((string)($row['title'] ?? ''), ENT_QUOTES, 'UTF-8');
                                    $landmark = htmlspecialchars((string)($row['landmark'] ?? ''), ENT_QUOTES, 'UTF-8');
                                    $primaryImg = (string)($row['rimg'] ?? '');
                                    $rimg1 = (string)($row['rimg1'] ?? '');
                                    $rimg2 = (string)($row['rimg2'] ?? '');
                                    $rimg3 = (string)($row['rimg3'] ?? '');
                                    $listAmount = isset($row['list_amount']) ? floatval($row['list_amount']) : 0;
                                    $isZippyCafe = intval($row['is_zippy_cafe'] ?? 0) === 1;
                                    $isPublished = intval($row['status'] ?? 0) === 1;
                                ?>
                                    <tr>
                                        <td><?php echo $i; ?></td>
                                        <td>
                                            <span class="rest-name"><?php echo $title !== '' ? $title : '-'; ?></span>
                                            <span class="rest-subtext"><?php echo $landmark !== '' ? $landmark : 'No landmark'; ?></span>
                                        </td>
                                        <td>
                                            <div class="d-flex align-items-center" style="gap:8px;">
                                                <?php if($primaryImg !== '') { ?>
                                                    <img src="<?php echo htmlspecialchars($primaryImg, ENT_QUOTES, 'UTF-8'); ?>" class="rest-image-main" alt="Restaurant">
                                                <?php } else { ?>
                                                    <div class="rest-image-main d-flex align-items-center justify-content-center text-muted" style="font-size:11px;">No image</div>
                                                <?php } ?>
                                                <div class="d-flex flex-wrap" style="gap:6px; max-width:120px;">
                                                    <?php if($rimg1 !== '') { ?><img src="<?php echo htmlspecialchars($rimg1, ENT_QUOTES, 'UTF-8'); ?>" class="rest-image-thumb" alt="Image 1"><?php } else { ?><span class="rest-image-empty">N/A</span><?php } ?>
                                                    <?php if($rimg2 !== '') { ?><img src="<?php echo htmlspecialchars($rimg2, ENT_QUOTES, 'UTF-8'); ?>" class="rest-image-thumb" alt="Image 2"><?php } else { ?><span class="rest-image-empty">N/A</span><?php } ?>
                                                    <?php if($rimg3 !== '') { ?><img src="<?php echo htmlspecialchars($rimg3, ENT_QUOTES, 'UTF-8'); ?>" class="rest-image-thumb" alt="Image 3"><?php } else { ?><span class="rest-image-empty">N/A</span><?php } ?>
                                                </div>
                                            </div>
                                        </td>
                                        <td>
                                            <?php if($listAmount > 0) { ?>
                                                <span class="badge badge-warning">Sponsored</span>
                                                <div class="mt-1 font-weight-bold"><?php echo htmlspecialchars((string)$set['currency'], ENT_QUOTES, 'UTF-8'); ?><?php echo number_format($listAmount, 2); ?></div>
                                            <?php } else { ?>
                                                <span class="badge badge-light">Regular</span>
                                                <div class="mt-1 text-muted"><?php echo htmlspecialchars((string)$set['currency'], ENT_QUOTES, 'UTF-8'); ?>0.00</div>
                                            <?php } ?>
                                        </td>
                                        <td>
                                            <?php if($isZippyCafe) { ?>
                                                <span class="badge badge-info">Enabled</span>
                                            <?php } else { ?>
                                                <span class="badge badge-light">Disabled</span>
                                            <?php } ?>
                                        </td>
                                        <td>
                                            <?php if($isPublished) { ?>
                                                <span class="badge light badge-success">Publish</span>
                                            <?php } else { ?>
                                                <span class="badge light badge-danger">Unpublish</span>
                                            <?php } ?>
                                        </td>
                                        <td>
                                            <div class="d-flex" style="gap:6px; flex-wrap:nowrap;">
                                                <a href="add_rest.php?id=<?php echo intval($row['id']); ?>" class="btn-fz-primary btn-sm shadow rest-action-btn" title="Edit Restaurant">
                                                    <i class="fa fa-edit mr-1"></i> Edit
                                                </a>
                                                <button
                                                    class="btn btn-danger btn-sm shadow rest-action-btn rest-delete-btn"
                                                    data-id="<?php echo intval($row['id']); ?>"
                                                    data-name="<?php echo $title; ?>"
                                                    title="Delete Restaurant"
                                                    style="border-radius:20px; padding:6px 12px; font-weight:600; min-width:74px;">
                                                    <i class="fa fa-trash mr-1"></i> Delete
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
    </div>
</div>

<?php include 'include/eatgft.php';?>

<script>
$(document).ready(function() {

    // Initialize DataTables — no drawCallback (it fires during init before `table` is assigned)
    var table = $('#example').DataTable({
        destroy:    true,
        paging:     true,
        pageLength: 25,
        lengthMenu: [10, 25, 50, 100],
        searching:  true,
        ordering:   true,
        info:       true,
        columnDefs: [
            { orderable: false, targets: [2, 6] } // Images, Action — not meaningful to sort
        ],
        dom:        'lrtip',   // hide default search box; we use our own
        language: {
            lengthMenu:  'Show _MENU_ restaurants per page',
            info:        'Showing _START_–_END_ of _TOTAL_ restaurants',
            infoEmpty:   'No restaurants found',
            zeroRecords: 'No matching restaurants found',
            paginate:    { previous: '‹ Prev', next: 'Next ›' }
        }
    });

    // Update result count — safe to call after `table` is assigned above
    function updateResultCount() {
        var info    = table.page.info();
        var display = info.recordsDisplay;
        var total   = info.recordsTotal;
        $('#rest-result-count').text(
            display === total
                ? total + ' restaurants'
                : display + ' of ' + total + ' restaurants'
        );
    }

    // Update count on every draw (search / page change / sort)
    table.on('draw', function() {
        updateResultCount();
    });

    // Initial count
    updateResultCount();

    // Search input → DataTables global search
    $('#rest-search-input').on('keyup input', function() {
        table.search($(this).val()).draw();
    });

    // Status dropdown → exact column match (column 5)
    $('#rest-status-filter').on('change', function() {
        var val = $(this).val();
        // Use ^ $ anchors so "Publish" doesn't match "Unpublish"
        table.column(5).search(val !== '' ? '^' + val + '$' : '', true, false).draw();
    });

    // Clear all filters
    $('#rest-search-clear').on('click', function() {
        $('#rest-search-input').val('');
        $('#rest-status-filter').val('');
        table.search('').columns().search('').draw();
    });

    $('#rest-search-input').focus();

    // Delete button click — show confirmation modal
    $(document).on('click', '.rest-delete-btn', function() {
        var id   = $(this).data('id');
        var name = $(this).data('name');
        $('#deleteRestName').text(name);
        $('#confirmDeleteBtn').data('id', id);
        $('#deleteRestModal').modal('show');
    });

    // Confirmed delete — AJAX
    $('#confirmDeleteBtn').on('click', function() {
        var id  = $(this).data('id');
        var btn = $(this);

        btn.prop('disabled', true).text('Deleting...');

        $.ajax({
            url:  'list_rest.php',
            type: 'POST',
            data: { action: 'delete_rest', id: id },
            dataType: 'json',
            success: function(res) {
                $('#deleteRestModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');

                if(res.success) {
                    // Remove row from DataTables without page reload
                    table.row($('.rest-delete-btn[data-id="' + id + '"]').closest('tr')).remove().draw(false);
                    toastr.success(res.message, 'Restaurant', {
                        timeOut: 4000, closeButton: true, progressBar: true
                    });
                } else {
                    toastr.error(res.message, 'Error', {
                        timeOut: 5000, closeButton: true, progressBar: true
                    });
                }
            },
            error: function() {
                $('#deleteRestModal').modal('hide');
                btn.prop('disabled', false).text('Yes, Delete');
                toastr.error('Server error. Please try again.', 'Error');
            }
        });
    });
});
</script>

<!-- Delete Confirmation Modal -->
<div class="modal fade" id="deleteRestModal" tabindex="-1" role="dialog" aria-labelledby="deleteRestModalLabel" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered" role="document">
        <div class="modal-content">
            <div class="modal-header" style="background:#fff3cd; border-bottom:1px solid #ffc107;">
                <h5 class="modal-title" id="deleteRestModalLabel" style="color:#856404; font-weight:700;">
                    ⚠️ Delete Restaurant
                </h5>
                <button type="button" class="close" data-dismiss="modal" aria-label="Close">
                    <span aria-hidden="true">&times;</span>
                </button>
            </div>
            <div class="modal-body" style="padding: 24px;">
                <p style="font-size:15px; margin:0;">
                    Are you sure you want to delete
                    <strong id="deleteRestName" style="color:#d63384;"></strong>?
                </p>
                <p class="text-danger mt-2 mb-0" style="font-size:13px;">
                    ⚠ This action cannot be undone. Only this restaurant will be permanently deleted.
                </p>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-dismiss="modal">Cancel</button>
                <button type="button" class="btn btn-danger" id="confirmDeleteBtn">Yes, Delete</button>
            </div>
        </div>
    </div>
</div>

</body>
</html>
