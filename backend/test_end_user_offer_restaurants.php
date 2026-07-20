<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>End User - Home Offer Restaurants API Test</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 20px; background: #f5f5f5; }
        .container { max-width: 1200px; margin: 0 auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
        h1 { color: #333; text-align: center; margin-bottom: 30px; }
        .api-section { background: #f8f9fa; border-radius: 8px; padding: 20px; margin: 20px 0; border-left: 5px solid #007bff; }
        .input-group { margin: 15px 0; }
        .input-group label { display: block; margin-bottom: 5px; font-weight: bold; color: #555; }
        .input-group input, .input-group select { width: 100%; padding: 10px; border: 1px solid #ddd; border-radius: 4px; font-size: 14px; }
        button { background: #007bff; color: white; padding: 12px 25px; border: none; border-radius: 4px; cursor: pointer; font-size: 14px; margin: 10px 5px 10px 0; }
        button:hover { background: #0056b3; }
        .response { background: #f8f9fa; border: 1px solid #e9ecef; border-radius: 4px; padding: 15px; margin: 15px 0; font-family: monospace; font-size: 12px; white-space: pre-wrap; max-height: 400px; overflow-y: auto; }
        .badge { padding: 4px 8px; border-radius: 4px; color: white; font-size: 11px; font-weight: bold; }
        .badge-primary { background: #007bff; }
        .badge-success { background: #28a745; }
        .success { border-left-color: #28a745; }
        .warning { border-left-color: #ffc107; }
        .info { border-left-color: #17a2b8; }
        .restaurant-card { background: white; border: 1px solid #ddd; border-radius: 8px; padding: 15px; margin: 10px 0; }
        .restaurant-card h4 { margin: 0 0 10px 0; color: #333; }
        .restaurant-info { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 10px; }
        .restaurant-info span { background: #f1f3f4; padding: 5px 8px; border-radius: 4px; font-size: 12px; }
        .offer-info { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 20px; border-radius: 10px; margin-bottom: 20px; }
        .offer-info h3 { margin: 0 0 10px 0; }
        .quick-test { background: #fff3cd; border: 1px solid #ffeaa7; border-radius: 8px; padding: 15px; margin: 20px 0; }
        .quick-test h3 { margin: 0 0 15px 0; color: #856404; }
    </style>
</head>
<body>
    <div class="container">
        <h1>🍔 End User - Home Offer Restaurants API Test</h1>
        <p style="text-align: center; color: #666;">Test the API that shows restaurants for a selected offer (when user taps offer in mobile app)</p>

        <!-- Quick Test Section -->
        <div class="quick-test">
            <h3>⚡ Quick Test</h3>
            <p><strong>Use Case:</strong> User sees offers like "30% OFF" on home screen and taps one → App should show restaurants giving that offer</p>
            <p><strong>Step 1:</strong> First get offer list from admin panel to find offer IDs</p>
            <p><strong>Step 2:</strong> Use that offer ID below to test restaurant list</p>
        </div>

        <!-- API Test -->
        <div class="api-section">
            <h2>📱 Get Restaurants for Home Offer</h2>
            <p><span class="badge badge-primary">POST</span> <code>eapi/e_home_offer_restaurants.php</code></p>
            <p><strong>Purpose:</strong> When user taps an offer (20%, 30%, 40% etc), get all restaurants that accepted this offer</p>
            
            <div class="input-group">
                <label for="uid">User ID:</label>
                <input type="number" id="uid" placeholder="Enter user ID (e.g., 1)" value="1">
                <small style="color: #666;">Used for checking favorites</small>
            </div>
            
            <div class="input-group">
                <label for="lats">User Latitude (Optional):</label>
                <input type="text" id="lats" placeholder="Enter latitude (e.g., 23.0225) - optional for distance" value="23.0225">
            </div>
            
            <div class="input-group">
                <label for="longs">User Longitude (Optional):</label>
                <input type="text" id="longs" placeholder="Enter longitude (e.g., 72.5714) - optional for distance" value="72.5714">
                <small style="color: #666;">Leave blank to skip distance calculation</small>
            </div>
            
            <div class="input-group">
                <label for="offer_id">Offer ID:</label>
                <input type="number" id="offer_id" placeholder="Enter offer ID from tbl_home_offer" value="">
                <small style="color: #666;">Get this from admin panel → Home Offers → List (ID column)</small>
            </div>
            
            <button onclick="getOfferRestaurants()">🔍 Get Restaurants for This Offer</button>
            
            <div id="response_restaurants"></div>
        </div>

        <!-- Helper: Get Offers -->
        <div class="api-section info">
            <h2>📋 Helper: Get Available Offer IDs</h2>
            <p><span class="badge badge-primary">POST</span> <code>eapi/e_home_offers.php</code></p>
            <p><strong>Use this to find offer IDs first</strong></p>
            
            <button onclick="getAvailableOffers()">📋 Get All Available Offers</button>
            
            <div id="response_offers"></div>
        </div>

        <!-- Instructions -->
        <div class="api-section warning">
            <h2>📖 How to Test</h2>
            <ol>
                <li><strong>Get Offer IDs:</strong> Click "Get All Available Offers" below to see available offer IDs</li>
                <li><strong>Pick an Offer:</strong> Copy an offer ID and paste it in the "Offer ID" field above</li>
                <li><strong>Test Restaurant List:</strong> Click "Get Restaurants for This Offer" to see which restaurants accept that offer</li>
                <li><strong>Expected Result:</strong> You should see restaurant list with distance, rating, delivery time etc.</li>
            </ol>
            
            <h3>🎯 Expected Flow in Mobile App:</h3>
            <p>1. Home screen shows offers (30% OFF, Buy 1 Get 1, etc)<br>
            2. User taps an offer<br>
            3. App calls this API with that offer_id<br>
            4. App shows restaurant list giving that offer<br>
            5. User picks restaurant → goes to menu</p>
        </div>
    </div>

    <script>
        async function getOfferRestaurants() {
            const uid = document.getElementById('uid').value;
            const lats = document.getElementById('lats').value;
            const longs = document.getElementById('longs').value;
            const offer_id = document.getElementById('offer_id').value;
            
            const responseDiv = document.getElementById('response_restaurants');
            
            if(!uid || !offer_id) {
                alert('Please fill required fields: uid and offer_id');
                return;
            }
            
            responseDiv.innerHTML = '<div class="response">⏳ Loading restaurants...</div>';
            
            try {
                const response = await fetch('eapi/e_home_offer_restaurants.php', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        uid: uid,
                        lats: lats,
                        longs: longs,
                        offer_id: parseInt(offer_id)
                    })
                });
                
                const data = await response.json();
                console.log('API Response:', data);
                
                let html = '<div class="response"><strong>API Response:</strong><br>' + JSON.stringify(data, null, 2) + '</div>';
                
                // If successful, show formatted results
                if(data.ResponseCode === '200') {
                    html += '<div class="offer-info">';
                    html += '<h3>🎁 ' + data.Offer.title + '</h3>';
                    html += '<p>' + data.Offer.subtitle + '</p>';
                    html += '<p><strong>Discount:</strong> ' + data.Offer.discount_text + '</p>';
                    html += '<p><strong>Restaurants Found:</strong> ' + data.Offer.accepted_restaurant_count + '</p>';
                    html += '</div>';
                    
                    if(data.Restaurants && data.Restaurants.length > 0) {
                        html += '<h3>🍴 Restaurants Giving This Offer:</h3>';
                        
                        data.Restaurants.forEach(function(rest, index) {
                            html += '<div class="restaurant-card">';
                            html += '<h4>' + (index + 1) + '. ' + rest.rest_title + '</h4>';
                            html += '<div class="restaurant-info">';
                            html += '<span><strong>Rating:</strong> ' + rest.rest_rating + '</span>';
                            html += '<span><strong>Delivery:</strong> ' + rest.rest_deliverytime + '</span>';
                            html += '<span><strong>Distance:</strong> ' + rest.rest_distance + '</span>';
                            html += '<span><strong>Min Order:</strong> ₹' + rest.rest_morder + '</span>';
                            html += '<span><strong>Delivery Fee:</strong> ₹' + rest.rest_dcharge + '</span>';
                            html += '<span><strong>Status:</strong> ' + (rest.rest_is_open == 1 ? 'Open' : 'Closed') + '</span>';
                            html += '<span><strong>Favourite:</strong> ' + (rest.IS_FAVOURITE == 1 ? 'Yes' : 'No') + '</span>';
                            html += '</div>';
                            html += '<p><strong>Address:</strong> ' + rest.rest_full_address + '</p>';
                            html += '</div>';
                        });
                    } else {
                        html += '<p style="color: #666; text-align: center; padding: 20px;">No restaurants have accepted this offer yet.</p>';
                    }
                }
                
                responseDiv.innerHTML = html;
            } catch (error) {
                console.error('Error:', error);
                responseDiv.innerHTML = '<div class="response" style="color: red;"><strong>Error:</strong><br>' + error.message + '</div>';
            }
        }

        async function getAvailableOffers() {
            const responseDiv = document.getElementById('response_offers');
            
            responseDiv.innerHTML = '<div class="response">⏳ Loading offers...</div>';
            
            try {
                const response = await fetch('eapi/e_home_offers.php', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        uid: '1'
                    })
                });
                
                const data = await response.json();
                console.log('Offers Response:', data);
                
                let html = '<div class="response"><strong>Available Offers Response:</strong><br>' + JSON.stringify(data, null, 2) + '</div>';
                
                if(data.ResponseCode === '200' && data.Offers && data.Offers.length > 0) {
                    html += '<h3>🎯 Available Offer IDs (Copy these for testing above):</h3>';
                    
                    data.Offers.forEach(function(offer, index) {
                        html += '<div class="restaurant-card" style="cursor: pointer;" onclick="selectOffer(' + offer.id + ')">';
                        html += '<h4>ID: ' + offer.id + ' - ' + offer.title + '</h4>';
                        html += '<p>' + offer.subtitle + '</p>';
                        html += '<div class="restaurant-info">';
                        html += '<span><strong>Discount:</strong> ' + offer.discount_text + '</span>';
                        html += '<span><strong>Type:</strong> ' + offer.offer_type + '</span>';
                        html += '<span><strong>Order:</strong> ' + offer.display_order + '</span>';
                        html += '</div>';
                        html += '<p style="color: #007bff; font-size: 12px;">Click to select this offer ID</p>';
                        html += '</div>';
                    });
                } else {
                    html += '<p style="color: #666; text-align: center; padding: 20px;">No offers found. Create offers in admin panel first.</p>';
                }
                
                responseDiv.innerHTML = html;
            } catch (error) {
                console.error('Error:', error);
                responseDiv.innerHTML = '<div class="response" style="color: red;"><strong>Error:</strong><br>' + error.message + '</div>';
            }
        }

        function selectOffer(offerId) {
            document.getElementById('offer_id').value = offerId;
            alert('Offer ID ' + offerId + ' selected! Now click "Get Restaurants for This Offer" to test.');
        }

        // Auto-load offers on page load
        window.onload = function() {
            getAvailableOffers();
        };
    </script>
</body>
</html>