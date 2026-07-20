<?php
/**
 * Consumer for 'foodzippy.subscription.distance_earning' — runs the actual
 * Google Routes API distance/earning computation in the background.
 * Run continuously (via Supervisor): php workers/subscription_distance_earning_worker.php
 */

require dirname(__DIR__) . '/include/rabbitmq_config.php';
require dirname(__DIR__) . '/include/restconfig.php';
require dirname(__DIR__) . '/include/subscription_distance_earning_helper.php';

rabbitmq_consume('foodzippy.subscription.distance_earning', function (array $payload) use ($mysqli) {
    if (empty($payload['delivery_entry_id'])) {
        throw new \InvalidArgumentException('Missing delivery_entry_id in message payload');
    }

    ensureSubscriptionDistanceEarningColumns($mysqli);
    $result = computeSubscriptionDeliveryDistanceEarning($mysqli, intval($payload['delivery_entry_id']));

    if (empty($result['success'])) {
        // Matches the existing error_log-and-continue behavior at the call
        // sites — log it, but don't endlessly retry (missing coordinates
        // won't fix themselves on retry).
        rabbitmq_log('DISTANCE_EARNING_FAILED', 'foodzippy.subscription.distance_earning', $result['error'] ?? 'unknown');
    }
});
