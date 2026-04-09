# Dynamic Links - Backend & Technical Deep Dive

## Backend API Endpoint Implementation

### API Endpoint: Address Storage

**Endpoint Details:**
- **Path:** `eapi/e_address_user.php`
- **Full URL:** `http://zippy.truebasket.in/web.foodzippy.co/eapi/e_address_user.php`
- **Method:** POST
- **Content-Type:** application/json

### Complete Request/Response Lifecycle

#### Request Format

```http
POST /eapi/e_address_user.php HTTP/1.1
Host: zippy.truebasket.in
Content-Type: application/json
Content-Length: 234

{
  "uid": "12345",
  "address": "Sector 62, Noida",
  "houseno": "101",
  "apartment": "Tower A",
  "type": "Home",
  "lat_map": 28.5355,
  "long_map": 77.3910,
  "aid": "0"
}
```

#### Request Parameters Schema

```javascript
{
  uid:      String    // User ID (required) - from SessionManager
  address:  String    // Full address text (required)
  houseno:  String    // House/Building number (required)
  apartment: String   // Apartment/Unit/Landmark (required)
  type:     String    // "Home" | "Office" | "Other" (required)
  lat_map:  Float     // Latitude coordinate (required)
  long_map: Float     // Longitude coordinate (required)
  aid:      String    // Address ID - "0" for new, existing ID for update
}
```

#### Success Response

```json
HTTP/1.1 200 OK
Content-Type: application/json

{
  "result": "true",
  "responseMsg": "Address saved successfully",
  "aid": "2024"
}
```

#### Error Response

```json
HTTP/1.1 400 Bad Request
Content-Type: application/json

{
  "result": "false",
  "responseMsg": "Missing required fields"
}
```

---

## Complete Backend Implementation

### PHP Backend Code

#### File: `web.foodzippy.co/eapi/e_address_user.php`

```php
<?php
/*
 * Endpoint: e_address_user.php
 * Purpose: Save/Update user delivery addresses from deep links
 * 
 * Request JSON:
 * {
 *   "uid": "user_id",
 *   "address": "Full Address",
 *   "houseno": "House No",
 *   "apartment": "Apartment",
 *   "type": "Home|Office|Other",
 *   "lat_map": 28.5355,
 *   "long_map": 77.3910,
 *   "aid": "0" (for new) or address_id (for update)
 * }
 */

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');
header('Content-Type: application/json');

// Handle preflight requests
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit();
}

// Only accept POST requests
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(array("result" => "false", "responseMsg" => "Method not allowed"));
    exit;
}

// Get JSON input
$json = file_get_contents('php://input');
$data = json_decode($json, true);

if ($data === null) {
    http_response_code(400);
    echo json_encode(array("result" => "false", "responseMsg" => "Invalid JSON format"));
    exit;
}

// Validate required fields
$required_fields = ['uid', 'address', 'houseno', 'apartment', 'type', 'lat_map', 'long_map'];
foreach ($required_fields as $field) {
    if (!isset($data[$field]) || trim($data[$field]) === '') {
        http_response_code(400);
        echo json_encode(array(
            "result" => "false",
            "responseMsg" => "Missing required field: " . $field
        ));
        exit;
    }
}

// Sanitize and validate input
$uid = intval($data['uid']);  // Cast to int for security
$address = trim($data['address']);
$houseno = trim($data['houseno']);
$apartment = trim($data['apartment']);
$type = trim($data['type']);
$lat_map = floatval($data['lat_map']);
$long_map = floatval($data['long_map']);
$aid = isset($data['aid']) ? intval($data['aid']) : 0;

// Validate address type
$valid_types = array('Home', 'Office', 'Other');
if (!in_array($type, $valid_types)) {
    http_response_code(400);
    echo json_encode(array(
        "result" => "false",
        "responseMsg" => "Invalid address type. Must be: Home, Office, or Other"
    ));
    exit;
}

// Validate coordinates range
if ($lat_map < -90 || $lat_map > 90 || $long_map < -180 || $long_map > 180) {
    http_response_code(400);
    echo json_encode(array(
        "result" => "false",
        "responseMsg" => "Invalid coordinates. Lat must be between -90 and 90, Lng between -180 and 180"
    ));
    exit;
}

// Database connection with error handling
require_once('database_config.php');

$conn = new mysqli(DB_HOST, DB_USER, DB_PASSWORD, DB_NAME);

if ($conn->connect_error) {
    http_response_code(500);
    echo json_encode(array(
        "result" => "false",
        "responseMsg" => "Database connection failed"
    ));
    error_log("DB Connect Error: " . $conn->connect_error);
    exit;
}

// Set charset to UTF-8
$conn->set_charset("utf8");

// Verify user exists
$user_check_query = "SELECT id FROM users WHERE id = ?";
$stmt_check = $conn->prepare($user_check_query);

if (!$stmt_check) {
    http_response_code(500);
    echo json_encode(array("result" => "false", "responseMsg" => "Database error"));
    error_log("Prepare Error: " . $conn->error);
    exit;
}

$stmt_check->bind_param("i", $uid);
$stmt_check->execute();
$result_check = $stmt_check->get_result();

if ($result_check->num_rows === 0) {
    http_response_code(401);
    echo json_encode(array("result" => "false", "responseMsg" => "User not found"));
    $stmt_check->close();
    $conn->close();
    exit;
}

$stmt_check->close();

// Determine if insert or update
$response_aid = $aid;

if ($aid == 0) {
    // INSERT new address
    $insert_query = "INSERT INTO addresses 
                     (uid, address, houseno, apartment, type, lat_map, long_map, is_default, created_at, updated_at) 
                     VALUES (?, ?, ?, ?, ?, ?, ?, 0, NOW(), NOW())";
    
    $stmt = $conn->prepare($insert_query);
    
    if (!$stmt) {
        http_response_code(500);
        echo json_encode(array("result" => "false", "responseMsg" => "Database error"));
        error_log("Insert Prepare Error: " . $conn->error);
        exit;
    }
    
    $stmt->bind_param("issssdd", $uid, $address, $houseno, $apartment, $type, $lat_map, $long_map);
    
    if ($stmt->execute()) {
        $response_aid = $conn->insert_id;
        error_log("Address inserted successfully. ID: " . $response_aid . " for user: " . $uid);
        echo json_encode(array(
            "result" => "true",
            "responseMsg" => "Address saved successfully",
            "aid" => $response_aid
        ));
    } else {
        http_response_code(500);
        echo json_encode(array("result" => "false", "responseMsg" => "Failed to insert address"));
        error_log("Execute Error on Insert: " . $stmt->error);
    }
    
    $stmt->close();
    
} else {
    // UPDATE existing address
    $update_query = "UPDATE addresses 
                     SET address=?, houseno=?, apartment=?, type=?, lat_map=?, long_map=?, updated_at=NOW()
                     WHERE id=? AND uid=?";
    
    $stmt = $conn->prepare($update_query);
    
    if (!$stmt) {
        http_response_code(500);
        echo json_encode(array("result" => "false", "responseMsg" => "Database error"));
        error_log("Update Prepare Error: " . $conn->error);
        exit;
    }
    
    $stmt->bind_param("ssssdiii", $address, $houseno, $apartment, $type, $lat_map, $long_map, $aid, $uid);
    
    if ($stmt->execute()) {
        if ($stmt->affected_rows > 0) {
            error_log("Address updated successfully. ID: " . $aid . " for user: " . $uid);
            echo json_encode(array(
                "result" => "true",
                "responseMsg" => "Address updated successfully",
                "aid" => $aid
            ));
        } else {
            http_response_code(404);
            echo json_encode(array("result" => "false", "responseMsg" => "Address not found or no changes made"));
        }
    } else {
        http_response_code(500);
        echo json_encode(array("result" => "false", "responseMsg" => "Failed to update address"));
        error_log("Execute Error on Update: " . $stmt->error);
    }
    
    $stmt->close();
}

$conn->close();

?>
```

#### Database Configuration (`database_config.php`)

```php
<?php
// Database credentials
define('DB_HOST', 'localhost');
define('DB_USER', 'db_user');
define('DB_PASSWORD', 'secure_password');
define('DB_NAME', 'foodzippy_db');

// Error reporting for development (disable in production)
error_reporting(E_ALL);
ini_set('display_errors', 0);  // Don't display errors to client
ini_set('log_errors', 1);
ini_set('error_log', '/var/log/php/errors.log');
?>
```

### Database Schema

#### Table: `addresses`

```sql
CREATE TABLE `addresses` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `uid` INT NOT NULL,
  `address` VARCHAR(500) NOT NULL COMMENT 'Full address text',
  `houseno` VARCHAR(100) NOT NULL COMMENT 'House/Building number',
  `apartment` VARCHAR(100) NOT NULL COMMENT 'Apartment/Landmark',
  `type` ENUM('Home', 'Office', 'Other') DEFAULT 'Home',
  `lat_map` DECIMAL(10, 8) NOT NULL,
  `long_map` DECIMAL(11, 8) NOT NULL,
  `is_default` BOOLEAN DEFAULT FALSE,
  `status` ENUM('active', 'inactive') DEFAULT 'active',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  -- Indexes for performance
  KEY `idx_uid` (`uid`),
  KEY `idx_user_type` (`uid`, `type`),
  CONSTRAINT `fk_user` FOREIGN KEY (`uid`) REFERENCES `users`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create indexes for location-based queries
CREATE SPATIAL INDEX `idx_coordinates` ON `addresses` (POINT(lat_map, long_map));
```

#### Table: `users` (Required FK)

```sql
CREATE TABLE `users` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `name` VARCHAR(255) NOT NULL,
  `email` VARCHAR(255) UNIQUE,
  `phone` VARCHAR(20) UNIQUE,
  `password` VARCHAR(255),
  `profile_pic` VARCHAR(500),
  `status` ENUM('active', 'inactive', 'banned') DEFAULT 'active',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## Android Implementation Details

### Retrofit API Interface

```java
// File: UserService.java
public interface UserService {
    
    /**
     * Save or update user address from deep link
     * @param requestBody JSON containing address data
     * @return Response with result status
     */
    @POST(APIClient.APPEND_URL + "e_address_user.php")
    Call<JsonObject> addressAdd(@Body RequestBody requestBody);
    
    /**
     * Get list of addresses for user
     * @param requestBody JSON with uid
     * @return List of addresses
     */
    @POST(APIClient.APPEND_URL + "e_address_list.php")
    Call<JsonObject> addressList(@Body RequestBody requestBody);
}
```

### API Response Model

```java
// File: models/AddressResponse.java
import com.google.gson.annotations.SerializedName;

public class AddressResponse {
    
    @SerializedName("result")
    private String result;  // "true" or "false"
    
    @SerializedName("responseMsg")
    private String responseMsg;
    
    @SerializedName("aid")
    private String aid;  // Address ID
    
    // Getters and setters
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    
    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String responseMsg) { this.responseMsg = responseMsg; }
    
    public String getAid() { return aid; }
    public void setAid(String aid) { this.aid = aid; }
}
```

### Complete Android Flow with Error Handling

```java
// File: DeepLinkAddressActivity.java (Detailed)

private void saveAddressFromDeepLink() {
    // Validate user
    if (user == null || TextUtils.isEmpty(user.getId())) {
        Toast.makeText(this, "Please login to save address", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, LoginActivity.class));
        return;
    }

    // Get form data
    String addressText = edAddress.getText().toString().trim();
    String houseNo = edHouseNo.getText().toString().trim();
    String apartment = edApartment.getText().toString().trim();

    // Validation
    if (TextUtils.isEmpty(addressText)) {
        edAddress.setError("Address is required");
        edAddress.requestFocus();
        return;
    }
    if (TextUtils.isEmpty(houseNo)) {
        edHouseNo.setError("House number is required");
        edHouseNo.requestFocus();
        return;
    }
    if (TextUtils.isEmpty(apartment)) {
        edApartment.setError("Apartment/Landmark is required");
        edApartment.requestFocus();
        return;
    }

    // Validate coordinates
    if (latitude == 0.0 && longitude == 0.0) {
        Toast.makeText(this, "Invalid location from link", Toast.LENGTH_SHORT).show();
        return;
    }

    // Show progress
    custPrograssbar.prograssCreate(this);

    try {
        // Build JSON request body
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("uid", user.getId());
        jsonObject.put("address", addressText);
        jsonObject.put("houseno", houseNo);
        jsonObject.put("apartment", apartment);
        jsonObject.put("type", selectedType);    // "Home", "Office", "Other"
        jsonObject.put("lat_map", latitude);
        jsonObject.put("long_map", longitude);
        jsonObject.put("aid", "0");              // 0 = New address

        Log.d("AddressSave", "Request: " + jsonObject.toString());

        // Create request body
        RequestBody bodyRequest = RequestBody.create(
                MediaType.parse("application/json"),
                jsonObject.toString());

        // Make API call
        Call<JsonObject> call = APIClient.getInterface().addressAdd(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");

    } catch (JSONException e) {
        custPrograssbar.closePrograssBar();
        Log.e("AddressSave", "JSON error", e);
        Toast.makeText(this, "Error preparing data", Toast.LENGTH_SHORT).show();
    } catch (Exception e) {
        custPrograssbar.closePrograssBar();
        Log.e("AddressSave", "Unexpected error", e);
        Toast.makeText(this, "Unable to save address", Toast.LENGTH_SHORT).show();
    }
}

@Override
public void callback(JsonObject result, String callNo) {
    try {
        custPrograssbar.closePrograssBar();

        if ("1".equalsIgnoreCase(callNo)) {
            Log.d("AddressSave", "Response: " + result.toString());

            // Parse response
            Home home = new Gson().fromJson(result.toString(), Home.class);

            if (home != null && "true".equalsIgnoreCase(home.getResult())) {
                // Success - create local model
                MyAddress savedAddress = new MyAddress();
                savedAddress.setAddress(edAddress.getText().toString().trim());
                savedAddress.setHno(edHouseNo.getText().toString().trim());
                savedAddress.setLandmark(edApartment.getText().toString().trim());
                savedAddress.setType(selectedType);
                savedAddress.setLatMap(String.valueOf(latitude));
                savedAddress.setLongMap(String.valueOf(longitude));
                
                // Save to session (local storage)
                sessionManager.setAddress(savedAddress);

                Toast.makeText(this, "Address saved successfully", Toast.LENGTH_SHORT).show();
                
                // Navigate to next screen
                startActivity(new Intent(this, DeliveryLocationActivity.class));
                finish();

            } else {
                // Error response from server
                String errorMsg = home != null ? home.getResponseMsg() : "Unable to save address";
                Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show();
                Log.e("AddressSave", "Server error: " + errorMsg);
            }
        }
    } catch (Exception e) {
        Log.e("AddressSave", "Callback error", e);
        Toast.makeText(this, "Something went wrong", Toast.LENGTH_SHORT).show();
    }
}
```

---

## API Testing Guide

### Using cURL

```bash
# Test endpoint directly
curl -X POST http://localhost/web.foodzippy.co/eapi/e_address_user.php \
  -H "Content-Type: application/json" \
  -d '{
    "uid": 12345,
    "address": "Sector 62, Noida",
    "houseno": "101",
    "apartment": "Tower A",
    "type": "Home",
    "lat_map": 28.5355,
    "long_map": 77.3910,
    "aid": 0
  }'
```

### Using Postman

1. **Create new POST request**
   - URL: `http://zippy.truebasket.in/web.foodzippy.co/eapi/e_address_user.php`
   - Method: `POST`

2. **Headers tab**
   ```
   Content-Type: application/json
   ```

3. **Body tab** (raw JSON)
   ```json
   {
     "uid": 12345,
     "address": "Sector 62, Noida",
     "houseno": "101",
     "apartment": "Tower A",
     "type": "Home",
     "lat_map": 28.5355,
     "long_map": 77.3910,
     "aid": 0
   }
   ```

4. **Click Send**

### Expected Responses

**Success (200 OK):**
```json
{
  "result": "true",
  "responseMsg": "Address saved successfully",
  "aid": "2024"
}
```

**Validation Error (400):**
```json
{
  "result": "false",
  "responseMsg": "Missing required field: address"
}
```

**User Not Found (401):**
```json
{
  "result": "false",
  "responseMsg": "User not found"
}
```

---

## Security Considerations

### Input Validation

1. **Type Casting**
   ```php
   $uid = intval($data['uid']);           // String → Int
   $lat_map = floatval($data['lat_map']); // String → Float
   ```

2. **Range Validation**
   ```php
   if ($lat_map < -90 || $lat_map > 90) {
       // Invalid latitude
   }
   ```

3. **String Length Limits**
   ```php
   if (strlen($address) > 500) {
       // Address too long
   }
   ```

### SQL Injection Prevention

✅ **Good** - Uses prepared statements:
```php
$stmt = $conn->prepare("INSERT INTO addresses VALUES (?, ?, ?, ?)");
$stmt->bind_param("isss", $uid, $addr, $type, $date);
```

❌ **Bad** - String concatenation:
```php
$query = "INSERT INTO addresses VALUES ($uid, '$addr', '$type', '$date')";
// Vulnerable to SQL injection
```

### User Authorization

Always verify user owns the resource:
```php
// Before updating address
$verify_query = "SELECT id FROM addresses WHERE id=? AND uid=?";
$stmt = $conn->prepare($verify_query);
$stmt->bind_param("ii", $address_id, $user_id);
$stmt->execute();
if ($stmt->num_rows === 0) {
    // User doesn't own this address
}
```

### HTTPS Enforcement

```php
if (empty($_SERVER['HTTPS']) || $_SERVER['HTTPS'] === 'off') {
    header('Location: https://' . $_SERVER['HTTP_HOST'] . $_SERVER['REQUEST_URI']);
    exit;
}
```

### Rate Limiting

```php
// Simple rate limiting
$ip = $_SERVER['REMOTE_ADDR'];
$cache_key = "api_requests_" . $ip;

// Store requests in Redis/Memcached
// If > 100 requests per minute, return 429
```

---

## Monitoring & Logging

### Log Important Events

```php
// Log successful address save
error_log(date('Y-m-d H:i:s') . " | ADDRESS_SAVED | uid: " . $uid . " | aid: " . $response_aid);

// Log validation errors
error_log(date('Y-m-d H:i:s') . " | VALIDATION_ERROR | Error: Missing field");

// Log database errors
error_log(date('Y-m-d H:i:s') . " | DB_ERROR | " . $conn->error);
```

### Query Performance

Monitor slow queries:
```php
// Measure execution time
$start_time = microtime(true);

// ... execute query ...

$execution_time = (microtime(true) - $start_time) * 1000;
if ($execution_time > 100) {  // More than 100ms
    error_log("SLOW_QUERY: " . $execution_time . "ms");
}
```

---

## Error Handling Reference

| HTTP Code | Meaning | Response |
|-----------|---------|----------|
| 200 | Success | `{"result": "true", ...}` |
| 400 | Bad Request | `{"result": "false", "responseMsg": "Invalid input"}` |
| 401 | Unauthorized | `{"result": "false", "responseMsg": "User not found"}` |
| 405 | Method Not Allowed | `{"result": "false", "responseMsg": "POST required"}` |
| 500 | Server Error | `{"result": "false", "responseMsg": "Server error"}` |

---

## Production Deployment

### Pre-deployment Checklist

- [ ] Database schema migrated
- [ ] API endpoints tested thoroughly
- [ ] Error logging configured
- [ ] HTTPS enabled
- [ ] Rate limiting implemented
- [ ] Backup strategy in place
- [ ] Monitoring alerts set up
- [ ] Load testing completed
- [ ] Security audit done
- [ ] Documentation updated

### Deployment Commands

```bash
# Stop old service
systemctl stop foodzippy-api

# Backup database
mysqldump -u user -p database > backup_$(date +%Y%m%d).sql

# Deploy new code
git pull origin main
php composer.phar install

# Run migrations
php artisan migrate  # if using Laravel

# Start service
systemctl start foodzippy-api

# Verify
curl -X POST https://zippy.truebasket.in/eapi/e_address_user.php ...
```

---

## Performance Optimization

### Database Indexing

```sql
-- Already added in schema, but here's why:
-- Queries by user ID are frequent
CREATE INDEX idx_uid ON addresses(uid);

-- Type queries are common
CREATE INDEX idx_user_type ON addresses(uid, type);

-- Location-based queries
CREATE SPATIAL INDEX idx_coordinates ON addresses(POINT(lat_map, long_map));
```

### Query Optimization

```php
// ❌ Inefficient - Full table scan
$query = "SELECT * FROM addresses WHERE lat_map BETWEEN 28 AND 29";

// ✅ Efficient - Uses spatial index
$query = "SELECT * FROM addresses WHERE 
          ST_CONTAINS(
            ST_GeomFromText('POLYGON((28 77, 28 78, 29 78, 29 77, 28 77))'),
            POINT(lat_map, long_map)
          )";
```

### Caching

```php
// Cache address list in Redis
$cache_key = "user_addresses_" . $uid;
$cached = redis_get($cache_key);

if (!$cached) {
    // Query database
    $addresses = get_user_addresses($uid);
    // Store in cache for 1 hour
    redis_set($cache_key, json_encode($addresses), 3600);
}
```

---

## Troubleshooting Common Issues

### Issue: "Database Connection Failed"

**Cause:** Database credentials incorrect or service down

**Solution:**
```bash
# Test MySQL connection
mysql -h localhost -u user -p -e "SELECT 1"

# Check if MySQL is running
systemctl status mysql

# Verify credentials in database_config.php
cat database_config.php
```

### Issue: "User Not Found"

**Cause:** User ID doesn't exist in database

**Solution:**
```bash
# Check user exists
mysql> SELECT id FROM users WHERE id = 12345;

# Check authentication before saving
// In Android app:
if (user == null) {
    Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
}
```

### Issue: "Invalid Coordinates"

**Cause:** Latitude/Longitude out of range after parsing

**Solution:**
```php
// Validate before insert
if ($lat_map < -90 || $lat_map > 90) {
    echo json_encode(["result" => "false", 
                     "responseMsg" => "Invalid latitude"]);
}
```

### Issue: "Request Timeout"

**Cause:** Large query or slow server

**Solution:**
```php
// Increase timeout in PHP
set_time_limit(30);

// In Android (Retrofit)
OkHttpClient client = new OkHttpClient.Builder()
    .readTimeout(30, TimeUnit.SECONDS)
    .connectTimeout(30, TimeUnit.SECONDS)
    .build();
```

