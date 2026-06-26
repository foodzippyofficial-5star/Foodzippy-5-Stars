# Razorpay Order Creation — Backend Integration Guide

## Problem

Razorpay offers (discounts) are **not being applied** on the checkout page because there is no `Order ID` linked to the payment.

From Razorpay transaction dashboard:
- `Order ID: --` ← empty, this is the root cause
- Offers require a Razorpay Order to be created server-side first

---

## What Needs to Be Done

Before the app opens the Razorpay payment screen, the backend must:
1. Create a Razorpay Order using Razorpay's REST API
2. Return the `order_id` to the app
3. App will pass `order_id` to the Razorpay SDK (already handled on app side)

---

## Step 1 — New API Endpoint to Create

Create a new PHP endpoint:

```
POST /eapi/create_razorpay_order.php
```

### Request (from app)

```json
{
  "amount": 414,
  "offer_id": "offer_T0dD6sfD8OBkYY"
}
```

| Field | Type | Description |
|-------|------|-------------|
| `amount` | float | Order total in rupees (not paise) |
| `offer_id` | string | Razorpay offer ID fetched from get_razorpay_offers.php |

### Response (to app)

**Success:**
```json
{
  "status": true,
  "order_id": "order_XXXXXXXXXXXXXX",
  "amount": 41400,
  "currency": "INR"
}
```

**Failure:**
```json
{
  "status": false,
  "message": "Failed to create order"
}
```

---

## Step 2 — PHP Implementation

```php
<?php
header('Content-Type: application/json');

// Your Razorpay credentials
define('RAZORPAY_KEY_ID',     'rzp_live_XXXXXXXXXX');   // Your live key ID
define('RAZORPAY_KEY_SECRET', 'XXXXXXXXXXXXXXXXXX');    // Your live secret key

$input = json_decode(file_get_contents('php://input'), true);

if (empty($input['amount'])) {
    echo json_encode(['status' => false, 'message' => 'Amount is required']);
    exit;
}

$amountInPaise = (int) round((float) $input['amount'] * 100); // Convert ₹ to paise
$offerId       = isset($input['offer_id']) ? trim($input['offer_id']) : '';

$orderData = [
    'amount'   => $amountInPaise,
    'currency' => 'INR',
    'receipt'  => 'order_' . time(),
];

if (!empty($offerId)) {
    $orderData['offer_id'] = $offerId;
}

// Call Razorpay Orders API
$ch = curl_init('https://api.razorpay.com/v1/orders');
curl_setopt_array($ch, [
    CURLOPT_RETURNTRANSFER => true,
    CURLOPT_POST           => true,
    CURLOPT_POSTFIELDS     => json_encode($orderData),
    CURLOPT_USERPWD        => RAZORPAY_KEY_ID . ':' . RAZORPAY_KEY_SECRET,
    CURLOPT_HTTPHEADER     => ['Content-Type: application/json'],
]);

$response   = curl_exec($ch);
$httpCode   = curl_getinfo($ch, CURLINFO_HTTP_CODE);
curl_close($ch);

$result = json_decode($response, true);

if ($httpCode === 200 && isset($result['id'])) {
    echo json_encode([
        'status'   => true,
        'order_id' => $result['id'],
        'amount'   => $result['amount'],
        'currency' => $result['currency'],
    ]);
} else {
    echo json_encode([
        'status'  => false,
        'message' => isset($result['error']['description']) ? $result['error']['description'] : 'Failed to create Razorpay order',
    ]);
}
?>
```

---

## Step 3 — Razorpay Credentials

Replace the placeholders in the PHP file:

| Key | Where to find |
|-----|--------------|
| `RAZORPAY_KEY_ID` | Razorpay Dashboard → Account & Settings → API Keys → Key ID |
| `RAZORPAY_KEY_SECRET` | Razorpay Dashboard → Account & Settings → API Keys → Key Secret |

> **Important:** Use **Live keys** for production, **Test keys** for testing.  
> Test keys start with `rzp_test_`, Live keys start with `rzp_live_`.

---

## Step 4 — File Placement

Place the file at:
```
/eapi/create_razorpay_order.php
```

Full URL will be:
```
https://zippy.truebasket.in/eapi/create_razorpay_order.php
```

---

## How the App Will Use This

Once this endpoint is live, the app will:

1. Call `POST /eapi/create_razorpay_order.php` with `amount` + `offer_id`
2. Get back `order_id`
3. Pass `order_id` to Razorpay SDK checkout → offer gets applied automatically

The Razorpay transaction on the dashboard will then show:
- `Order ID: order_XXXXXXXXXXXXXX` ✅
- Offer discount applied ✅

---

## Testing

Use Razorpay test credentials and create a test offer from:
> Razorpay Dashboard → **Switch to Test Mode** → Offers → Create New Offer

Test offer IDs only work with `rzp_test_` keys.  
Live offer IDs only work with `rzp_live_` keys.

---

## Summary Checklist

- [ ] Create `/eapi/create_razorpay_order.php`
- [ ] Add Razorpay Key ID and Secret Key
- [ ] Test with test keys + test offer first
- [ ] Switch to live keys for production
- [ ] Inform app developer once endpoint is live at the URL above
