<?php

/**
 * Delivery radius helper utilities.
 */

if (!function_exists('zr_normalize_coordinate')) {
    function zr_normalize_coordinate($value)
    {
        if ($value === null || $value === '') {
            return null;
        }

        if (!is_numeric($value)) {
            return null;
        }

        return (float)$value;
    }
}

if (!function_exists('zr_haversine_distance_km')) {
    function zr_haversine_distance_km($lat1, $lon1, $lat2, $lon2)
    {
        $lat1 = zr_normalize_coordinate($lat1);
        $lon1 = zr_normalize_coordinate($lon1);
        $lat2 = zr_normalize_coordinate($lat2);
        $lon2 = zr_normalize_coordinate($lon2);

        if ($lat1 === null || $lon1 === null || $lat2 === null || $lon2 === null) {
            return null;
        }

        $earthRadiusKm = 6371.0;

        $dLat = deg2rad($lat2 - $lat1);
        $dLon = deg2rad($lon2 - $lon1);

        $a = sin($dLat / 2) * sin($dLat / 2) +
            cos(deg2rad($lat1)) * cos(deg2rad($lat2)) *
            sin($dLon / 2) * sin($dLon / 2);

        $c = 2 * atan2(sqrt($a), sqrt(1 - $a));

        return $earthRadiusKm * $c;
    }
}

if (!function_exists('zr_get_delivery_radius_km')) {
    function zr_get_delivery_radius_km(array $restaurant)
    {
        if (isset($restaurant['delivery_radius_km']) && $restaurant['delivery_radius_km'] !== '' && is_numeric($restaurant['delivery_radius_km'])) {
            $radius = (float)$restaurant['delivery_radius_km'];
            if ($radius > 0) {
                return $radius;
            }
        }

        if (isset($restaurant['dradius']) && $restaurant['dradius'] !== '' && is_numeric($restaurant['dradius'])) {
            $radius = (float)$restaurant['dradius'];
            if ($radius > 0) {
                return $radius;
            }
        }

        return 0.0;
    }
}

if (!function_exists('zr_is_within_radius_by_distance')) {
    function zr_is_within_radius_by_distance($distanceKm, $radiusKm)
    {
        if ($distanceKm === null) {
            return false;
        }

        // If radius is not configured, treat as unrestricted for backward compatibility.
        if ($radiusKm <= 0) {
            return true;
        }

        return ((float)$distanceKm <= (float)$radiusKm);
    }
}

if (!function_exists('zr_check_restaurant_delivery_coverage')) {
    function zr_check_restaurant_delivery_coverage(array $restaurant, $userLat, $userLng)
    {
        $distanceKm = zr_haversine_distance_km($restaurant['lats'] ?? null, $restaurant['longs'] ?? null, $userLat, $userLng);
        $radiusKm = zr_get_delivery_radius_km($restaurant);

        return array(
            'distance_km' => $distanceKm,
            'radius_km' => $radiusKm,
            'allowed' => zr_is_within_radius_by_distance($distanceKm, $radiusKm)
        );
    }
}
