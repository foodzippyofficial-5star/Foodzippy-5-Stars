<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php
    exit('You are not authorized');
}

// Ensure table exists (same DDL as list page)
$mysqli->query("
    CREATE TABLE IF NOT EXISTS `notification_campaigns` (
        `id`              int(11)       NOT NULL AUTO_INCREMENT,
        `campaign_name`   varchar(255)  NOT NULL,
        `ntitle`          varchar(255)  NOT NULL,
        `nmessage`        text          NOT NULL,
        `nimage_url`      varchar(500)  DEFAULT NULL,
        `user_type`       enum('Customer','Restaurant','Deliveryboy') NOT NULL DEFAULT 'Customer',
        `audience_type`   enum('all','cashback_users','non_cashback_users') NOT NULL DEFAULT 'all',
        `start_datetime`  datetime      NOT NULL,
        `end_datetime`    datetime      NOT NULL,
        `repeat_hours`    int(11)       NOT NULL DEFAULT 24,
        `status`          enum('Active','Inactive') NOT NULL DEFAULT 'Active',
        `last_sent_at`    datetime      DEFAULT NULL,
        `total_sent`      int(11)       NOT NULL DEFAULT 0,
        `created_at`      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
");
// Add column if upgrading existing table
$mysqli->query("ALTER TABLE `notification_campaigns` ADD COLUMN IF NOT EXISTS `audience_type` enum('all','cashback_users','non_cashback_users') NOT NULL DEFAULT 'all' AFTER `user_type`");

$edit_id = isset($_GET['id']) ? intval($_GET['id']) : 0;
$row = [];
if ($edit_id) {
    $res = $mysqli->query("SELECT * FROM notification_campaigns WHERE id=$edit_id");
    if ($res && $res->num_rows) {
        $row = $res->fetch_assoc();
    }
}
$is_edit = !empty($row);

$error = '';

if (isset($_POST['save_campaign'])) {
    $campaign_name = trim($mysqli->real_escape_string($_POST['campaign_name']));
    $ntitle        = trim($mysqli->real_escape_string($_POST['ntitle']));
    $nmessage      = trim($mysqli->real_escape_string($_POST['nmessage']));
    $nimage_url    = trim($mysqli->real_escape_string($_POST['nimage_url']));
    $user_type     = in_array($_POST['user_type'], ['Customer', 'Restaurant', 'Deliveryboy']) ? $_POST['user_type'] : 'Customer';
    $audience_type = in_array($_POST['audience_type'] ?? '', ['all','cashback_users','non_cashback_users']) ? $_POST['audience_type'] : 'all';
    // Audience targeting only applies to Customers; force 'all' for others
    if ($user_type !== 'Customer') $audience_type = 'all';
    $start_dt      = $mysqli->real_escape_string($_POST['start_datetime']);
    $end_dt        = $mysqli->real_escape_string($_POST['end_datetime']);
    $repeat_hours  = max(1, intval($_POST['repeat_hours']));
    $status        = ($_POST['status'] === 'Active') ? 'Active' : 'Inactive';

    if (empty($campaign_name) || empty($ntitle) || empty($nmessage) || empty($start_dt) || empty($end_dt)) {
        $error = 'Please fill all required fields.';
    } elseif (strtotime($end_dt) <= strtotime($start_dt)) {
        $error = 'End date/time must be after start date/time.';
    } else {
        if ($is_edit) {
            $mysqli->query("
                UPDATE notification_campaigns SET
                    campaign_name  = '$campaign_name',
                    ntitle         = '$ntitle',
                    nmessage       = '$nmessage',
                    nimage_url     = '$nimage_url',
                    user_type      = '$user_type',
                    audience_type  = '$audience_type',
                    start_datetime = '$start_dt',
                    end_datetime   = '$end_dt',
                    repeat_hours   = $repeat_hours,
                    status         = '$status'
                WHERE id = $edit_id
            ");
        } else {
            $mysqli->query("
                INSERT INTO notification_campaigns
                    (campaign_name, ntitle, nmessage, nimage_url, user_type, audience_type, start_datetime, end_datetime, repeat_hours, status)
                VALUES
                    ('$campaign_name','$ntitle','$nmessage','$nimage_url','$user_type','$audience_type','$start_dt','$end_dt',$repeat_hours,'$status')
            ");
        }
        header("Location: notification_campaign_list.php?saved=1");
        exit;
    }
}

// Helper: format datetime-local value
function dt_local($val) {
    return $val ? date('Y-m-d\TH:i', strtotime($val)) : '';
}
?>
<style>
.campaign-section-title {
    font-size: 13px;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.8px;
    color: #7B61FF;
    border-bottom: 2px solid #f0ecff;
    padding-bottom: 8px;
    margin-bottom: 18px;
    margin-top: 4px;
}
.campaign-section-title i { margin-right: 6px; }
.form-control:focus { border-color: #7B61FF; box-shadow: 0 0 0 0.2rem rgba(123,97,255,.15); }
.form-label-custom { font-size: 13px; font-weight: 600; color: #444; margin-bottom: 5px; }
.audience-card {
    border: 2px solid #e9ecef;
    border-radius: 10px;
    padding: 12px 16px;
    cursor: pointer;
    transition: all .2s;
    margin-bottom: 10px;
    background: #fff;
}
.audience-card:hover { border-color: #7B61FF; background: #f8f6ff; }
.audience-card.selected { border-color: #7B61FF; background: #f0ecff; }
.audience-card .audience-icon { font-size: 20px; margin-right: 10px; }
.audience-card .audience-title { font-weight: 600; font-size: 13px; }
.audience-card .audience-desc { font-size: 11px; color: #888; margin-top: 1px; }
.audience-card.disabled-card { opacity: 0.45; cursor: not-allowed; pointer-events: none; }
.stat-badge { background: #f0ecff; color: #7B61FF; padding: 6px 14px; border-radius: 20px; font-size: 13px; font-weight: 600; }
</style>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">

            <!-- Page header -->
            <div class="d-flex align-items-center justify-content-between mb-4">
                <div>
                    <h4 class="mb-1" style="font-weight:700;">
                        <?php echo $is_edit ? '✏️ Edit Campaign' : '🔔 New Notification Campaign'; ?>
                    </h4>
                    <p class="text-muted mb-0" style="font-size:13px;">
                        <?php echo $is_edit ? 'Update your scheduled notification campaign details.' : 'Create a targeted push notification campaign for your users.'; ?>
                    </p>
                </div>
                <a href="notification_campaign_list.php" class="btn btn-outline-secondary btn-sm">
                    ← Back to List
                </a>
            </div>

            <?php if ($error): ?>
                <div class="alert alert-danger alert-dismissible fade show">
                    <i class="fa fa-exclamation-circle mr-2"></i><?php echo htmlspecialchars($error); ?>
                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                </div>
            <?php endif; ?>

            <?php if ($is_edit && !empty($row['last_sent_at'])): ?>
            <div class="alert alert-info d-flex align-items-center mb-4" style="border-radius:10px;">
                <i class="fa fa-paper-plane mr-3" style="font-size:20px;"></i>
                <span>
                    <strong>Last Sent:</strong> <?php echo date('d M Y, h:i A', strtotime($row['last_sent_at'])); ?>
                    &nbsp;&nbsp;|&nbsp;&nbsp;
                    <strong>Total Delivered:</strong>
                    <span class="stat-badge ml-2"><?php echo intval($row['total_sent']); ?> devices</span>
                </span>
            </div>
            <?php endif; ?>

            <form method="post">
            <div class="row">

                <!-- LEFT COLUMN: All form fields -->
                <div class="col-lg-7 col-xl-7">
                    <div class="card" style="border-radius:12px;">
                        <div class="card-body" style="padding:28px;">

                            <!-- Section: Notification Content -->
                            <p class="campaign-section-title"><i class="fa fa-bell"></i> Notification Content</p>

                            <div class="form-group">
                                <label class="form-label-custom">Campaign Name <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" name="campaign_name"
                                    placeholder="e.g. Weekend Sale Blast"
                                    value="<?php echo htmlspecialchars($row['campaign_name'] ?? ''); ?>" required>
                                <small class="text-muted">Internal name to identify this campaign.</small>
                            </div>

                            <div class="form-group">
                                <label class="form-label-custom">Notification Title <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" name="ntitle"
                                    placeholder="e.g. Special Offer Just for You!"
                                    value="<?php echo htmlspecialchars($row['ntitle'] ?? ''); ?>" required>
                            </div>

                            <div class="form-group">
                                <label class="form-label-custom">Notification Message <span class="text-danger">*</span></label>
                                <textarea class="form-control" name="nmessage" rows="3"
                                    placeholder="Enter the push notification message..."
                                    required><?php echo htmlspecialchars($row['nmessage'] ?? ''); ?></textarea>
                            </div>

                            <div class="form-group">
                                <label class="form-label-custom">Notification Image URL <small class="text-muted font-weight-normal">(Optional)</small></label>
                                <input type="url" class="form-control" name="nimage_url"
                                    placeholder="https://example.com/image.jpg"
                                    value="<?php echo htmlspecialchars($row['nimage_url'] ?? ''); ?>">
                                <small class="text-muted">Displayed as a large image in the push notification.</small>
                            </div>

                            <hr style="border-color:#f0ecff; margin:24px 0;">

                            <!-- Section: Schedule & Status -->
                            <p class="campaign-section-title"><i class="fa fa-clock-o"></i> Schedule &amp; Status</p>

                            <div class="row">
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="form-label-custom">Start Date &amp; Time <span class="text-danger">*</span></label>
                                        <input type="datetime-local" class="form-control" name="start_datetime"
                                            value="<?php echo dt_local($row['start_datetime'] ?? ''); ?>" required>
                                    </div>
                                </div>
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="form-label-custom">End Date &amp; Time <span class="text-danger">*</span></label>
                                        <input type="datetime-local" class="form-control" name="end_datetime"
                                            value="<?php echo dt_local($row['end_datetime'] ?? ''); ?>" required>
                                    </div>
                                </div>
                            </div>

                            <div class="row">
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="form-label-custom">Repeat Every (Hours) <span class="text-danger">*</span></label>
                                        <input type="number" class="form-control" name="repeat_hours" min="1" max="720"
                                            placeholder="e.g. 24"
                                            value="<?php echo intval($row['repeat_hours'] ?? 24); ?>" required>
                                        <small class="text-muted">Repeats every N hours within window.</small>
                                    </div>
                                </div>
                                <div class="col-md-6">
                                    <div class="form-group">
                                        <label class="form-label-custom">Campaign Status</label>
                                        <select class="form-control" name="status">
                                            <option value="Active"   <?php echo (($row['status'] ?? 'Active') === 'Active')   ? 'selected' : ''; ?>>✅ Active</option>
                                            <option value="Inactive" <?php echo (($row['status'] ?? '') === 'Inactive') ? 'selected' : ''; ?>>⏸ Inactive</option>
                                        </select>
                                    </div>
                                </div>
                            </div>

                            <hr style="border-color:#f0ecff; margin:20px 0 24px 0;">

                            <!-- Submit Buttons -->
                            <div class="d-flex" style="gap:10px;">
                                <button type="submit" name="save_campaign" class="btn btn-primary"
                                    style="padding:11px 30px; font-weight:600; border-radius:8px; min-width:180px;">
                                    <?php echo $is_edit ? '💾 Update Campaign' : '🚀 Create Campaign'; ?>
                                </button>
                                <a href="notification_campaign_list.php" class="btn btn-outline-secondary"
                                    style="padding:11px 24px; border-radius:8px;">
                                    Cancel
                                </a>
                            </div>

                        </div>
                    </div>
                </div>

                <!-- RIGHT COLUMN: Audience Targeting -->
                <div class="col-lg-5 col-xl-5">
                    <div class="card" style="border-radius:12px;">
                        <div class="card-body" style="padding:28px;">

                            <p class="campaign-section-title"><i class="fa fa-users"></i> Audience Targeting</p>

                            <div class="form-group">
                                <label class="form-label-custom">Send To User Type <span class="text-danger">*</span></label>
                                <select class="form-control" name="user_type" id="user_type_select" required>
                                    <option value="">-- Select Type --</option>
                                    <?php foreach (['Customer', 'Restaurant', 'Deliveryboy'] as $ut): ?>
                                        <option value="<?php echo $ut; ?>"
                                            <?php echo (($row['user_type'] ?? '') === $ut) ? 'selected' : ''; ?>>
                                            <?php echo $ut === 'Deliveryboy' ? 'Delivery Boy' : $ut; ?>
                                        </option>
                                    <?php endforeach; ?>
                                </select>
                            </div>

                            <div id="audience_type_group">
                                <label class="form-label-custom">Audience Segment</label>
                                <input type="hidden" name="audience_type" id="audience_type_hidden"
                                    value="<?php echo htmlspecialchars($row['audience_type'] ?? 'all'); ?>">

                                <div class="audience-card <?php echo (($row['audience_type'] ?? 'all') === 'all') ? 'selected' : ''; ?>"
                                     onclick="selectAudience('all', this)">
                                    <div class="d-flex align-items-center">
                                        <span class="audience-icon">👥</span>
                                        <div>
                                            <div class="audience-title">All Users</div>
                                            <div class="audience-desc">Send to every user of the selected type</div>
                                        </div>
                                    </div>
                                </div>

                                <div class="audience-card <?php echo (($row['audience_type'] ?? '') === 'cashback_users') ? 'selected' : ''; ?>"
                                     onclick="selectAudience('cashback_users', this)">
                                    <div class="d-flex align-items-center">
                                        <span class="audience-icon">💰</span>
                                        <div>
                                            <div class="audience-title">Cashback Users Only</div>
                                            <div class="audience-desc">Users who have earned cashback (Student, Corporate, Referral, SBI)</div>
                                        </div>
                                    </div>
                                </div>

                                <div class="audience-card <?php echo (($row['audience_type'] ?? '') === 'non_cashback_users') ? 'selected' : ''; ?>"
                                     onclick="selectAudience('non_cashback_users', this)">
                                    <div class="d-flex align-items-center">
                                        <span class="audience-icon">🎯</span>
                                        <div>
                                            <div class="audience-title">Non-Cashback Users Only</div>
                                            <div class="audience-desc">Users with no cashback history — encourage them to get cashback</div>
                                        </div>
                                    </div>
                                </div>

                                <small id="audience_hint" class="text-muted d-block mt-2">
                                    Cashback segmentation only applies to <strong>Customer</strong> type.
                                </small>
                            </div>

                        </div>
                    </div>

                    <!-- Tips Card -->
                    <div class="card" style="border-radius:12px; background:#f8f6ff; border:1px solid #e0d9ff;">
                        <div class="card-body" style="padding:20px;">
                            <p class="mb-2" style="font-weight:700; font-size:13px; color:#7B61FF;">💡 Quick Tips</p>
                            <ul class="mb-0 pl-3" style="font-size:12px; color:#666; line-height:1.8;">
                                <li>Use <strong>Cashback Users</strong> to re-engage loyal customers</li>
                                <li>Use <strong>Non-Cashback Users</strong> to convert new users</li>
                                <li>Set <strong>Repeat = 1h</strong> to test immediately</li>
                                <li>Campaigns auto-fire via cron every minute on cPanel</li>
                                <li>Visit campaign list page to trigger locally (XAMPP)</li>
                            </ul>
                        </div>
                    </div>

                </div>

            </div>
            </form>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

<script>
function selectAudience(value, card) {
    // Deselect all cards
    document.querySelectorAll('.audience-card').forEach(function(c) {
        c.classList.remove('selected');
    });
    // Select clicked card
    card.classList.add('selected');
    // Update hidden input
    document.getElementById('audience_type_hidden').value = value;
}

(function () {
    var userTypeSelect = document.getElementById('user_type_select');
    var audienceHint   = document.getElementById('audience_hint');
    var audienceCards  = document.querySelectorAll('.audience-card');

    function toggleAudience() {
        var isCustomer = (userTypeSelect.value === 'Customer');
        audienceCards.forEach(function(card) {
            if (!isCustomer) {
                card.classList.add('disabled-card');
            } else {
                card.classList.remove('disabled-card');
            }
        });
        if (!isCustomer) {
            // Reset to "all" when non-customer
            document.getElementById('audience_type_hidden').value = 'all';
            audienceCards.forEach(function(c) { c.classList.remove('selected'); });
            audienceCards[0].classList.add('selected');
            audienceHint.style.color = '#dc3545';
        } else {
            audienceHint.style.color = '#888';
        }
    }

    userTypeSelect.addEventListener('change', toggleAudience);
    toggleAudience();
})();
</script>

</body>
</html>
