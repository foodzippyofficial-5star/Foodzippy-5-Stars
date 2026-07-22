# Backend Chat API Implementation Required

**Status:** BLOCKING — Frontend chat integration waiting for backend endpoints  
**Date:** 2026-05-02  
**For:** Backend Team  

---

## Problem

Flutter frontend is attempting to use chat endpoints that either:
1. **Don't exist** on the backend (404 errors)
2. **Have authentication issues** (401 errors)

**Current errors from production logs:**
```
[API] createOrGetChat endpoint: http://184.168.98.37/api/partner/chats/create-or-get
[API] createOrGetChat status: 404  ← ENDPOINT MISSING

[API] createOrGetChat endpoint: http://184.168.98.37/api/chats/create-or-get
[API] createOrGetChat status: 401  ← INVALID TOKEN
```

---

## Required Endpoints (3 total)

### 1. Create/Get Chat — Customer (User)

**Endpoint:**
```
POST /api/chats/create-or-get
```

**Headers:**
```http
Authorization: Bearer <user_token>
Content-Type: application/json
Accept: application/json
Host: api.prontobe.com  (when using IP base)
```

**Request Body — user_partner type:**
```json
{
  "type": "user_partner",
  "partner_id": 1,
  "job_id": 12
}
```

**Request Body — user_admin type:**
```json
{
  "type": "user_admin",
  "admin_id": 1
}
```

**Validation Rules:**
- `job_id` must exist in `bookings` table
- Booking must belong to authenticated user
- Booking status must be `accepted`
- `partner_id` must match booking's `partner_id`
- `admin_id` is optional (defaults to 1)

**Response — 200 OK:**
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
      "photo": "https://api.prontobe.com/storage/..."
    },
    "created_at": "2026-05-02T10:19:41.000000Z",
    "updated_at": "2026-05-02T10:19:41.000000Z"
  }
}
```

**Error Response — 400/403/422:**
```json
{
  "success": false,
  "errors": ["Job must be accepted by the partner before chat"]
}
```

---

### 2. Create/Get Chat — Partner

**Endpoint:**
```
POST /api/partner/chats/create-or-get
```

**Headers:**
```http
Authorization: Bearer <partner_token>
Content-Type: application/json
Accept: application/json
Host: api.prontobe.com  (when using IP base)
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
- `job_id` must exist in `bookings` table
- Partner must be assigned to this booking
- Booking status must be `accepted`
- `user_id` must match booking's user

**Response — 200 OK:**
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

### 3. Get Chat Messages

**Endpoint — Customer:**
```
GET /api/chats/{chat_id}/messages?page=1&limit=50
```

**Endpoint — Partner:**
```
GET /api/partner/chats/{chat_id}/messages?page=1&limit=50
```

**Headers:**
```http
Authorization: Bearer <user_or_partner_token>
Accept: application/json
Host: api.prontobe.com  (when using IP base)
```

**Query Parameters:**
- `page` (int, default 1)
- `limit` (int, default 50, max 100)

**Authorization Check:**
- User can only fetch messages from chats where they are a participant
- Partner can only fetch messages from chats where they are a participant

**Response — 200 OK:**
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

**Error Response — 403:**
```json
{
  "success": false,
  "errors": ["Unauthorized access to this chat"]
}
```

---

### 4. Send Message

**Endpoint — Customer:**
```
POST /api/chats/{chat_id}/messages
```

**Endpoint — Partner:**
```
POST /api/partner/chats/{chat_id}/messages
```

**Headers:**
```http
Authorization: Bearer <user_or_partner_token>
Content-Type: application/json
Accept: application/json
Host: api.prontobe.com  (when using IP base)
```

**Request Body — Text Message:**
```json
{
  "message": "Hello from customer",
  "message_type": "text"
}
```

**Request Body — Image Message:**
```
Content-Type: multipart/form-data

Fields:
- message: (optional caption)
- message_type: "image"
- file: (image file, max 5MB)
```

**Authorization Check:**
- User can only send to chats where they are participant
- Partner can only send to chats where they are participant

**Response — 200 OK:**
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

## Database Schema

### Table: `chats`
```sql
CREATE TABLE chats (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  type ENUM('user_partner', 'user_admin') NOT NULL,
  user_id BIGINT NOT NULL,           -- FK to users.id
  partner_id BIGINT,                 -- FK to partners.id (null if user_admin)
  admin_id BIGINT,                   -- FK to admins.id (null if user_partner)
  job_id BIGINT,                     -- FK to bookings.id
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW() ON UPDATE NOW(),
  
  UNIQUE KEY unique_user_partner (user_id, partner_id, job_id),
  UNIQUE KEY unique_user_admin (user_id, admin_id),
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (partner_id) REFERENCES partners(id),
  FOREIGN KEY (admin_id) REFERENCES admins(id),
  FOREIGN KEY (job_id) REFERENCES bookings(id)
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
  created_at TIMESTAMP DEFAULT NOW(),
  updated_at TIMESTAMP DEFAULT NOW() ON UPDATE NOW(),
  
  FOREIGN KEY (chat_id) REFERENCES chats(id) ON DELETE CASCADE,
  INDEX (chat_id, created_at),
  INDEX (sender_id)
);
```

---

## WebSocket Broadcasting (Laravel Reverb)

**After message is saved**, broadcast on private channel:

```php
// In SendMessageEvent (or similar)
broadcast(new MessageSent($message))
  ->toOthers();

// Channel definition in routes/channels.php
Broadcast::channel('chat.{chatId}', function ($user, $chatId) {
  // Check if user or partner is participant in chat $chatId
  return $user->can('view', Chat::findOrFail($chatId));
});

// Event payload must include complete message object:
{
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
```

**IMPORTANT:** Use `.toOthers()` — the sender updates UI from HTTP response, not WebSocket.

---

## Authentication Token Issue

**Frontend received 401 error:**
```
Authorization: Bearer <user_token>
Response: {"success":false,"message":"Unauthorized - invalid token"}
```

**Possible causes:**
1. Token is expired
2. Token was never valid
3. Token format is incorrect
4. User record was deleted
5. Middleware is too strict

**Action:**
- Verify user token is being generated correctly during login
- Check token TTL/expiration settings
- Verify `api_token` column exists in `users` table
- Verify middleware `auth:user` vs `auth:api` is configured correctly

---

## Implementation Checklist

- [ ] Create `chats` table with schema above
- [ ] Create `messages` table with schema above
- [ ] Implement `POST /api/chats/create-or-get` endpoint
- [ ] Implement `POST /api/partner/chats/create-or-get` endpoint
- [ ] Implement `GET /api/chats/{chat_id}/messages` endpoint
- [ ] Implement `GET /api/partner/chats/{chat_id}/messages` endpoint
- [ ] Implement `POST /api/chats/{chat_id}/messages` endpoint
- [ ] Implement `POST /api/partner/chats/{chat_id}/messages` endpoint
- [ ] Configure broadcast event for message.sent
- [ ] Configure private channel auth in routes/channels.php
- [ ] Test all endpoints with Postman
- [ ] Verify token generation during login
- [ ] Add to routes/api.php and routes/partner.php
- [ ] Test with Flutter app

---

## Reference

Full integration guide: See `FLUTTER_REVERB_WEBSOCKET_GUIDE.md`

**Section 5:** Customer endpoints  
**Section 6:** Partner endpoints  
**Section 7.2:** WebSocket event payload  
**Section 9:** Troubleshooting checklist  

---

## Questions?

Coordinate with frontend team (@nikhilaselea) once endpoints are ready for testing.

