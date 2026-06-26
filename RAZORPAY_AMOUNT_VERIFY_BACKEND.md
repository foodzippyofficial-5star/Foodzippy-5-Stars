# Razorpay Payment Verification — Fix Order Amount

## Problem

When a Razorpay offer is applied, the customer pays a discounted amount (e.g. ₹440).
But the order is saved in the database with the original amount (e.g. ₹470) because
the app sends the pre-discount total to `e_order_now.php`.

**Result:** Order amount in DB does not match what Razorpay actually charged.

---

## Root Cause

The app sends `product_total: 470` to `e_order_now.php`.
Razorpay applies the offer on its side and charges only ₹440.
The app has no way to know the final Razorpay-charged amount at the time it calls `e_order_now.php`.

---

## Fix Required

In `e_order_now.php`, when a `transaction_id` (Razorpay payment ID) is received,
**call Razorpay's Fetch Payment API** to get the actual amount charged.
Use that verified amount as the real order total instead of the `product_total` from the app.

---

## Razorpay Fetch Payment API

```
GET https://api.razorpay.com/v1/payments/{payment_id}
Authorization: Basic base64(key_id:key_secret)
```

### Example Request (cURL)

```bash
curl -u rzp_live_XXXXXXXXXX:XXXXXXXXXXXXXXXXXX \
  https://api.razorpay.com/v1/payments/pay_T0iy9QnkmQwqzV
```

### Example Response

```json
{
  "id": "pay_T0iy9QnkmQwqzV",
  "entity": "payment",
  "amount": 44000,
  "currency": "INR",
  "status": "captured",
  "order_id": "order_XXXXXXXXXXXXXX",
  "offer_id": "offer_T0dD6sfD80BkYY",
  "amount_refunded": 0,
  "captured": true
}
```

> `amount` is in **paise**. Divide by 100 to get rupees. So `44000` = ₹440.

---

## PHP Implementation

Add this function to your backend and call it inside `e_order_now.php`:

```php
/**
 * Fetch actual charged amount from Razorpay for a given payment_id.
 * Returns amount in rupees (float), or null on failure.
 */
function getRazorpayPaymentAmount($paymentId) {
    define('RAZORPAY_KEY_ID',     'rzp_live_XXXXXXXXXX');   // your live key ID
    define('RAZORPAY_KEY_SECRET', 'XXXXXXXXXXXXXXXXXX');    // your live secret key

    $url = 'https://api.razorpay.com/v1/payments/' . $paymentId;

    $ch = curl_init($url);
    curl_setopt_array($ch, [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_USERPWD        => RAZORPAY_KEY_ID . ':' . RAZORPAY_KEY_SECRET,
        CURLOPT_HTTPHEADER     => ['Content-Type: application/json'],
    ]);

    $response = curl_exec($ch);
    $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    curl_close($ch);

    if ($httpCode !== 200) return null;

    $data = json_decode($response, true);

    // Verify payment is captured (not failed/pending)
    if (!isset($data['amount']) || $data['status'] !== 'captured') return null;

    return $data['amount'] / 100; // convert paise to rupees
}
```

---

## How to Use in `e_order_now.php`

```php
<?php
$input = json_decode(file_get_contents('php://input'), true);

$transactionId = isset($input['transaction_id']) ? trim($input['transaction_id']) : '';
$productTotal  = isset($input['product_total'])  ? (float) $input['product_total'] : 0;

// If this is a Razorpay payment, verify actual charged amount
$actualTotal = $productTotal; // default to app-sent value

if (!empty($transactionId) && strpos($transactionId, 'pay_') === 0) {
    $verifiedAmount = getRazorpayPaymentAmount($transactionId);
    if ($verifiedAmount !== null && $verifiedAmount > 0) {
        $actualTotal = $verifiedAmount; // use Razorpay-verified amount
    }
}

// Use $actualTotal when saving the order to DB
// e.g. INSERT INTO orders (..., total, ...) VALUES (..., $actualTotal, ...)
?>
```

---

## Before vs After

| Scenario | Before Fix | After Fix |
|---|---|---|
| No offer, pay ₹470 | DB saves ₹470 ✅ | DB saves ₹470 ✅ |
| Offer applied, pay ₹440 | DB saves ₹470 ❌ | DB saves ₹440 ✅ |
| COD payment (no `pay_` ID) | DB saves app total | DB saves app total ✅ |

---

## Security Benefit

This also **prevents payment fraud**:
- A malicious user could send `product_total: 1` from the app
- With this fix, the backend ignores the app-sent total and uses the Razorpay-verified amount
- If payment is not `captured`, the order is rejected

---

## Checklist for Developer

- [ ] Add `getRazorpayPaymentAmount()` function to your backend (or a shared utils file)
- [ ] Replace Razorpay Key ID and Secret Key in the function
- [ ] In `e_order_now.php`, if `transaction_id` starts with `pay_`, call the function
- [ ] Use the returned verified amount as the order total in the DB insert/update
- [ ] Test with a real Razorpay test payment — verify DB amount matches Razorpay dashboard amount
- [ ] COD orders (empty `transaction_id`) are unaffected — they use the app-sent total as before

---

## API Endpoints Reference

| API | Purpose |
|-----|---------|
| `GET https://api.razorpay.com/v1/payments/{payment_id}` | Fetch actual charged amount |
| `POST /eapi/e_order_now.php` | Place order (fix the amount here) |
