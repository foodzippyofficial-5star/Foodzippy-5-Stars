<?php

require_once __DIR__ . '/delivery_routes_config.php';

if(!function_exists('ensureDeliveryDistanceEarningColumns')) {
    function ensureDeliveryDistanceEarningColumns($mysqli)
    {
        $mysqli->query("CREATE TABLE IF NOT EXISTS tbl_dboy_earning_config (
            id INT(11) NOT NULL AUTO_INCREMENT,
            dboy_per_km_rate DECIMAL(10,2) NOT NULL DEFAULT 0.00,
            dboy_base_fare DECIMAL(10,2) NOT NULL DEFAULT 0.00,
            created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
            updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
            PRIMARY KEY (id)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        $configCount = $mysqli->query("SELECT COUNT(*) AS total_rows FROM tbl_dboy_earning_config LIMIT 1")->fetch_assoc();
        if(intval($configCount['total_rows'] ?? 0) == 0) {
            $mysqli->query("INSERT INTO tbl_dboy_earning_config (dboy_per_km_rate, dboy_base_fare) VALUES (0.00, 0.00)");
        }

        $orderColumns = array(
            'rider_to_rest_distance_km' => "ALTER TABLE tbl_order ADD COLUMN rider_to_rest_distance_km DECIMAL(10,3) NOT NULL DEFAULT 0.000",
            'rest_to_user_distance_km' => "ALTER TABLE tbl_order ADD COLUMN rest_to_user_distance_km DECIMAL(10,3) NOT NULL DEFAULT 0.000",
            'total_delivery_distance_km' => "ALTER TABLE tbl_order ADD COLUMN total_delivery_distance_km DECIMAL(10,3) NOT NULL DEFAULT 0.000",
            'rider_to_rest_duration_sec' => "ALTER TABLE tbl_order ADD COLUMN rider_to_rest_duration_sec INT(11) NOT NULL DEFAULT 0",
            'rest_to_user_duration_sec' => "ALTER TABLE tbl_order ADD COLUMN rest_to_user_duration_sec INT(11) NOT NULL DEFAULT 0",
            'total_delivery_duration_sec' => "ALTER TABLE tbl_order ADD COLUMN total_delivery_duration_sec INT(11) NOT NULL DEFAULT 0",
            'rider_per_km_rate' => "ALTER TABLE tbl_order ADD COLUMN rider_per_km_rate DECIMAL(10,2) NOT NULL DEFAULT 0.00",
            'rider_base_fare' => "ALTER TABLE tbl_order ADD COLUMN rider_base_fare DECIMAL(10,2) NOT NULL DEFAULT 0.00",
            'rider_distance_earning' => "ALTER TABLE tbl_order ADD COLUMN rider_distance_earning DECIMAL(10,2) NOT NULL DEFAULT 0.00"
        );

        foreach($orderColumns as $column => $alterSql) {
            $check = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE '{$column}'");
            if(!$check || $check->num_rows == 0) {
                $mysqli->query($alterSql);
            }
        }
    }
}

if(!function_exists('getGoogleRoutesApiKey')) {
    function getGoogleRoutesApiKey()
    {
        $envKey = getenv('GOOGLE_ROUTES_API_KEY');
        if($envKey !== false && trim($envKey) !== '') {
            return trim($envKey);
        }

        if(defined('GOOGLE_ROUTES_API_KEY') && trim((string)GOOGLE_ROUTES_API_KEY) !== '') {
            return trim((string)GOOGLE_ROUTES_API_KEY);
        }

        return '';
    }
}

if(!function_exists('getDeliveryFareConfig')) {
    function getDeliveryFareConfig($mysqli)
    {
        ensureDeliveryDistanceEarningColumns($mysqli);
        $settings = $mysqli->query("SELECT dboy_per_km_rate, dboy_base_fare FROM tbl_dboy_earning_config ORDER BY id ASC LIMIT 1")->fetch_assoc();

        return array(
            'api_key' => getGoogleRoutesApiKey(),
            'per_km_rate' => floatval($settings['dboy_per_km_rate'] ?? 0),
            'base_fare' => floatval($settings['dboy_base_fare'] ?? 0)
        );
    }
}

if(!function_exists('parseGoogleDurationSeconds')) {
    function parseGoogleDurationSeconds($duration)
    {
        if(!is_string($duration) || $duration === '') {
            return 0;
        }

        if(substr($duration, -1) === 's') {
            return intval(round(floatval(substr($duration, 0, -1))));
        }

        return intval($duration);
    }
}

if(!function_exists('googleRoutesDistanceDuration')) {
    function googleRoutesDistanceDuration($originLat, $originLng, $destinationLat, $destinationLng, $apiKey)
    {
        if($apiKey === '') {
            return array('ok' => false, 'error' => 'Google Routes API key is empty');
        }

        if(!is_numeric($originLat) || !is_numeric($originLng) || !is_numeric($destinationLat) || !is_numeric($destinationLng)) {
            return array('ok' => false, 'error' => 'Invalid coordinates');
        }

        $payload = array(
            'origin' => array(
                'location' => array(
                    'latLng' => array(
                        'latitude' => floatval($originLat),
                        'longitude' => floatval($originLng)
                    )
                )
            ),
            'destination' => array(
                'location' => array(
                    'latLng' => array(
                        'latitude' => floatval($destinationLat),
                        'longitude' => floatval($destinationLng)
                    )
                )
            ),
            'travelMode' => 'DRIVE',
            'routingPreference' => 'TRAFFIC_AWARE',
            'computeAlternativeRoutes' => false,
            'routeModifiers' => array(
                'avoidTolls' => false,
                'avoidHighways' => false,
                'avoidFerries' => false
            ),
            'languageCode' => 'en-US',
            'units' => 'METRIC'
        );

        $ch = curl_init('https://routes.googleapis.com/directions/v2:computeRoutes');
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_TIMEOUT, 12);
        curl_setopt($ch, CURLOPT_HTTPHEADER, array(
            'Content-Type: application/json',
            'X-Goog-Api-Key: ' . $apiKey,
            'X-Goog-FieldMask: routes.distanceMeters,routes.duration'
        ));
        curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($payload));

        $response = curl_exec($ch);
        $error = curl_error($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if($response === false) {
            return array('ok' => false, 'error' => 'cURL error: ' . $error);
        }

        $decoded = json_decode($response, true);
        if(!is_array($decoded)) {
            return array('ok' => false, 'error' => 'Invalid JSON response from Google Routes API');
        }

        if($httpCode < 200 || $httpCode >= 300) {
            $msg = isset($decoded['error']['message']) ? $decoded['error']['message'] : ('HTTP ' . $httpCode);
            return array('ok' => false, 'error' => 'Google Routes API error: ' . $msg);
        }

        if(empty($decoded['routes']) || !isset($decoded['routes'][0])) {
            return array('ok' => false, 'error' => 'No route found');
        }

        $route = $decoded['routes'][0];
        $distanceMeters = intval($route['distanceMeters'] ?? 0);
        $durationSeconds = parseGoogleDurationSeconds($route['duration'] ?? '0s');
        $distanceKm = round($distanceMeters / 1000, 3);

        return array(
            'ok' => true,
            'distance_meters' => $distanceMeters,
            'distance_km' => $distanceKm,
            'duration_seconds' => $durationSeconds,
            'raw' => $decoded
        );
    }
}

if(!function_exists('calculateDistanceBasedEarning')) {
    function calculateDistanceBasedEarning($totalDistanceKm, $perKmRate, $baseFare)
    {
        $total = (floatval($totalDistanceKm) * floatval($perKmRate)) + floatval($baseFare);
        return round($total, 2);
    }
}

if(!function_exists('haversineDistanceDuration')) {
    // Straight-line distance using Haversine formula × 1.3 road factor
    // Used as fallback when Google Routes API is unavailable/unauthorized
    function haversineDistanceDuration($lat1, $lng1, $lat2, $lng2)
    {
        $lat1 = floatval($lat1); $lng1 = floatval($lng1);
        $lat2 = floatval($lat2); $lng2 = floatval($lng2);

        $earthRadius = 6371; // km
        $dLat = deg2rad($lat2 - $lat1);
        $dLng = deg2rad($lng2 - $lng1);
        $a = sin($dLat/2) * sin($dLat/2)
           + cos(deg2rad($lat1)) * cos(deg2rad($lat2))
           * sin($dLng/2) * sin($dLng/2);
        $c = 2 * atan2(sqrt($a), sqrt(1 - $a));
        $straightKm = $earthRadius * $c;

        // Road distance ≈ straight-line × 1.3 (typical urban road factor)
        $roadKm = round($straightKm * 1.3, 3);

        // Estimate duration: assume avg speed 30 km/h in city
        $durationSec = intval(($roadKm / 30) * 3600);

        return array(
            'ok'               => true,
            'distance_km'      => $roadKm,
            'duration_seconds' => $durationSec,
            'source'           => 'haversine'
        );
    }
}

if(!function_exists('computeOrderDistanceEarning')) {
    function computeOrderDistanceEarning($mysqli, $orderRow)
    {
        $result = array(
            'ok' => false,
            'rider_to_rest_distance_km' => 0,
            'rest_to_user_distance_km' => 0,
            'total_delivery_distance_km' => 0,
            'rider_to_rest_duration_sec' => 0,
            'rest_to_user_duration_sec' => 0,
            'total_delivery_duration_sec' => 0,
            'per_km_rate' => 0,
            'base_fare' => 0,
            'earning' => 0,
            'error' => ''
        );

        if(!is_array($orderRow) || empty($orderRow['id'])) {
            $result['error'] = 'Invalid order row';
            return $result;
        }

        $fareConfig = getDeliveryFareConfig($mysqli);
        $result['per_km_rate'] = $fareConfig['per_km_rate'];
        $result['base_fare'] = $fareConfig['base_fare'];

        if($fareConfig['api_key'] === '') {
            $result['error'] = 'Google API key is not configured';
            $result['earning'] = calculateDistanceBasedEarning(0, $fareConfig['per_km_rate'], $fareConfig['base_fare']);
            return $result;
        }

        $rid = intval($orderRow['rid'] ?? 0);
        $restId = intval($orderRow['rest_id'] ?? 0);

        if($rid <= 0 || $restId <= 0) {
            $result['error'] = 'Order missing rider or restaurant';
            $result['earning'] = calculateDistanceBasedEarning(0, $fareConfig['per_km_rate'], $fareConfig['base_fare']);
            return $result;
        }

        $rest = $mysqli->query("SELECT lats, longs FROM rest_details WHERE id={$restId} LIMIT 1")->fetch_assoc();

        // Use rlats/rlongs from order (saved when rider accepted) as rider starting point.
        // Using tbl_rider current location is wrong — rider has moved by delivery time.
        $riderLat = (isset($orderRow['rlats']) && $orderRow['rlats'] !== '' && $orderRow['rlats'] !== null) ? $orderRow['rlats'] : '';
        $riderLng = (isset($orderRow['rlongs']) && $orderRow['rlongs'] !== '' && $orderRow['rlongs'] !== null) ? $orderRow['rlongs'] : '';

        // Fallback to tbl_rider lats/longs if rlats/rlongs not saved on order
        if($riderLat === '' || $riderLng === '') {
            $rider = $mysqli->query("SELECT lats, longs FROM tbl_rider WHERE id={$rid} LIMIT 1")->fetch_assoc();
            $riderLat = $rider['lats'] ?? '';
            $riderLng = $rider['longs'] ?? '';
        }

        $restLat = $rest['lats'] ?? '';
        $restLng = $rest['longs'] ?? '';
        $userLat = $orderRow['lats'] ?? '';
        $userLng = $orderRow['longs'] ?? '';

        if(!is_numeric($riderLat) || !is_numeric($riderLng) || !is_numeric($restLat) || !is_numeric($restLng) || !is_numeric($userLat) || !is_numeric($userLng)) {
            $result['error'] = 'Missing valid coordinates for rider/restaurant/user';
            $result['earning'] = calculateDistanceBasedEarning(0, $fareConfig['per_km_rate'], $fareConfig['base_fare']);
            return $result;
        }

        $leg1 = googleRoutesDistanceDuration($riderLat, $riderLng, $restLat, $restLng, $fareConfig['api_key']);
        if(empty($leg1['ok'])) {
            // Google API failed — fall back to Haversine formula
            $result['error'] = ($leg1['error'] ?? 'Leg1 failed') . ' [using Haversine fallback]';
            $leg1 = haversineDistanceDuration($riderLat, $riderLng, $restLat, $restLng);
        }

        $leg2 = googleRoutesDistanceDuration($restLat, $restLng, $userLat, $userLng, $fareConfig['api_key']);
        if(empty($leg2['ok'])) {
            // Google API failed — fall back to Haversine formula
            $result['error'] = ($leg2['error'] ?? 'Leg2 failed') . ' [using Haversine fallback]';
            $leg2 = haversineDistanceDuration($restLat, $restLng, $userLat, $userLng);
        }

        $totalDistanceKm = round(floatval($leg1['distance_km']) + floatval($leg2['distance_km']), 3);
        $totalDuration = intval($leg1['duration_seconds']) + intval($leg2['duration_seconds']);

        $result['ok'] = true;
        $result['rider_to_rest_distance_km'] = floatval($leg1['distance_km']);
        $result['rest_to_user_distance_km'] = floatval($leg2['distance_km']);
        $result['total_delivery_distance_km'] = $totalDistanceKm;
        $result['rider_to_rest_duration_sec'] = intval($leg1['duration_seconds']);
        $result['rest_to_user_duration_sec'] = intval($leg2['duration_seconds']);
        $result['total_delivery_duration_sec'] = $totalDuration;
        $result['earning'] = calculateDistanceBasedEarning($totalDistanceKm, $fareConfig['per_km_rate'], $fareConfig['base_fare']);

        return $result;
    }
}

if(!function_exists('saveOrderDistanceEarning')) {
    function saveOrderDistanceEarning($mysqli, $orderId, $distanceData)
    {
        $orderId = intval($orderId);
        if($orderId <= 0 || !is_array($distanceData)) {
            return false;
        }

        $r2rKm = number_format(floatval($distanceData['rider_to_rest_distance_km'] ?? 0), 3, '.', '');
        $r2uKm = number_format(floatval($distanceData['rest_to_user_distance_km'] ?? 0), 3, '.', '');
        $totalKm = number_format(floatval($distanceData['total_delivery_distance_km'] ?? 0), 3, '.', '');
        $r2rSec = intval($distanceData['rider_to_rest_duration_sec'] ?? 0);
        $r2uSec = intval($distanceData['rest_to_user_duration_sec'] ?? 0);
        $totalSec = intval($distanceData['total_delivery_duration_sec'] ?? 0);
        $perKmRate = number_format(floatval($distanceData['per_km_rate'] ?? 0), 2, '.', '');
        $baseFare = number_format(floatval($distanceData['base_fare'] ?? 0), 2, '.', '');
        $earning = number_format(floatval($distanceData['earning'] ?? 0), 2, '.', '');

        $sql = "UPDATE tbl_order SET 
            rider_to_rest_distance_km='{$r2rKm}',
            rest_to_user_distance_km='{$r2uKm}',
            total_delivery_distance_km='{$totalKm}',
            rider_to_rest_duration_sec={$r2rSec},
            rest_to_user_duration_sec={$r2uSec},
            total_delivery_duration_sec={$totalSec},
            rider_per_km_rate='{$perKmRate}',
            rider_base_fare='{$baseFare}',
            rider_distance_earning='{$earning}'
            WHERE id={$orderId} LIMIT 1";

        return $mysqli->query($sql);
    }
}
