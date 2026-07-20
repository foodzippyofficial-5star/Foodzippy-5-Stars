<!DOCTYPE html>
<html>
<head>
    <title>Test Home Offer Action API</title>
    <style>
        body {
            font-family: Arial, sans-serif;
            padding: 20px;
            max-width: 800px;
            margin: 0 auto;
        }
        .form-group {
            margin: 15px 0;
        }
        label {
            display: block;
            font-weight: bold;
            margin-bottom: 5px;
        }
        input, select {
            width: 100%;
            padding: 8px;
            border: 1px solid #ddd;
            border-radius: 4px;
        }
        button {
            background: #28a745;
            color: white;
            padding: 10px 20px;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 16px;
        }
        button:hover {
            background: #218838;
        }
        .response {
            margin-top: 20px;
            padding: 15px;
            border-radius: 4px;
            background: #f8f9fa;
            border: 1px solid #dee2e6;
        }
        .success {
            background: #d4edda;
            border-color: #c3e6cb;
            color: #155724;
        }
        .error {
            background: #f8d7da;
            border-color: #f5c6cb;
            color: #721c24;
        }
        pre {
            background: #f4f4f4;
            padding: 10px;
            border-radius: 4px;
            overflow-x: auto;
        }
    </style>
</head>
<body>
    <h1>🧪 Test Home Offer Action API</h1>
    <p>Use this page to test the accept/reject functionality directly.</p>

    <form id="testForm" onsubmit="testAPI(event)">
        <div class="form-group">
            <label>Restaurant ID:</label>
            <input type="number" id="rest_id" value="1" required>
            <small>Enter your restaurant ID (check in database: rest_details table)</small>
        </div>

        <div class="form-group">
            <label>Offer ID:</label>
            <input type="number" id="offer_id" value="1" required>
            <small>Enter the offer ID from tbl_home_offer table</small>
        </div>

        <div class="form-group">
            <label>Action:</label>
            <select id="action" required>
                <option value="accept">Accept Offer</option>
                <option value="reject">Reject Offer</option>
            </select>
        </div>

        <button type="submit">Send Request</button>
    </form>

    <div id="response"></div>

    <script>
    function testAPI(event) {
        event.preventDefault();
        
        const rest_id = document.getElementById('rest_id').value;
        const offer_id = document.getElementById('offer_id').value;
        const action = document.getElementById('action').value;
        
        const responseDiv = document.getElementById('response');
        responseDiv.innerHTML = '<div class="response">⏳ Sending request...</div>';
        
        const requestData = {
            rest_id: rest_id,
            offer_id: offer_id,
            action: action
        };
        
        console.log('Sending:', requestData);
        
        // Use XMLHttpRequest for better debugging
        const xhr = new XMLHttpRequest();
        xhr.open('POST', 'eapi/home_offer_action.php', true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        
        xhr.onreadystatechange = function() {
            if (xhr.readyState === 4) {
                console.log('Status:', xhr.status);
                console.log('Response:', xhr.responseText);
                
                let html = '<div class="response">';
                html += '<h3>Response Details:</h3>';
                html += '<p><strong>Status Code:</strong> ' + xhr.status + '</p>';
                html += '<p><strong>Response Text:</strong></p>';
                html += '<pre>' + xhr.responseText + '</pre>';
                
                if (xhr.status === 200) {
                    try {
                        const data = JSON.parse(xhr.responseText);
                        html += '<p><strong>Parsed JSON:</strong></p>';
                        html += '<pre>' + JSON.stringify(data, null, 2) + '</pre>';
                        
                        if (data.ResponseCode === "200") {
                            responseDiv.innerHTML = '<div class="response success">' + html + '</div>';
                        } else {
                            responseDiv.innerHTML = '<div class="response error">' + html + '</div>';
                        }
                    } catch(e) {
                        html += '<p style="color:red;"><strong>JSON Parse Error:</strong> ' + e.message + '</p>';
                        responseDiv.innerHTML = '<div class="response error">' + html + '</div>';
                    }
                } else {
                    responseDiv.innerHTML = '<div class="response error">' + html + '</div>';
                }
            }
        };
        
        xhr.onerror = function() {
            responseDiv.innerHTML = '<div class="response error"><h3>Network Error</h3><p>Could not connect to server.</p></div>';
        };
        
        xhr.send(JSON.stringify(requestData));
    }
    </script>
</body>
</html>
