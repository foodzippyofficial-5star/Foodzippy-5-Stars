# API Integration Documentation — Maid App

> **Base URL:** `http://localhost:8000/api`  
> **Content-Type:** `application/json` (all requests unless stated otherwise)  
> **Auth Header (after login):** `Authorization: Bearer <token>`

---

## Table of Contents

1. [Authentication](#1-authentication)
2. [User Profile](#2-user-profile)
3. [Location & Addresses](#3-location--addresses)
4. [Services](#4-services)
5. [Bookings — Instant](#5-bookings--instant)
6. [Bookings — Scheduled](#6-bookings--scheduled)
7. [Bookings — Recurring](#7-bookings--recurring)
8. [Bookings — List & Management](#8-bookings--list--management)
9. [Coupons](#9-coupons)

---

## 1. Authentication

### 1.1 Login (Send OTP)

> Used in: `login_screen.dart`  
> **Currently implemented** (line 38–46)

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/auth/login`             |
| **Auth**     | None (public)                 |

**Request Body:**
```json
{
  "phone": "9876543210",
  "pin": "1234"
}
```

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "OTP sent to your mobile number",
  "otp_expires_in": 54
}
```

**Error Response `400/401`:**
```json
{
  "status": "error",
  "message": "Invalid credentials"
}
```

---

### 1.2 Verify OTP

> Used in: `verify_otp_screen.dart` — Continue button (not yet implemented)

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/auth/verify-otp`        |
| **Auth**     | None (public)                 |

**Request Body:**
```json
{
  "phone": "9876543210",
  "otp": "123456"
}
```

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "OTP verified successfully",
  "token": "eyJhbGciOiJIUzI1NiIsInR5...",
  "user": {
    "id": 1,
    "name": "Deeksha Bhatia",
    "phone": "9876543210",
    "email": "user@gmail.com",
    "profile_photo_url": "https://..."
  }
}
```

**Error Response `400`:**
```json
{
  "status": "error",
  "message": "Invalid or expired OTP"
}
```

---

### 1.3 Resend OTP

> Used in: `verify_otp_screen.dart` — Resend OTP tap (comment at line ~247: "Add logic to resend API here")

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/auth/resend-otp`        |
| **Auth**     | None (public)                 |

**Request Body:**
```json
{
  "phone": "9876543210"
}
```

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "OTP resent successfully",
  "otp_expires_in": 54
}
```

---

## 2. User Profile

### 2.1 Get Profile

> Used in: `profile_screen.dart` — currently shows hardcoded name "Deeksha Bhatia" and phone "+91 6375278663"

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `GET`                         |
| **URL**      | `/api/user/profile`           |
| **Auth**     | `Bearer Token` required       |

**Request Body:** None

**Success Response `200`:**
```json
{
  "status": "success",
  "user": {
    "id": 1,
    "name": "Deeksha Bhatia",
    "phone": "+91 6375278663",
    "email": "user@gmail.com",
    "profile_photo_url": "https://..."
  }
}
```

---

### 2.2 Update Profile

> Used in: `edit_profile_screen.dart` — `_updateProfile()` method (currently empty with just a SnackBar)

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `PUT`                         |
| **URL**      | `/api/user/profile`           |
| **Auth**     | `Bearer Token` required       |

**Request Body:**
```json
{
  "name": "Divya Sethi",
  "phone": "6537728882",
  "email": "01@gmail.com"
}
```

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Profile updated successfully",
  "user": {
    "id": 1,
    "name": "Divya Sethi",
    "phone": "6537728882",
    "email": "01@gmail.com",
    "profile_photo_url": "https://..."
  }
}
```

---

### 2.3 Upload Profile Photo

> Used in: `edit_profile_screen.dart` — `_pickImageFromGallery()` picks an image but never uploads it

| Field           | Value                              |
|-----------------|------------------------------------|
| **Method**      | `POST`                             |
| **URL**         | `/api/user/profile/photo`          |
| **Auth**        | `Bearer Token` required            |
| **Content-Type**| `multipart/form-data`              |

**Request (form-data):**

| Key     | Type   | Description              |
|---------|--------|--------------------------|
| `photo` | `File` | Image file (JPG/PNG/WEBP) |

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Photo uploaded successfully",
  "profile_photo_url": "https://cdn.example.com/photos/user_1.jpg"
}
```

---

## 3. Location & Addresses

### 3.1 Search Location

> Used in: `search_location_screen.dart` — search bar with hint "Search locality, sector, area"

| Field        | Value                                   |
|--------------|-----------------------------------------|
| **Method**   | `GET`                                   |
| **URL**      | `/api/location/search?q={query}`        |
| **Auth**     | `Bearer Token` required                 |

**Query Params:**

| Param | Type   | Required | Description                    |
|-------|--------|----------|--------------------------------|
| `q`   | string | Yes      | Search text (locality/area)    |

**Example:** `GET /api/location/search?q=Rohini`

**Success Response `200`:**
```json
{
  "status": "success",
  "results": [
    {
      "id": "place_001",
      "name": "Rohini Sector 3",
      "full_address": "Rohini, Delhi, India - 110085",
      "latitude": 28.7041,
      "longitude": 77.1025
    },
    {
      "id": "place_002",
      "name": "Rohini Sector 25",
      "full_address": "Pocket 25, Rohini, Delhi - 110086",
      "latitude": 28.7112,
      "longitude": 77.1098
    }
  ]
}
```

---

### 3.2 Get All Saved Addresses

> Used in: `address_book_screen.dart` — "SAVED ADDRESSES" section (hardcoded "Home" address currently)

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `GET`                         |
| **URL**      | `/api/user/addresses`         |
| **Auth**     | `Bearer Token` required       |

**Request Body:** None

**Success Response `200`:**
```json
{
  "status": "success",
  "addresses": [
    {
      "id": 1,
      "label": "Home",
      "house_no": "233",
      "floor": "1st",
      "building_name": "Ganpati Apartments",
      "landmark": "Near Metro Station",
      "area": "Pocket 25, D-1/10A Budh Vihar Phase-1",
      "city": "Delhi",
      "pincode": "110086",
      "phone": "6375276345",
      "latitude": 28.7041,
      "longitude": 77.1025,
      "is_default": true
    }
  ]
}
```

---

### 3.3 Add New Address

> Used in: `address_details_screen.dart` — form with House No., Floor, Building Name, Landmark, Address Type, Phone, Name

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/user/addresses`         |
| **Auth**     | `Bearer Token` required       |

**Request Body:**
```json
{
  "label": "Home",
  "house_no": "233",
  "floor": "1st",
  "building_name": "Ganpati Apartments",
  "landmark": "Near Metro Station",
  "area": "Pocket 25, D-1/10A Budh Vihar Phase-1 Delhi-110086",
  "city": "Delhi",
  "pincode": "110086",
  "phone": "6375267665",
  "name": "Deeksha",
  "latitude": 28.7041,
  "longitude": 77.1025,
  "is_default": false
}
```

**Field Details (from `address_details_screen.dart` controllers):**

| Field           | Controller/Source          | Required | Max Length |
|-----------------|----------------------------|----------|------------|
| `label`         | Address type toggle (Home/Other) | Yes  | —         |
| `house_no`      | `_houseNoController`       | Yes      | —          |
| `floor`         | `_floorController`         | No       | —          |
| `building_name` | `_buildingController`      | Yes      | —          |
| `landmark`      | `_landmarkController`      | No       | —          |
| `area`          | Selected from map/search   | Yes      | —          |
| `phone`         | `_phoneController`         | Yes      | 10 digits  |
| `name`          | `_nameController`          | Yes      | —          |
| `latitude`      | GPS / map selection        | Yes      | —          |
| `longitude`     | GPS / map selection        | Yes      | —          |

**Success Response `201`:**
```json
{
  "status": "success",
  "message": "Address saved successfully",
  "address": {
    "id": 2,
    "label": "Home",
    "house_no": "233",
    ...
  }
}
```

---

### 3.4 Update Address

> Used in: `address_book_screen.dart` & `search_location_screen.dart` — EDIT button

| Field        | Value                              |
|--------------|------------------------------------|
| **Method**   | `PUT`                              |
| **URL**      | `/api/user/addresses/{address_id}` |
| **Auth**     | `Bearer Token` required            |

**Request Body:** Same as Add Address (3.3), all fields optional (only send changed fields).

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Address updated successfully"
}
```

---

### 3.5 Delete Address

> Used in: `address_book_screen.dart`

| Field        | Value                              |
|--------------|------------------------------------|
| **Method**   | `DELETE`                           |
| **URL**      | `/api/user/addresses/{address_id}` |
| **Auth**     | `Bearer Token` required            |

**Request Body:** None

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Address deleted successfully"
}
```

---

## 4. Services

### 4.1 Get All Services

> Used in: `home_screen.dart` — service grid (currently hardcoded list with name, price, rating)

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `GET`                         |
| **URL**      | `/api/services`               |
| **Auth**     | `Bearer Token` required       |

**Query Params (optional):**

| Param       | Type   | Description              |
|-------------|--------|--------------------------|
| `category`  | string | Filter by category name  |
| `page`      | int    | Pagination page          |
| `limit`     | int    | Results per page         |

**Success Response `200`:**
```json
{
  "status": "success",
  "services": [
    {
      "id": 1,
      "name": "Deep Cleaning",
      "price": 499,
      "rating": 4.8,
      "reviews_count": 210,
      "duration": "1 hr",
      "image_url": "https://...",
      "category": "Cleaning",
      "description": "Full home deep cleaning service"
    },
    {
      "id": 2,
      "name": "Kitchen Cleaning",
      "price": 299,
      "rating": 4.6,
      "reviews_count": 150,
      "duration": "45 min",
      "image_url": "https://...",
      "category": "Cleaning",
      "description": "Professional kitchen cleaning"
    }
  ]
}
```

---

### 4.2 Get Service Detail

> Used in: `service_detail_screen.dart` — receives `serviceData` but it is hardcoded in `home_screen.dart`. Fields used: `name`, `price`, `rating`, `reviews_count`, `duration`, `image_url`

| Field        | Value                           |
|--------------|---------------------------------|
| **Method**   | `GET`                           |
| **URL**      | `/api/services/{service_id}`    |
| **Auth**     | `Bearer Token` required         |

**Request Body:** None

**Success Response `200`:**
```json
{
  "status": "success",
  "service": {
    "id": 1,
    "name": "Deep Cleaning",
    "price": 499,
    "rating": 4.8,
    "reviews_count": 210,
    "duration": "1 hr",
    "image_url": "https://...",
    "category": "Cleaning",
    "description": "Full home deep cleaning",
    "includes": [
      "Sweeping and mopping the staircase",
      "Cleaning of kitchen counters",
      "Bathroom scrubbing"
    ],
    "excludes": [
      "Exterior window cleaning",
      "Furniture moving"
    ],
    "faqs": [
      {
        "question": "How long does it take?",
        "answer": "Usually 2-3 hours depending on home size"
      }
    ]
  }
}
```

---

## 5. Bookings — Instant

> Used in: `instant_tab.dart` inside `cart_screen.dart`  
> Instant bookings are placed immediately without scheduling.

### 5.1 Place Instant Booking

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/bookings/instant`       |
| **Auth**     | `Bearer Token` required       |

**Request Body:**
```json
{
  "address_id": 1,
  "coupon_code": "HELLO",
  "services": [
    {
      "service_id": 1,
      "quantity": 2
    },
    {
      "service_id": 3,
      "quantity": 1
    }
  ],
  "subtotal": 1297,
  "gst": 233.46,
  "total": 1530.46
}
```

**Field Details:**

| Field        | Type    | Required | Description                          |
|--------------|---------|----------|--------------------------------------|
| `address_id` | int     | Yes      | ID of selected saved address         |
| `coupon_code`| string  | No       | Applied coupon code                  |
| `services`   | array   | Yes      | List of service_id + quantity pairs  |
| `subtotal`   | decimal | Yes      | Before GST                           |
| `gst`        | decimal | Yes      | 18% of subtotal                      |
| `total`      | decimal | Yes      | Final amount                         |

**Success Response `201`:**
```json
{
  "status": "success",
  "message": "Booking placed successfully",
  "booking": {
    "id": 101,
    "booking_type": "instant",
    "status": "confirmed",
    "total": 1530.46,
    "created_at": "2026-02-20T10:30:00Z"
  }
}
```

---

## 6. Bookings — Scheduled

> Used in: `scheduled_tab.dart` inside `cart_screen.dart`  
> Scheduled bookings are for a specific future date and time slot.

### 6.1 Place Scheduled Booking

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/bookings/scheduled`     |
| **Auth**     | `Bearer Token` required       |

**Request Body:**
```json
{
  "address_id": 1,
  "scheduled_date": "2026-02-25",
  "time_slot": "2:30 PM",
  "coupon_code": "HELLO",
  "services": [
    {
      "service_id": 1,
      "quantity": 1
    }
  ],
  "subtotal": 499,
  "gst": 89.82,
  "total": 588.82
}
```

**Additional Fields vs Instant:**

| Field            | Type   | Required | Description                    |
|------------------|--------|----------|--------------------------------|
| `scheduled_date` | string | Yes      | Format: `YYYY-MM-DD`           |
| `time_slot`      | string | Yes      | e.g. `"2:30 PM"`, `"4:00 PM"` |

**Success Response `201`:**
```json
{
  "status": "success",
  "message": "Scheduled booking confirmed",
  "booking": {
    "id": 102,
    "booking_type": "scheduled",
    "scheduled_date": "2026-02-25",
    "time_slot": "2:30 PM",
    "status": "confirmed",
    "total": 588.82
  }
}
```

---

## 7. Bookings — Recurring

> Used in: `recurring_tab.dart`, `schedule_recurring_screen.dart`, `recurring_booking_review_screen.dart`  
> Recurring bookings repeat on selected weekdays within a start–end date range.

### 7.1 Place Recurring Booking

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/bookings/recurring`     |
| **Auth**     | `Bearer Token` required       |

**Request Body:**
```json
{
  "address_id": 1,
  "selected_days": ["Monday", "Wednesday", "Friday"],
  "time_slot": "2:30 PM",
  "start_date": "2026-02-25",
  "end_date": "2026-03-25",
  "duration": "1 hr",
  "coupon_code": null,
  "services": [
    {
      "service_id": 1,
      "quantity": 1
    }
  ],
  "total_visits": 13,
  "subtotal_per_visit": 499,
  "gst_per_visit": 89.82,
  "total_per_visit": 588.82,
  "grand_total": 7654.66
}
```

**Field Details (from `schedule_recurring_screen.dart` & `recurring_booking_review_screen.dart`):**

| Field               | Type          | Required | Description                                |
|---------------------|---------------|----------|--------------------------------------------|
| `selected_days`     | string array  | Yes      | e.g. `["Monday", "Wednesday", "Friday"]`   |
| `time_slot`         | string        | Yes      | Selected time e.g. `"2:30 PM"`             |
| `start_date`        | string        | Yes      | Format `YYYY-MM-DD`                        |
| `end_date`          | string        | Yes      | Format `YYYY-MM-DD`                        |
| `duration`          | string        | Yes      | e.g. `"1 hr"`, `"2 hr"`                   |
| `total_visits`      | int           | Yes      | Calculated from days × date range          |
| `grand_total`       | decimal       | Yes      | `total_per_visit × total_visits`           |

**Success Response `201`:**
```json
{
  "status": "success",
  "message": "Recurring booking confirmed",
  "booking": {
    "id": 103,
    "booking_type": "recurring",
    "selected_days": ["Monday", "Wednesday", "Friday"],
    "time_slot": "2:30 PM",
    "start_date": "2026-02-25",
    "end_date": "2026-03-25",
    "total_visits": 13,
    "status": "confirmed",
    "grand_total": 7654.66
  }
}
```

---

### 7.2 Edit Recurring Booking

> Used in: `recurring_booking_edit_screen.dart`

| Field        | Value                                     |
|--------------|-------------------------------------------|
| **Method**   | `PUT`                                     |
| **URL**      | `/api/bookings/recurring/{booking_id}`    |
| **Auth**     | `Bearer Token` required                   |

**Request Body:** Same as 7.1 — send only the fields being changed.

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Recurring booking updated successfully"
}
```

---

## 8. Bookings — List & Management

### 8.1 Get Bookings List

> Used in: `bookings_screen.dart` — Upcoming / Past tabs, One-time / Recurring toggle

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `GET`                         |
| **URL**      | `/api/bookings`               |
| **Auth**     | `Bearer Token` required       |

**Query Params:**

| Param    | Type   | Required | Values                          | Description              |
|----------|--------|----------|---------------------------------|--------------------------|
| `status` | string | Yes      | `upcoming` \| `past`           | Tab selection            |
| `type`   | string | No       | `one-time` \| `recurring`      | Toggle selection         |
| `page`   | int    | No       | —                               | Pagination               |
| `limit`  | int    | No       | —                               | Results per page         |

**Example:** `GET /api/bookings?status=upcoming&type=one-time`

**Success Response `200`:**
```json
{
  "status": "success",
  "bookings": [
    {
      "id": 101,
      "booking_type": "instant",
      "services": [
        {
          "name": "Deep Cleaning",
          "quantity": 1,
          "price": 499
        }
      ],
      "address": "Home - Rohini, Delhi",
      "status": "confirmed",
      "scheduled_date": null,
      "time_slot": null,
      "total": 588.82,
      "created_at": "2026-02-20T10:30:00Z"
    }
  ],
  "pagination": {
    "current_page": 1,
    "total_pages": 3,
    "total_count": 25
  }
}
```

---

### 8.2 Cancel / Delete Booking

> Used in: `bookings_screen.dart`

| Field        | Value                              |
|--------------|------------------------------------|
| **Method**   | `DELETE`                           |
| **URL**      | `/api/bookings/{booking_id}`       |
| **Auth**     | `Bearer Token` required            |

**Request Body:** None

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Booking cancelled successfully"
}
```

---

## 9. Coupons

### 9.1 Get Available Coupons

> Used in: `apply_coupon_screen.dart` — coupon list (currently 2 hardcoded coupons with `title`, `subtitle`, `code`, `terms`)

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `GET`                         |
| **URL**      | `/api/coupons`                |
| **Auth**     | `Bearer Token` required       |

**Request Body:** None

**Success Response `200`:**
```json
{
  "status": "success",
  "coupons": [
    {
      "id": 1,
      "code": "HELLO",
      "title": "Get Flat 75% off upto ₹50",
      "subtitle": "on your first transaction",
      "discount_type": "percentage",
      "discount_value": 75,
      "max_discount": 50,
      "terms": [
        "Applicable only for first time user",
        "Valid on minimum order of ₹200"
      ],
      "is_active": true,
      "expires_at": "2026-03-31"
    }
  ]
}
```

---

### 9.2 Validate / Apply Coupon

> Used in: `apply_coupon_screen.dart` — Apply button calls `_applyCouponCode(code)` which currently just pops the screen — validation not yet done via API

| Field        | Value                          |
|--------------|-------------------------------|
| **Method**   | `POST`                        |
| **URL**      | `/api/coupons/validate`       |
| **Auth**     | `Bearer Token` required       |

**Request Body:**
```json
{
  "code": "HELLO",
  "order_amount": 499
}
```

**Field Details:**

| Field          | Type    | Required | Description                              |
|----------------|---------|----------|------------------------------------------|
| `code`         | string  | Yes      | Coupon code entered/selected by user     |
| `order_amount` | decimal | Yes      | Cart subtotal before discount            |

**Success Response `200`:**
```json
{
  "status": "success",
  "message": "Coupon applied successfully",
  "coupon": {
    "code": "HELLO",
    "discount_type": "percentage",
    "discount_value": 75,
    "max_discount": 50,
    "final_discount": 50,
    "discounted_total": 449
  }
}
```

**Error Response `400`:**
```json
{
  "status": "error",
  "message": "Coupon not valid or already used"
}
```

---

## Summary Table

| #  | Method   | Endpoint                             | Screen                         | Auth | Status       |
|----|----------|--------------------------------------|--------------------------------|------|--------------|
| 1  | `POST`   | `/api/auth/login`                    | login_screen                   | No   | ✅ Done      |
| 2  | `POST`   | `/api/auth/verify-otp`               | verify_otp_screen              | No   | ❌ Pending   |
| 3  | `POST`   | `/api/auth/resend-otp`               | verify_otp_screen              | No   | ❌ Pending   |
| 4  | `GET`    | `/api/user/profile`                  | profile_screen                 | Yes  | ❌ Pending   |
| 5  | `PUT`    | `/api/user/profile`                  | edit_profile_screen            | Yes  | ❌ Pending   |
| 6  | `POST`   | `/api/user/profile/photo`            | edit_profile_screen            | Yes  | ❌ Pending   |
| 7  | `GET`    | `/api/location/search?q=`            | search_location_screen         | Yes  | ❌ Pending   |
| 8  | `GET`    | `/api/user/addresses`                | address_book_screen            | Yes  | ❌ Pending   |
| 9  | `POST`   | `/api/user/addresses`                | address_details_screen         | Yes  | ❌ Pending   |
| 10 | `PUT`    | `/api/user/addresses/{id}`           | address_details_screen         | Yes  | ❌ Pending   |
| 11 | `DELETE` | `/api/user/addresses/{id}`           | address_book_screen            | Yes  | ❌ Pending   |
| 12 | `GET`    | `/api/services`                      | home_screen                    | Yes  | ❌ Pending   |
| 13 | `GET`    | `/api/services/{id}`                 | service_detail_screen          | Yes  | ❌ Pending   |
| 14 | `POST`   | `/api/bookings/instant`              | instant_tab / cart_screen      | Yes  | ❌ Pending   |
| 15 | `POST`   | `/api/bookings/scheduled`            | scheduled_tab / cart_screen    | Yes  | ❌ Pending   |
| 16 | `POST`   | `/api/bookings/recurring`            | recurring_booking_review       | Yes  | ❌ Pending   |
| 17 | `PUT`    | `/api/bookings/recurring/{id}`       | recurring_booking_edit_screen  | Yes  | ❌ Pending   |
| 18 | `GET`    | `/api/bookings?status=&type=`        | bookings_screen                | Yes  | ❌ Pending   |
| 19 | `DELETE` | `/api/bookings/{id}`                 | bookings_screen                | Yes  | ❌ Pending   |
| 20 | `GET`    | `/api/coupons`                       | apply_coupon_screen            | Yes  | ❌ Pending   |
| 21 | `POST`   | `/api/coupons/validate`              | apply_coupon_screen            | Yes  | ❌ Pending   |

**Total: 21 endpoints — 1 implemented, 20 pending**
