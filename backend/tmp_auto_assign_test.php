<?php
require __DIR__ . '/include/restconfig.php';
require __DIR__ . '/include/auto_assign_delivery.php';

header('Content-Type: application/json');

$result = [
    'ok' => false,
    'checks' => [],
    'errors' => []
];

function add_check(&$result, $name, $pass, $details = []) {
    $result['checks'][] = [
        'name' => $name,
        'pass' => $pass,
        'details' => $details
    ];
}

try {
    ensureRiderGeoColumns($mysqli);

    $rest = $mysqli->query(" 
        SELECT rd.id, rd.lats, rd.longs
        FROM rest_details rd
        INNER JOIN tbl_order o ON o.rest_id = rd.id
        WHERE rd.lats IS NOT NULL AND rd.lats != ''
          AND rd.longs IS NOT NULL AND rd.longs != ''
        GROUP BY rd.id
        ORDER BY MAX(o.id) DESC
        LIMIT 1
    ");
    if(!$rest || $rest->num_rows === 0) {
        throw new Exception('No restaurant with valid coordinates and regular orders found for testing');
    }
    $rest = $rest->fetch_assoc();
    $rest_id = (int)$rest['id'];
    $rest_lat = (float)$rest['lats'];
    $rest_lng = (float)$rest['longs'];

    $riders_q = $mysqli->query("SELECT id, title FROM tbl_rider WHERE status = 1 LIMIT 2");
    if(!$riders_q || $riders_q->num_rows < 2) {
        throw new Exception('Need at least 2 active riders (status=1) for test');
    }
    $riders = [];
    while($r = $riders_q->fetch_assoc()) {
        $riders[] = $r;
    }
    $r1 = (int)$riders[0]['id'];
    $r2 = (int)$riders[1]['id'];

    $reg_order_q = $mysqli->query("SELECT id FROM tbl_order WHERE rest_id = {$rest_id} ORDER BY id DESC LIMIT 1");
    if(!$reg_order_q || $reg_order_q->num_rows === 0) {
        throw new Exception('No regular order found for selected restaurant; cannot test assignment update');
    }
    $reg_order_id = (int)$reg_order_q->fetch_assoc()['id'];

    $sub_order_id = 0;
    $sub_rest_id = 0;
    $sub_rest_lat = 0.0;
    $sub_rest_lng = 0.0;
    $sub_col = $mysqli->query("SHOW COLUMNS FROM subscription_orders LIKE 'delivery_boy_id'");
    $has_sub_col = $sub_col && $sub_col->num_rows > 0;
    if($has_sub_col) {
        $sub_order_q = $mysqli->query(" 
            SELECT so.id, so.rest_id, rd.lats, rd.longs
            FROM subscription_orders so
            INNER JOIN rest_details rd ON rd.id = so.rest_id
            WHERE rd.lats IS NOT NULL AND rd.lats != ''
              AND rd.longs IS NOT NULL AND rd.longs != ''
            ORDER BY so.id DESC
            LIMIT 1
        ");
        if($sub_order_q && $sub_order_q->num_rows > 0) {
            $sub = $sub_order_q->fetch_assoc();
            $sub_order_id = (int)$sub['id'];
            $sub_rest_id = (int)$sub['rest_id'];
            $sub_rest_lat = (float)$sub['lats'];
            $sub_rest_lng = (float)$sub['longs'];
        }
    }

    $mysqli->begin_transaction();

    // Prepare rider locations for deterministic test.
    $near_lat = $rest_lat + 0.003; // ~0.3 km
    $near_lng = $rest_lng + 0.003;
    $far_lat = $rest_lat + 0.20; // >10 km
    $far_lng = $rest_lng + 0.20;

    $mysqli->query("UPDATE tbl_rider SET 
        current_lats='{$near_lat}', current_longs='{$near_lng}',
        lats='{$near_lat}', longs='{$near_lng}',
        is_online=1, last_location_at=NOW()
        WHERE id={$r1}");

    $mysqli->query("UPDATE tbl_rider SET 
        current_lats='{$far_lat}', current_longs='{$far_lng}',
        lats='{$far_lat}', longs='{$far_lng}',
        is_online=1, last_location_at=NOW()
        WHERE id={$r2}");

    // Reset target orders before assignment check.
    $mysqli->query("UPDATE tbl_order SET rid=0 WHERE id={$reg_order_id}");
    if($sub_order_id > 0) {
        $mysqli->query("UPDATE subscription_orders SET delivery_boy_id=0 WHERE id={$sub_order_id}");
    }

    $live_pick = getNearestAvailableRiderForRestaurant($mysqli, $rest_id, 10, 5);
    add_check(
        $result,
        'Live mode selects nearest in radius',
        ($live_pick['assigned'] ?? false) && ((int)$live_pick['rider_id'] === $r1) && (($live_pick['source'] ?? '') === 'live_location'),
        $live_pick
    );

    $regular_assign = autoAssignRegularOrderRider($mysqli, $reg_order_id, $rest_id, 10);
    $reg_row = $mysqli->query("SELECT rid FROM tbl_order WHERE id={$reg_order_id}")->fetch_assoc();
    add_check(
        $result,
        'Regular order assignment writes rid',
        ($regular_assign['assigned'] ?? false) && ((int)$reg_row['rid'] === $r1),
        [
            'assignment' => $regular_assign,
            'db_rid' => (int)$reg_row['rid']
        ]
    );

    if($sub_order_id > 0 && $sub_rest_id > 0) {
        $sub_near_lat = $sub_rest_lat + 0.003;
        $sub_near_lng = $sub_rest_lng + 0.003;
        $sub_far_lat = $sub_rest_lat + 0.20;
        $sub_far_lng = $sub_rest_lng + 0.20;

        $mysqli->query("UPDATE tbl_rider SET 
            current_lats='{$sub_near_lat}', current_longs='{$sub_near_lng}',
            lats='{$sub_near_lat}', longs='{$sub_near_lng}',
            is_online=1, last_location_at=NOW()
            WHERE id={$r1}");

        $mysqli->query("UPDATE tbl_rider SET 
            current_lats='{$sub_far_lat}', current_longs='{$sub_far_lng}',
            lats='{$sub_far_lat}', longs='{$sub_far_lng}',
            is_online=1, last_location_at=NOW()
            WHERE id={$r2}");

        $sub_assign = autoAssignSubscriptionOrderRider($mysqli, $sub_order_id, $sub_rest_id, 10);
        $sub_row = $mysqli->query("SELECT delivery_boy_id FROM subscription_orders WHERE id={$sub_order_id}")->fetch_assoc();
        add_check(
            $result,
            'Subscription order assignment writes delivery_boy_id',
            ($sub_assign['assigned'] ?? false) && ((int)$sub_row['delivery_boy_id'] === $r1),
            [
                'assignment' => $sub_assign,
                'db_delivery_boy_id' => (int)$sub_row['delivery_boy_id']
            ]
        );
    } else {
        add_check(
            $result,
            'Subscription assignment test available',
            false,
            ['reason' => 'No subscription order found for test']
        );
    }

    // Fallback mode test: make live locations stale, keep profile lats/longs near.
    $mysqli->query("UPDATE tbl_rider SET is_online=1, last_location_at=DATE_SUB(NOW(), INTERVAL 30 MINUTE) WHERE id IN ({$r1}, {$r2})");
    $mysqli->query("UPDATE tbl_rider SET lats='{$near_lat}', longs='{$near_lng}' WHERE id={$r1}");
    $mysqli->query("UPDATE tbl_rider SET lats='{$far_lat}', longs='{$far_lng}' WHERE id={$r2}");

    $fallback_pick = getNearestAvailableRiderForRestaurant($mysqli, $rest_id, 10, 5);
    add_check(
        $result,
        'Fallback mode works when live data stale',
        ($fallback_pick['assigned'] ?? false) && ((int)$fallback_pick['rider_id'] === $r1) && (($fallback_pick['source'] ?? '') === 'fallback_profile_location'),
        $fallback_pick
    );

    $mysqli->rollback();

    $all_pass = true;
    foreach($result['checks'] as $c) {
        if(empty($c['pass'])) {
            $all_pass = false;
            break;
        }
    }

    $result['ok'] = $all_pass;
    $result['meta'] = [
        'restaurant_id' => $rest_id,
        'tested_riders' => [$r1, $r2],
        'tested_regular_order_id' => $reg_order_id,
        'tested_subscription_order_id' => $sub_order_id,
        'tested_subscription_restaurant_id' => $sub_rest_id,
        'transaction' => 'rolled_back'
    ];

} catch(Throwable $e) {
    if($mysqli && $mysqli->errno === 0) {
        // no-op
    }
    $result['errors'][] = $e->getMessage();
    // best effort rollback
    try { $mysqli->rollback(); } catch(Throwable $ignore) {}
}

echo json_encode($result, JSON_PRETTY_PRINT);
