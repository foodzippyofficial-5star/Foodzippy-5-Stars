# Razorpay Offer Integration Guide — Android App

## Overview

This guide explains how to integrate Razorpay offers (discounts) in the app checkout flow.

The backend now provides two APIs:
1. `GET /eapi/get_razorpay_offers.php` — fetch available offers
2. `POST /eapi/create_razorpay_order.php` — create Razorpay order with offer applied ← **NEW**

---

## Why This Is Needed

Razorpay offers only apply when a **Razorpay Order ID** is created server-side before opening the payment screen.
Without an Order ID, Razorpay ignores the offer and charges the full amount.

---

## Complete Flow

```
1. App loads checkout screen
         ↓
2. App calls GET /eapi/get_razorpay_offers.php
   → Shows offer list to user (e.g. "10% off, max ₹100 on Credit Card")
         ↓
3. User selects an offer (or skips)
         ↓
4. User taps "Pay Now"
         ↓
5. App calls POST /eapi/create_razorpay_order.php
   → Sends: amount + offer_id
   → Gets back: razorpay order_id
         ↓
6. App opens Razorpay SDK with order_id
   → Razorpay shows discounted price ✅
   → User pays
         ↓
7. Payment success → App gets razorpay_payment_id, razorpay_signature
         ↓
8. App calls POST /eapi/e_order_now.php
   → Sends: transaction_id, offer_id, final amounts
   → Order saved in our system ✅
```

---

## API 1 — Fetch Offers

### Endpoint
```
GET https://zippy.truebasket.in/eapi/get_razorpay_offers.php
```

### Headers
```
Content-Type: application/json
Accept: application/json
```

### Response
```json
{
    "status": true,
    "message": "Offers fetched successfully",
    "data": [
        {
            "id": 1,
            "title": "Razor Pay offer",
            "offer_id": "offer_T0dD6sfD80BkYY",
            "description": "Get exclusive discounts on your order when you pay using Razorpay.",
            "discount": 10,
            "max_discount": 100,
            "payment_method": "Credit Card"
        }
    ]
}
```

### Field Reference

| Field | Type | Description |
|---|---|---|
| `offer_id` | string | Pass this to Razorpay SDK and to our order API |
| `discount` | number | Discount percentage (e.g. `10` = 10%) |
| `max_discount` | number | Maximum discount in ₹ (e.g. `100` = max ₹100 off) |
| `payment_method` | string | Which payment method this offer applies on |

---

## API 2 — Create Razorpay Order ← NEW

### Endpoint
```
POST https://zippy.truebasket.in/eapi/create_razorpay_order.php
```

### Headers
```
Content-Type: application/json
Accept: application/json
```

### Request Body

**With offer:**
```json
{
    "amount": 414,
    "offer_id": "offer_T0dD6sfD80BkYY"
}
```

**Without offer (user skipped offer):**
```json
{
    "amount": 414
}
```

### Field Reference

| Field | Type | Required | Description |
|---|---|---|---|
| `amount` | float | ✅ Yes | Order total in rupees (not paise). Send `414` for ₹414 |
| `offer_id` | string | ❌ Optional | Razorpay offer ID selected by user |

### Success Response
```json
{
    "status": true,
    "order_id": "order_XXXXXXXXXXXXXX",
    "amount": 41400,
    
    "currency": "INR",
    "offer_id": "offer_T0dD6sfD80BkYY"
}
```

### Failure Response
```json
{
    "status": false,
    "message": "Failed to create Razorpay order"
}
```

> **Note:** `amount` in response is in **paise** (₹414 = 41400 paise). Pass this directly to Razorpay SDK.

---

## API 3 — Place Order (existing, updated)

After payment is successful, call the existing order API with the `offer_id` and `transaction_id`.

### Endpoint
```
POST https://zippy.truebasket.in/eapi/e_order_now.php
```

### Request Body (add these fields to your existing payload)
```json
{
    "uid": 432,
    "rest_id": 14,
    "offer_id": "offer_T0dD6sfD80BkYY",
    "transaction_id": "pay_XXXXXXXXXXXXXX",
    "p_method_id": 1,
    "atype": "Delivery",
    "product_subtotal": 414,
    "d_charge": 30,
    "tax": 0,
    "tip": 0,
    "rest_charge": 0,
    "cou_id": 0,
    "cou_amt": 0,
    "wall_amt": 0,
    "cashback_amount": 0,
    "full_address": "123 Main Street, Delhi",
    "lats": "28.6139",
    "longs": "77.2090",
    "ProductData": [
        {
            "pid": 1,
            "title": "Item Name",
            "cost": 414,
            "qty": 1,
            "addon": "",
            "type": 1
        }
    ]
}
```

---

## Android Java Integration

### Step 1 — Add Razorpay SDK to build.gradle

```gradle
implementation 'com.razorpay:checkout:1.6.40'
```

---

### Step 2 — Fetch Offers on Checkout Screen Load

```java
private void fetchRazorpayOffers() {
    String url = "https://zippy.truebasket.in/eapi/get_razorpay_offers.php";

    JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
        response -> {
            try {
                if (response.getBoolean("status")) {
                    JSONArray offers = response.getJSONArray("data");
                    if (offers.length() > 0) {
                        showOffersSection(offers);
                    } else {
                        hideOffersSection();
                    }
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        },
        error -> Log.e("OFFERS", "Error fetching offers: " + error.getMessage())
    );

    Volley.newRequestQueue(this).add(request);
}
```

---

### Step 3 — Show Offers to User

```java
private String selectedOfferId = "";   // store selected offer_id here
private double discountAmount  = 0;    // calculated discount

private void showOffersSection(JSONArray offers) throws JSONException {
    // Show offers card/section in your UI
    offersLayout.setVisibility(View.VISIBLE);

    for (int i = 0; i < offers.length(); i++) {
        JSONObject offer = offers.getJSONObject(i);

        String offerId      = offer.getString("offer_id");
        String title        = offer.getString("title");
        String description  = offer.getString("description");
        double discount     = offer.optDouble("discount", 0);
        double maxDiscount  = offer.optDouble("max_discount", 0);
        String payMethod    = offer.optString("payment_method", "");

        // Build display text
        String label = title + " — " + (int)discount + "% off"
            + (maxDiscount > 0 ? ", max ₹" + (int)maxDiscount : "")
            + (payMethod.isEmpty() ? "" : " on " + payMethod);

        // Add to your offers list/recycler
        // When user taps offer:
        //   selectedOfferId = offerId;
        //   calculateDiscount(discount, maxDiscount);
    }
}

private void calculateDiscount(double discountPct, double maxDiscount) {
    double orderTotal = getOrderTotal(); // your cart total
    discountAmount = orderTotal * (discountPct / 100);
    if (maxDiscount > 0 && discountAmount > maxDiscount) {
        discountAmount = maxDiscount;
    }
    // Update UI to show discounted total
    double finalAmount = orderTotal - discountAmount;
    tvFinalAmount.setText("₹" + finalAmount);
}
```

---

### Step 4 — Create Razorpay Order Before Payment

Call this when user taps **"Pay Now"**:

```java
private void createRazorpayOrder(double amount, String offerId) {
    String url = "https://zippy.truebasket.in/eapi/create_razorpay_order.php";

    JSONObject body = new JSONObject();
    try {
        body.put("amount", amount);
        if (!offerId.isEmpty()) {
            body.put("offer_id", offerId);
        }
    } catch (JSONException e) {
        e.printStackTrace();
        return;
    }

    showLoader(); // show loading spinner

    JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, url, body,
        response -> {
            hideLoader();
            try {
                if (response.getBoolean("status")) {
                    String razorpayOrderId = response.getString("order_id");
                    int    amountInPaise   = response.getInt("amount");
                    // Open Razorpay SDK with this order_id
                    openRazorpayCheckout(razorpayOrderId, amountInPaise);
                } else {
                    String msg = response.optString("message", "Failed to create order");
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                }
            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(this, "Something went wrong", Toast.LENGTH_SHORT).show();
            }
        },
        error -> {
            hideLoader();
            Toast.makeText(this, "Network error. Please try again.", Toast.LENGTH_SHORT).show();
            Log.e("RAZORPAY", "Order create error: " + error.getMessage());
        }
    );

    Volley.newRequestQueue(this).add(request);
}
```

---

### Step 5 — Open Razorpay SDK with Order ID

```java
private void openRazorpayCheckout(String razorpayOrderId, int amountInPaise) {
    Checkout checkout = new Checkout();
    checkout.setKeyID("rzp_live_XXXXXXXXXX"); // your Razorpay Key ID

    try {
        JSONObject options = new JSONObject();
        options.put("name",        "FoodZippy");
        options.put("description", "Order Payment");
        options.put("order_id",    razorpayOrderId); // ← CRITICAL: pass order_id here
        options.put("amount",      amountInPaise);   // in paise, from API response
        options.put("currency",    "INR");

        // Prefill user details
        JSONObject prefill = new JSONObject();
        prefill.put("email", userEmail);
        prefill.put("contact", userPhone);
        options.put("prefill", prefill);

        checkout.open(this, options);

    } catch (JSONException e) {
        e.printStackTrace();
    }
}
```

---

### Step 6 — Handle Payment Success

```java
@Override
public void onPaymentSuccess(String razorpayPaymentId, PaymentData paymentData) {
    String paymentId  = razorpayPaymentId;
    String orderId    = paymentData.getOrderId();    // "order_XXXXXXX"
    String signature  = paymentData.getSignature();

    // Now place the order in our system
    placeOrder(paymentId, orderId);
}

@Override
public void onPaymentError(int errorCode, String errorDescription, PaymentData paymentData) {
    Toast.makeText(this, "Payment failed: " + errorDescription, Toast.LENGTH_LONG).show();
}

private void placeOrder(String transactionId, String razorpayOrderId) {
    String url = "https://zippy.truebasket.in/eapi/e_order_now.php";

    JSONObject body = new JSONObject();
    try {
        body.put("uid",              userId);
        body.put("rest_id",          restaurantId);
        body.put("transaction_id",   transactionId);
        body.put("offer_id",         selectedOfferId);  // the offer user selected
        body.put("p_method_id",      1);
        body.put("atype",            "Delivery");
        body.put("product_subtotal", cartTotal);
        body.put("d_charge",         deliveryCharge);
        body.put("tax",              0);
        body.put("tip",              0);
        body.put("rest_charge",      0);
        body.put("cou_id",           0);
        body.put("cou_amt",          discountAmount); // offer discount amount
        body.put("wall_amt",         0);
        body.put("cashback_amount",  0);
        body.put("full_address",     deliveryAddress);
        body.put("lats",             deliveryLat);
        body.put("longs",            deliveryLng);
        body.put("ProductData",      productDataArray);
    } catch (JSONException e) {
        e.printStackTrace();
    }

    // Send to server using Volley as usual
    // On success → navigate to Order Success screen
}
```

---

## Checkout Screen Button Logic

```java
btnPayNow.setOnClickListener(v -> {
    double totalAmount = getOrderTotal();

    if (!selectedOfferId.isEmpty()) {
        // User selected an offer → create Razorpay order with offer
        createRazorpayOrder(totalAmount, selectedOfferId);
    } else {
        // No offer selected → still create order (required for Order ID)
        createRazorpayOrder(totalAmount, "");
    }
});
```

> **Important:** Always call `create_razorpay_order.php` before opening Razorpay SDK —
> even when no offer is selected — so that the Razorpay dashboard shows a proper Order ID.

---

## Postman Testing

### Test API 2 — Create Razorpay Order

```
POST https://zippy.truebasket.in/eapi/create_razorpay_order.php
Content-Type: application/json

{
    "amount": 414,
    "offer_id": "offer_T0dD6sfD80BkYY"
}
```

Expected response:
```json
{
    "status": true,
    "order_id": "order_XXXXXXXXXXXXXX",
    "amount": 41400,
    "currency": "INR",
    "offer_id": "offer_T0dD6sfD80BkYY"
}
```

---

## Summary Checklist for Developer

- [ ] Call `GET /eapi/get_razorpay_offers.php` when checkout screen loads
- [ ] Display offer list to user with title, discount %, max discount, payment method
- [ ] Store `offer_id` when user selects an offer
- [ ] On "Pay Now" tap → call `POST /eapi/create_razorpay_order.php` with amount + offer_id
- [ ] Use returned `order_id` and `amount` to open Razorpay SDK
- [ ] After payment success → call `POST /eapi/e_order_now.php` with transaction_id + offer_id
- [ ] If user skips offer → still call `create_razorpay_order.php` without offer_id

---

## API Endpoints Summary

| # | Method | URL | Purpose |
|---|---|---|---|
| 1 | GET | `/eapi/get_razorpay_offers.php` | Fetch available offers |
| 2 | POST | `/eapi/create_razorpay_order.php` | Create Razorpay order (NEW) |
| 3 | POST | `/eapi/e_order_now.php` | Place order in our system |
