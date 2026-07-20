<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] === 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized');
}

// Auto-create table if not exists
$mysqli->query("CREATE TABLE IF NOT EXISTS `tbl_help_support` (
  `id`           INT(11) NOT NULL AUTO_INCREMENT,
  `rider_id`     INT(11) NOT NULL,
  `rider_name`   VARCHAR(255) NOT NULL DEFAULT '',
  `rider_mobile` VARCHAR(20)  NOT NULL DEFAULT '',
  `subject`      VARCHAR(255) NOT NULL DEFAULT '',
  `message`      TEXT         NOT NULL,
  `status`       ENUM('open','in_progress','resolved') NOT NULL DEFAULT 'open',
  `admin_reply`  TEXT         DEFAULT NULL,
  `replied_at`   DATETIME     DEFAULT NULL,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_rider_id` (`rider_id`),
  KEY `idx_status`   (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

// Handle admin reply
if (isset($_POST['reply_ticket'])) {
    $ticket_id   = intval($_POST['ticket_id']);
    $admin_reply = $mysqli->real_escape_string(trim($_POST['admin_reply']));
    $status      = $mysqli->real_escape_string($_POST['ticket_status']);
    $replied_at  = date('Y-m-d H:i:s');

    $mysqli->query("UPDATE tbl_help_support
                    SET admin_reply='{$admin_reply}', status='{$status}', replied_at='{$replied_at}'
                    WHERE id={$ticket_id}");
    echo '<script>window.location.href="help_support_list.php";</script>';
    exit;
}

// Filters
$filter_status = isset($_GET['status']) ? $mysqli->real_escape_string($_GET['status']) : '';
$filter_rider  = isset($_GET['rider_id']) ? intval($_GET['rider_id']) : 0;

$where = "1=1";
if ($filter_status !== '') $where .= " AND status='{$filter_status}'";
if ($filter_rider > 0)     $where .= " AND rider_id={$filter_rider}";

$tickets = $mysqli->query("SELECT * FROM tbl_help_support WHERE {$where} ORDER BY created_at DESC");

$counts = $mysqli->query("SELECT
    COUNT(*) as total,
    SUM(status='open') as open_count,
    SUM(status='in_progress') as inprog_count,
    SUM(status='resolved') as resolved_count
    FROM tbl_help_support")->fetch_assoc();
?>
<body>
<?php include 'include/nav_header.php'; ?>
<?php include 'include/header.php'; ?>
<?php include 'include/sidebar.php'; ?>

<div class="content-body">
    <div class="container-fluid">
        <div class="row">
            <div class="col-12">
                <div class="fz-page-header">
                    <div>
                        <h4>Help &amp; Support</h4>
                        <p>Delivery boy support requests</p>
                    </div>
                </div>

                <!-- Summary Cards -->
                <div class="row mb-4">
                    <div class="col-md-3">
                        <div class="fz-stat-card fz-accent-purple">
                            <div class="fz-stat-icon"><i class="fa fa-ticket"></i></div>
                            <div class="fz-stat-number"><?php echo intval($counts['total']); ?></div>
                            <div class="fz-stat-label">Total Tickets</div>
                        </div>
                    </div>
                    <div class="col-md-3">
                        <div class="fz-stat-card fz-accent-red">
                            <div class="fz-stat-icon"><i class="fa fa-exclamation-circle"></i></div>
                            <div class="fz-stat-number"><?php echo intval($counts['open_count']); ?></div>
                            <div class="fz-stat-label">Open</div>
                        </div>
                    </div>
                    <div class="col-md-3">
                        <div class="fz-stat-card fz-accent-teal">
                            <div class="fz-stat-icon"><i class="fa fa-spinner"></i></div>
                            <div class="fz-stat-number"><?php echo intval($counts['inprog_count']); ?></div>
                            <div class="fz-stat-label">In Progress</div>
                        </div>
                    </div>
                    <div class="col-md-3">
                        <div class="fz-stat-card fz-accent-green">
                            <div class="fz-stat-icon"><i class="fa fa-check-circle"></i></div>
                            <div class="fz-stat-number"><?php echo intval($counts['resolved_count']); ?></div>
                            <div class="fz-stat-label">Resolved</div>
                        </div>
                    </div>
                </div>

                <div class="fz-card">
                    <div class="fz-card-body">

                        <!-- Filters -->
                        <form method="GET" class="form-inline mb-3">
                            <div class="form-group mr-3">
                                <label class="mr-2">Status:</label>
                                <select name="status" class="form-control" onchange="this.form.submit()">
                                    <option value="">All</option>
                                    <option value="open"        <?php if($filter_status==='open')        echo 'selected'; ?>>Open</option>
                                    <option value="in_progress" <?php if($filter_status==='in_progress') echo 'selected'; ?>>In Progress</option>
                                    <option value="resolved"    <?php if($filter_status==='resolved')    echo 'selected'; ?>>Resolved</option>
                                </select>
                            </div>
                            <a href="help_support_list.php" class="btn btn-secondary">Reset</a>
                        </form>

                        <div class="table-responsive">
                            <table class="table table-bordered table-hover" id="supportTable">
                                <thead class="thead-light">
                                    <tr>
                                        <th>#</th>
                                        <th>Rider</th>
                                        <th>Mobile</th>
                                        <th>Subject</th>
                                        <th>Message</th>
                                        <th>Status</th>
                                        <th>Submitted</th>
                                        <th>Action</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <?php if ($tickets && $tickets->num_rows > 0): ?>
                                    <?php while ($t = $tickets->fetch_assoc()): ?>
                                    <tr>
                                        <td><?php echo $t['id']; ?></td>
                                        <td><strong><?php echo htmlspecialchars($t['rider_name']); ?></strong></td>
                                        <td><?php echo htmlspecialchars($t['rider_mobile']); ?></td>
                                        <td><?php echo htmlspecialchars($t['subject']); ?></td>
                                        <td style="max-width:220px;"><?php echo nl2br(htmlspecialchars($t['message'])); ?></td>
                                        <td>
                                            <?php
                                            $badge = ['open'=>'danger','in_progress'=>'warning','resolved'=>'success'];
                                            $label = ['open'=>'Open','in_progress'=>'In Progress','resolved'=>'Resolved'];
                                            $s = $t['status'];
                                            ?>
                                            <span class="badge badge-<?php echo $badge[$s]; ?>"><?php echo $label[$s]; ?></span>
                                            <?php if (!empty($t['admin_reply'])): ?>
                                                <br><small class="text-muted">Replied: <?php echo date('d M Y', strtotime($t['replied_at'])); ?></small>
                                            <?php endif; ?>
                                        </td>
                                        <td><?php echo date('d M Y H:i', strtotime($t['created_at'])); ?></td>
                                        <td>
                                            <button class="btn btn-info btn-sm"
                                                onclick="openReply(<?php echo $t['id']; ?>,
                                                    '<?php echo addslashes(htmlspecialchars($t['rider_name'])); ?>',
                                                    '<?php echo addslashes(htmlspecialchars($t['subject'])); ?>',
                                                    '<?php echo addslashes(htmlspecialchars($t['message'])); ?>',
                                                    '<?php echo $t['status']; ?>',
                                                    '<?php echo addslashes(htmlspecialchars($t['admin_reply'] ?? '')); ?>')">
                                                <i class="fa fa-reply"></i> Reply
                                            </button>
                                        </td>
                                    </tr>
                                    <?php endwhile; ?>
                                <?php else: ?>
                                    <tr><td colspan="8" class="text-center text-muted">No support tickets found.</td></tr>
                                <?php endif; ?>
                                </tbody>
                            </table>
                        </div>

                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- Reply Modal -->
<div class="modal fade" id="replyModal" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header" style="background:#7367F0;">
                <h5 class="modal-title" style="color:#fff;"><i class="fa fa-reply"></i> Reply to Ticket</h5>
                <button type="button" class="close" data-dismiss="modal" style="color:#fff;"><span>&times;</span></button>
            </div>
            <form method="POST">
                <div class="modal-body">
                    <input type="hidden" name="reply_ticket" value="1">
                    <input type="hidden" name="ticket_id" id="modal_ticket_id">

                    <div class="form-group">
                        <label><strong>Rider:</strong></label>
                        <p id="modal_rider_name" class="form-control-static"></p>
                    </div>
                    <div class="form-group">
                        <label><strong>Subject:</strong></label>
                        <p id="modal_subject" class="form-control-static"></p>
                    </div>
                    <div class="form-group">
                        <label><strong>Message from Rider:</strong></label>
                        <div id="modal_message" class="p-2" style="background:#f8f9fa;border-radius:6px;border:1px solid #dee2e6;"></div>
                    </div>
                    <div class="form-group">
                        <label><strong>Update Status:</strong></label>
                        <select name="ticket_status" id="modal_status" class="form-control">
                            <option value="open">Open</option>
                            <option value="in_progress">In Progress</option>
                            <option value="resolved">Resolved</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label><strong>Admin Reply:</strong></label>
                        <textarea name="admin_reply" id="modal_reply" class="form-control" rows="4"
                            placeholder="Type your reply here..."></textarea>
                    </div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-secondary" data-dismiss="modal">Cancel</button>
                    <button type="submit" class="btn btn-primary"><i class="fa fa-paper-plane"></i> Send Reply</button>
                </div>
            </form>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php'; ?>

<script>
function openReply(id, rider, subject, message, status, reply) {
    document.getElementById('modal_ticket_id').value  = id;
    document.getElementById('modal_rider_name').innerText = rider;
    document.getElementById('modal_subject').innerText    = subject;
    document.getElementById('modal_message').innerText    = message;
    document.getElementById('modal_reply').value          = reply;
    document.getElementById('modal_status').value         = status;
    $('#replyModal').modal('show');
}

$(document).ready(function() {
    $('#supportTable').DataTable({
        "ordering": false,
        "pageLength": 25,
        "language": { "search": "Search tickets:" }
    });
});
</script>
</body>
</html>
