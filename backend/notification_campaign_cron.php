<?php
/**
 * Notification Campaign Cron Processor
 *
 * Run this file via server cron every 30 minutes (or every hour):
 *   php /path/to/web.foodzippy.co/notification_campaign_cron.php
 *
 * Or trigger via URL (protect with a secret token in production):
 *   https://yourdomain.com/notification_campaign_cron.php?token=YOUR_SECRET
 *
 * The script checks all active campaigns, determines which ones are due
 * to fire based on repeat_hours, sends FCM push notifications, and
 * updates last_sent_at + total_sent.
 */

// ── Cron secret (set a strong token in production, leave blank to disable) ──
define('CRON_TOKEN', '');

if (php_sapi_name() !== 'cli') {
    // Running via HTTP — validate token if one is configured
    if (!empty(CRON_TOKEN)) {
        if (!isset($_GET['token']) || $_GET['token'] !== CRON_TOKEN) {
            http_response_code(403);
            exit('Forbidden');
        }
    }
}

// ── Bootstrap: DB + Firebase ─────────────────────────────────────────────────
require __DIR__ . '/include/restconfig.php';   // sets up $mysqli + $set
require_once __DIR__ . '/vendor/autoload.php';
require_once __DIR__ . '/include/firebase.php';

// ── FCM table map: user_type => [table, fcm_token_column] ────────────────────
// Adjust table/column names here if your schema differs.
$fcm_sources = [
    'Customer'    => ['table' => 'tbl_user',        'column' => 'fcm_token'],
    'Restaurant'  => ['table' => 'rest_details',  'column' => 'fcm_token'],
    'Deliveryboy' => ['table' => 'tbl_rider',        'column' => 'fcm_token'],
];

$now_ts  = time();
$now_sql = date('Y-m-d H:i:s', $now_ts);

// ── Fetch campaigns that are active and within their schedule window ──────────
$campaigns = $mysqli->query("
    SELECT * FROM notification_campaigns
    WHERE status = 'Active'
      AND start_datetime <= '$now_sql'
      AND end_datetime   >= '$now_sql'
");

if (!$campaigns || $campaigns->num_rows === 0) {
    echo "[{$now_sql}] No active campaigns due.\n";
    exit;
}

// ── Get one access token for all sends this run ───────────────────────────────
$projectId   = 'foodzippy-java-2025';
$fcm_api_url = "https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send";

try {
    $accessToken = getAccessToken();
    if (empty($accessToken)) throw new Exception('Empty access token');
} catch (Exception $e) {
    echo "[{$now_sql}] Firebase auth error: " . $e->getMessage() . "\n";
    exit;
}

// ── Process each campaign ─────────────────────────────────────────────────────
while ($campaign = $campaigns->fetch_assoc()) {
    $cid           = intval($campaign['id']);
    $repeat_secs   = intval($campaign['repeat_hours']) * 3600;
    $last_sent_ts  = $campaign['last_sent_at'] ? strtotime($campaign['last_sent_at']) : 0;

    // Skip if not enough time has passed since last send
    if ($last_sent_ts > 0 && ($now_ts - $last_sent_ts) < $repeat_secs) {
        $next_due = date('Y-m-d H:i:s', $last_sent_ts + $repeat_secs);
        echo "[{$now_sql}] Campaign #{$cid} '{$campaign['campaign_name']}' — skipped, next due at {$next_due}\n";
        continue;
    }

    $user_type     = $campaign['user_type'];
    $ntitle        = $campaign['ntitle'];
    $nmessage      = $campaign['nmessage'];
    $nimage_url    = $campaign['nimage_url'];
    $audience_type = $campaign['audience_type'] ?? 'all';

    if (!isset($fcm_sources[$user_type])) {
        echo "[{$now_sql}] Campaign #{$cid} — unknown user_type '{$user_type}', skipping.\n";
        continue;
    }

    $src    = $fcm_sources[$user_type];
    $table  = $src['table'];
    $column = $src['column'];

    // Build token query with audience segmentation (cashback filtering = Customers only)
    if ($table === 'tbl_user' && $audience_type === 'cashback_users') {
        $token_sql = "SELECT u.`{$column}` FROM `tbl_user` u
            WHERE u.`{$column}` IS NOT NULL AND u.`{$column}` != ''
              AND EXISTS (
                  SELECT 1 FROM `wallet_report` wr
                  WHERE wr.uid = u.id
                    AND wr.status = 'Credit'
                    AND (wr.message LIKE '%Cashback%' OR wr.message LIKE '%cashback%')
              )";
        echo "[{$now_sql}] Campaign #{$cid} — audience: cashback_users\n";
    } elseif ($table === 'tbl_user' && $audience_type === 'non_cashback_users') {
        $token_sql = "SELECT u.`{$column}` FROM `tbl_user` u
            WHERE u.`{$column}` IS NOT NULL AND u.`{$column}` != ''
              AND NOT EXISTS (
                  SELECT 1 FROM `wallet_report` wr
                  WHERE wr.uid = u.id
                    AND wr.status = 'Credit'
                    AND (wr.message LIKE '%Cashback%' OR wr.message LIKE '%cashback%')
              )";
        echo "[{$now_sql}] Campaign #{$cid} — audience: non_cashback_users\n";
    } else {
        $token_sql = "SELECT `{$column}` FROM `{$table}` WHERE `{$column}` IS NOT NULL AND `{$column}` != ''";
        echo "[{$now_sql}] Campaign #{$cid} — audience: all\n";
    }

    $tokens_q = $mysqli->query($token_sql);

    if (!$tokens_q) {
        echo "[{$now_sql}] Campaign #{$cid} — DB error fetching tokens: " . $mysqli->error . "\n";
        continue;
    }

    $sent_count = 0;
    $fail_count = 0;

    while ($trow = $tokens_q->fetch_assoc()) {
        $token = trim($trow[$column]);
        if (empty($token)) continue;

        $notification_block = [
            "title" => $ntitle,
            "body"  => $nmessage,
        ];
        if (!empty($nimage_url)) {
            $notification_block['image'] = $nimage_url;
        }

        $payload = json_encode([
            "message" => [
                "token"        => $token,
                "notification" => $notification_block,
                "android"      => ["priority" => "HIGH"],
                "apns"         => ["headers"  => ["apns-priority" => "10"]],
            ]
        ]);

        $ch = curl_init();
        curl_setopt($ch, CURLOPT_URL, $fcm_api_url);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_HTTPHEADER, [
            "Authorization: Bearer " . $accessToken,
            "Content-Type: application/json",
        ]);
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
        curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
        $resp = curl_exec($ch);
        curl_close($ch);

        $resp_data = json_decode($resp, true);
        if (isset($resp_data['name'])) {
            $sent_count++;
        } else {
            $fail_count++;
        }
    }

    // Update campaign stats
    $mysqli->query("
        UPDATE notification_campaigns
        SET last_sent_at = '$now_sql',
            total_sent   = total_sent + $sent_count
        WHERE id = $cid
    ");

    echo "[{$now_sql}] Campaign #{$cid} '{$campaign['campaign_name']}' — sent: {$sent_count}, failed: {$fail_count}\n";
}

echo "[{$now_sql}] Cron run complete.\n";
