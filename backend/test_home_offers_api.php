<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Home Offers API - Test Page</title>
    <style>
        body {
            font-family: Arial, sans-serif;
            max-width: 1200px;
            margin: 0 auto;
            padding: 20px;
            background: #f5f5f5;
        }
        .container {
            background: white;
            padding: 30px;
            border-radius: 10px;
            box-shadow: 0 2px 10px rgba(0,0,0,0.1);
        }
        h1 {
            color: #FF6B35;
            border-bottom: 3px solid #FF6B35;
            padding-bottom: 10px;
        }
        h2 {
            color: #004E89;
            margin-top: 30px;
        }
        .api-section {
            background: #f9f9f9;
            padding: 20px;
            margin: 20px 0;
            border-left: 4px solid #FF6B35;
            border-radius: 5px;
        }
        .input-group {
            margin: 15px 0;
        }
        .input-group label {
            display: block;
            font-weight: bold;
            margin-bottom: 5px;
            color: #333;
        }
        .input-group input, .input-group select {
            width: 100%;
            padding: 10px;
            border: 1px solid #ddd;
            border-radius: 5px;
            font-size: 14px;
        }
        button {
            background: #FF6B35;
            color: white;
            padding: 12px 30px;
            border: none;
            border-radius: 5px;
            cursor: pointer;
            font-size: 16px;
            font-weight: bold;
            margin: 10px 5px 10px 0;
        }
        button:hover {
            background: #E5532E;
        }
        .response {
            background: #1e1e1e;
            color: #f8f8f2;
            padding: 20px;
            border-radius: 5px;
            overflow-x: auto;
            margin-top: 15px;
            font-family: 'Courier New', monospace;
        }
        .success {
            border-left-color: #28a745;
        }
        .info {
            border-left-color: #17a2b8;
        }
        pre {
            margin: 0;
            white-space: pre-wrap;
        }
        .badge {
            display: inline-block;
            padding: 5px 10px;
            border-radius: 3px;
            font-size: 12px;
            font-weight: bold;
            margin-right: 5px;
        }
        .badge-primary { background: #007bff; color: white; }
        .badge-success { background: #28a745; color: white; }
        .badge-danger { background: #dc3545; color: white; }
        .badge-warning { background: #ffc107; color: black; }
    </style>
</head>
<body>
    <div class="container">
        <h1>🎁 Home Offers - Restaurant Owner API Testing</h1>
        <p>This page demonstrates the API endpoints for restaurant owners to manage home offers.</p>

        <!-- API 1: Get Offer List -->
        <div class="api-section">
            <h2>1️⃣ Get Offer List for Restaurant</h2>
            <p><span class="badge badge-primary">POST</span> <code>eapi/home_offer_list.php</code></p>
            
            <div class="input-group">
                <label for="rest_id_list">Restaurant ID:</label>
                <input type="number" id="rest_id_list" placeholder="Enter restaurant ID (e.g., 5)" value="5">
            </div>
            
            <button onclick="getOfferList()">🔍 Fetch Offers</button>
            
            <div id="response_list"></div>
        </div>

        <!-- API 2: Accept/Reject Offer -->
        <div class="api-section success">
            <h2>2️⃣ Accept or Reject Offer</h2>
            <p><span class="badge badge-success">POST</span> <code>eapi/home_offer_action.php</code></p>
            
            <div class="input-group">
                <label for="rest_id_action">Restaurant ID:</label>
                <input type="number" id="rest_id_action" placeholder="Enter restaurant ID (e.g., 5)" value="5">
            </div>
            
            <div class="input-group">
                <label for="offer_id_action">Offer ID:</label>
                <input type="number" id="offer_id_action" placeholder="Enter offer ID" value="1">
            </div>
            
            <div class="input-group">
                <label for="action">Action:</label>
                <select id="action">
                    <option value="accept">✅ Accept Offer</option>
                    <option value="reject">❌ Reject Offer</option>
                </select>
            </div>
            
            <button onclick="performAction()">⚡ Execute Action</button>
            
            <div id="response_action"></div>
        </div>

        <!-- API 3: End User Home Data -->
        <div class="api-section info">
            <h2>3️⃣ End User - Home Data (with Offers)</h2>
            <p><span class="badge badge-warning">POST</span> <code>eapi/e_home_data.php</code></p>
            
            <div class="input-group">
                <label for="uid">User ID:</label>
                <input type="number" id="uid" placeholder="Enter user ID" value="1">
            </div>
            
            <div class="input-group">
                <label for="lats">Latitude:</label>
                <input type="text" id="lats" placeholder="Enter latitude" value="23.0225">
            </div>
            
            <div class="input-group">
                <label for="longs">Longitude:</label>
                <input type="text" id="longs" placeholder="Enter longitude" value="72.5714">
            </div>
            
            <button onclick="getHomeData()">🏠 Fetch Home Data</button>
            
            <div id="response_home"></div>
        </div>

        <hr style="margin: 40px 0;">
        
        <h2>📋 Implementation Checklist</h2>
        <ol>
            <li>✅ Run <code>alter_home_offer_table.php</code> to update database</li>
            <li>✅ Admin creates offers from admin panel</li>
            <li>✅ Restaurant owners receive offer requests</li>
            <li>✅ Owners accept/reject using <code>home_offer_action.php</code></li>
            <li>✅ Accepted offers show in end-user app via <code>e_home_data.php</code></li>
        </ol>
    </div>

    <script>
        // API 1: Get Offer List
        async function getOfferList() {
            const restId = document.getElementById('rest_id_list').value;
            const responseDiv = document.getElementById('response_list');
            
            if(!restId) {
                alert('Please enter restaurant ID');
                return;
            }
            
            responseDiv.innerHTML = '<div class="response">⏳ Loading...</div>';
            
            try {
                const response = await fetch('eapi/home_offer_list.php', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        rest_id: restId
                    })
                });
                
                const data = await response.json();
                responseDiv.innerHTML = '<div class="response"><strong>Response:</strong><br><pre>' + 
                    JSON.stringify(data, null, 2) + '</pre></div>';
            } catch(error) {
                responseDiv.innerHTML = '<div class="response" style="background: #dc3545;">❌ Error: ' + 
                    error.message + '</div>';
            }
        }
        
        // API 2: Accept/Reject Offer
        async function performAction() {
            const restId = document.getElementById('rest_id_action').value;
            const offerId = document.getElementById('offer_id_action').value;
            const action = document.getElementById('action').value;
            const responseDiv = document.getElementById('response_action');
            
            if(!restId || !offerId) {
                alert('Please enter restaurant ID and offer ID');
                return;
            }
            
            responseDiv.innerHTML = '<div class="response">⏳ Processing...</div>';
            
            try {
                const response = await fetch('eapi/home_offer_action.php', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        rest_id: restId,
                        offer_id: offerId,
                        action: action
                    })
                });
                
                const data = await response.json();
                
                let bgColor = data.ResponseCode === "200" ? '#28a745' : '#dc3545';
                responseDiv.innerHTML = '<div class="response" style="background: ' + bgColor + 
                    '"><strong>Response:</strong><br><pre>' + JSON.stringify(data, null, 2) + '</pre></div>';
            } catch(error) {
                responseDiv.innerHTML = '<div class="response" style="background: #dc3545;">❌ Error: ' + 
                    error.message + '</div>';
            }
        }
        
        // API 3: Get Home Data
        async function getHomeData() {
            const uid = document.getElementById('uid').value;
            const lats = document.getElementById('lats').value;
            const longs = document.getElementById('longs').value;
            const responseDiv = document.getElementById('response_home');
            
            if(!uid || !lats || !longs) {
                alert('Please fill all fields');
                return;
            }
            
            responseDiv.innerHTML = '<div class="response">⏳ Loading home data...</div>';
            
            try {
                const response = await fetch('eapi/e_home_data.php', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        uid: uid,
                        lats: lats,
                        longs: longs
                    })
                });
                
                const data = await response.json();
                
                // Extract only HomeOffers for cleaner display
                if(data.HomeData && data.HomeData.HomeOffers) {
                    const offersOnly = {
                        ResponseCode: data.ResponseCode,
                        Result: data.Result,
                        ResponseMsg: data.ResponseMsg,
                        TotalOffers: data.HomeData.HomeOffers.length,
                        HomeOffers: data.HomeData.HomeOffers
                    };
                    responseDiv.innerHTML = '<div class="response"><strong>Home Offers Response:</strong><br><pre>' + 
                        JSON.stringify(offersOnly, null, 2) + '</pre></div>';
                } else {
                    responseDiv.innerHTML = '<div class="response"><strong>Full Response:</strong><br><pre>' + 
                        JSON.stringify(data, null, 2) + '</pre></div>';
                }
            } catch(error) {
                responseDiv.innerHTML = '<div class="response" style="background: #dc3545;">❌ Error: ' + 
                    error.message + '</div>';
            }
        }
    </script>
</body>
</html>
