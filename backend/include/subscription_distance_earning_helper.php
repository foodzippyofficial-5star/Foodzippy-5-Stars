<?php
/**
 * Subscription Distance Earning Helper
 * 
 * This file ensures subscription orders have the same km-based earning structure as regular orders.
 * Enforces strict rule: No earning when travel_km = 0
 */

require_once __DIR__ . '/delivery_distance_earning_helper.php';
require_once __DIR__ . '/rabbitmq_config.php';

if(!function_exists('queueSubscriptionDistanceEarning')) {
    /**
     * Queue the distance/earning computation instead of running it inline.
     * computeSubscriptionDeliveryDistanceEarning() makes a real outbound call
     * to the Google Routes API — this is fire-and-forget everywhere it's
     * called (result is never read back into the response), so it's a clean
     * async candidate. Falls back to running it inline if RabbitMQ is down,
     * so the earning is never silently lost.
     */
    function queueSubscriptionDistanceEarning($mysqli, $deliveryEntryId)
    {
        $queued = rabbitmq_publish('foodzippy.subscription.distance_earning', array(
            'delivery_entry_id' => intval($deliveryEntryId),
        ));

        if ($queued) {
            return;
        }

        ensureSubscriptionDistanceEarningColumns($mysqli);
        computeSubscriptionDeliveryDistanceEarning($mysqli, $deliveryEntryId);
    }
}

if(!function_exists('ensureSubscriptionDistanceEarningColumns')) {
    /**
     * Add distance and earning columns to subscription_products table
     */
    function ensureSubscriptionDistanceEarningColumns($mysqli)
    {
        // First ensure the table exists
        $table_check = $mysqli->query("SHOW TABLES LIKE 'subscription_products'");
        if(!$table_check || $table_check->num_rows == 0) {
            return; // Table doesn't exist yet
        }

        $columns = array(
            // Distance tracking columns
            'rider_to_rest_distance_km' => "ALTER TABLE subscription_products ADD COLUMN rider_to_rest_distance_km DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT 'Distance from rider to restaurant in KM'",
            'rest_to_user_distance_km' => "ALTER TABLE subscription_products ADD COLUMN rest_to_user_distance_km DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT 'Distance from restaurant to user in KM'",
            'total_delivery_distance_km' => "ALTER TABLE subscription_products ADD COLUMN total_delivery_distance_km DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT 'Total delivery distance in KM'",
            
            // Duration tracking columns
            'rider_to_rest_duration_sec' => "ALTER TABLE subscription_products ADD COLUMN rider_to_rest_duration_sec INT(11) NOT NULL DEFAULT 0 COMMENT 'Travel time from rider to restaurant in seconds'",
            'rest_to_user_duration_sec' => "ALTER TABLE subscription_products ADD COLUMN rest_to_user_duration_sec INT(11) NOT NULL DEFAULT 0 COMMENT 'Travel time from restaurant to user in seconds'",
            'total_delivery_duration_sec' => "ALTER TABLE subscription_products ADD COLUMN total_delivery_duration_sec INT(11) NOT NULL DEFAULT 0 COMMENT 'Total delivery duration in seconds'",
            
            // Earning calculation columns
            'rider_per_km_rate' => "ALTER TABLE subscription_products ADD COLUMN rider_per_km_rate DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Per KM rate used for this delivery'",
            'rider_base_fare' => "ALTER TABLE subscription_products ADD COLUMN rider_base_fare DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Base fare used for this delivery'",
            'rider_distance_earning' => "ALTER TABLE subscription_products ADD COLUMN rider_distance_earning DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT 'Final earning based on KM traveled'",
            
            // Metadata
            'earning_calculation_method' => "ALTER TABLE subscription_products ADD COLUMN earning_calculation_method VARCHAR(50) DEFAULT 'km_based' COMMENT 'Method used: km_based or legacy'"
        );

        foreach($columns as $column => $alterSql) {
            $check = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE '{$column}'");
            if(!$check || $check->num_rows == 0) {
                $result = $mysqli->query($alterSql);
                if(!$result) {
                    error_log("Failed to add column {$column} to subscription_products: " . $mysqli->error);
                }
            }
        }
    }
}

if(!function_exists('calculateSubscriptionDeliveryEarning')) {
    /**
     * Calculate subscription delivery earning based on distance traveled
     * STRICT RULE: Returns 0.00 if total_delivery_distance_km is 0
     * 
     * @param float $totalDistanceKm Total distance traveled in KM
     * @param float $perKmRate Per KM rate from config
     * @param float $baseFare Base fare from config
     * @return float Calculated earning (0.00 if distance is 0)
     */
    function calculateSubscriptionDeliveryEarning($totalDistanceKm, $perKmRate, $baseFare)
    {
        $distance = floatval($totalDistanceKm);
        
        // STRICT RULE: No earning when travel km = 0
        if($distance <= 0) {
            return 0.00;
        }
        
        $earning = ($distance * floatval($perKmRate)) + floatval($baseFare);
        return round($earning, 2);
    }
}

if(!function_exists('computeSubscriptionDeliveryDistanceEarningFromData')) {
    /**
     * Compute distance and earning for a subscription delivery entry from data array
     * Uses Google Routes API for accurate distance calculation
     * 
     * @param mysqli $mysqli Database connection
     * @param array $deliveryEntry Delivery entry data with coordinates
     * @return array Result with distance data and earning
     */
    function computeSubscriptionDeliveryDistanceEarningFromData($mysqli, $deliveryEntry)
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

        // Get fare configuration
        $fareConfig = getDeliveryFareConfig($mysqli);
        $apiKey = $fareConfig['api_key'];
        $perKmRate = $fareConfig['per_km_rate'];
        $baseFare = $fareConfig['base_fare'];

        $result['per_km_rate'] = $perKmRate;
        $result['base_fare'] = $baseFare;

        // Validate coordinates
        $riderLat = floatval($deliveryEntry['rider_lat'] ?? 0);
        $riderLng = floatval($deliveryEntry['rider_lng'] ?? 0);
        $restLat = floatval($deliveryEntry['rest_lat'] ?? 0);
        $restLng = floatval($deliveryEntry['rest_lng'] ?? 0);
        $userLat = floatval($deliveryEntry['user_lat'] ?? 0);
        $userLng = floatval($deliveryEntry['user_lng'] ?? 0);

        // Check if API key is available
        if(empty($apiKey)) {
            $result['error'] = 'Google Routes API key not configured';
            return $result;
        }

        // Leg 1: Rider to Restaurant
        if($riderLat && $riderLng && $restLat && $restLng) {
            $leg1 = googleRoutesDistanceDuration($riderLat, $riderLng, $restLat, $restLng, $apiKey);
            if($leg1['ok']) {
                $result['rider_to_rest_distance_km'] = $leg1['distance_km'];
                $result['rider_to_rest_duration_sec'] = $leg1['duration_seconds'];
            } else {
                $result['error'] .= 'Leg 1 error: ' . $leg1['error'] . '; ';
            }
        }

        // Leg 2: Restaurant to User
        if($restLat && $restLng && $userLat && $userLng) {
            $leg2 = googleRoutesDistanceDuration($restLat, $restLng, $userLat, $userLng, $apiKey);
            if($leg2['ok']) {
                $result['rest_to_user_distance_km'] = $leg2['distance_km'];
                $result['rest_to_user_duration_sec'] = $leg2['duration_seconds'];
            } else {
                $result['error'] .= 'Leg 2 error: ' . $leg2['error'] . '; ';
            }
        }

        // Calculate totals
        $result['total_delivery_distance_km'] = $result['rider_to_rest_distance_km'] + $result['rest_to_user_distance_km'];
        $result['total_delivery_duration_sec'] = $result['rider_to_rest_duration_sec'] + $result['rest_to_user_duration_sec'];

        // Calculate earning - STRICT RULE: Returns 0 if distance is 0
        $result['earning'] = calculateSubscriptionDeliveryEarning(
            $result['total_delivery_distance_km'],
            $perKmRate,
            $baseFare
        );

        $result['ok'] = ($result['total_delivery_distance_km'] > 0);

        return $result;
    }
}

if(!function_exists('computeSubscriptionDeliveryDistanceEarning')) {
    /**
     * Compute and store distance earning for subscription delivery entry by ID
     * Fetches delivery data, calculates distance, and updates database
     * 
     * @param mysqli $mysqli Database connection
     * @param int $deliveryEntryId Subscription product/delivery entry ID
     * @return array Result with success status and earning data
     */
    function computeSubscriptionDeliveryDistanceEarning($mysqli, $deliveryEntryId)
    {
        $entryId = intval($deliveryEntryId);
        $response = array(
            'success' => false,
            'entry_id' => $entryId,
            'earning' => 0,
            'distance_km' => 0,
            'error' => ''
        );

        if($entryId <= 0) {
            $response['error'] = 'Invalid delivery entry ID';
            return $response;
        }

        // Fetch delivery entry with all required coordinates
        $query = "
            SELECT 
                sp.id,
                sp.order_id,
                sp.delivery_boy_id,
                sp.meal_type,
                sp.delivery_date,
                r.lats as rider_lat,
                r.longs as rider_lng,
                rest.lats as rest_lat,
                rest.longs as rest_lng,
                u.lats as user_lat,
                u.longs as user_lng,
                so.user_id,
                so.rest_id
            FROM subscription_products sp
            INNER JOIN subscription_orders so ON so.id = sp.order_id
            LEFT JOIN tbl_rider r ON r.id = sp.delivery_boy_id
            LEFT JOIN tbl_rest rest ON rest.id = so.rest_id
            LEFT JOIN tbl_user u ON u.id = so.user_id
            WHERE sp.id = {$entryId}
            LIMIT 1
        ";

        $result = $mysqli->query($query);
        if(!$result || $result->num_rows == 0) {
            $response['error'] = 'Delivery entry not found';
            return $response;
        }

        $entry = $result->fetch_assoc();

        // Prepare data for distance calculation
        $deliveryData = array(
            'rider_lat' => $entry['rider_lat'],
            'rider_lng' => $entry['rider_lng'],
            'rest_lat' => $entry['rest_lat'],
            'rest_lng' => $entry['rest_lng'],
            'user_lat' => $entry['user_lat'],
            'user_lng' => $entry['user_lng']
        );

        // Calculate distance and earning
        $distanceResult = computeSubscriptionDeliveryDistanceEarningFromData($mysqli, $deliveryData);

        if(!$distanceResult['ok']) {
            $response['error'] = $distanceResult['error'] ?: 'Distance calculation failed or resulted in 0 km';
            $response['distance_km'] = 0;
            $response['earning'] = 0;
            // Still update with 0 values to mark as calculated
        }

        // Update the database
        $updated = updateSubscriptionDeliveryEarning($mysqli, $entryId, $distanceResult);

        if($updated) {
            $response['success'] = true;
            $response['earning'] = $distanceResult['earning'];
            $response['distance_km'] = $distanceResult['total_delivery_distance_km'];
            $response['calculation_details'] = array(
                'rider_to_rest_km' => $distanceResult['rider_to_rest_distance_km'],
                'rest_to_user_km' => $distanceResult['rest_to_user_distance_km'],
                'total_km' => $distanceResult['total_delivery_distance_km'],
                'per_km_rate' => $distanceResult['per_km_rate'],
                'base_fare' => $distanceResult['base_fare']
            );
        } else {
            $response['error'] = 'Failed to update database';
        }

        return $response;
    }
}

if(!function_exists('updateSubscriptionDeliveryEarning')) {
    /**
     * Update subscription delivery entry with distance and earning data
     * 
     * @param mysqli $mysqli Database connection
     * @param int $deliveryEntryId Subscription product/delivery entry ID
     * @param array $distanceData Distance and earning data
     * @return bool Success status
     */
    function updateSubscriptionDeliveryEarning($mysqli, $deliveryEntryId, $distanceData)
    {
        $entryId = intval($deliveryEntryId);
        
        $riderToRestKm = floatval($distanceData['rider_to_rest_distance_km'] ?? 0);
        $restToUserKm = floatval($distanceData['rest_to_user_distance_km'] ?? 0);
        $totalKm = floatval($distanceData['total_delivery_distance_km'] ?? 0);
        $riderToRestSec = intval($distanceData['rider_to_rest_duration_sec'] ?? 0);
        $restToUserSec = intval($distanceData['rest_to_user_duration_sec'] ?? 0);
        $totalSec = intval($distanceData['total_delivery_duration_sec'] ?? 0);
        $perKmRate = floatval($distanceData['per_km_rate'] ?? 0);
        $baseFare = floatval($distanceData['base_fare'] ?? 0);
        $earning = floatval($distanceData['earning'] ?? 0);

        $stmt = $mysqli->prepare("
            UPDATE subscription_products
            SET
                rider_to_rest_distance_km = ?,
                rest_to_user_distance_km = ?,
                total_delivery_distance_km = ?,
                rider_to_rest_duration_sec = ?,
                rest_to_user_duration_sec = ?,
                total_delivery_duration_sec = ?,
                rider_per_km_rate = ?,
                rider_base_fare = ?,
                rider_distance_earning = ?,
                earning_calculation_method = 'km_based',
                calculated_at = NOW(),
                updated_at = NOW()
            WHERE id = ?
        ");

        if(!$stmt) {
            error_log("Failed to prepare subscription earning update: " . $mysqli->error);
            return false;
        }

        $stmt->bind_param(
            "dddiiddddi",
            $riderToRestKm,
            $restToUserKm,
            $totalKm,
            $riderToRestSec,
            $restToUserSec,
            $totalSec,
            $perKmRate,
            $baseFare,
            $earning,
            $entryId
        );

        $success = $stmt->execute();
        $stmt->close();

        return $success;
    }
}

if(!function_exists('getSubscriptionEarningForRider')) {
    /**
     * Get total subscription earnings for a rider (km-based only)
     * STRICT RULE: Only counts deliveries where total_delivery_distance_km > 0
     * 
     * @param mysqli $mysqli Database connection
     * @param int $riderId Delivery boy ID
     * @param string $startDate Optional start date filter
     * @param string $endDate Optional end date filter
     * @return array Earnings data
     */
    function getSubscriptionEarningForRider($mysqli, $riderId, $startDate = '', $endDate = '')
    {
        $riderId = intval($riderId);
        
        // Check if table and columns exist
        $table_check = $mysqli->query("SHOW TABLES LIKE 'subscription_products'");
        if(!$table_check || $table_check->num_rows == 0) {
            return [
                'order_count' => 0,
                'total_km' => 0,
                'total_earnings' => 0,
                'deliveries_with_km' => 0,
                'deliveries_without_km' => 0
            ];
        }

        ensureSubscriptionDistanceEarningColumns($mysqli);

        $dateFilter = '';
        if(!empty($startDate) && !empty($endDate)) {
            $dateFilter = " AND DATE(delivered_at) BETWEEN '{$startDate}' AND '{$endDate}'";
        }

        // Query with STRICT km-based filtering
        $query = "
            SELECT 
                COUNT(*) as order_count,
                COALESCE(SUM(total_delivery_distance_km), 0) as total_km,
                COALESCE(SUM(CASE 
                    WHEN total_delivery_distance_km > 0 THEN rider_distance_earning 
                    ELSE 0 
                END), 0) as total_earnings,
                SUM(CASE WHEN total_delivery_distance_km > 0 THEN 1 ELSE 0 END) as deliveries_with_km,
                SUM(CASE WHEN total_delivery_distance_km = 0 THEN 1 ELSE 0 END) as deliveries_without_km
            FROM subscription_products
            WHERE delivery_boy_id = {$riderId} 
            AND delivery_status = 'delivered'
            {$dateFilter}
        ";

        $result = $mysqli->query($query);
        if(!$result) {
            error_log("Failed to get subscription earnings: " . $mysqli->error);
            return [
                'order_count' => 0,
                'total_km' => 0,
                'total_earnings' => 0,
                'deliveries_with_km' => 0,
                'deliveries_without_km' => 0
            ];
        }

        $data = $result->fetch_assoc();
        return [
            'order_count' => intval($data['order_count'] ?? 0),
            'total_km' => floatval($data['total_km'] ?? 0),
            'total_earnings' => floatval($data['total_earnings'] ?? 0),
            'deliveries_with_km' => intval($data['deliveries_with_km'] ?? 0),
            'deliveries_without_km' => intval($data['deliveries_without_km'] ?? 0)
        ];
    }
}

?>
