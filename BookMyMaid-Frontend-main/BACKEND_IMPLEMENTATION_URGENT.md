# 🚨 BACKEND IMPLEMENTATION URGENT — Chat API Endpoints Required

**Status:** BLOCKING FEATURE  
**Priority:** 🔴 CRITICAL  
**Timeline:** Required before user-partner chat can work  
**Date:** 2026-05-02  

---

## Overview

Frontend team has completed chat UI and WebSocket integration. **Backend chat API is missing entirely (0% implemented).** Flutter app will crash gracefully with 404 errors on all chat operations.

**This document contains:**
- ✅ Exact endpoint specifications (copy-paste ready)
- ✅ Complete SQL schema
- ✅ Request/response examples
- ✅ Validation rules
- ✅ WebSocket broadcasting setup
- ✅ Implementation checklist

**Estimated Backend Work:** 4-6 hours for experienced Laravel developer

---

## Quick Start Checklist

- [ ] Create `chats` and `messages` tables (SQL provided below)
- [ ] Implement 6 REST endpoints (exact specs provided)
- [ ] Setup Reverb broadcasting event
- [ ] Configure private channel authorization
- [ ] Test with Postman (contract provided)
- [ ] Verify token generation (currently returning invalid tokens)

---

## Database Schema (SQL)

### Table: `chats`

```sql
CREATE TABLE chats (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  type ENUM('user_partner', 'user_admin') NOT NULL,
  user_id BIGINT NOT NULL,
  partner_id BIGINT,
  admin_id BIGINT,
  job_id BIGINT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  -- Prevent duplicate chats between same participants
  UNIQUE KEY unique_user_partner (user_id, partner_id, job_id),
  UNIQUE KEY unique_user_admin (user_id, admin_id),
  
  -- Foreign keys
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (partner_id) REFERENCES partners(id) ON DELETE CASCADE,
  FOREIGN KEY (admin_id) REFERENCES admins(id) ON DELETE CASCADE,
  FOREIGN KEY (job_id) REFERENCES bookings(id) ON DELETE CASCADE,
  
  -- Indexes for queries
  INDEX idx_user (user_id),
  INDEX idx_partner (partner_id),
  INDEX idx_job (job_id),
  INDEX idx_created (created_at)
);
```

### Table: `messages`

```sql
CREATE TABLE messages (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  chat_id BIGINT NOT NULL,
  sender_id BIGINT NOT NULL,
  sender_type ENUM('user', 'partner', 'admin') NOT NULL,
  sender_name VARCHAR(255),
  sender_photo VARCHAR(255),
  message LONGTEXT,
  message_type ENUM('text', 'image') DEFAULT 'text',
  file_url VARCHAR(255),
  is_read BOOLEAN DEFAULT FALSE,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  -- Foreign key
  FOREIGN KEY (chat_id) REFERENCES chats(id) ON DELETE CASCADE,
  
  -- Indexes for pagination queries
  INDEX idx_chat_created (chat_id, created_at),
  INDEX idx_sender (sender_id),
  INDEX idx_is_read (is_read)
);
```

---

## REST API Endpoints (6 Required)

### 1️⃣ CREATE OR GET CHAT — Customer

**Endpoint:**
```
POST /api/chats/create-or-get
```

**Authentication:**
```http
Authorization: Bearer <user_token>
Content-Type: application/json
Accept: application/json
Host: api.prontobe.com
```

**Request — Type: user_partner**
```json
{
  "type": "user_partner",
  "partner_id": 1,
  "job_id": 12
}
```

**Request — Type: user_admin**
```json
{
  "type": "user_admin",
  "admin_id": 1
}
```

**Validation Rules:**
```
- user_id: from authenticated user (via token)
- type: must be 'user_partner' or 'user_admin'
- job_id: must belong to authenticated user's booking
- booking.status: must be 'accepted'
- booking.partner_id: must match request partner_id
- admin_id: optional, defaults to 1 if omitted
```

**Response — 200 OK (new or existing chat)**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "type": "user_partner",
    "user_id": 6,
    "partner_id": 1,
    "admin_id": null,
    "job_id": 12,
    "other_participant": {
      "id": 1,
      "name": "Partner Name",
      "photo": "https://api.prontobe.com/storage/profile_photos/..."
    },
    "created_at": "2026-05-02T10:19:41.000000Z",
    "updated_at": "2026-05-02T10:19:41.000000Z"
  }
}
```

**Error Response — 400/403/422**
```json
{
  "success": false,
  "errors": ["Job must be accepted by the partner before chat"]
}
```

---

### 2️⃣ CREATE OR GET CHAT — Partner

**Endpoint:**
```
POST /api/partner/chats/create-or-get
```

**Authentication:**
```http
Authorization: Bearer <partner_token>
Content-Type: application/json
Accept: application/json
Host: api.prontobe.com
```

**Request Body:**
```json
{
  "type": "user_partner",
  "user_id": 6,
  "job_id": 12
}
```

**Validation Rules:**
```
- partner_id: from authenticated partner (via token)
- user_id: must belong to booking
- job_id: partner must be assigned to this booking
- booking.status: must be 'accepted'
```

**Response — 200 OK**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "type": "user_partner",
    "user_id": 6,
    "partner_id": 5,
    "admin_id": null,
    "job_id": 12,
    "other_participant": {
      "id": 6,
      "name": "Customer Name",
      "photo": "https://api.prontobe.com/storage/..."
    },
    "created_at": "2026-05-02T10:19:41.000000Z",
    "updated_at": "2026-05-02T10:19:41.000000Z"
  }
}
```

---

### 3️⃣ GET MESSAGES — Customer

**Endpoint:**
```
GET /api/chats/{chat_id}/messages?page=1&limit=50
```

**Authentication:**
```http
Authorization: Bearer <user_token>
Accept: application/json
Host: api.prontobe.com
```

**Query Parameters:**
```
page: int (default: 1)
limit: int (default: 50, max: 100)
```

**Validation:**
```
- user must be participant in chat_id
- return 403 if unauthorized
```

**Response — 200 OK**
```json
{
  "success": true,
  "data": {
    "messages": [
      {
        "id": 20,
        "chat_id": 1,
        "sender_id": 6,
        "sender_type": "user",
        "sender_name": "Rohan",
        "sender_photo": null,
        "message": "Hello",
        "message_type": "text",
        "file_url": null,
        "is_read": false,
        "created_at": "2026-05-02T11:05:00.000000Z"
      }
    ],
    "pagination": {
      "current_page": 1,
      "last_page": 3,
      "per_page": 50,
      "total": 120
    }
  }
}
```

---

### 4️⃣ GET MESSAGES — Partner

**Endpoint:**
```
GET /api/partner/chats/{chat_id}/messages?page=1&limit=50
```

**Same as above but with partner authentication and authorization**

---

### 5️⃣ SEND MESSAGE — Customer

**Endpoint:**
```
POST /api/chats/{chat_id}/messages
```

**Authentication:**
```http
Authorization: Bearer <user_token>
Content-Type: application/json
Accept: application/json
Host: api.prontobe.com
```

**Request — Text Message:**
```json
{
  "message": "Hello from customer",
  "message_type": "text"
}
```

**Request — Image Message:**
```
Content-Type: multipart/form-data

Fields:
- message: (optional caption)
- message_type: "image"
- file: (image binary, max 5MB)
```

**Validation:**
```
- user must be participant in chat
- message required for text messages
- file required for image messages (max 5MB, must be image)
```

**Response — 200 OK**
```json
{
  "success": true,
  "data": {
    "id": 21,
    "chat_id": 1,
    "sender_id": 6,
    "sender_type": "user",
    "sender_name": "Rohan",
    "sender_photo": null,
    "message": "Hello from customer",
    "message_type": "text",
    "file_url": null,
    "is_read": false,
    "created_at": "2026-05-02T11:10:00.000000Z"
  }
}
```

---

### 6️⃣ SEND MESSAGE — Partner

**Endpoint:**
```
POST /api/partner/chats/{chat_id}/messages
```

**Same as above but with partner authentication**

---

## WebSocket Broadcasting (Reverb)

**After saving a message to database:**

### Event Class: `App\Events\SendMessageEvent`

```php
<?php

namespace App\Events;

use Illuminate\Broadcasting\Channel;
use Illuminate\Broadcasting\InteractsWithSockets;
use Illuminate\Broadcasting\PrivateChannel;
use Illuminate\Contracts\Broadcasting\ShouldBroadcast;
use Illuminate\Foundation\Events\Dispatchable;
use Illuminate\Queue\SerializesModels;

class SendMessageEvent implements ShouldBroadcast
{
    use Dispatchable, InteractsWithSockets, SerializesModels;

    public $message;

    public function __construct($message)
    {
        $this->message = $message;
    }

    public function broadcastOn(): array
    {
        return [
            new PrivateChannel('chat.' . $this->message->chat_id),
        ];
    }

    public function broadcastAs(): string
    {
        return 'message.sent';
    }

    public function broadcastWith(): array
    {
        return [
            'id' => $this->message->id,
            'chat_id' => $this->message->chat_id,
            'sender_id' => $this->message->sender_id,
            'sender_type' => $this->message->sender_type,
            'sender_name' => $this->message->sender_name,
            'sender_photo' => $this->message->sender_photo,
            'message' => $this->message->message,
            'message_type' => $this->message->message_type,
            'file_url' => $this->message->file_url,
            'is_read' => $this->message->is_read,
            'created_at' => $this->message->created_at,
        ];
    }
}
```

**Important:** Use `.toOthers()` so sender doesn't receive their own message on WebSocket:

```php
broadcast(new SendMessageEvent($message))->toOthers();
```

### Private Channel Authorization: `routes/channels.php`

```php
Broadcast::channel('chat.{chatId}', function ($user, $chatId) {
    $chat = \App\Models\Chat::find($chatId);
    
    if (!$chat) {
        return false;
    }
    
    // User is participant
    if ($user->id === $chat->user_id) {
        return ['id' => $user->id];
    }
    
    // Partner is participant
    if (isset($user->partner_id) && $user->partner_id === $chat->partner_id) {
        return ['id' => $user->id];
    }
    
    // Admin is participant
    if (isset($user->admin_id) && $user->admin_id === $chat->admin_id) {
        return ['id' => $user->id];
    }
    
    return false;
});
```

---

## Testing Checklist

### Postman Test Cases

**1. Create User-Partner Chat**
```
POST http://184.168.98.37/api/chats/create-or-get
Headers: Authorization: Bearer <valid_user_token>, Host: api.prontobe.com
Body: { "type": "user_partner", "partner_id": 1, "job_id": 12 }
Expected: 200 OK with chat object
```

**2. Create Partner Chat (same endpoint, different token)**
```
POST http://184.168.98.37/api/partner/chats/create-or-get
Headers: Authorization: Bearer <valid_partner_token>, Host: api.prontobe.com
Body: { "type": "user_partner", "user_id": 6, "job_id": 12 }
Expected: 200 OK with chat object
```

**3. Get Messages**
```
GET http://184.168.98.37/api/chats/1/messages?limit=20
Headers: Authorization: Bearer <token>, Host: api.prontobe.com
Expected: 200 OK with paginated messages
```

**4. Send Text Message**
```
POST http://184.168.98.37/api/chats/1/messages
Headers: Authorization: Bearer <token>, Host: api.prontobe.com, Content-Type: application/json
Body: { "message": "Test message", "message_type": "text" }
Expected: 200 OK with message object
```

**5. Verify WebSocket Event**
```
- Open Reverb WebSocket connection (ws://184.168.98.37:8081)
- Subscribe to private-chat.1 channel (with auth)
- Send message via POST endpoint
- Should receive message.sent event within 100ms
```

---

## Token Issue (401 Error)

**Current Status:** User token returns 401 "invalid token"

**Debug checklist:**
- [ ] Verify token is generated during login (`POST /api/auth/verify-otp`)
- [ ] Check if `api_token` column exists in `users` table
- [ ] Verify token format (should be random string, 64+ chars)
- [ ] Check `auth:api` middleware configuration
- [ ] Verify token doesn't have expiration set
- [ ] Test with Postman using known valid token

**From Flutter logs:**
```
Bearer Token: partner_Vjhtu0Gtpv3NB5fNmjfG9Uu9RK4iU5uiJdG5nr2QTCa1ucMjjV5EkRsrEfLk
Status: 401
Message: "Unauthorized - invalid token"
```

**Action:** Verify this token works on other auth-protected endpoints like `/api/partner/profile`

---

## Implementation Estimate

| Task | Estimate |
|------|----------|
| Create database tables | 15 min |
| Implement 6 endpoints | 2-3 hours |
| Setup broadcasting event | 30 min |
| Test all endpoints | 1 hour |
| Fix token issue | 30 min |
| **TOTAL** | **4-5 hours** |

---

## Deliverables (When Complete)

1. ✅ All 6 endpoints return 200 OK for valid requests
2. ✅ Proper validation (return 400/403/422 for invalid requests)
3. ✅ WebSocket broadcasts `message.sent` event
4. ✅ Messages persisted in database
5. ✅ Token authentication working (401 resolved)
6. ✅ Passed Postman test cases
7. ✅ Endpoints callable from Flutter app

---

## Contact / Questions

**Frontend Team:** @nikhilaselea  
**Reference Documents:**
- `FLUTTER_REVERB_WEBSOCKET_GUIDE.md` — Full integration guide
- `FRONTEND_COMPLIANCE_CHECKLIST.md` — Frontend status

---

## BLOCKING ITEMS

🚨 **Chat cannot function until:**
- [ ] Both create-or-get endpoints deployed
- [ ] Message send/fetch endpoints deployed
- [ ] WebSocket broadcasting configured
- [ ] Token generation fixed

**ETA Needed:** When can backend team have this ready for QA?

---

**Document Version:** v1.0 — 2026-05-02  
**Priority:** CRITICAL — Blocks user-partner communication feature
