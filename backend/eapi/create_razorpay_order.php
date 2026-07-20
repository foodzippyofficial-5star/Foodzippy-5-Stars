<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

ini_set('display_errors', 0);

$data = json_decode(file_get_contents('php://input'), true);

// ── Validate input ────────────────────────────────────────────────────────
if (empty($data['amount'])) {
    echo json_encode(['status' => false, 'message' => 'Amount is required']);
    exit;
}

$amountInRupees = floatval($data['amount']);
$offerId        = isset($data['offer_id']) ? trim($data['offer_id']) : '';

if ($amountInRupees <= 0) {
    echo json_encode(['status' => false, 'message' => 'Invalid amount']);
    exit;
}

// ── Fetch Razorpay credentials from DB (same as e_sbi_add_money.php) ─────
$razorpay_gateway = $mysqli->query(
    "SELECT attributes FROM tbl_payment_list WHERE title='Razorpay' AND status=1 LIMIT 1"
);

if (!$razorpay_gateway || $razorpay_gateway->num_rows == 0) {
    echo json_encode(['status' => false, 'message' => 'Razorpay payment gateway not configured']);
    exit;
}

$attributes = $razorpay_gateway->fetch_assoc()['attributes'];
preg_match('/RaZorpay_key=([^,]+),RaZorpay_secret=(.+)/', $attributes, $matches);

if (count($matches) < 3) {
    echo json_encode(['status' => false, 'message' => 'Razorpay keys not configured properly']);
    exit;
}

$keyId     = trim($matches[1]);
$keySecret = trim($matches[2]);

// ── Build Razorpay order payload ──────────────────────────────────────────
$amountInPaise = (int) round($amountInRupees * 100);

$orderPayload = [
    'amount'   => $amountInPaise,
    'currency' => 'INR',
    'receipt'  => 'rcpt_' . time(),
];

if (!empty($offerId)) {
    $orderPayload['offer_id'] = $offerId;
}

// ── Call Razorpay Orders API ──────────────────────────────────────────────
$ch = curl_init('https://api.razorpay.com/v1/orders');
curl_setopt_array($ch, [
    CURLOPT_RETURNTRANSFER => true,
    CURLOPT_POST           => true,
    CURLOPT_POSTFIELDS     => json_encode($orderPayload),
    CURLOPT_USERPWD        => $keyId . ':' . $keySecret,
    CURLOPT_HTTPHEADER     => ['Content-Type: application/json'],
    CURLOPT_SSL_VERIFYPEER => false,
    CURLOPT_TIMEOUT        => 30,
]);

$response = curl_exec($ch);
$httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
$curlErr  = curl_error($ch);
curl_close($ch);

if ($curlErr) {
    echo json_encode(['status' => false, 'message' => 'Network error: ' . $curlErr]);
    exit;
}

$result = json_decode($response, true);

// ── Return response to app ────────────────────────────────────────────────
if ($httpCode === 200 && isset($result['id'])) {
    echo json_encode([
        'status'    => true,
        'order_id'  => $result['id'],
        'amount'    => $result['amount'],
        'currency'  => $result['currency'],
        'offer_id'  => $offerId,
    ]);
} else {
    $errorMsg = isset($result['error']['description'])
        ? $result['error']['description']
        : 'Failed to create Razorpay order';

    echo json_encode([
        'status'  => false,
        'message' => $errorMsg,
    ]);
}
