<?php
include 'include/main_header.php';

if ($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php
    exit('You are not authorized');
}

// Auto-create campaigns table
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
$mysqli->query("ALTER TABLE `notification_campaigns` ADD COLUMN IF NOT EXISTS `audience_type` enum('all','cashback_users','non_cashback_users') NOT NULL DEFAULT 'all' AFTER `user_type`");

// ── FCM source tables ─────────────────────────────────────────────────────────
$fcm_sources = [
    'Customer'    => ['table' => 'tbl_user',     'column' => 'fcm_token'],
    'Restaurant'  => ['table' => 'rest_details', 'column' => 'fcm_token'],
    'Deliveryboy' => ['table' => 'tbl_rider',    'column' => 'fcm_token'],
];

// ── Shared: send FCM for one campaign, return ['sent'=>N,'failed'=>N] ─────────
function fireCampaign($mysqli, $campaign, $fcm_sources, $accessToken) {
    $projectId   = 'foodzippy-java-2025';
    $fcm_api_url = "https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send";
    $sent = 0; $failed = 0;

    if (!$accessToken || !isset($fcm_sources[$campaign['user_type']])) {
        return ['sent' => 0, 'failed' => 0];
    }

    $src           = $fcm_sources[$campaign['user_type']];
    $table         = $src['table'];
    $column        = $src['column'];
    $audience_type = $campaign['audience_type'] ?? 'all';

    // Build the token query — audience filtering applies to Customers only
    if ($table === 'tbl_user' && $audience_type === 'cashback_users') {
        // Only users who have at least one cashback Credit entry in wallet_report
        $token_sql = "SELECT u.`{$column}` FROM `tbl_user` u
            WHERE u.`{$column}` IS NOT NULL AND u.`{$column}` != ''
              AND EXISTS (
                  SELECT 1 FROM `wallet_report` wr
                  WHERE wr.uid = u.id
                    AND wr.status = 'Credit'
                    AND (wr.message LIKE '%Cashback%' OR wr.message LIKE '%cashback%')
              )";
    } elseif ($table === 'tbl_user' && $audience_type === 'non_cashback_users') {
        // Only users who have NO cashback Credit entry at all
        $token_sql = "SELECT u.`{$column}` FROM `tbl_user` u
            WHERE u.`{$column}` IS NOT NULL AND u.`{$column}` != ''
              AND NOT EXISTS (
                  SELECT 1 FROM `wallet_report` wr
                  WHERE wr.uid = u.id
                    AND wr.status = 'Credit'
                    AND (wr.message LIKE '%Cashback%' OR wr.message LIKE '%cashback%')
              )";
    } else {
        // All users of the given type (Restaurant, Deliveryboy, or all Customers)
        $token_sql = "SELECT `{$column}` FROM `{$table}` WHERE `{$column}` IS NOT NULL AND `{$column}` != ''";
    }

    $tokens_q = $mysqli->query($token_sql);

    if (!$tokens_q || $tokens_q->num_rows === 0) return ['sent' => 0, 'failed' => 0];

    while ($trow = $tokens_q->fetch_assoc()) {
        $token = trim($trow[$column]);
        if (empty($token)) continue;

        $notif = ['title' => $campaign['ntitle'], 'body' => $campaign['nmessage']];
        if (!empty($campaign['nimage_url'])) $notif['image'] = $campaign['nimage_url'];

        $payload = json_encode([
            'message' => [
                'token'        => $token,
                'notification' => $notif,
                'android'      => ['priority' => 'HIGH'],
                'apns'         => ['headers' => ['apns-priority' => '10']],
            ]
        ]);

        $ch = curl_init();
        curl_setopt($ch, CURLOPT_URL, $fcm_api_url);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_HTTPHEADER, [
            'Authorization: Bearer ' . $accessToken,
            'Content-Type: application/json',
        ]);
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
        curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
        $resp = curl_exec($ch);
        curl_close($ch);

        $resp_data = json_decode($resp, true);
        if (isset($resp_data['name'])) $sent++;
        else $failed++;
    }

    return ['sent' => $sent, 'failed' => $failed];
}

// ── Get Firebase access token once (shared for all handlers below) ────────────
require_once __DIR__ . '/vendor/autoload.php';
require_once __DIR__ . '/include/firebase.php';

try {
    $accessToken = getAccessToken();
} catch (Exception $e) {
    $accessToken = null;
}

// ── Toggle status ─────────────────────────────────────────────────────────────
if (isset($_GET['toggle'])) {
    $tid = intval($_GET['toggle']);
    $row = $mysqli->query("SELECT status FROM notification_campaigns WHERE id=$tid")->fetch_assoc();
    if ($row) {
        $new = ($row['status'] === 'Active') ? 'Inactive' : 'Active';
        $mysqli->query("UPDATE notification_campaigns SET status='$new' WHERE id=$tid");
    }
    header("Location: notification_campaign_list.php?toggled=1");
    exit;
}

// ── Delete ────────────────────────────────────────────────────────────────────
if (isset($_GET['delete'])) {
    $did = intval($_GET['delete']);
    $mysqli->query("DELETE FROM notification_campaigns WHERE id=$did");
    header("Location: notification_campaign_list.php?deleted=1");
    exit;
}

// ── Send Now (manual immediate trigger — ignores repeat_hours) ────────────────
if (isset($_GET['send'])) {
    $sid      = intval($_GET['send']);
    $campaign = $mysqli->query("SELECT * FROM notification_campaigns WHERE id=$sid")->fetch_assoc();

    if ($campaign) {
        $result  = fireCampaign($mysqli, $campaign, $fcm_sources, $accessToken);
        $now_sql = date('Y-m-d H:i:s');
        $mysqli->query("UPDATE notification_campaigns SET last_sent_at='$now_sql', total_sent=total_sent+{$result['sent']} WHERE id=$sid");
        header("Location: notification_campaign_list.php?send_result=1&sent={$result['sent']}&failed={$result['failed']}");
        exit;
    }
}

// ── Poor-man's cron: auto-fire campaigns that are due on every page load ──────
// On local XAMPP there is no real cron daemon. This block runs on every page
// visit to the campaign list and fires any campaign whose schedule window has
// opened and whose repeat interval has elapsed since it was last sent.
// On cPanel/production the real cron file handles this instead.
$now_ts  = time();
$now_sql = date('Y-m-d H:i:s', $now_ts);

$due_campaigns = $mysqli->query("
    SELECT * FROM notification_campaigns
    WHERE status = 'Active'
      AND start_datetime <= '$now_sql'
      AND end_datetime   >= '$now_sql'
");

$auto_fired = [];

if ($due_campaigns && $due_campaigns->num_rows > 0 && $accessToken) {
    while ($c = $due_campaigns->fetch_assoc()) {
        $repeat_secs  = intval($c['repeat_hours']) * 3600;
        $last_sent_ts = $c['last_sent_at'] ? strtotime($c['last_sent_at']) : 0;

        // Fire if: never sent yet, OR enough time has elapsed since last send
        $is_due = ($last_sent_ts === 0) || (($now_ts - $last_sent_ts) >= $repeat_secs);

        if ($is_due) {
            $result = fireCampaign($mysqli, $c, $fcm_sources, $accessToken);
            $mysqli->query("UPDATE notification_campaigns SET last_sent_at='$now_sql', total_sent=total_sent+{$result['sent']} WHERE id={$c['id']}");
            $auto_fired[] = [
                'name' => $c['campaign_name'],
                'sent' => $result['sent'],
                'failed' => $result['failed'],
            ];
        }
    }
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
                        <div class="card-header d-flex align-items-center justify-content-between">
                            <h4 class="card-title mb-0">Notification Campaigns</h4>
                            <a href="notification_campaign.php" class="btn btn-primary btn-sm">+ New Campaign</a>
                        </div>
                        <div class="card-body">

                            <?php foreach ($auto_fired as $af): ?>
                                <div class="alert alert-success alert-dismissible fade show">
                                    <strong>Auto-Sent:</strong> Campaign "<strong><?php echo htmlspecialchars($af['name']); ?></strong>"
                                    fired automatically &mdash; delivered: <strong><?php echo $af['sent']; ?></strong><?php echo $af['failed'] > 0 ? ", failed: <strong>{$af['failed']}</strong>" : ''; ?>.
                                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                                </div>
                            <?php endforeach; ?>

                            <?php if (isset($_GET['deleted'])): ?>
                                <div class="alert alert-success alert-dismissible fade show">
                                    Campaign deleted successfully.
                                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                                </div>
                            <?php endif; ?>
                            <?php if (isset($_GET['toggled'])): ?>
                                <div class="alert alert-info alert-dismissible fade show">
                                    Campaign status updated.
                                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                                </div>
                            <?php endif; ?>
                            <?php if (isset($_GET['saved'])): ?>
                                <div class="alert alert-success alert-dismissible fade show">
                                    Campaign saved successfully.
                                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                                </div>
                            <?php endif; ?>
                            <?php if (isset($_GET['send_result'])): ?>
                                <?php $s = intval($_GET['sent']); $f = intval($_GET['failed']); ?>
                                <div class="alert alert-<?php echo $s > 0 ? 'success' : 'warning'; ?> alert-dismissible fade show">
                                    <?php if ($s > 0): ?>
                                        Campaign sent! Delivered to <strong><?php echo $s; ?></strong> device(s)<?php echo $f > 0 ? ", failed: <strong>{$f}</strong>" : ''; ?>.
                                    <?php else: ?>
                                        No notifications delivered. Failed: <strong><?php echo $f; ?></strong>. Check FCM tokens in the database.
                                    <?php endif; ?>
                                    <button type="button" class="close" data-dismiss="alert">&times;</button>
                                </div>
                            <?php endif; ?>

                            <style>
                                table#campTable.dataTable thead th {
                                    padding: 14px 20px !important;
                                    white-space: nowrap;
                                }
                                table#campTable.dataTable tbody tr td {
                                    padding: 14px 20px !important;
                                    vertical-align: middle !important;
                                }
                                /* Action column: stack buttons vertically, all same width */
                                .camp-action-cell {
                                    display: flex;
                                    flex-direction: column;
                                    gap: 6px;
                                    align-items: flex-start;
                                }
                                .camp-action-cell .btn {
                                    width: 110px !important;
                                    text-align: center !important;
                                    white-space: nowrap;
                                    padding: 6px 0 !important;
                                    font-size: 13px !important;
                                    font-weight: 600 !important;
                                    border-radius: 6px !important;
                                }
                            </style>

                            <div class="table-responsive">
                                <table id="campTable" class="display" style="min-width:900px">
                                    <thead>
                                        <tr>
                                            <th>#</th>
                                            <th>Campaign Name</th>
                                            <th>User Type</th>
                                            <th>Audience</th>
                                            <th>Schedule</th>
                                            <th>Repeat</th>
                                            <th>Last Sent</th>
                                            <th>Total Sent</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $rows = $mysqli->query("SELECT * FROM notification_campaigns ORDER BY id DESC");
                                        $i = 0;
                                        if ($rows && $rows->num_rows > 0):
                                            while ($r = $rows->fetch_assoc()):
                                                $i++;
                                                $now   = time();
                                                $start = strtotime($r['start_datetime']);
                                                $end   = strtotime($r['end_datetime']);
                                                $window_active = ($now >= $start && $now <= $end);
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td>
                                                <strong><?php echo htmlspecialchars($r['campaign_name']); ?></strong>
                                                <div class="text-muted small"><?php echo htmlspecialchars($r['ntitle']); ?></div>
                                            </td>
                                            <td>
                                                <?php
                                                $type_colors = ['Customer' => 'primary', 'Restaurant' => 'warning', 'Deliveryboy' => 'info'];
                                                $tc = $type_colors[$r['user_type']] ?? 'secondary';
                                                ?>
                                                <span class="badge badge-<?php echo $tc; ?>"><?php echo htmlspecialchars($r['user_type']); ?></span>
                                            </td>
                                            <td>
                                                <?php
                                                $at = $r['audience_type'] ?? 'all';
                                                if ($at === 'cashback_users') {
                                                    echo '<span class="badge badge-success" title="Users who have earned cashback">💰 Cashback Users</span>';
                                                } elseif ($at === 'non_cashback_users') {
                                                    echo '<span class="badge badge-secondary" title="Users with no cashback history">🎯 No Cashback</span>';
                                                } else {
                                                    echo '<span class="badge badge-light border">👥 All</span>';
                                                }
                                                ?>
                                            </td>
                                            <td class="small" style="vertical-align: middle !important;">
                                                <div><strong>From:</strong> <?php echo date('d M Y, h:i A', strtotime($r['start_datetime'])); ?></div>
                                                <div><strong>To:</strong> <?php echo date('d M Y, h:i A', strtotime($r['end_datetime'])); ?></div>
                                                <?php if ($window_active && $r['status'] === 'Active'): ?>
                                                    <span class="badge badge-success mt-1">Running</span>
                                                <?php elseif ($now > $end): ?>
                                                    <span class="badge badge-secondary mt-1">Expired</span>
                                                <?php elseif ($now < $start): ?>
                                                    <span class="badge badge-light mt-1">Upcoming</span>
                                                <?php endif; ?>
                                            </td>
                                            <td>Every <?php echo intval($r['repeat_hours']); ?>h</td>
                                            <td class="small">
                                                <?php echo $r['last_sent_at'] ? date('d M Y, h:i A', strtotime($r['last_sent_at'])) : '<span class="text-muted">Not sent yet</span>'; ?>
                                            </td>
                                            <td><?php echo intval($r['total_sent']); ?></td>
                                            <td>
                                                <?php if ($r['status'] === 'Active'): ?>
                                                    <span class="badge badge-success">Active</span>
                                                <?php else: ?>
                                                    <span class="badge badge-danger">Inactive</span>
                                                <?php endif; ?>
                                            </td>
                                            <td>
                                                <div class="camp-action-cell">
                                                    <a href="notification_campaign.php?id=<?php echo $r['id']; ?>" class="btn btn-primary btn-sm">Edit</a>
                                                    <a href="notification_campaign_list.php?send=<?php echo $r['id']; ?>"
                                                       class="btn btn-success btn-sm"
                                                       onclick="return confirm('Send this campaign notification to all users right now?');">Send Now</a>
                                                    <a href="notification_campaign_list.php?toggle=<?php echo $r['id']; ?>"
                                                       class="btn btn-<?php echo $r['status'] === 'Active' ? 'warning' : 'info'; ?> btn-sm"
                                                       onclick="return confirm('Toggle campaign status?');">
                                                        <?php echo $r['status'] === 'Active' ? 'Deactivate' : 'Activate'; ?>
                                                    </a>
                                                    <a href="notification_campaign_list.php?delete=<?php echo $r['id']; ?>"
                                                       class="btn btn-danger btn-sm"
                                                       onclick="return confirm('Delete this campaign permanently?');">Delete</a>
                                                </div>
                                            </td>
                                        </tr>
                                        <?php endwhile; else: ?>
                                        <tr>
                                            <td colspan="9" class="text-center text-muted py-4">
                                                No campaigns created yet. <a href="notification_campaign.php">Create one now</a>.
                                            </td>
                                        </tr>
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

    <?php include 'include/eatgft.php'; ?>

    <script>
    $(document).ready(function () {
        $('#campTable').DataTable({
            order: [[0, 'desc']],
            columnDefs: [{ orderable: false, targets: [9] }]
        });
    });
    </script>

</body>
</html>
