<?php
/**
 * Corporate Cashback - API Test Helper
 * Shows you step-by-step how to test both APIs
 */

include 'include/restconfig.php';

?>
<!DOCTYPE html>
<html>
<head>
    <title>Corporate Cashback - API Test Helper</title>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body { font-family: 'Segoe UI', Arial, sans-serif; background: #f5f5f5; padding: 20px; }
        .container { max-width: 1100px; margin: 0 auto; }
        .header { background: white; border-radius: 8px; padding: 30px; margin-bottom: 20px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
        .header h1 { color: #333; margin-bottom: 10px; }
        .row { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 20px; }
        .card { background: white; border-radius: 8px; padding: 25px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
        .card h2 { color: #667eea; margin-bottom: 15px; font-size: 18px; }
        .api-section { background: #f9f9f9; border-left: 4px solid #667eea; padding: 15px; margin-bottom: 15px; border-radius: 5px; }
        .step { margin-bottom: 20px; }
        .step h3 { color: #333; margin-bottom: 10px; font-size: 16px; }
        .code-block { background: #2d2d2d; color: #f8f8f2; padding: 15px; border-radius: 5px; font-family: monospace; font-size: 12px; overflow-x: auto; margin-bottom: 10px; }
        .json-highlight { color: #a6e22e; }
        .json-key { color: #66d9ef; }
        .json-value { color: #e6db74; }
        .json-string { color: #e6db74; }
        .button { display: inline-block; padding: 10px 20px; background: #667eea; color: white; text-decoration: none; border-radius: 5px; border: none; cursor: pointer; margin-top: 10px; font-size: 14px; transition: background 0.3s; }
        .button:hover { background: #764ba2; }
        .button.secondary { background: #6c757d; }
        .button.secondary:hover { background: #5a6268; }
        .success { background: #d4edda; border: 1px solid #c3e6cb; border-radius: 5px; padding: 15px; color: #155724; margin-bottom: 15px; }
        .error { background: #f8d7da; border: 1px solid #f5c6cb; border-radius: 5px; padding: 15px; color: #721c24; margin-bottom: 15px; }
        .info { background: #d1ecf1; border: 1px solid #bee5eb; border-radius: 5px; padding: 15px; color: #0c5460; margin-bottom: 15px; }
        .form-group { margin-bottom: 15px; }
        .form-group label { display: block; margin-bottom: 5px; color: #333; font-weight: bold; }
        .form-group input, .form-group textarea { width: 100%; padding: 10px; border: 1px solid #ddd; border-radius: 5px; font-family: monospace; font-size: 13px; }
        .form-group textarea { min-height: 100px; resize: vertical; }
        .tabs { display: flex; gap: 10px; margin-bottom: 20px; border-bottom: 2px solid #ddd; }
        .tab { padding: 10px 20px; cursor: pointer; border-bottom: 3px solid transparent; color: #666; font-weight: bold; transition: all 0.3s; }
        .tab.active { color: #667eea; border-bottom-color: #667eea; }
        .tab-content { display: none; }
        .tab-content.active { display: block; }
        table { width: 100%; border-collapse: collapse; margin-top: 15px; }
        table th, table td { padding: 12px; text-align: left; border-bottom: 1px solid #ddd; }
        table th { background: #f8f9fa; font-weight: bold; }
        .curl-example { background: #f4f4f4; border: 1px solid #ddd; padding: 15px; border-radius: 5px; font-family: monospace; font-size: 12px; margin-bottom: 15px; white-space: pre-wrap; word-wrap: break-word; }
    </style>
</head>
<body>
    <div class="container">
        <div class="header">
            <h1>🧪 Corporate Cashback - API Test Helper</h1>
            <p>Complete guide to test both APIs with Postman and cURL</p>
        </div>

        <!-- ==================== API 1: SEND OTP ==================== -->
        <div class="row">
            <div class="card">
                <h2>📤 API 1: Send OTP</h2>
                
                <div class="api-section">
                    <strong>Endpoint:</strong><br/>
                    <code>POST /eapi/e_corporate_cashback_send_otp.php</code>
                </div>

                <div class="api-section">
                    <strong>Base URL:</strong><br/>
                    <code>http://localhost/web.foodzippy.co</code>
                </div>

                <h3 style="margin-top: 20px; margin-bottom: 10px;">📋 Request Format:</h3>
                
                <div class="code-block">
<span class="json-key">{</span>
  <span class="json-key">"email"</span>: <span class="json-string">"testuser@gmail.com"</span>
<span class="json-key">}</span>
                </div>

                <h3 style="margin: 20px 0 10px 0;">✅ Success Response (200):</h3>
                
                <div class="code-block">
<span class="json-key">{</span>
  <span class="json-key">"ResponseCode"</span>: <span class="json-string">"200"</span>,
  <span class="json-key">"Result"</span>: <span class="json-string">"true"</span>,
  <span class="json-key">"debug_otp"</span>: <span class="json-string">"074717"</span>,
  <span class="json-key">"email_masked"</span>: <span class="json-string">"tes***com"</span>
<span class="json-key">}</span>
                </div>

                <div class="info">
                    💡 <strong>Important:</strong> Copy the <code>debug_otp</code> value. You'll need it for the second API test!
                </div>

                <form method="POST" id="form1">
                    <div class="form-group">
                        <label>Email to Test:</label>
                        <input type="email" name="test1_email" value="testuser@example.com" required>
                    </div>
                    <button type="button" class="button" onclick="testAPI1()">🚀 Test API 1</button>
                </form>

                <h3 style="margin: 20px 0 10px 0;">cURL Command:</h3>
                <div class="curl-example">curl -X POST http://localhost/web.foodzippy.co/eapi/e_corporate_cashback_send_otp.php \
  -H "Content-Type: application/json" \
  -d '{"email":"testuser@example.com"}'</div>
            </div>

            <!-- ==================== API 2: VERIFY OTP ==================== -->
            <div class="card">
                <h2>✔️ API 2: Verify OTP</h2>
                
                <div class="api-section">
                    <strong>Endpoint:</strong><br/>
                    <code>POST /eapi/e_corporate_cashback_verify_otp.php</code>
                </div>

                <div class="api-section">
                    <strong>Base URL:</strong><br/>
                    <code>http://localhost/web.foodzippy.co</code>
                </div>

                <h3 style="margin-top: 20px; margin-bottom: 10px;">📋 Request Format:</h3>
                
                <div class="code-block">
<span class="json-key">{</span>
  <span class="json-key">"email"</span>: <span class="json-string">"testuser@gmail.com"</span>,
  <span class="json-key">"otp"</span>: <span class="json-string">"074717"</span>,
  <span class="json-key">"uid"</span>: <span class="json-string">1</span>
<span class="json-key">}</span>
                </div>

                <div class="warning" style="background: #fff3cd; border-left: 4px solid #ffc107; padding: 15px; border-radius: 5px; margin-bottom: 15px; color: #856404;">
                    ⚠️ Make sure:
                    <ul style="margin-left: 20px; margin-top: 10px;">
                        <li><strong>email:</strong> Must match first API email</li>
                        <li><strong>otp:</strong> Use <code>debug_otp</code> from API 1 response</li>
                        <li><strong>uid:</strong> Valid user ID from tbl_user (e.g., 1)</li>
                    </ul>
                </div>

                <h3 style="margin: 20px 0 10px 0;">✅ Success Response (200):</h3>
                
                <div class="code-block">
<span class="json-key">{</span>
  <span class="json-key">"ResponseCode"</span>: <span class="json-string">"200"</span>,
  <span class="json-key">"Result"</span>: <span class="json-string">"true"</span>,
  <span class="json-key">"ResponseMsg"</span>: <span class="json-string">"OTP verified! Cashback..."</span>,
  <span class="json-key">"wallet_balance"</span>: <span class="json-string">550.00</span>,
  <span class="json-key">"cashback_amount"</span>: <span class="json-string">100.00</span>
<span class="json-key">}</span>
                </div>

                <form method="POST" id="form2">
                    <div class="form-group">
                        <label>Email (must match API 1):</label>
                        <input type="email" name="test2_email" value="testuser@example.com" required>
                    </div>
                    <div class="form-group">
                        <label>OTP (from API 1 response - debug_otp):</label>
                        <input type="text" name="test2_otp" placeholder="e.g., 074717" required>
                    </div>
                    <div class="form-group">
                        <label>User ID (from tbl_user):</label>
                        <input type="number" name="test2_uid" value="1" min="1" required>
                    </div>
                    <button type="button" class="button" onclick="testAPI2()">🚀 Test API 2</button>
                </form>

                <h3 style="margin: 20px 0 10px 0;">cURL Command:</h3>
                <div class="curl-example">curl -X POST http://localhost/web.foodzippy.co/eapi/e_corporate_cashback_verify_otp.php \
  -H "Content-Type: application/json" \
  -d '{"email":"testuser@example.com","otp":"074717","uid":1}'</div>
            </div>
        </div>

        <!-- ==================== TEST RESULTS ==================== -->
        <div class="card">
            <h2>📊 Test Results</h2>
            <div id="results" style="min-height: 100px;"></div>
        </div>

        <!-- ==================== TROUBLESHOOTING ==================== -->
        <div class="card">
            <h2>🔧 Troubleshooting</h2>
            
            <h3 style="margin-top: 20px; margin-bottom: 10px;">❌ Common Errors & Solutions</h3>
            
            <table>
                <tr>
                    <th>Error</th>
                    <th>Cause</th>
                    <th>Solution</th>
                </tr>
                <tr>
                    <td>"Email is required!"</td>
                    <td>Email field missing or empty</td>
                    <td>Ensure email field is in JSON body and not empty</td>
                </tr>
                <tr>
                    <td>"OTP is required!"</td>
                    <td>OTP field missing or empty</td>
                    <td>Add "otp" field with the debug_otp value</td>
                </tr>
                <tr>
                    <td>"User ID is required!"</td>
                    <td>uid field missing or empty</td>
                    <td>Add "uid" field with valid user ID</td>
                </tr>
                <tr>
                    <td>"Invalid OTP!"</td>
                    <td>OTP code doesn't match stored value</td>
                    <td>Use debug_otp from first API response</td>
                </tr>
                <tr>
                    <td>"User not found!"</td>
                    <td>User ID doesn't exist in database</td>
                    <td>Check tbl_user table for valid IDs</td>
                </tr>
            </table>
        </div>

        <!-- ==================== DATABASE VERIFICATION ==================== -->
        <div class="card">
            <h2>🗄️ Database Verification</h2>
            
            <h3 style="margin-bottom: 10px;">Check User IDs:</h3>
            <div class="code-block">
SELECT id, name, email, mobile FROM tbl_user LIMIT 5;
            </div>

            <h3 style="margin-top: 20px; margin-bottom: 10px;">Check Recent OTP Records:</h3>
            <div class="code-block">
SELECT id, email, otp, is_verified, created_at FROM tbl_corporate_cashback_otp ORDER BY created_at DESC LIMIT 5;
            </div>

            <h3 style="margin-top: 20px; margin-bottom: 10px;">Actual Users in Database:</h3>
            <?php
            $users = $mysqli->query("SELECT id, name, email FROM tbl_user LIMIT 10");
            if ($users && $users->num_rows > 0) {
                echo '<table>';
                echo '<tr><th>ID</th><th>Name</th><th>Email</th></tr>';
                while ($user = $users->fetch_assoc()) {
                    echo '<tr>';
                    echo '<td>' . $user['id'] . '</td>';
                    echo '<td>' . htmlspecialchars($user['name']) . '</td>';
                    echo '<td>' . htmlspecialchars($user['email']) . '</td>';
                    echo '</tr>';
                }
                echo '</table>';
            } else {
                echo '<div class="error">❌ No users found in tbl_user table. Create a test user first!</div>';
            }
            ?>
        </div>

        <!-- ==================== TEST FLOW DIAGRAM ==================== -->
        <div class="card">
            <h2>📋 Complete Test Flow</h2>
            
            <div style="background: #f9f9f9; padding: 20px; border-radius: 5px; font-family: monospace; line-height: 2;">
                <div style="color: #667eea;">Step 1: SEND OTP REQUEST</div>
                <div style="margin-left: 20px; color: #333;">
                    POST /eapi/e_corporate_cashback_send_otp.php<br/>
                    Body: {"email": "testuser@example.com"}<br/>
                    <span style="color: #28a745;">↓ Response includes debug_otp ↓</span>
                </div>

                <div style="color: #667eea; margin-top: 20px;">Step 2: NOTE THE DEBUG_OTP</div>
                <div style="margin-left: 20px; color: #333;">
                    Copy the OTP value from response<br/>
                    Example: "debug_otp": "074717"<br/>
                    <span style="color: #28a745;">↓ Use it for next step ↓</span>
                </div>

                <div style="color: #667eea; margin-top: 20px;">Step 3: VERIFY OTP REQUEST</div>
                <div style="margin-left: 20px; color: #333;">
                    POST /eapi/e_corporate_cashback_verify_otp.php<br/>
                    Body: {"email": "testuser@example.com", "otp": "074717", "uid": 1}<br/>
                    <span style="color: #28a745;">↓ Success! Wallet Updated ↓</span>
                </div>

                <div style="color: #667eea; margin-top: 20px;">Step 4: VERIFY IN DATABASE</div>
                <div style="margin-left: 20px; color: #333;">
                    Check wallet_report for new transaction<br/>
                    Check tbl_corporate_cashback_otp for is_verified = 1
                </div>
            </div>
        </div>
    </div>

    <script>
    function testAPI1() {
        const email = document.querySelector('input[name="test1_email"]').value;
        const resultsDiv = document.getElementById('results');
        
        if (!email) {
            resultsDiv.innerHTML = '<div class="error">❌ Please enter an email address</div>';
            return;
        }

        resultsDiv.innerHTML = '<div class="info">⏳ Testing API 1... Please wait...</div>';

        fetch('http://localhost/web.foodzippy.co/eapi/e_corporate_cashback_send_otp.php', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                email: email
            })
        })
        .then(response => response.json())
        .then(data => {
            let html = '<div class="success">✅ API 1 Test Results:</div>';
            html += '<div class="code-block">' + JSON.stringify(data, null, 2) + '</div>';
            
            if (data.debug_otp) {
                html += '<div class="success">✨ <strong>Important:</strong> Copy this OTP: <code style="background: #e7f5e7; padding: 5px; border-radius: 3px;">' + data.debug_otp + '</code></div>';
                html += '<p style="margin-top: 15px;">Now paste it in the API 2 OTP field above and click "Test API 2"</p>';
                
                // Auto-fill OTP in API 2 form
                document.querySelector('input[name="test2_otp"]').value = data.debug_otp;
                document.querySelector('input[name="test2_email"]').value = email;
            }
            
            resultsDiv.innerHTML = html;
        })
        .catch(error => {
            resultsDiv.innerHTML = '<div class="error">❌ Error: ' + error.message + '</div>';
        });
    }

    function testAPI2() {
        const email = document.querySelector('input[name="test2_email"]').value;
        const otp = document.querySelector('input[name="test2_otp"]').value;
        const uid = document.querySelector('input[name="test2_uid"]').value;
        
        const resultsDiv = document.getElementById('results');
        
        if (!email || !otp || !uid) {
            resultsDiv.innerHTML = '<div class="error">❌ Please fill in all fields (email, otp, uid)</div>';
            return;
        }

        resultsDiv.innerHTML = '<div class="info">⏳ Testing API 2... Please wait...</div>';

        fetch('http://localhost/web.foodzippy.co/eapi/e_corporate_cashback_verify_otp.php', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                email: email,
                otp: otp,
                uid: parseInt(uid)
            })
        })
        .then(response => response.json())
        .then(data => {
            if (data.ResponseCode === '200') {
                let html = '<div class="success">✅ API 2 Test SUCCESSFUL!</div>';
                html += '<div class="code-block">' + JSON.stringify(data, null, 2) + '</div>';
                html += '<div class="success">🎉 <strong>Congratulations!</strong><br/>';
                html += 'Email verified and Rs. ' + data.cashback_amount + ' credited to wallet!<br/>';
                html += 'New wallet balance: Rs. ' + data.wallet_balance + '</div>';
                resultsDiv.innerHTML = html;
            } else {
                let html = '<div class="error">❌ API 2 Test Failed</div>';
                html += '<div class="code-block">' + JSON.stringify(data, null, 2) + '</div>';
                resultsDiv.innerHTML = html;
            }
        })
        .catch(error => {
            resultsDiv.innerHTML = '<div class="error">❌ Error: ' + error.message + '</div>';
        });
    }
    </script>
</body>
</html>
