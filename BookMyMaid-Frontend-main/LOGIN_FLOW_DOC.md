# Pronto Login Flow Documentation

Base URL: `http://apipronto.lioraparis.me`

OTP is always `123456` (static, no real SMS sent)

---

## USER LOGIN FLOW

### Case 1 — New User

```
Step 1 → POST /api/auth/send-otp
Step 2 → POST /api/auth/verify-otp   → returns needs_name: true
Step 3 → POST /api/auth/set-name     → returns token ✅ Login complete
```

### Case 2 — Existing User

```
Step 1 → POST /api/auth/send-otp
Step 2 → POST /api/auth/verify-otp   → returns token ✅ Login complete
```

---

### Step 1 — Send OTP

**POST** `/api/auth/send-otp`

Request:
```json
{ "phone": "9876543210" }
```

Response:
```json
{
  "success": true,
  "message": "OTP sent successfully",
  "data": { "phone": "9876543210", "expires_in": 1200 }
}
```

---

### Step 2 — Verify OTP

**POST** `/api/auth/verify-otp`

Request:
```json
{ "phone": "9876543210", "otp": "123456" }
```

Response (New User — no name yet):
```json
{
  "success": true,
  "message": "OTP verified",
  "data": {
    "is_new_user": true,
    "needs_name": true,
    "phone": "9876543210"
  }
}
```
→ Flutter shows **Enter Name** screen

Response (Existing User):
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "is_new_user": false,
    "needs_name": false,
    "user": { "id": 1, "name": "John", "phone": "9876543210" },
    "token": "pronto_xxxxxx",
    "token_type": "Bearer",
    "status": "user"
  }
}
```
→ Flutter goes to **Home Screen**

---

### Step 3 — Set Name (new users only)

**POST** `/api/auth/set-name`

Request:
```json
{ "phone": "9876543210", "name": "John" }
```

Response:
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "user": { "id": 1, "name": "John", "phone": "9876543210" },
    "token": "pronto_xxxxxx",
    "token_type": "Bearer",
    "status": "user"
  }
}
```
→ Flutter goes to **Home Screen**

---

## PARTNER LOGIN FLOW

### Case 1 — New Partner

```
Step 1 → POST /api/partner/auth/send-otp
Step 2 → POST /api/partner/auth/verify-otp   → returns needs_name: true
Step 3 → POST /api/partner/auth/set-name     → returns token + onboarding_step
Step 4 → Upload documents (professional details, ID proof, other proof)
Step 5 → POST /api/partner/submit-profile    → onboarding complete ✅ Login complete
```

### Case 2 — Existing Partner (incomplete documents)

```
Step 1 → POST /api/partner/auth/send-otp
Step 2 → POST /api/partner/auth/verify-otp
         → returns token + onboarding_complete: false + onboarding_step
Step 3 → Flutter redirects to the pending document screen
Step 4 → Complete remaining documents → Login complete ✅
```

### Case 3 — Existing Partner (all documents complete)

```
Step 1 → POST /api/partner/auth/send-otp
Step 2 → POST /api/partner/auth/verify-otp   → returns token + onboarding_complete: true ✅
```

---

### Step 1 — Send OTP

**POST** `/api/partner/auth/send-otp`

Request:
```json
{ "phone": "9876543210" }
```

Response:
```json
{
  "success": true,
  "message": "OTP sent successfully",
  "data": { "phone": "9876543210" }
}
```

---

### Step 2 — Verify OTP

**POST** `/api/partner/auth/verify-otp`

Request:
```json
{ "phone": "9876543210", "otp": "123456" }
```

Response (New Partner — no name):
```json
{
  "success": true,
  "message": "OTP verified",
  "data": {
    "is_new_partner": true,
    "needs_name": true,
    "phone": "9876543210"
  }
}
```
→ Flutter shows **Enter Name** screen

Response (Existing Partner — incomplete documents):
```json
{
  "success": true,
  "message": "OTP verified — complete your profile",
  "data": {
    "is_new_partner": false,
    "needs_name": false,
    "onboarding_complete": false,
    "onboarding_step": "id_proof",
    "partner": { "id": 1, "name": "Ravi", "phone": "9876543210" },
    "token": "partner_xxxxxx",
    "token_type": "Bearer",
    "status": "partner"
  }
}
```
→ Flutter redirects to the **pending step screen**

Response (Existing Partner — all documents complete):
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "is_new_partner": false,
    "needs_name": false,
    "onboarding_complete": true,
    "onboarding_step": null,
    "partner": { "id": 1, "name": "Ravi", "phone": "9876543210" },
    "token": "partner_xxxxxx",
    "token_type": "Bearer",
    "status": "partner"
  }
}
```
→ Flutter goes to **Partner Dashboard**

---

### Step 3 — Set Name (new partners only)

**POST** `/api/partner/auth/set-name`

Request:
```json
  { "phone": "9876543210", "name": "Ravi" }
```

Response:
```json
{
  "success": true,
  "message": "Name saved — please complete your profile",
  "data": {
    "onboarding_complete": false,
    "onboarding_step": "professional_details",
    "partner": { "id": 1, "name": "Ravi", "phone": "9876543210" },
    "token": "partner_xxxxxx",
    "token_type": "Bearer",
    "status": "partner"
  }
}
```
→ Flutter goes to **Documents Upload** screen

---

## ONBOARDING STEPS (Partner)

| `onboarding_step` value | What Flutter should show |
|---|---|
| `professional_details` | Professional details form |
| `id_proof` | ID proof upload screen |
| `other_proof` | Address proof upload screen |
| `submit_profile` | Submit profile screen |
| `null` | Partner Dashboard (complete) |

---

## AFTER LOGIN — Using the Token

Add this header to every protected API request:

```
Authorization: Bearer pronto_xxxxxx      ← for user
Authorization: Bearer partner_xxxxxx     ← for partner
```

---

## FILES CHANGED / UPLOADED TO CPANEL

| File | Change |
|---|---|
| `app/Http/Controllers/Auth/AuthController.php` | Updated (new flow + set-name) |
| `app/Http/Controllers/Partner/PartnerAuthController.php` | Updated (new flow + set-name) |
| `routes/api.php` | Added set-name routes for user and partner |
