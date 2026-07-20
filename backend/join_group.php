<?php
require 'include/restconfig.php';
$token = isset($_GET['token']) ? $mysqli->real_escape_string(trim($_GET['token'])) : '';

$group = null;
$rest  = null;
$error = '';

if (!empty($token)) {
    $group = $mysqli->query("
        SELECT g.*, r.title AS rest_name, r.rimg AS rest_img, r.full_address AS rest_address
        FROM tbl_group_order g
        LEFT JOIN rest_details r ON r.id = g.rest_id
        WHERE g.token='{$token}'
        LIMIT 1
    ")->fetch_assoc();

    if (!$group) {
        $error = 'Group order not found.';
    } elseif ($group['status'] === 'completed') {
        $error = 'This group order has already been placed.';
    } elseif ($group['status'] === 'cancelled') {
        $error = 'This group order was cancelled.';
    } elseif (strtotime($group['expires_at']) < time()) {
        $error = 'This group order link has expired.';
    }
} else {
    $error = 'Invalid group link.';
}

$member_count = 0;
if ($group && !$error) {
    $member_count = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_group_member WHERE group_token='{$token}'")->fetch_assoc()['cnt'];
}

$app_name    = $set['app_name'] ?? 'FoodZippy';
$app_logo    = $set['logo']     ?? '';
$deep_link   = 'foodzippy://join_group?token=' . urlencode($token);
$play_store  = $set['android_app'] ?? '#';
?>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Join Group Order – <?php echo htmlspecialchars($app_name); ?></title>
<style>
  * { margin:0; padding:0; box-sizing:border-box; }
  body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; background:#f5f5f5; min-height:100vh; display:flex; align-items:center; justify-content:center; }
  .card { background:#fff; border-radius:20px; padding:36px 28px; max-width:420px; width:90%; text-align:center; box-shadow:0 8px 32px rgba(0,0,0,0.12); }
  .logo { width:72px; height:72px; border-radius:16px; margin:0 auto 16px; display:block; object-fit:cover; }
  .app-name { font-size:13px; color:#888; margin-bottom:20px; letter-spacing:0.5px; text-transform:uppercase; }
  .rest-img { width:90px; height:90px; border-radius:50%; object-fit:cover; border:3px solid #eee; margin:0 auto 12px; display:block; }
  .rest-name { font-size:22px; font-weight:700; color:#1a1a1a; margin-bottom:6px; }
  .badge { display:inline-block; background:#fff3e0; color:#e65100; font-size:12px; font-weight:600; padding:4px 12px; border-radius:20px; margin-bottom:20px; }
  .info { font-size:15px; color:#555; margin-bottom:28px; line-height:1.5; }
  .info strong { color:#1a1a1a; }
  .btn-join { display:block; background:#ff5722; color:#fff; font-size:17px; font-weight:700; padding:16px; border-radius:14px; text-decoration:none; margin-bottom:12px; transition:opacity 0.2s; }
  .btn-join:hover { opacity:0.9; }
  .btn-store { display:block; background:#f0f0f0; color:#333; font-size:14px; font-weight:600; padding:13px; border-radius:14px; text-decoration:none; }
  .error-icon { font-size:56px; margin-bottom:16px; }
  .error-msg { font-size:18px; font-weight:600; color:#c62828; margin-bottom:8px; }
  .error-sub { font-size:14px; color:#888; }
  .members-row { display:flex; align-items:center; justify-content:center; gap:6px; margin-bottom:24px; color:#666; font-size:14px; }
  .dot { width:8px; height:8px; background:#4caf50; border-radius:50%; display:inline-block; }
</style>
</head>
<body>
<div class="card">
  <?php if ($app_logo): ?>
  <img src="<?php echo htmlspecialchars($app_logo); ?>" class="logo" alt="<?php echo htmlspecialchars($app_name); ?>">
  <?php endif; ?>
  <div class="app-name"><?php echo htmlspecialchars($app_name); ?></div>

  <?php if ($error): ?>
    <div class="error-icon">&#128683;</div>
    <div class="error-msg"><?php echo htmlspecialchars($error); ?></div>
    <div class="error-sub">Please ask the host to share a new link.</div>
  <?php else: ?>
    <?php if ($group['rest_img']): ?>
    <img src="<?php echo htmlspecialchars($group['rest_img']); ?>" class="rest-img" alt="Restaurant">
    <?php endif; ?>
    <div class="rest-name"><?php echo htmlspecialchars($group['rest_name']); ?></div>
    <div class="badge">&#127775; Group Order</div>
    <div class="members-row">
      <span class="dot"></span>
      <strong><?php echo $member_count; ?></strong> member<?php echo $member_count != 1 ? 's' : ''; ?> already joined
    </div>
    <div class="info">You've been invited to join a group order!<br>Team up and add your items to a shared cart.</div>

    <a href="<?php echo htmlspecialchars($deep_link); ?>" class="btn-join">Open in <?php echo htmlspecialchars($app_name); ?> App</a>
    <a href="<?php echo htmlspecialchars($play_store); ?>" class="btn-store">&#8595; Download the App</a>
  <?php endif; ?>
</div>
</body>
</html>
