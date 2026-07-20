<?php
/**
 * Corporate Cashback - Send OTP API
 * Generates and sends 6-digit OTP to user email
 * 
 * Request: POST
 * {
 *   "email": "user@example.com"
 * }
 * 
 * Response: 
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "ResponseMsg": "OTP sent successfully to your email!"
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/Resteggy.php';
require dirname(dirname(__FILE__)) . '/include/otp_mailer.php';
require dirname(dirname(__FILE__)) . '/include/rabbitmq_config.php';

header('Content-type: application/json');
ini_set('display_errors', 0);

$data = json_decode(file_get_contents('php://input'), true);

function mask_email($email)
{
    $atPos = strpos($email, '@');
    if ($atPos === false || $atPos < 2) {
        return $email;
    }

    return substr($email, 0, 3) . '***' . substr($email, $atPos - 1);
}

// Validate input
if (empty($data['email'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Email is required!"
    ]);
    exit;
}

$email = strip_tags(mysqli_real_escape_string($mysqli, trim($data['email'])));

// Validate email format
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Invalid email format!"
    ]);
    exit;
}

// Respect admin setting: do not allow OTP flow when corporate cashback is inactive.
$corporate_setting_q = $mysqli->query("SELECT is_active FROM tbl_corporate_cashback_settings LIMIT 1");
if (!$corporate_setting_q || $corporate_setting_q->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Corporate cashback is currently unavailable!"
    ]);
    exit;
}

$corporate_setting = $corporate_setting_q->fetch_assoc();
if (intval($corporate_setting['is_active']) !== 1) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Corporate cashback is currently inactive!"
    ]);
    exit;
}

// Check if email already verified
$check_verified = $mysqli->query("SELECT * FROM tbl_corporate_cashback_otp WHERE email='" . $email . "' AND is_verified=1");

if ($check_verified && $check_verified->num_rows > 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "This email has already been verified for corporate cashback!"
    ]);
    exit;
}

// Generate 6-digit OTP
$otp = str_pad(rand(0, 999999), 6, '0', STR_PAD_LEFT);

// Set OTP expiry to 5 minutes from now
$created_at = date("Y-m-d H:i:s");
$expires_at = date("Y-m-d H:i:s", strtotime("+5 minutes"));

// Check if email already has pending OTP
$check_existing = $mysqli->query("SELECT id FROM tbl_corporate_cashback_otp WHERE email='" . $email . "' AND is_verified=0");

if ($check_existing && $check_existing->num_rows > 0) {
    // Update existing OTP record
    $existing = $check_existing->fetch_assoc();
    $sql = "UPDATE tbl_corporate_cashback_otp SET otp='" . $otp . "', attempts=0, created_at='" . $created_at . "', expires_at='" . $expires_at . "' WHERE id=" . $existing['id'];
} else {
    // Insert new OTP record
    $sql = "INSERT INTO tbl_corporate_cashback_otp (email, otp, created_at, expires_at) VALUES ('" . $email . "', '" . $otp . "', '" . $created_at . "', '" . $expires_at . "')";
}

$result = $mysqli->query($sql);

if (!$result) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database error: " . $mysqli->error
    ]);
    exit;
}

$response = [
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "OTP sent successfully to your email!",
    "email_masked" => mask_email($email)
];

echo json_encode($response);

// Send OTP via email (transactional, minimal template for better inbox placement)
$email_subject = "Your FoodZippy verification code";
$email_body = "
<!DOCTYPE html>
<html>
<head>
    <meta charset='UTF-8'>
</head>
<body style='font-family:Arial,sans-serif;color:#222;background:#fff;'>
    <div style='max-width:560px;margin:16px auto;padding:16px;border:1px solid #ddd;'>
        <h2 style='margin:0 0 12px 0;'>FoodZippy Verification Code</h2>
        <p style='margin:0 0 12px 0;'>Use this one-time password to verify your Corporate Cashback request:</p>
        <p style='font-size:28px;letter-spacing:4px;font-weight:bold;margin:8px 0 12px 0;'>" . $otp . "</p>
        <p style='margin:0 0 8px 0;'>This OTP expires in 5 minutes.</p>
        <p style='margin:0 0 8px 0;'>Do not share this OTP with anyone.</p>
        <hr style='border:none;border-top:1px solid #eee;margin:14px 0;'>
        <p style='font-size:12px;color:#555;margin:0;'>If you did not request this, you can ignore this email.</p>
    </div>
</body>
</html>
";

$text_body = "FoodZippy Corporate Cashback OTP\n\n" .
             "Your OTP is: " . $otp . "\n" .
             "This OTP expires in 5 minutes.\n\n" .
             "Do not share this OTP with anyone.";

// Queue the actual SMTP send — workers/otp_email_worker.php performs it.
// Falls back to sending inline if RabbitMQ is unreachable (never lose the OTP email).
$queued = rabbitmq_publish('foodzippy.otp.email', [
    'to_email'  => $email,
    'subject'   => $email_subject,
    'html_body' => $email_body,
    'text_body' => $text_body,
]);

if (!$queued) {
    $mail_result = send_otp_email_smtp($set, $email, $email_subject, $email_body, $text_body);
    if (empty($mail_result['success'])) {
        error_log("Corporate Cashback OTP SMTP failed for: " . $email . " | Error: " . $mail_result['error']);
    }
}
?>
