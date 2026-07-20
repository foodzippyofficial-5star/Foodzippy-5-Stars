<?php
/**
 * Migration: Add per-delivery-entry assignment columns for subscription flow
 *
 * Usage:
 *   php add_subscription_delivery_entry_columns.php
 */

require_once 'include/restconfig.php';
require_once 'include/auto_assign_delivery.php';

header('Content-Type: application/json');

try {
    ensureSubscriptionDeliveryColumns($mysqli);

    echo json_encode([
        'ResponseCode' => '200',
        'Result' => 'true',
        'ResponseMsg' => 'Subscription delivery entry columns ensured successfully',
        'table' => 'subscription_products',
        'expected_columns' => [
            'delivery_boy_id',
            'delivery_status',
            'assigned_at',
            'accepted_at',
            'picked_up_at',
            'delivered_at',
            'otp',
            'otp_generated_at',
            'otp_expiry_at'
        ]
    ]);
} catch(Exception $e) {
    http_response_code(500);
    echo json_encode([
        'ResponseCode' => '500',
        'Result' => 'false',
        'ResponseMsg' => 'Migration failed: ' . $e->getMessage()
    ]);
}
