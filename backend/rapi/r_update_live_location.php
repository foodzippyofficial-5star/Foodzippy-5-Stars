<?php
/**
 * API: Update Rider Live Location
 * Path: rapi/r_update_live_location.php
 * Method: POST
 *
 * Request Body:
 * {
 *   "rider_id": 5,
 *   "lats": "26.912433",
 *   "longs": "75.787270",
 *   "timestamp": "2026-03-18 11:45:00",   // optional, server time used if omitted
 *   "is_online": 1                           // optional, default 1
 * }
 */

require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/auto_assign_delivery.php';
require dirname(dirname(__FILE__)) . '/include/notification_events.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

if(empty($data['rider_id']) || !isset($data['lats']) || !isset($data['longs'])) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Rider ID, lats and longs are required"
    ]);
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rider_id'])) {
    $rider_id = intval($jwt_claims['rider_id']);
} else {
    $rider_id = intval($data['rider_id']);
}
$lats = trim((string)$data['lats']);
$longs = trim((string)$data['longs']);
$is_online = isset($data['is_online']) ? intval($data['is_online']) : 1;
$timestamp = isset($data['timestamp']) && $data['timestamp'] !== ''
    ? $mysqli->real_escape_string($data['timestamp'])
    : date('Y-m-d H:i:s');

if(!is_numeric($lats) || !is_numeric($longs)) {
    echo json_encode([
        "ResponseCode" => "402",
        "Result" => "false",
        "ResponseMsg" => "Invalid coordinates. lats/longs must be numeric"
    ]);
    exit;
}

$lat_num = floatval($lats);
$long_num = floatval($longs);

if($lat_num < -90 || $lat_num > 90 || $long_num < -180 || $long_num > 180) {
    echo json_encode([
        "ResponseCode" => "403",
        "Result" => "false",
        "ResponseMsg" => "Coordinates out of range"
    ]);
    exit;
}

try {
    ensureRiderGeoColumns($mysqli);
    ensureRiderAssignColumn($mysqli);
    ensureRegularOrderAssignmentColumns($mysqli);
    ensureSubscriptionDeliveryColumns($mysqli);

    $rider_check = $mysqli->query("SELECT id, title FROM tbl_rider WHERE id = {$rider_id}");
    if(!$rider_check || $rider_check->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Rider not found"
        ]);
        exit;
    }

    $update_sql = "UPDATE tbl_rider 
                   SET current_lats = '{$lats}', 
                       current_longs = '{$longs}',
                       is_online = {$is_online},
                       last_location_at = '{$timestamp}'
                   WHERE id = {$rider_id}";

    $updated = $mysqli->query($update_sql);

    if(!$updated) {
        echo json_encode([
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Failed to update location: " . $mysqli->error
        ]);
        exit;
    }

    $auto_assign_results = array();
    $timeout_reassign_results = array(
        'regular' => array(),
        'subscription' => array()
    );
    $escalation_results = array(
        'regular' => array('admin_alerts' => array(), 'auto_cancelled' => array()),
        'subscription' => array('admin_alerts' => array(), 'auto_cancelled' => array())
    );

    $timed_out_regular = autoReassignTimedOutRegularOrders($mysqli, 2, 20);
    foreach($timed_out_regular as $reassigned_order) {
        notifyRiderOrderAssigned(
            $mysqli,
            'regular',
            intval($reassigned_order['order_id'] ?? 0),
            intval($reassigned_order['new_rider_id'] ?? 0),
            intval($reassigned_order['rest_id'] ?? 0)
        );
        $timeout_reassign_results['regular'][] = $reassigned_order;
    }

    $timed_out_subscription = autoReassignTimedOutSubscriptionEntries($mysqli, 2, 20);
    foreach($timed_out_subscription as $reassigned_entry) {
        notifyRiderOrderAssigned(
            $mysqli,
            'subscription',
            intval($reassigned_entry['order_id'] ?? 0),
            intval($reassigned_entry['new_rider_id'] ?? 0),
            intval($reassigned_entry['rest_id'] ?? 0)
        );
        $timeout_reassign_results['subscription'][] = $reassigned_entry;
    }

    $escalation_results = processAllOrderAutoEscalations($mysqli, 5, 20, 20);

    if($is_online == 1) {
        $assign_flag_row = $mysqli->query("SELECT COALESCE(is_assign, 0) AS is_assign FROM tbl_rider WHERE id = {$rider_id} LIMIT 1");
        $is_assign_now = 0;
        if($assign_flag_row && $assign_flag_row->num_rows > 0) {
            $assign_flag = $assign_flag_row->fetch_assoc();
            $is_assign_now = intval($assign_flag['is_assign'] ?? 0);
        }

        if($is_assign_now == 0) {
            // Regular accepted orders waiting for rider assignment.
            $pending_regular = $mysqli->query("SELECT id, rest_id FROM tbl_order WHERE rid = 0 AND a_status = '1' AND o_status IN ('Pending', 'accepted', 'Processing', 'PreOrder') ORDER BY id ASC LIMIT 20");
            if($pending_regular) {
                while($ord = $pending_regular->fetch_assoc()) {
                    $try_assign = autoAssignRegularOrderRider($mysqli, intval($ord['id']), intval($ord['rest_id']), 5);
                    if(!empty($try_assign['assigned'])) {
                        $mysqli->query("UPDATE tbl_order SET o_status='accepted' WHERE id=".intval($ord['id']));
                        notifyRiderOrderAssigned(
                            $mysqli,
                            'regular',
                            intval($ord['id']),
                            intval($try_assign['rider_id'] ?? 0),
                            intval($ord['rest_id'])
                        );

                        $auto_assign_results[] = array(
                            'order_type' => 'regular',
                            'order_id' => intval($ord['id']),
                            'assigned' => true,
                            'rider_id' => intval($try_assign['rider_id'] ?? 0),
                            'source' => $try_assign['source'] ?? 'live_location'
                        );
                        break;
                    }
                }
            }

            // If still available, try pending subscription delivery entries.
            $assign_flag_row = $mysqli->query("SELECT COALESCE(is_assign, 0) AS is_assign FROM tbl_rider WHERE id = {$rider_id} LIMIT 1");
            $is_assign_now = 0;
            if($assign_flag_row && $assign_flag_row->num_rows > 0) {
                $assign_flag = $assign_flag_row->fetch_assoc();
                $is_assign_now = intval($assign_flag['is_assign'] ?? 0);
            }

            if($is_assign_now == 0) {
                ensureSubscriptionDeliveryColumns($mysqli);
                $today = date('Y-m-d');
                $pending_subscription = $mysqli->query("SELECT sp.id AS delivery_entry_id, sp.order_id, so.rest_id FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE so.status = 'active' AND sp.is_holiday = 0 AND sp.delivery_boy_id = 0 AND sp.delivery_status = 'pending' AND sp.delivery_date <= '{$today}' ORDER BY sp.delivery_date ASC, FIELD(sp.meal_type, 'breakfast','lunch','dinner') ASC, sp.id ASC LIMIT 20");
                if($pending_subscription) {
                    while($sord = $pending_subscription->fetch_assoc()) {
                        $try_assign = autoAssignSubscriptionDeliveryEntry($mysqli, intval($sord['delivery_entry_id']), intval($sord['rest_id']), 5);
                        if(!empty($try_assign['assigned'])) {
                            notifyRiderOrderAssigned(
                                $mysqli,
                                'subscription',
                                intval($sord['order_id']),
                                intval($try_assign['rider_id'] ?? 0),
                                intval($sord['rest_id'])
                            );

                            $auto_assign_results[] = array(
                                'order_type' => 'subscription',
                                'order_id' => intval($sord['order_id']),
                                'delivery_entry_id' => intval($sord['delivery_entry_id']),
                                'assigned' => true,
                                'rider_id' => intval($try_assign['rider_id'] ?? 0),
                                'source' => $try_assign['source'] ?? 'live_location'
                            );
                            break;
                        }
                    }
                }
            }
        }
    }

    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Live location updated successfully",
        "data" => [
            "rider_id" => $rider_id,
            "lats" => $lats,
            "longs" => $longs,
            "is_online" => $is_online,
            "updated_at" => $timestamp,
            "auto_reassignment" => $timeout_reassign_results,
            "auto_escalation" => $escalation_results,
            "auto_assignment" => $auto_assign_results
        ]
    ]);

} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ]);
}
