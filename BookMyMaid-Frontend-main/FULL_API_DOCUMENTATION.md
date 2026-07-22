# Pronto – Full API Documentation

**Base URL:** `https://yourdomain.com/api`  
**Auth Header (User):** `Authorization: Bearer {token}`  
**Auth Header (Partner):** `Authorization: Bearer {partner_api_token}`  
**Content-Type:** `application/json`

---

## Table of Contents

1. [User Authentication](#1-user-authentication)
2. [User Profile](#2-user-profile)
3. [Addresses](#3-addresses)
4. [Members](#4-members)
5. [Member Addresses](#5-member-addresses)
6. [Services](#6-services)
7. [Cart](#7-cart)
8. [Booking Slots](#8-booking-slots)
9. [Bookings – Create](#9-bookings--create)
10. [Bookings – Manage](#10-bookings--manage)
11. [Booking Flow (User)](#11-booking-flow-user)
12. [Payments](#12-payments)
13. [Coupons](#13-coupons)
14. [Location](#14-location)
15. [Partner Authentication](#15-partner-authentication)
16. [Partner Profile](#16-partner-profile)
17. [Partner Professional Details](#17-partner-professional-details)
18. [Partner Dashboard](#18-partner-dashboard)
19. [Partner Booking Flow](#19-partner-booking-flow)

---

## 1. User Authentication

### 1.1 Send OTP
`POST /auth/login`  
**Auth:** Not required

**Request Body:**
```json
{
  "phone": "9876543210",
  "phone_code": "+91"
}
```
| Field | Type | Required | Description |
|---|---|---|---|
| phone | string | ✅ | 10-digit mobile number |
| phone_code | string | ❌ | Country code (default +91) |

**Response `200`:**
```json
{
  "success": true,
  "message": "OTP sent successfully",
  "data": {
    "phone": "9876543210",
    "expires_in": 600
  }
}
```

---

### 1.2 Verify OTP
`POST /auth/verify-otp`  
**Auth:** Not required

**Request Body:**
```json
{
  "phone": "9876543210",
  "otp": "123456"
}
```
| Field | Type | Required |
|---|---|---|
| phone | string | ✅ |
| otp | string (6 digits) | ✅ |

**Response `200`:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "user": {
      "id": 1,
      "name": "User",
      "phone": "9876543210",
      "email": null
    },
    "token": "abc123...",
    "token_type": "Bearer"
  }
}
```

---

### 1.3 Resend OTP
`POST /auth/resend-otp`  
**Auth:** Not required

**Request Body:**
```json
{
  "phone": "9876543210"
}
```

**Response `200`:**
```json
{
  "success": true,
  "message": "OTP sent successfully",
  "data": {
    "phone": "9876543210",
    "expires_in": 600
  }
}
```

---

### 1.4 Logout
`POST /auth/logout`  
**Auth:** Required (User)

**Request Body:** None

**Response `200`:**
```json
{
  "success": true,
  "message": "Logged out successfully"
}
```

---

## 2. User Profile

### 2.1 Get Profile
`GET /user/profile`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "name": "Rahul Sharma",
    "phone": "9876543210",
    "email": "rahul@email.com",
    "photo_url": "https://yourdomain.com/storage/profile_photos/1/photo.jpg",
    "created_at": "2026-01-01T10:00:00.000000Z",
    "updated_at": "2026-01-01T10:00:00.000000Z"
  }
}
```

---

### 2.2 Update Profile
`PUT /user/profile`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "name": "Rahul Sharma",
  "email": "rahul@email.com",
  "phone": "9876543210"
}
```
| Field | Type | Required |
|---|---|---|
| name | string | ❌ |
| email | email | ❌ |
| phone | string | ❌ |

**Response `200`:**
```json
{
  "success": true,
  "message": "Profile updated successfully",
  "data": {
    "id": 1,
    "name": "Rahul Sharma",
    "phone": "9876543210",
    "email": "rahul@email.com",
    "photo_url": null,
    "updated_at": "2026-03-31T10:00:00.000000Z"
  }
}
```

---

### 2.3 Upload Profile Photo
`POST /user/profile/photo`  
**Auth:** Required (User)  
**Content-Type:** `multipart/form-data`

**Request Body:**
| Field | Type | Required | Description |
|---|---|---|---|
| photo | file | ✅ | jpeg/png/jpg/gif/webp, max 5MB |

**Response `200`:**
```json
{
  "success": true,
  "message": "Profile photo uploaded successfully",
  "data": {
    "photo_url": "https://yourdomain.com/storage/profile_photos/1/photo.jpg",
    "photo_path": "profile_photos/1/photo.jpg"
  }
}
```

---

## 3. Addresses

### 3.1 List Addresses
`GET /user/addresses`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "user_id": 1,
      "label": "Home",
      "area": "Sector 21",
      "locality": "Dwarka",
      "city": "New Delhi",
      "state": "Delhi",
      "postal_code": "110075",
      "latitude": 28.5921,
      "longitude": 77.0460,
      "address": "Plot 15, Sector 21",
      "apartment": "Flat 3B",
      "floor": "3rd",
      "building_name": "Sunrise Apartments",
      "is_default": true
    }
  ]
}
```

---

### 3.2 Add Address
`POST /user/addresses`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "label": "Home",
  "area": "Sector 21",
  "locality": "Dwarka",
  "city": "New Delhi",
  "state": "Delhi",
  "postal_code": "110075",
  "latitude": 28.5921,
  "longitude": 77.0460,
  "address": "Plot 15, Sector 21",
  "apartment": "Flat 3B",
  "floor": "3rd",
  "building_name": "Sunrise Apartments",
  "is_default": true
}
```
| Field | Type | Required |
|---|---|---|
| label | string | ✅ |
| city | string | ✅ |
| state | string | ✅ |
| area | string | ❌ |
| locality | string | ❌ |
| postal_code | string | ❌ |
| latitude | numeric | ❌ |
| longitude | numeric | ❌ |
| address | string | ❌ |
| apartment | string | ❌ |
| floor | string | ❌ |
| building_name | string | ❌ |
| is_default | boolean | ❌ |

**Response `201`:**
```json
{
  "success": true,
  "message": "Address added successfully",
  "data": { ...address object }
}
```

---

### 3.3 Get Address
`GET /user/addresses/{address_id}`  
**Auth:** Required (User)

**Response `200`:** Single address object.

---

### 3.4 Update Address
`PUT /user/addresses/{address_id}`  
**Auth:** Required (User)

**Request Body:** Same fields as Add Address (all optional).

**Response `200`:**
```json
{
  "success": true,
  "message": "Address updated successfully",
  "data": { ...address object }
}
```

---

### 3.5 Delete Address
`DELETE /user/addresses/{address_id}`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "message": "Address deleted successfully"
}
```

---

## 4. Members

> Members are people the user can book services for (family, friends).

### 4.1 List Members
`GET /user/members`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "user_id": 1,
      "name": "Priya Sharma",
      "phone": "9988776655",
      "relation": "Wife",
      "created_at": "2026-01-01T10:00:00.000000Z"
    }
  ]
}
```

---

### 4.2 Add Member
`POST /user/members`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "name": "Priya Sharma",
  "phone": "9988776655",
  "relation": "Wife"
}
```
| Field | Type | Required |
|---|---|---|
| name | string | ✅ |
| phone | string | ❌ |
| relation | string | ❌ |

**Response `201`:**
```json
{
  "success": true,
  "message": "Member added successfully",
  "data": { ...member object }
}
```

---

### 4.3 Get Member
`GET /user/members/{member_id}`  
**Auth:** Required (User)

---

### 4.4 Update Member
`PUT /user/members/{member_id}`  
**Auth:** Required (User)

**Request Body:** Same as Add Member (all optional).

---

### 4.5 Delete Member
`DELETE /user/members/{member_id}`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "message": "Member deleted successfully"
}
```

---

## 5. Member Addresses

> Specific addresses saved for each member.

### 5.1 List Member Addresses
`GET /user/members/{member_id}/addresses`  
**Auth:** Required (User)

---

### 5.2 Add Member Address
`POST /user/members/{member_id}/addresses`  
**Auth:** Required (User)

**Request Body:** Same as user address fields.

---

### 5.3 Get Member Address
`GET /user/members/{member_id}/addresses/{address_id}`  
**Auth:** Required (User)

---

### 5.4 Update Member Address
`PUT /user/members/{member_id}/addresses/{address_id}`  
**Auth:** Required (User)

---

### 5.5 Delete Member Address
`DELETE /user/members/{member_id}/addresses/{address_id}`  
**Auth:** Required (User)

---

## 6. Services

### 6.1 List Services
`GET /services`  
**Auth:** Required (User)  
**Query Params:** `?category=cleaning&limit=10&page=1`

**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "name": "Home Cleaning",
      "category": "cleaning",
      "description": "...",
      "price": 299,
      "rating": 4.5,
      "reviews_count": 120,
      "duration": 60,
      "image_url": "...",
      "is_active": true
    }
  ],
  "pagination": {
    "from": 1, "to": 10, "total": 25,
    "per_page": 10, "current_page": 1, "last_page": 3
  }
}
```

---

### 6.2 Get Service Details
`GET /services/{service_id}`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "name": "Home Cleaning",
    "category": "cleaning",
    "price": 299,
    "includes": ["Mopping", "Sweeping"],
    "does_not_include": ["Utensils"],
    "how_its_done": ["Step 1", "Step 2"],
    "durations": [
      { "duration": "0.5 hr", "duration_minutes": 30, "price": 149.5 },
      { "duration": "1 hr",   "duration_minutes": 60, "price": 299 },
      { "duration": "1.5 hr", "duration_minutes": 90, "price": 448.5 },
      { "duration": "2 hr",   "duration_minutes": 120, "price": 598 }
    ]
  }
}
```

---

### 6.3 Get Service Durations
`GET /services/{service_id}/durations`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "service_id": 1,
    "service_name": "Home Cleaning",
    "base_price": 299,
    "durations": [
      { "duration": "0.5 hr", "duration_minutes": 30, "price": 149.5, "price_discount": 149.5 },
      { "duration": "1 hr",   "duration_minutes": 60, "price": 299,   "price_discount": 299 },
      { "duration": "1.5 hr", "duration_minutes": 90, "price": 448.5, "price_discount": 418.65 },
      { "duration": "2 hr",   "duration_minutes": 120,"price": 598,   "price_discount": 538.2 }
    ]
  }
}
```

---

## 7. Cart

### 7.1 Get Cart
`GET /cart`  
**Auth:** Required (User)

---

### 7.2 Add to Cart
`POST /cart/add`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "service_id": 1,
  "quantity": 2
}
```

---

### 7.3 Update Cart Item
`PUT /cart/{cart_item_id}`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "quantity": 3
}
```

---

### 7.4 Remove Cart Item
`DELETE /cart/{cart_item_id}`  
**Auth:** Required (User)

---

### 7.5 Clear Cart
`POST /cart/clear`  
**Auth:** Required (User)

---

## 8. Booking Slots

### 8.1 Get Available Slots
`GET /bookings/available-slots`  
**Auth:** Required (User)  
**Query Params:** `?date=2026-04-01`

---

### 8.2 Get Available Dates
`GET /bookings/available-dates`  
**Auth:** Required (User)

---

## 9. Bookings – Create

### 9.1 Create Instant Booking
`POST /bookings/instant`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "address_id": 1,
  "services": [
    { "service_id": 1, "quantity": 1 }
  ],
  "subtotal": 299,
  "gst": 53.82,
  "total": 352.82,
  "coupon_code": "PRONTO10",
  "booked_for_member_id": null
}
```
| Field | Type | Required | Description |
|---|---|---|---|
| address_id | integer | ✅ | Must belong to user |
| services | array | ✅ | Min 1 service |
| services[].service_id | integer | ✅ | Valid service ID |
| services[].quantity | integer | ✅ | Min 1 |
| subtotal | numeric | ✅ | Before GST |
| gst | numeric | ✅ | GST amount |
| total | numeric | ✅ | Final total |
| coupon_code | string | ❌ | |
| booked_for_member_id | integer | ❌ | null = for self |

**Response `201`:**
```json
{
  "success": true,
  "message": "Instant booking created successfully",
  "data": {
    "booking_id": 10,
    "booking_type": "instant",
    "status": "pending",
    "total": 352.82,
    "created_at": "2026-03-31T10:00:00.000000Z"
  }
}
```

---

### 9.2 Create Scheduled Booking
`POST /bookings/scheduled`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "address_id": 1,
  "scheduled_date": "2026-04-05",
  "time_slot": "10:00 AM",
  "services": [
    { "service_id": 1, "quantity": 1 }
  ],
  "subtotal": 299,
  "gst": 53.82,
  "total": 352.82,
  "coupon_code": null,
  "booked_for_member_id": null
}
```
| Field | Type | Required | Description |
|---|---|---|---|
| address_id | integer | ✅ | |
| scheduled_date | date (Y-m-d) | ✅ | Must be after today |
| time_slot | string | ✅ | e.g. "10:00 AM" |
| services | array | ✅ | |
| subtotal | numeric | ✅ | |
| gst | numeric | ✅ | |
| total | numeric | ✅ | |
| coupon_code | string | ❌ | |
| booked_for_member_id | integer | ❌ | |

**Response `201`:** Same structure as instant booking.

---

### 9.3 Create Recurring Booking
`POST /bookings/recurring`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "address_id": 1,
  "selected_days": ["Monday", "Wednesday", "Friday"],
  "time_slot": "10:00 AM",
  "start_date": "2026-04-07",
  "end_date": "2026-04-30",
  "duration": "1 hr",
  "services": [
    { "service_id": 1, "quantity": 1 }
  ],
  "total_visits": 9,
  "subtotal_per_visit": 299,
  "gst_per_visit": 53.82,
  "total_per_visit": 352.82,
  "grand_total": 3175.38,
  "coupon_code": null,
  "booked_for_member_id": null
}
```
| Field | Type | Required | Description |
|---|---|---|---|
| address_id | integer | ✅ | |
| selected_days | array | ✅ | Monday–Sunday values |
| time_slot | string | ✅ | |
| start_date | date (Y-m-d) | ✅ | After today |
| end_date | date (Y-m-d) | ✅ | After start_date |
| duration | string | ✅ | e.g. "1 hr" |
| services | array | ✅ | |
| total_visits | integer | ✅ | |
| subtotal_per_visit | numeric | ✅ | |
| gst_per_visit | numeric | ✅ | |
| total_per_visit | numeric | ✅ | |
| grand_total | numeric | ✅ | |
| coupon_code | string | ❌ | |
| booked_for_member_id | integer | ❌ | |

**Response `201`:** Same structure as instant booking.

---

## 10. Bookings – Manage

### 10.1 List Bookings
`GET /bookings`  
**Auth:** Required (User)  
**Query Params:**

| Param | Values | Default |
|---|---|---|
| booking_type | all, instant, scheduled, recurring | all |
| status_group | all, ongoing, completed, cancelled | all |
| page | integer | 1 |
| limit | integer (max 50) | 10 |

**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "booking_id": 10,
      "booking_type": "instant",
      "status": "pending",
      "total": 352.82,
      "scheduled_date": null,
      "time_slot": null,
      "services": [{ "name": "Home Cleaning", "quantity": 1 }],
      "partner": null,
      "created_at": "2026-03-31T10:00:00.000000Z"
    }
  ],
  "pagination": {
    "total": 5, "per_page": 10, "current_page": 1, "last_page": 1
  }
}
```

---

### 10.2 Get Booking Details
`GET /bookings/{booking_id}`  
**Auth:** Required (User)

**Response `200`:** Full booking object with services, address, and partner details.

---

### 10.3 Update Recurring Booking
`PUT /bookings/recurring/{booking_id}`  
**Auth:** Required (User)

**Request Body:** All fields optional — same as create recurring. Only send fields to update.

---

### 10.4 Cancel Booking
`DELETE /bookings/{booking_id}`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "message": "Booking cancelled successfully"
}
```

---

### 10.5 Get Rate Info
`GET /bookings/{booking_id}/rate-info`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "booking_id": 10,
    "is_rated": false,
    "existing_rating": null,
    "existing_review": null,
    "display_datetime": "Today at 10:00 AM",
    "address": "Plot 15, Sector 21, New Delhi",
    "partner": {
      "id": 1,
      "name": "Sita Devi",
      "photo_url": "...",
      "rating": 4.7,
      "experience": "3 years"
    },
    "services": ["Home Cleaning"]
  }
}
```

---

### 10.6 Rate Booking
`POST /bookings/{booking_id}/rate`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "rating": 5,
  "review": "Excellent service!"
}
```
| Field | Type | Required | Description |
|---|---|---|---|
| rating | integer (1–5) | ✅ | Star rating |
| review | string | ❌ | Max 500 chars |

**Response `200`:**
```json
{
  "success": true,
  "message": "Thank you for your rating!",
  "data": {
    "booking_id": 10,
    "rating_given": 5,
    "review_given": "Excellent service!",
    "rated_at": "2026-03-31T10:00:00.000000Z",
    "partner": {
      "id": 1,
      "name": "Sita Devi",
      "new_avg_rating": 4.8
    }
  }
}
```

---

### 10.7 Book Again
`GET /bookings/{booking_id}/book-again`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "booking_type": "instant",
    "address_id": 1,
    "address": { "id": 1, "full_address": "Plot 15, New Delhi" },
    "services": [
      { "service_id": 1, "name": "Home Cleaning", "quantity": 1, "price": 299 }
    ],
    "subtotal": 299,
    "gst": 53.82,
    "total": 352.82
  }
}
```

---

## 11. Booking Flow (User)

### 11.1 Find Partner
`POST /bookings/{booking_id}/find-partner`  
**Auth:** Required (User)

> Call this right after creating a booking. Transitions status from `pending` → `finding`.

**Request Body:** None

**Response `200`:**
```json
{
  "success": true,
  "message": "Searching for nearby partners",
  "data": {
    "booking_id": 10,
    "status": "finding",
    "nearby_partners_count": 3,
    "nearby_partners": [
      {
        "id": 1,
        "name": "Sita Devi",
        "photo_url": "...",
        "rating": 4.7,
        "reviews_count": 85,
        "total_jobs": 210,
        "experience": "3 years",
        "distance_km": 1.2,
        "eta_minutes": 5
      }
    ]
  }
}
```

---

### 11.2 Poll Booking Status
`GET /bookings/{booking_id}/status`  
**Auth:** Required (User)

> Poll every 5 seconds to check progress: `finding` → `accepted` → `in_progress` → `completed`

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "booking_id": 10,
    "status": "accepted",
    "booking_type": "instant",
    "total": 352.82,
    "tip_amount": 0,
    "platform_fee": 10,
    "payment_status": "pending",
    "start_pin": "4821",
    "partner_assigned_at": "2026-03-31T10:05:00.000000Z",
    "partner": {
      "id": 1,
      "name": "Sita Devi",
      "photo_url": "...",
      "rating": 4.7,
      "phone": "9876543210",
      "current_latitude": 28.5921,
      "current_longitude": 77.0460
    },
    "address": "Plot 15, Sector 21, New Delhi",
    "services": [{ "name": "Home Cleaning", "quantity": 1 }]
  }
}
```

---

### 11.3 Track Partner
`GET /bookings/{booking_id}/track`  
**Auth:** Required (User)

> Available only when status is `accepted` or `in_progress`.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "booking_id": 10,
    "status": "accepted",
    "partner": {
      "id": 1,
      "name": "Sita Devi",
      "photo_url": "...",
      "current_latitude": 28.5921,
      "current_longitude": 77.0460,
      "location_updated_at": "2026-03-31T10:06:00.000000Z"
    },
    "distance_km": 0.8,
    "eta_minutes": 4,
    "destination": {
      "latitude": 28.5950,
      "longitude": 77.0480,
      "address": "Plot 15, Sector 21"
    }
  }
}
```

---

### 11.4 Cancel Booking (with reason)
`POST /bookings/{booking_id}/cancel`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "reason": "change_of_plans",
  "description": null
}
```
| Field | Type | Required | Allowed Values |
|---|---|---|---|
| reason | string | ✅ | `change_of_plans`, `booked_by_mistake`, `maid_arriving_late`, `no_longer_need_service`, `found_another_service`, `price_related_issue`, `other` |
| description | string | ✅ if reason=other | Min 10, max 500 chars |

**Response `200`:**
```json
{
  "success": true,
  "message": "Booking cancelled successfully",
  "data": {
    "booking_id": 10,
    "status": "cancelled",
    "reason": "change_of_plans"
  }
}
```

---

### 11.5 Add Tip
`POST /bookings/{booking_id}/tip`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "tip_amount": 50
}
```
| Field | Type | Required | Description |
|---|---|---|---|
| tip_amount | numeric | ✅ | 0–500 |

**Response `200`:**
```json
{
  "success": true,
  "message": "Tip added successfully",
  "data": {
    "booking_id": 10,
    "tip_amount": 50
  }
}
```

---

## 12. Payments

### 12.1 Create Razorpay Order
`POST /bookings/{booking_id}/payment/create-order`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "tip_amount": 50
}
```
| Field | Type | Required |
|---|---|---|
| tip_amount | numeric | ❌ (default 0) |

**Response `200`:**
```json
{
  "success": true,
  "message": "Payment order created",
  "data": {
    "razorpay_order_id": "order_abc123",
    "razorpay_key_id": "rzp_test_xxxx",
    "amount_paise": 41282,
    "currency": "INR",
    "booking_id": 10,
    "prefill": {
      "name": "Rahul Sharma",
      "phone": "9876543210",
      "email": "rahul@email.com"
    },
    "payment_summary": {
      "service_charge": 299,
      "gst": 53.82,
      "platform_fee": 10,
      "tip": 50,
      "total_payable": 412.82
    }
  }
}
```

---

### 12.2 Verify Razorpay Payment
`POST /bookings/{booking_id}/payment/verify`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "razorpay_order_id": "order_abc123",
  "razorpay_payment_id": "pay_xyz789",
  "razorpay_signature": "signature_string",
  "payment_method": "upi"
}
```
| Field | Type | Required | Values |
|---|---|---|---|
| razorpay_order_id | string | ✅ | From create-order |
| razorpay_payment_id | string | ✅ | From Razorpay callback |
| razorpay_signature | string | ✅ | From Razorpay callback |
| payment_method | string | ❌ | upi, card, cash |

**Response `200`:**
```json
{
  "success": true,
  "message": "Payment verified. Thank you!",
  "data": {
    "booking_id": 10,
    "payment_status": "paid",
    "payment_method": "upi",
    "total_paid": 412.82
  }
}
```

---

### 12.3 Cash Payment
`POST /bookings/{booking_id}/payment/cash`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "tip_amount": 0
}
```

**Response `200`:**
```json
{
  "success": true,
  "message": "Cash payment recorded",
  "data": {
    "booking_id": 10,
    "payment_status": "paid",
    "payment_method": "cash",
    "total_paid": 362.82
  }
}
```

---

## 13. Coupons

### 13.1 List Coupons
`GET /coupons`  
**Auth:** Required (User)

**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "code": "PRONTO10",
      "description": "10% off",
      "discount_type": "percent",
      "discount_value": 10,
      "min_order": 200,
      "expires_at": "2026-12-31"
    }
  ]
}
```

---

### 13.2 Validate Coupon
`POST /coupons/validate`  
**Auth:** Required (User)

**Request Body:**
```json
{
  "code": "PRONTO10",
  "total": 352.82
}
```

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "code": "PRONTO10",
    "discount_amount": 35.28,
    "final_total": 317.54
  }
}
```

---

## 14. Location

### 14.1 Search Location
`GET /location/search?q=Dwarka`  
**Auth:** Not required

---

### 14.2 Get Location by Coordinates
`GET /location/by-coordinates?latitude=28.59&longitude=77.04`  
**Auth:** Not required

---

### 14.3 Check Service Area
`POST /location/check-service-area`  
**Auth:** Not required

**Request Body:**
```json
{
  "latitude": 28.5921,
  "longitude": 77.0460
}
```

---

### 14.4 Get Service Areas
`GET /location/service-areas`  
**Auth:** Not required

---

## 15. Partner Authentication

### 15.1 Send OTP
`POST /partner/auth/login`  
**Auth:** Not required

**Request Body:**
```json
{
  "phone": "9876543210"
}
```
| Field | Type | Required |
|---|---|---|
| phone | string (10 digits) | ✅ |

**Response `200`:**
```json
{
  "success": true,
  "message": "OTP sent successfully",
  "data": {
    "phone": "9876543210",
    "otp_expires_at": "2026-03-31 10:10:00"
  }
}
```

---

### 15.2 Verify OTP
`POST /partner/auth/verify-otp`  
**Auth:** Not required

**Request Body:**
```json
{
  "phone": "9876543210",
  "otp": "123456"
}
```

**Response `200`:**
```json
{
  "success": true,
  "message": "OTP verified successfully",
  "data": {
    "id": 1,
    "phone": "9876543210",
    "name": "Sita Devi",
    "api_token": "partner_xxxxxxxxxxxxxxxx"
  }
}
```

---

### 15.3 Resend OTP
`POST /partner/auth/resend-otp`  
**Auth:** Not required

**Request Body:**
```json
{ "phone": "9876543210" }
```

---

### 15.4 Logout
`POST /partner/auth/logout`  
**Auth:** Required (Partner)

**Response `200`:**
```json
{
  "success": true,
  "message": "Logged out successfully"
}
```

---

## 16. Partner Profile

### 16.1 Get Profile
`GET /partner/profile`  
**Auth:** Required (Partner)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "phone": "9876543210",
    "name": "Sita Devi",
    "gender": "Female",
    "age": 32,
    "bio": "5 years experience in home cleaning",
    "photo_url": "...",
    "services": [1, 2],
    "rating": 4.7,
    "reviews_count": 85,
    "total_jobs": 210,
    "is_verified": true,
    "created_at": "2026-01-01T00:00:00.000000Z"
  }
}
```

---

### 16.2 Get Profile Overview
`GET /partner/profile/overview`  
**Auth:** Required (Partner)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "profile": {
      "id": 1,
      "name": "Sita Devi",
      "phone": "9876543210",
      "photo_url": "...",
      "rating": 4.7,
      "reviews_count": 85
    },
    "quick_stats": {
      "jobs_done": 210,
      "experience": "3 years",
      "earnings": 62500.00,
      "currency": "₹"
    },
    "account_settings": [
      { "key": "personal_information", "title": "Personal Information", "action_api": "/api/partner/profile", "method": "PUT" },
      { "key": "document_verification", "title": "Document & Verification", "action_api": "/api/partner/verification-status", "method": "GET" }
    ]
  }
}
```

---

### 16.3 Update Profile
`PUT /partner/profile`  
**Auth:** Required (Partner)

**Request Body:**
```json
{
  "name": "Sita Devi",
  "gender": "Female",
  "age": 32,
  "bio": "5 years experience",
  "services": [1, 2]
}
```
| Field | Type | Required | Values |
|---|---|---|---|
| name | string | ❌ | Max 100 |
| gender | string | ❌ | Male, Female |
| age | integer | ❌ | 18–80 |
| bio | string | ❌ | Max 500 |
| services | array of IDs | ❌ | Valid service IDs |

---

### 16.4 Upload Profile Photo
`POST /partner/profile/photo`  
**Auth:** Required (Partner)  
**Content-Type:** `multipart/form-data`

**Request Body:**
| Field | Type | Required |
|---|---|---|
| photo | file | ✅ | jpeg/png/jpg/gif/webp, max 5MB |

**Response `201`:**
```json
{
  "success": true,
  "message": "Photo uploaded successfully",
  "data": {
    "id": 1,
    "photo_path": "profile_photos/partners/partner_1_xxx.jpg",
    "photo_url": "https://yourdomain.com/storage/..."
  }
}
```

---

## 17. Partner Professional Details

### 17.1 Get Professional Details
`GET /partner/professional-details`  
**Auth:** Required (Partner)

---

### 17.2 Update Professional Details
`PUT /partner/professional-details`  
**Auth:** Required (Partner)

---

### 17.3 Upload ID Proof
`POST /partner/professional-details/id-proof`  
**Auth:** Required (Partner)  
**Content-Type:** `multipart/form-data`

---

### 17.4 Upload Other Proof
`POST /partner/professional-details/other-proof`  
**Auth:** Required (Partner)  
**Content-Type:** `multipart/form-data`

---

### 17.5 Update Emergency Contact
`PUT /partner/professional-details/emergency-contact`  
**Auth:** Required (Partner)

---

### 17.6 Get Verification Status
`GET /partner/verification-status`  
**Auth:** Required (Partner)

---

### 17.7 Submit Profile
`POST /partner/submit-profile`  
**Auth:** Required (Partner)

---

## 18. Partner Dashboard

### 18.1 Get Dashboard
`GET /partner/dashboard`  
**Auth:** Required (Partner)

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "partner_name": "Sita Devi",
    "is_available": true,
    "today_earnings": 850,
    "total_jobs": 210,
    "rating": 4.7,
    "upcoming_jobs": [...],
    "recent_payments": [...]
  }
}
```

---

### 18.2 Get Earnings Overview
`GET /partner/earnings`  
**Auth:** Required (Partner)

---

### 18.3 Get Recent Payments
`GET /partner/earnings/recent-payments`  
**Auth:** Required (Partner)

---

### 18.4 Get Job Requests
`GET /partner/job-requests`  
**Auth:** Required (Partner)

---

### 18.5 Get Upcoming Jobs
`GET /partner/upcoming-jobs`  
**Auth:** Required (Partner)

---

### 18.6 Accept Job Request (Dashboard)
`POST /partner/job-requests/{booking_id}/accept`  
**Auth:** Required (Partner)

---

### 18.7 Reject Job Request (Dashboard)
`POST /partner/job-requests/{booking_id}/reject`  
**Auth:** Required (Partner)

---

### 18.8 Get Today's Earnings
`GET /partner/earnings-today`  
**Auth:** Required (Partner)

---

## 19. Partner Booking Flow

### 19.1 Update Location
`PUT /partner/location`  
**Auth:** Required (Partner)

> Call every 30–60 seconds while partner is active for live tracking.

**Request Body:**
```json
{
  "latitude": 28.5921,
  "longitude": 77.0460
}
```
| Field | Type | Required | Validation |
|---|---|---|---|
| latitude | numeric | ✅ | -90 to 90 |
| longitude | numeric | ✅ | -180 to 180 |

**Response `200`:**
```json
{
  "success": true,
  "message": "Location updated",
  "data": {
    "latitude": 28.5921,
    "longitude": 77.0460,
    "updated_at": "2026-03-31T10:00:00.000000Z"
  }
}
```

---

### 19.2 Get Nearby Jobs
`GET /partner/bookings/nearby`  
**Auth:** Required (Partner)  
**Query Params:** `?latitude=28.59&longitude=77.04&radius=10`

> Returns bookings in `finding` status within radius (default 10 km). Excludes bookings already rejected by this partner.

| Param | Type | Required | Default |
|---|---|---|---|
| latitude | numeric | ❌ | Partner's saved location |
| longitude | numeric | ❌ | Partner's saved location |
| radius | numeric | ❌ | 10 (km) |

**Response `200`:**
```json
{
  "success": true,
  "count": 2,
  "data": [
    {
      "booking_id": 10,
      "booking_type": "instant",
      "status": "finding",
      "customer_name": "Rahul Sharma",
      "customer_photo": null,
      "address": "Plot 15, New Delhi",
      "scheduled_date": null,
      "time_slot": null,
      "services": [{ "name": "Home Cleaning", "quantity": 1 }],
      "total": 352.82,
      "distance_km": 1.2,
      "eta_minutes": 5,
      "created_at": "2026-03-31T10:00:00.000000Z"
    }
  ]
}
```

---

### 19.3 Get My Jobs
`GET /partner/bookings/my-jobs`  
**Auth:** Required (Partner)  
**Query Params:** `?tab=upcoming` or `?tab=ongoing` or `?tab=completed`

| Tab | Statuses Included |
|---|---|
| upcoming | accepted |
| ongoing | in_progress |
| completed | completed, cancelled |

**Response `200`:**
```json
{
  "success": true,
  "tab": "upcoming",
  "count": 3,
  "data": [
    {
      "booking_id": 11,
      "status": "accepted",
      "booking_type": "scheduled",
      "customer_name": "Rahul Sharma",
      "address": "Plot 15, New Delhi",
      "scheduled_date": "2026-04-05",
      "time_slot": "10:00 AM",
      "total": 352.82,
      "start_pin": "4821"
    }
  ]
}
```

---

### 19.4 Get Booking Details
`GET /partner/bookings/{booking_id}`  
**Auth:** Required (Partner)

> Works for both unassigned bookings (finding/pending) and partner's own bookings.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "booking_id": 10,
    "status": "accepted",
    "booking_type": "instant",
    "total": 352.82,
    "customer": {
      "name": "Rahul Sharma",
      "phone": "9876543210",
      "photo_url": null
    },
    "work_location": {
      "full_address": "Plot 15, Sector 21, New Delhi",
      "latitude": 28.5950,
      "longitude": 77.0480
    },
    "service_type": "Home Cleaning",
    "services": [{ "name": "Home Cleaning", "quantity": 1, "price": 299 }],
    "date": "31 Mar 2026",
    "time_slot": "10:00 AM",
    "start_pin": "4821",
    "partner_assigned_at": "2026-03-31T10:05:00.000000Z",
    "service_started_at": null,
    "service_completed_at": null
  }
}
```

---

### 19.5 Accept Booking
`POST /partner/bookings/{booking_id}/accept`  
**Auth:** Required (Partner)

> Allowed from `finding` or `pending` status. Partner cannot accept if they previously rejected the same booking.

**Request Body:** None

**Response `200`:**
```json
{
  "success": true,
  "message": "Booking accepted successfully",
  "data": {
    "booking_id": 10,
    "status": "accepted",
    "start_pin": "4821",
    "customer_name": "Rahul Sharma",
    "address": "Plot 15, New Delhi",
    "total": 352.82,
    "booking_type": "instant",
    "scheduled_date": null,
    "time_slot": null
  }
}
```

---

### 19.6 Reject Booking
`POST /partner/bookings/{booking_id}/reject`  
**Auth:** Required (Partner)

**Request Body:** None

**Behaviour by status:**

| Booking Status | partner_id | Action |
|---|---|---|
| `finding` | NULL | Added to `rejected_by_partners`, booking stays `finding` for others |
| `pending` | NULL | Added to `rejected_by_partners`, booking stays `pending` |
| `pending` | this partner | Assignment cleared → reset to `finding`, partner freed |
| `accepted` | this partner | Assignment cleared → reset to `finding`, partner freed |

**Response `200` (finding/pending unassigned):**
```json
{
  "success": true,
  "message": "Booking rejected",
  "data": {
    "booking_id": 10,
    "status": "finding"
  }
}
```

**Response `200` (pending/accepted assigned):**
```json
{
  "success": true,
  "message": "Booking rejected and returned to available jobs",
  "data": {
    "booking_id": 10,
    "status": "finding"
  }
}
```

---

### 19.7 Verify Start PIN
`POST /partner/bookings/{booking_id}/verify-pin`  
**Auth:** Required (Partner)

> Partner enters the 4-digit PIN shown to the customer. Transitions status `accepted` → `in_progress`.

**Request Body:**
```json
{
  "pin": "4821"
}
```
| Field | Type | Required |
|---|---|---|
| pin | string (4 chars) | ✅ |

**Response `200`:**
```json
{
  "success": true,
  "message": "PIN verified! Service started. Timer is running.",
  "data": {
    "booking_id": 10,
    "status": "in_progress",
    "service_started_at": "2026-03-31T10:30:00.000000Z",
    "customer_name": "Rahul Sharma",
    "address": "Plot 15, New Delhi"
  }
}
```

**Response `400` (wrong PIN):**
```json
{
  "success": false,
  "message": "Invalid PIN. Please ask the customer for the correct PIN."
}
```

---

### 19.8 Complete Service
`POST /partner/bookings/{booking_id}/complete`  
**Auth:** Required (Partner)

> Transitions status `in_progress` → `completed`. Customer then pays.

**Request Body:** None

**Response `200`:**
```json
{
  "success": true,
  "message": "Service marked as complete. Waiting for customer payment.",
  "data": {
    "booking_id": 10,
    "status": "completed",
    "service_started_at": "2026-03-31T10:30:00.000000Z",
    "service_completed_at": "2026-03-31T11:30:00.000000Z",
    "duration_minutes": 60,
    "total": 352.82,
    "platform_fee": 10
  }
}
```

---

### 19.9 Download Invoice
`GET /partner/bookings/{booking_id}/invoice`  
**Auth:** Required (Partner)

> Returns invoice data for a completed booking.

---

## Booking Status Flow

```
(User creates booking)
        ↓
    pending
        ↓  (user calls find-partner)
    finding  ←──────────────────────────────────┐
        ↓  (partner accepts)                     │
    accepted ──→ (partner rejects) ──────────────┘
        ↓  (partner verifies PIN)
   in_progress
        ↓  (partner marks complete)
    completed
        ↓  (user pays)
  payment_status: paid

  (any status except completed/cancelled)
        ↓  (user cancels)
    cancelled
```

---

## Error Responses

| Code | Meaning |
|---|---|
| 400 | Bad request / validation error |
| 401 | OTP expired or invalid |
| 404 | Resource not found |
| 422 | Validation failed (with errors object) |
| 500 | Server error |

**Standard error format:**
```json
{
  "success": false,
  "message": "Error description",
  "errors": {
    "field_name": ["Validation message"]
  }
}
```
