<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] === 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized');
}

// Auto-create table
$mysqli->query("CREATE TABLE IF NOT EXISTS `tbl_chatbot_faq` (
    `id`         INT(11)      NOT NULL AUTO_INCREMENT,
    `question`   VARCHAR(500) NOT NULL,
    `answer`     TEXT         NOT NULL,
    `sort_order` INT(11)      NOT NULL DEFAULT 0,
    `status`     TINYINT(1)   NOT NULL DEFAULT 1,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_status_sort` (`status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

// Handle actions
if (isset($_POST['action'])) {

    if ($_POST['action'] === 'add') {
        $question = $mysqli->real_escape_string(trim($_POST['question']));
        $answer   = $mysqli->real_escape_string(trim($_POST['answer']));
        $sort     = intval($_POST['sort_order'] ?? 0);
        if ($question !== '' && $answer !== '') {
            $mysqli->query("INSERT INTO tbl_chatbot_faq (question, answer, sort_order, status) VALUES ('{$question}', '{$answer}', {$sort}, 1)");
        }
        echo '<script>window.location.href="chatbot_faq.php";</script>'; exit;
    }

    if ($_POST['action'] === 'edit') {
        $id       = intval($_POST['id']);
        $question = $mysqli->real_escape_string(trim($_POST['question']));
        $answer   = $mysqli->real_escape_string(trim($_POST['answer']));
        $sort     = intval($_POST['sort_order'] ?? 0);
        $status   = intval($_POST['status'] ?? 1);
        $mysqli->query("UPDATE tbl_chatbot_faq SET question='{$question}', answer='{$answer}', sort_order={$sort}, status={$status} WHERE id={$id}");
        echo '<script>window.location.href="chatbot_faq.php";</script>'; exit;
    }
}

if (isset($_GET['delete'])) {
    $id = intval($_GET['delete']);
    $mysqli->query("DELETE FROM tbl_chatbot_faq WHERE id={$id}");
    echo '<script>window.location.href="chatbot_faq.php";</script>'; exit;
}

if (isset($_GET['toggle'])) {
    $id = intval($_GET['toggle']);
    $mysqli->query("UPDATE tbl_chatbot_faq SET status = IF(status=1,0,1) WHERE id={$id}");
    echo '<script>window.location.href="chatbot_faq.php";</script>'; exit;
}

$faqs = $mysqli->query("SELECT * FROM tbl_chatbot_faq ORDER BY sort_order ASC, id ASC");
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
                        <h4>ZippyBOT — Chatbot FAQ</h4>
                        <p>Manage predefined questions and answers shown in the user app chatbot</p>
                    </div>
                    <button class="btn-fz-primary" data-toggle="modal" data-target="#addModal">
                        <i class="fa fa-plus"></i> Add Question
                    </button>
                </div>

                <div class="fz-card">
                    <div class="fz-card-body">
                        <div class="table-responsive">
                            <table class="table table-bordered table-hover" id="faqTable">
                                <thead class="thead-light">
                                    <tr>
                                        <th style="width:50px;">#</th>
                                        <th>Question</th>
                                        <th>Answer</th>
                                        <th style="width:80px;">Order</th>
                                        <th style="width:90px;">Status</th>
                                        <th style="width:130px;">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <?php if ($faqs && $faqs->num_rows > 0): ?>
                                    <?php $i = 1; while ($f = $faqs->fetch_assoc()): ?>
                                    <tr>
                                        <td><?php echo $i++; ?></td>
                                        <td><strong><?php echo htmlspecialchars($f['question']); ?></strong></td>
                                        <td style="max-width:340px;"><?php echo htmlspecialchars($f['answer']); ?></td>
                                        <td class="text-center"><?php echo $f['sort_order']; ?></td>
                                        <td class="text-center">
                                            <a href="?toggle=<?php echo $f['id']; ?>"
                                               class="badge badge-<?php echo $f['status'] ? 'success' : 'secondary'; ?>"
                                               style="cursor:pointer; font-size:12px; padding:5px 10px;">
                                               <?php echo $f['status'] ? 'Active' : 'Hidden'; ?>
                                            </a>
                                        </td>
                                        <td>
                                            <div style="display:flex; gap:6px;">
                                                <button class="btn btn-info btn-sm"
                                                    onclick="openEdit(
                                                        <?php echo $f['id']; ?>,
                                                        '<?php echo addslashes(htmlspecialchars($f['question'])); ?>',
                                                        '<?php echo addslashes(htmlspecialchars($f['answer'])); ?>',
                                                        <?php echo $f['sort_order']; ?>,
                                                        <?php echo $f['status']; ?>
                                                    )">
                                                    <i class="fa fa-edit"></i> Edit
                                                </button>
                                                <a href="?delete=<?php echo $f['id']; ?>"
                                                   class="btn btn-danger btn-sm"
                                                   onclick="return confirm('Delete this question?')">
                                                    <i class="fa fa-trash"></i>
                                                </a>
                                            </div>
                                        </td>
                                    </tr>
                                    <?php endwhile; ?>
                                <?php else: ?>
                                    <tr><td colspan="6" class="text-center text-muted">No FAQ entries yet. Click "Add Question" to start.</td></tr>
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

<!-- Add Modal -->
<div class="modal fade" id="addModal" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header" style="background:#7367F0;">
                <h5 class="modal-title" style="color:#fff;"><i class="fa fa-plus"></i> Add FAQ Question</h5>
                <button type="button" class="close" data-dismiss="modal" style="color:#fff;"><span>&times;</span></button>
            </div>
            <form method="POST">
                <input type="hidden" name="action" value="add">
                <div class="modal-body">
                    <div class="form-group">
                        <label><strong>Question</strong> <span class="text-danger">*</span></label>
                        <input type="text" name="question" class="form-control" placeholder="e.g. What are the delivery charges?" required>
                    </div>
                    <div class="form-group">
                        <label><strong>Answer</strong> <span class="text-danger">*</span></label>
                        <textarea name="answer" class="form-control" rows="4" placeholder="Type the answer here..." required></textarea>
                    </div>
                    <div class="form-group">
                        <label><strong>Sort Order</strong> <small class="text-muted">(lower = shown first)</small></label>
                        <input type="number" name="sort_order" class="form-control" value="0" min="0">
                    </div>
                </div>
                <div class="modal-footer" style="gap:12px;">
                    <button type="button" class="btn-fz-primary" style="min-width:120px; text-align:center;" data-dismiss="modal">Cancel</button>
                    <button type="submit" class="btn-fz-primary" style="min-width:120px; text-align:center;"><i class="fa fa-save"></i> Save Question</button>
                </div>
            </form>
        </div>
    </div>
</div>

<!-- Edit Modal -->
<div class="modal fade" id="editModal" tabindex="-1">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <div class="modal-header" style="background:#7367F0;">
                <h5 class="modal-title" style="color:#fff;"><i class="fa fa-edit"></i> Edit FAQ Question</h5>
                <button type="button" class="close" data-dismiss="modal" style="color:#fff;"><span>&times;</span></button>
            </div>
            <form method="POST">
                <input type="hidden" name="action" value="edit">
                <input type="hidden" name="id" id="edit_id">
                <div class="modal-body">
                    <div class="form-group">
                        <label><strong>Question</strong> <span class="text-danger">*</span></label>
                        <input type="text" name="question" id="edit_question" class="form-control" required>
                    </div>
                    <div class="form-group">
                        <label><strong>Answer</strong> <span class="text-danger">*</span></label>
                        <textarea name="answer" id="edit_answer" class="form-control" rows="4" required></textarea>
                    </div>
                    <div class="form-group">
                        <label><strong>Sort Order</strong></label>
                        <input type="number" name="sort_order" id="edit_sort" class="form-control" min="0">
                    </div>
                    <div class="form-group">
                        <label><strong>Status</strong></label>
                        <select name="status" id="edit_status" class="form-control">
                            <option value="1">Active (shown in app)</option>
                            <option value="0">Hidden</option>
                        </select>
                    </div>
                </div>
                <div class="modal-footer" style="gap:12px;">
                    <button type="button" class="btn-fz-primary" style="min-width:120px; text-align:center;" data-dismiss="modal">Cancel</button>
                    <button type="submit" class="btn-fz-primary" style="min-width:120px; text-align:center;"><i class="fa fa-save"></i> Update Question</button>
                </div>
            </form>
        </div>
    </div>
</div>

<?php include 'include/eatgft.php'; ?>

<script>
function openEdit(id, question, answer, sort, status) {
    document.getElementById('edit_id').value       = id;
    document.getElementById('edit_question').value = question;
    document.getElementById('edit_answer').value   = answer;
    document.getElementById('edit_sort').value     = sort;
    document.getElementById('edit_status').value   = status;
    $('#editModal').modal('show');
}
$(document).ready(function() {
    $('#faqTable').DataTable({ "ordering": false, "pageLength": 25 });
});
</script>
</body>
</html>
