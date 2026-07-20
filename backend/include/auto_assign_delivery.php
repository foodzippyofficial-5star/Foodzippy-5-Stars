<?php

require_once dirname(__FILE__) . '/notification_events.php';

if(!function_exists('ensureRiderGeoColumns')) {
    function ensureRiderGeoColumns($mysqli)
    {
        $check_lats = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'lats'");
        if(!$check_lats || $check_lats->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN lats VARCHAR(50) DEFAULT NULL AFTER landmark");
        }

        $check_longs = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'longs'");
        if(!$check_longs || $check_longs->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN longs VARCHAR(50) DEFAULT NULL AFTER lats");
        }

        $check_current_lats = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'current_lats'");
        if(!$check_current_lats || $check_current_lats->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN current_lats VARCHAR(50) DEFAULT NULL AFTER longs");
        }

        $check_current_longs = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'current_longs'");
        if(!$check_current_longs || $check_current_longs->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN current_longs VARCHAR(50) DEFAULT NULL AFTER current_lats");
        }

        $check_is_online = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'is_online'");
        if(!$check_is_online || $check_is_online->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN is_online TINYINT(1) DEFAULT 0 AFTER current_longs");
        }

        $check_last_location_at = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'last_location_at'");
        if(!$check_last_location_at || $check_last_location_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN last_location_at DATETIME DEFAULT NULL AFTER is_online");
        }
    }
}

if(!function_exists('ensureRiderAssignColumn')) {
    function ensureRiderAssignColumn($mysqli)
    {
        $check_is_assign = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'is_assign'");
        if(!$check_is_assign || $check_is_assign->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN is_assign TINYINT(1) NOT NULL DEFAULT 0 AFTER is_online");
        }
    }
}

if(!function_exists('ensureSubscriptionDeliveryColumns')) {
    function ensureSubscriptionDeliveryColumns($mysqli)
    {
        $check_delivery_boy = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'delivery_boy_id'");
        if(!$check_delivery_boy || $check_delivery_boy->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN delivery_boy_id INT(11) NOT NULL DEFAULT 0 AFTER order_id");
        }

        $check_delivery_status = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'delivery_status'");
        if(!$check_delivery_status || $check_delivery_status->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN delivery_status VARCHAR(30) NOT NULL DEFAULT 'pending' AFTER status");
        }

        $check_assigned_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'assigned_at'");
        if(!$check_assigned_at || $check_assigned_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN assigned_at DATETIME DEFAULT NULL AFTER delivery_status");
        }

        $check_accepted_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'accepted_at'");
        if(!$check_accepted_at || $check_accepted_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN accepted_at DATETIME DEFAULT NULL AFTER assigned_at");
        }

        $check_picked_up_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'picked_up_at'");
        if(!$check_picked_up_at || $check_picked_up_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN picked_up_at DATETIME DEFAULT NULL AFTER accepted_at");
        }

        $check_delivered_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'delivered_at'");
        if(!$check_delivered_at || $check_delivered_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN delivered_at DATETIME DEFAULT NULL AFTER picked_up_at");
        }

        $check_otp = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'otp'");
        if(!$check_otp || $check_otp->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN otp VARCHAR(10) DEFAULT NULL AFTER delivered_at");
        }

        $check_otp_generated = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'otp_generated_at'");
        if(!$check_otp_generated || $check_otp_generated->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN otp_generated_at DATETIME DEFAULT NULL AFTER otp");
        }

        $check_otp_expiry = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'otp_expiry_at'");
        if(!$check_otp_expiry || $check_otp_expiry->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN otp_expiry_at DATETIME DEFAULT NULL AFTER otp_generated_at");
        }

        $check_auto_assign_started_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'auto_assign_started_at'");
        if(!$check_auto_assign_started_at || $check_auto_assign_started_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN auto_assign_started_at DATETIME DEFAULT NULL AFTER assigned_at");
        }

        $check_no_rider_alert_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'no_rider_alert_at'");
        if(!$check_no_rider_alert_at || $check_no_rider_alert_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN no_rider_alert_at DATETIME DEFAULT NULL AFTER auto_assign_started_at");
        }

        $check_auto_cancelled_at = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'auto_cancelled_at'");
        if(!$check_auto_cancelled_at || $check_auto_cancelled_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN auto_cancelled_at DATETIME DEFAULT NULL AFTER no_rider_alert_at");
        }

        $check_cancel_reason = $mysqli->query("SHOW COLUMNS FROM subscription_products LIKE 'cancel_reason'");
        if(!$check_cancel_reason || $check_cancel_reason->num_rows == 0) {
            $mysqli->query("ALTER TABLE subscription_products ADD COLUMN cancel_reason VARCHAR(255) DEFAULT NULL AFTER auto_cancelled_at");
        }

        $mysqli->query("UPDATE subscription_products SET status='pending' WHERE status='scheduled'");
        $mysqli->query("UPDATE subscription_products SET delivery_status = CASE WHEN status='delivered' THEN 'delivered' ELSE 'pending' END WHERE delivery_status IS NULL OR delivery_status = ''");
    }
}

if(!function_exists('ensureRegularOrderAssignmentColumns')) {
    function ensureRegularOrderAssignmentColumns($mysqli)
    {
        $check_assigned_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'rider_assigned_at'");
        if(!$check_assigned_at || $check_assigned_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN rider_assigned_at DATETIME DEFAULT NULL AFTER rid");
        }

        $check_vendor_accepted_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'vendor_accepted_at'");
        if(!$check_vendor_accepted_at || $check_vendor_accepted_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN vendor_accepted_at DATETIME DEFAULT NULL AFTER rider_assigned_at");
        }

        $check_auto_assign_started_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'auto_assign_started_at'");
        if(!$check_auto_assign_started_at || $check_auto_assign_started_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN auto_assign_started_at DATETIME DEFAULT NULL AFTER vendor_accepted_at");
        }

        $check_no_rider_alert_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'no_rider_alert_at'");
        if(!$check_no_rider_alert_at || $check_no_rider_alert_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN no_rider_alert_at DATETIME DEFAULT NULL AFTER auto_assign_started_at");
        }

        $check_vendor_no_response_alert_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'vendor_no_response_alert_at'");
        if(!$check_vendor_no_response_alert_at || $check_vendor_no_response_alert_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN vendor_no_response_alert_at DATETIME DEFAULT NULL AFTER no_rider_alert_at");
        }

        $check_vendor_no_response_user_notified_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'vendor_no_response_user_notified_at'");
        if(!$check_vendor_no_response_user_notified_at || $check_vendor_no_response_user_notified_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN vendor_no_response_user_notified_at DATETIME DEFAULT NULL AFTER vendor_no_response_alert_at");
        }

        $check_auto_cancelled_at = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'auto_cancelled_at'");
        if(!$check_auto_cancelled_at || $check_auto_cancelled_at->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN auto_cancelled_at DATETIME DEFAULT NULL AFTER no_rider_alert_at");
        }

        $check_cancel_reason = $mysqli->query("SHOW COLUMNS FROM tbl_order LIKE 'cancel_reason'");
        if(!$check_cancel_reason || $check_cancel_reason->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_order ADD COLUMN cancel_reason VARCHAR(255) DEFAULT NULL AFTER auto_cancelled_at");
        }
    }
}

if(!function_exists('ensureAdminDeliveryAlertsTable')) {
    function ensureAdminDeliveryAlertsTable($mysqli)
    {
        $mysqli->query("CREATE TABLE IF NOT EXISTS admin_delivery_alerts (
            id INT(11) NOT NULL AUTO_INCREMENT,
            order_type VARCHAR(30) NOT NULL DEFAULT 'regular',
            order_id INT(11) NOT NULL,
            delivery_entry_id INT(11) NOT NULL DEFAULT 0,
            alert_type VARCHAR(60) NOT NULL,
            title VARCHAR(255) NOT NULL,
            message TEXT,
            is_read TINYINT(1) NOT NULL DEFAULT 0,
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
            PRIMARY KEY (id),
            UNIQUE KEY uniq_order_entry_alert_type (order_type, order_id, delivery_entry_id, alert_type),
            KEY idx_alert_read_created (is_read, created_at)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

        $check_order_type = $mysqli->query("SHOW COLUMNS FROM admin_delivery_alerts LIKE 'order_type'");
        if(!$check_order_type || $check_order_type->num_rows == 0) {
            $mysqli->query("ALTER TABLE admin_delivery_alerts ADD COLUMN order_type VARCHAR(30) NOT NULL DEFAULT 'regular' AFTER id");
        }

        $check_delivery_entry = $mysqli->query("SHOW COLUMNS FROM admin_delivery_alerts LIKE 'delivery_entry_id'");
        if(!$check_delivery_entry || $check_delivery_entry->num_rows == 0) {
            $mysqli->query("ALTER TABLE admin_delivery_alerts ADD COLUMN delivery_entry_id INT(11) NOT NULL DEFAULT 0 AFTER order_id");
        }

        $old_unique = $mysqli->query("SHOW INDEX FROM admin_delivery_alerts WHERE Key_name = 'uniq_order_alert_type'");
        if($old_unique && $old_unique->num_rows > 0) {
            $mysqli->query("ALTER TABLE admin_delivery_alerts DROP INDEX uniq_order_alert_type");
        }

        $new_unique = $mysqli->query("SHOW INDEX FROM admin_delivery_alerts WHERE Key_name = 'uniq_order_entry_alert_type'");
        if(!$new_unique || $new_unique->num_rows == 0) {
            $mysqli->query("ALTER TABLE admin_delivery_alerts ADD UNIQUE KEY uniq_order_entry_alert_type (order_type, order_id, delivery_entry_id, alert_type)");
        }
    }
}

if(!function_exists('ensureUserRefundTableForAutoCancel')) {
    function ensureUserRefundTableForAutoCancel($mysqli)
    {
        $mysqli->query("CREATE TABLE IF NOT EXISTS user_refund (
          id INT(11) NOT NULL AUTO_INCREMENT,
          user_id INT(11) NOT NULL,
          refund_id VARCHAR(100) UNIQUE,
          order_id INT(11) DEFAULT 0,
          amount DECIMAL(10, 2) NOT NULL,
          reason TEXT NOT NULL,
          refund_method VARCHAR(100) DEFAULT 'Original Payment Method',
          status VARCHAR(50) DEFAULT 'pending',
          approved_by VARCHAR(100) DEFAULT NULL,
          rejection_reason TEXT DEFAULT NULL,
          created_date DATETIME DEFAULT CURRENT_TIMESTAMP,
          approved_date DATETIME DEFAULT NULL,
          PRIMARY KEY (id),
          KEY status_idx (status),
          KEY user_id_idx (user_id),
          KEY created_date_idx (created_date)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    }
}

if(!function_exists('markRegularOrderAutoAssignStarted')) {
    function markRegularOrderAutoAssignStarted($mysqli, $order_id)
    {
        ensureRegularOrderAssignmentColumns($mysqli);
        $order_id = intval($order_id);
        if($order_id <= 0) {
            return false;
        }

        return (bool)$mysqli->query("UPDATE tbl_order SET auto_assign_started_at = COALESCE(auto_assign_started_at, vendor_accepted_at, NOW()) WHERE id = {$order_id}");
    }
}

if(!function_exists('seedRegularAutoAssignStartForAcceptedOrders')) {
    function seedRegularAutoAssignStartForAcceptedOrders($mysqli, $limit = 50)
    {
        ensureRegularOrderAssignmentColumns($mysqli);

        $limit = max(1, intval($limit));
        $mysqli->query("UPDATE tbl_order
            SET auto_assign_started_at = COALESCE(vendor_accepted_at, rider_assigned_at, odate, NOW())
            WHERE a_status = '1'
              AND LOWER(o_status) = 'accepted'
              AND auto_assign_started_at IS NULL
            ORDER BY id ASC
            LIMIT {$limit}");
    }
}

if(!function_exists('createAdminVendorNoResponseAlertAfterTimeout')) {
    function createAdminVendorNoResponseAlertAfterTimeout($mysqli, $alert_after_minutes = 5, $limit = 20)
    {
        ensureRegularOrderAssignmentColumns($mysqli);
        ensureAdminDeliveryAlertsTable($mysqli);

        $timeout_seconds = max(60, intval($alert_after_minutes) * 60);
        $limit = max(1, intval($limit));

        $orders_q = $mysqli->query("SELECT id, uid, rest_id, odate
            FROM tbl_order
            WHERE LOWER(o_status) = 'pending'
              AND (a_status = '0' OR a_status = 0)
              AND vendor_no_response_alert_at IS NULL
              AND TIMESTAMPDIFF(SECOND, odate, NOW()) >= {$timeout_seconds}
            ORDER BY odate ASC
            LIMIT {$limit}");

        if(!$orders_q) {
            return array();
        }

        $alerts = array();
        while($ord = $orders_q->fetch_assoc()) {
            $order_id = intval($ord['id'] ?? 0);
            $user_id = intval($ord['uid'] ?? 0);
            $rest_id = intval($ord['rest_id'] ?? 0);
            if($order_id <= 0 || $user_id <= 0 || $rest_id <= 0) {
                continue;
            }

            $title = 'Vendor Response Pending';
            $message = 'Order #' . $order_id . ' has no vendor response for more than ' . intval($alert_after_minutes) . ' minutes.';
            $title_sql = $mysqli->real_escape_string($title);
            $message_sql = $mysqli->real_escape_string($message);

            $inserted = $mysqli->query("INSERT INTO admin_delivery_alerts (order_type, order_id, delivery_entry_id, alert_type, title, message, is_read, created_at)
                VALUES ('regular', {$order_id}, 0, 'vendor_no_response_5min', '{$title_sql}', '{$message_sql}', 0, NOW())
                ON DUPLICATE KEY UPDATE updated_at = NOW(), message = VALUES(message)");

            if($inserted) {
                $mysqli->query("UPDATE tbl_order
                    SET vendor_no_response_alert_at = COALESCE(vendor_no_response_alert_at, NOW()),
                        vendor_no_response_user_notified_at = COALESCE(vendor_no_response_user_notified_at, NOW())
                    WHERE id = {$order_id}");

                notifyUserVendorNoResponse($mysqli, 'regular', $order_id, $user_id, $rest_id, intval($alert_after_minutes));

                $alerts[] = array(
                    'order_id' => $order_id,
                    'user_id' => $user_id,
                    'rest_id' => $rest_id,
                    'title' => $title,
                    'message' => $message
                );
            }
        }

        return $alerts;
    }
}

if(!function_exists('autoCancelVendorNoResponseRegularOrders')) {
    function autoCancelVendorNoResponseRegularOrders($mysqli, $cancel_after_minutes = 20, $limit = 20)
    {
        ensureRegularOrderAssignmentColumns($mysqli);

        $timeout_seconds = max(60, intval($cancel_after_minutes) * 60);
        $limit = max(1, intval($limit));
        $cancel_reason = 'Auto-cancelled: restaurant did not respond in time.';
        $cancel_reason_sql = $mysqli->real_escape_string($cancel_reason);

        $orders_q = $mysqli->query("SELECT id, uid, rest_id, rid, o_total
            FROM tbl_order
            WHERE LOWER(o_status) = 'pending'
              AND (a_status = '0' OR a_status = 0)
              AND TIMESTAMPDIFF(SECOND, odate, NOW()) >= {$timeout_seconds}
            ORDER BY odate ASC
            LIMIT {$limit}");

        if(!$orders_q) {
            return array();
        }

        $cancelled = array();
        while($ord = $orders_q->fetch_assoc()) {
            $order_id = intval($ord['id'] ?? 0);
            $user_id = intval($ord['uid'] ?? 0);
            $rest_id = intval($ord['rest_id'] ?? 0);
            $old_rider_id = intval($ord['rid'] ?? 0);
            $amount = isset($ord['o_total']) ? floatval($ord['o_total']) : 0;

            if($order_id <= 0 || $user_id <= 0 || $rest_id <= 0) {
                continue;
            }

            $updated = $mysqli->query("UPDATE tbl_order
                SET o_status = 'Cancelled',
                    order_status = 8,
                    a_status = '2',
                    rid = 0,
                    rider_assigned_at = NULL,
                    auto_cancelled_at = NOW(),
                    cancel_reason = '{$cancel_reason_sql}'
                WHERE id = {$order_id} AND LOWER(o_status) = 'pending' AND (a_status = '0' OR a_status = 0)");

            if(!$updated || $mysqli->affected_rows <= 0) {
                continue;
            }

            if($old_rider_id > 0) {
                refreshRiderAssignStateByLoad($mysqli, $old_rider_id);
            }

            if($amount > 0) {
                createAutoCancelRefundEntry($mysqli, $user_id, $order_id, $amount, $cancel_reason);
            }

            notifyUserVendorNoResponseAutoCancelled($mysqli, 'regular', $order_id, $user_id, $rest_id, $cancel_reason);
            notifyVendorOrderNoResponseAutoCancelled($mysqli, 'regular', $order_id, $rest_id, $cancel_reason);
            generateAutoCouponForCancelledOrder($mysqli, $user_id, $order_id, $rest_id, 50, 30);

            $cancelled[] = array(
                'order_id' => $order_id,
                'user_id' => $user_id,
                'rest_id' => $rest_id,
                'old_rider_id' => $old_rider_id,
                'refund_amount' => $amount,
                'cancel_reason' => $cancel_reason
            );
        }

        return $cancelled;
    }
}

if(!function_exists('createAdminNoRiderAlertAfterTimeout')) {
    function createAdminNoRiderAlertAfterTimeout($mysqli, $alert_after_minutes = 5, $limit = 20)
    {
        ensureRegularOrderAssignmentColumns($mysqli);
        ensureAdminDeliveryAlertsTable($mysqli);

        $timeout_seconds = max(60, intval($alert_after_minutes) * 60);
        $limit = max(1, intval($limit));

        $orders_q = $mysqli->query("SELECT id, uid, rest_id, rid, auto_assign_started_at
            FROM tbl_order
            WHERE a_status = '1'
              AND LOWER(o_status) = 'accepted'
              AND auto_assign_started_at IS NOT NULL
              AND no_rider_alert_at IS NULL
              AND TIMESTAMPDIFF(SECOND, auto_assign_started_at, NOW()) >= {$timeout_seconds}
            ORDER BY auto_assign_started_at ASC
            LIMIT {$limit}");

        if(!$orders_q) {
            return array();
        }

        $alerts = array();
        while($ord = $orders_q->fetch_assoc()) {
            $order_id = intval($ord['id'] ?? 0);
            if($order_id <= 0) {
                continue;
            }

            $rest_id = intval($ord['rest_id'] ?? 0);
            $rid = intval($ord['rid'] ?? 0);

            $title = 'No Delivery Boy Assigned';
            $message = 'Order #' . $order_id . ' has no successful rider acceptance within 5 minutes. Please monitor assignment.';
            $title_sql = $mysqli->real_escape_string($title);
            $message_sql = $mysqli->real_escape_string($message);

            $inserted = $mysqli->query("INSERT INTO admin_delivery_alerts (order_id, alert_type, title, message, is_read, created_at)
                VALUES ({$order_id}, 'no_rider_10min', '{$title_sql}', '{$message_sql}', 0, NOW())
                ON DUPLICATE KEY UPDATE updated_at = NOW()");

            if($inserted) {
                $mysqli->query("UPDATE tbl_order SET no_rider_alert_at = COALESCE(no_rider_alert_at, NOW()) WHERE id = {$order_id}");
                notifyUserNoRiderAssignedYet($mysqli, 'regular', $order_id, intval($ord['uid'] ?? 0), $rest_id, intval($alert_after_minutes));

                $alerts[] = array(
                    'order_id' => $order_id,
                    'rest_id' => $rest_id,
                    'rider_id' => $rid,
                    'title' => $title,
                    'message' => $message
                );
            }
        }

        return $alerts;
    }
}

if(!function_exists('createAutoCancelRefundEntry')) {
    function createAutoCancelRefundEntry($mysqli, $user_id, $order_id, $amount, $reason)
    {
        ensureUserRefundTableForAutoCancel($mysqli);

        $user_id = intval($user_id);
        $order_id = intval($order_id);
        $amount = floatval($amount);
        $reason = trim((string)$reason);

        if($user_id <= 0 || $order_id <= 0 || $amount <= 0 || $reason === '') {
            return false;
        }

        $already_q = $mysqli->query("SELECT id FROM user_refund WHERE user_id = {$user_id} AND order_id = {$order_id} LIMIT 1");
        if($already_q && $already_q->num_rows > 0) {
            return true;
        }

        $refund_id = 'REF-AUTO-' . $order_id . '-' . $user_id;
        $reason_sql = $mysqli->real_escape_string($reason);
        $method_sql = $mysqli->real_escape_string('Original Payment Method');
        $refund_sql = $mysqli->real_escape_string($refund_id);
        $amount_sql = number_format($amount, 2, '.', '');

        return (bool)$mysqli->query("INSERT INTO user_refund (user_id, order_id, amount, reason, refund_method, refund_id, status, created_date)
            VALUES ({$user_id}, {$order_id}, {$amount_sql}, '{$reason_sql}', '{$method_sql}', '{$refund_sql}', 'pending', NOW())");
    }
}

if(!function_exists('autoCancelUnassignedRegularOrders')) {
    function autoCancelUnassignedRegularOrders($mysqli, $cancel_after_minutes = 20, $limit = 20)
    {
        ensureRegularOrderAssignmentColumns($mysqli);

        $timeout_seconds = max(60, intval($cancel_after_minutes) * 60);
        $limit = max(1, intval($limit));
        $cancel_reason = 'Auto-cancelled: no delivery boy accepted within 20 minutes.';
        $cancel_reason_sql = $mysqli->real_escape_string($cancel_reason);

        $orders_q = $mysqli->query("SELECT id, uid, rest_id, rid, o_total, auto_assign_started_at
            FROM tbl_order
            WHERE a_status = '1'
              AND LOWER(o_status) = 'accepted'
              AND auto_assign_started_at IS NOT NULL
              AND TIMESTAMPDIFF(SECOND, auto_assign_started_at, NOW()) >= {$timeout_seconds}
            ORDER BY auto_assign_started_at ASC
            LIMIT {$limit}");

        if(!$orders_q) {
            return array();
        }

        $cancelled = array();
        while($ord = $orders_q->fetch_assoc()) {
            $order_id = intval($ord['id'] ?? 0);
            $user_id = intval($ord['uid'] ?? 0);
            $rest_id = intval($ord['rest_id'] ?? 0);
            $old_rider_id = intval($ord['rid'] ?? 0);
            $amount = isset($ord['o_total']) ? floatval($ord['o_total']) : 0;

            if($order_id <= 0 || $user_id <= 0 || $rest_id <= 0) {
                continue;
            }

            $updated = $mysqli->query("UPDATE tbl_order
                SET o_status = 'Cancelled',
                    order_status = 8,
                    a_status = '2',
                    rid = 0,
                    rider_assigned_at = NULL,
                    auto_cancelled_at = NOW(),
                    cancel_reason = '{$cancel_reason_sql}'
                WHERE id = {$order_id} AND LOWER(o_status) = 'accepted'");

            if(!$updated || $mysqli->affected_rows <= 0) {
                continue;
            }

            if($old_rider_id > 0) {
                refreshRiderAssignStateByLoad($mysqli, $old_rider_id);
            }

            if($amount > 0) {
                createAutoCancelRefundEntry($mysqli, $user_id, $order_id, $amount, $cancel_reason);
            }

            notifyUserOrderAutoCancelled($mysqli, 'regular', $order_id, $user_id, $rest_id, $cancel_reason);
            notifyVendorOrderAutoCancelled($mysqli, 'regular', $order_id, $rest_id, $cancel_reason);

            // Generate auto coupon for the affected user
            generateAutoCouponForCancelledOrder($mysqli, $user_id, $order_id, $rest_id, 50, 30);

            $cancelled[] = array(
                'order_id' => $order_id,
                'user_id' => $user_id,
                'rest_id' => $rest_id,
                'old_rider_id' => $old_rider_id,
                'refund_amount' => $amount,
                'cancel_reason' => $cancel_reason
            );
        }

        return $cancelled;
    }
}

if(!function_exists('ensureAutoCouponTable')) {
    function ensureAutoCouponTable($mysqli)
    {
        $mysqli->query("
            CREATE TABLE IF NOT EXISTS tbl_auto_coupon (
                id INT(11) NOT NULL AUTO_INCREMENT,
                user_id INT(11) NOT NULL,
                order_id INT(11) NOT NULL DEFAULT 0,
                rest_id INT(11) NOT NULL DEFAULT 0,
                coupon_code VARCHAR(30) NOT NULL,
                discount_value DECIMAL(10,2) NOT NULL DEFAULT 50.00,
                min_order_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                expiry_date DATE NOT NULL,
                is_used TINYINT(1) NOT NULL DEFAULT 0,
                status TINYINT(1) NOT NULL DEFAULT 1,
                created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (id),
                UNIQUE KEY uniq_order_auto_coupon (order_id),
                KEY idx_user_id (user_id),
                KEY idx_coupon_code (coupon_code)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
        ");
    }
}

if(!function_exists('generateAutoCouponForCancelledOrder')) {
    function generateAutoCouponForCancelledOrder($mysqli, $user_id, $order_id, $rest_id, $discount_value = 50, $validity_days = 30)
    {
        ensureAutoCouponTable($mysqli);

        $user_id  = intval($user_id);
        $order_id = intval($order_id);
        $rest_id  = intval($rest_id);
        $discount_value = floatval($discount_value);
        $validity_days  = max(1, intval($validity_days));

        if ($user_id <= 0 || $order_id <= 0) {
            return false;
        }

        // Avoid duplicate per order
        $exists = $mysqli->query("SELECT id FROM tbl_auto_coupon WHERE order_id = {$order_id} LIMIT 1");
        if ($exists && $exists->num_rows > 0) {
            return true;
        }

        $coupon_code = 'AUTO' . strtoupper(substr(md5($order_id . $user_id . time()), 0, 8));
        $expiry_date = date('Y-m-d', strtotime("+{$validity_days} days"));
        $min_order   = 0;

        $code_sql    = $mysqli->real_escape_string($coupon_code);
        $expiry_sql  = $mysqli->real_escape_string($expiry_date);
        $discount_sql = number_format($discount_value, 2, '.', '');

        $inserted = $mysqli->query("
            INSERT INTO tbl_auto_coupon
                (user_id, order_id, rest_id, coupon_code, discount_value, min_order_amount, expiry_date, is_used, status, created_at)
            VALUES
                ({$user_id}, {$order_id}, {$rest_id}, '{$code_sql}', {$discount_sql}, {$min_order}, '{$expiry_sql}', 0, 1, NOW())
        ");

        return (bool)$inserted;
    }
}

if(!function_exists('processRegularOrderAutoEscalations')) {
    function processRegularOrderAutoEscalations($mysqli, $alert_after_minutes = 5, $cancel_after_minutes = 20, $limit = 20)
    {
        ensureRegularOrderAssignmentColumns($mysqli);
        ensureAdminDeliveryAlertsTable($mysqli);

        seedRegularAutoAssignStartForAcceptedOrders($mysqli, max(20, intval($limit) * 3));

        return array(
            'vendor_pending_alerts' => createAdminVendorNoResponseAlertAfterTimeout($mysqli, $alert_after_minutes, $limit),
            'admin_alerts' => createAdminNoRiderAlertAfterTimeout($mysqli, $alert_after_minutes, $limit),
            'auto_cancelled' => autoCancelUnassignedRegularOrders($mysqli, $cancel_after_minutes, $limit),
            'vendor_auto_cancelled' => autoCancelVendorNoResponseRegularOrders($mysqli, $cancel_after_minutes, $limit)
        );
    }
}

if(!function_exists('markSubscriptionEntryAutoAssignStarted')) {
    function markSubscriptionEntryAutoAssignStarted($mysqli, $delivery_entry_id)
    {
        ensureSubscriptionDeliveryColumns($mysqli);
        $delivery_entry_id = intval($delivery_entry_id);
        if($delivery_entry_id <= 0) {
            return false;
        }

        return (bool)$mysqli->query("UPDATE subscription_products SET auto_assign_started_at = COALESCE(auto_assign_started_at, assigned_at, NOW()) WHERE id = {$delivery_entry_id}");
    }
}

if(!function_exists('seedSubscriptionAutoAssignStartForPendingEntries')) {
    function seedSubscriptionAutoAssignStartForPendingEntries($mysqli, $limit = 50)
    {
        ensureSubscriptionDeliveryColumns($mysqli);
        $limit = max(1, intval($limit));
        $today = date('Y-m-d');

        $mysqli->query("UPDATE subscription_products sp
            INNER JOIN subscription_orders so ON so.id = sp.order_id
            SET sp.auto_assign_started_at = COALESCE(sp.auto_assign_started_at, sp.assigned_at, sp.updated_at, NOW())
            WHERE so.status = 'active'
              AND sp.is_holiday = 0
              AND sp.delivery_date <= '{$today}'
              AND sp.delivery_status IN ('pending', 'assigned')
              AND sp.auto_assign_started_at IS NULL
            ORDER BY sp.delivery_date ASC, sp.id ASC
            LIMIT {$limit}");
    }
}

if(!function_exists('createAdminNoRiderAlertForSubscriptionEntriesAfterTimeout')) {
    function createAdminNoRiderAlertForSubscriptionEntriesAfterTimeout($mysqli, $alert_after_minutes = 5, $limit = 20)
    {
        ensureSubscriptionDeliveryColumns($mysqli);
        ensureAdminDeliveryAlertsTable($mysqli);

        $timeout_seconds = max(60, intval($alert_after_minutes) * 60);
        $limit = max(1, intval($limit));
        $today = date('Y-m-d');

        $entries_q = $mysqli->query("SELECT sp.id AS delivery_entry_id, sp.order_id, sp.delivery_boy_id, so.rest_id
            FROM subscription_products sp
            INNER JOIN subscription_orders so ON so.id = sp.order_id
            WHERE so.status = 'active'
              AND sp.is_holiday = 0
              AND sp.delivery_date <= '{$today}'
              AND sp.delivery_status IN ('pending', 'assigned')
              AND sp.auto_assign_started_at IS NOT NULL
              AND sp.no_rider_alert_at IS NULL
              AND TIMESTAMPDIFF(SECOND, sp.auto_assign_started_at, NOW()) >= {$timeout_seconds}
            ORDER BY sp.auto_assign_started_at ASC
            LIMIT {$limit}");

        if(!$entries_q) {
            return array();
        }

        $alerts = array();
        while($row = $entries_q->fetch_assoc()) {
            $delivery_entry_id = intval($row['delivery_entry_id'] ?? 0);
            $order_id = intval($row['order_id'] ?? 0);
            if($delivery_entry_id <= 0 || $order_id <= 0) {
                continue;
            }

            $rest_id = intval($row['rest_id'] ?? 0);
            $rid = intval($row['delivery_boy_id'] ?? 0);

            $title = 'No Delivery Boy Assigned (Subscription)';
            $message = 'Subscription order #' . $order_id . ' (entry #' . $delivery_entry_id . ') has no successful rider acceptance within 5 minutes.';
            $title_sql = $mysqli->real_escape_string($title);
            $message_sql = $mysqli->real_escape_string($message);

            $inserted = $mysqli->query("INSERT INTO admin_delivery_alerts (order_type, order_id, delivery_entry_id, alert_type, title, message, is_read, created_at)
                VALUES ('subscription', {$order_id}, {$delivery_entry_id}, 'no_rider_10min_subscription', '{$title_sql}', '{$message_sql}', 0, NOW())
                ON DUPLICATE KEY UPDATE updated_at = NOW(), message = VALUES(message)");

            if($inserted) {
                $mysqli->query("UPDATE subscription_products SET no_rider_alert_at = COALESCE(no_rider_alert_at, NOW()) WHERE id = {$delivery_entry_id}");
                $alerts[] = array(
                    'order_type' => 'subscription',
                    'order_id' => $order_id,
                    'delivery_entry_id' => $delivery_entry_id,
                    'rest_id' => $rest_id,
                    'rider_id' => $rid,
                    'title' => $title,
                    'message' => $message
                );
            }
        }

        return $alerts;
    }
}

if(!function_exists('autoCancelUnassignedSubscriptionEntries')) {
    function autoCancelUnassignedSubscriptionEntries($mysqli, $cancel_after_minutes = 20, $limit = 20)
    {
        ensureSubscriptionDeliveryColumns($mysqli);

        $timeout_seconds = max(60, intval($cancel_after_minutes) * 60);
        $limit = max(1, intval($limit));
        $today = date('Y-m-d');
        $cancel_reason = 'Auto-cancelled: no delivery boy accepted within 20 minutes.';
        $cancel_reason_sql = $mysqli->real_escape_string($cancel_reason);

        $entries_q = $mysqli->query("SELECT sp.id AS delivery_entry_id, sp.order_id, sp.delivery_boy_id, so.user_id, so.rest_id, so.amount
            FROM subscription_products sp
            INNER JOIN subscription_orders so ON so.id = sp.order_id
            WHERE so.status = 'active'
              AND sp.is_holiday = 0
              AND sp.delivery_date <= '{$today}'
              AND sp.delivery_status IN ('pending', 'assigned')
              AND sp.auto_assign_started_at IS NOT NULL
              AND TIMESTAMPDIFF(SECOND, sp.auto_assign_started_at, NOW()) >= {$timeout_seconds}
            ORDER BY sp.auto_assign_started_at ASC
            LIMIT {$limit}");

        if(!$entries_q) {
            return array();
        }

        $cancelled = array();
        while($row = $entries_q->fetch_assoc()) {
            $delivery_entry_id = intval($row['delivery_entry_id'] ?? 0);
            $order_id = intval($row['order_id'] ?? 0);
            $old_rider_id = intval($row['delivery_boy_id'] ?? 0);
            $user_id = intval($row['user_id'] ?? 0);
            $rest_id = intval($row['rest_id'] ?? 0);
            $amount = isset($row['amount']) ? floatval($row['amount']) : 0;

            if($delivery_entry_id <= 0 || $order_id <= 0 || $user_id <= 0 || $rest_id <= 0) {
                continue;
            }

            $updated_entry = $mysqli->query("UPDATE subscription_products
                SET delivery_status = 'cancelled',
                    delivery_boy_id = 0,
                    assigned_at = NULL,
                    auto_cancelled_at = NOW(),
                    cancel_reason = '{$cancel_reason_sql}',
                    notes = TRIM(CONCAT(COALESCE(notes,''), ' ', '{$cancel_reason_sql}')),
                    updated_at = NOW()
                WHERE id = {$delivery_entry_id} AND delivery_status IN ('pending', 'assigned')");

            if(!$updated_entry || $mysqli->affected_rows <= 0) {
                continue;
            }

            if($old_rider_id > 0) {
                refreshRiderAssignStateByLoad($mysqli, $old_rider_id);
            }

            $mysqli->query("UPDATE subscription_orders
                SET status = 'cancelled',
                    delivery_status = 'cancelled',
                    delivery_boy_id = 0,
                    updated_at = NOW()
                WHERE id = {$order_id} AND status = 'active'");

            $mysqli->query("UPDATE subscription_products
                SET delivery_status = CASE WHEN delivery_status = 'delivered' THEN 'delivered' ELSE 'cancelled' END,
                    cancel_reason = CASE WHEN delivery_status = 'delivered' THEN cancel_reason ELSE '{$cancel_reason_sql}' END,
                    updated_at = NOW()
                WHERE order_id = {$order_id} AND id <> {$delivery_entry_id} AND delivery_status IN ('pending','assigned')");

            if($amount > 0) {
                createAutoCancelRefundEntry($mysqli, $user_id, $order_id, $amount, $cancel_reason);
            }

            notifyUserOrderAutoCancelled($mysqli, 'subscription', $order_id, $user_id, $rest_id, $cancel_reason);
            notifyVendorOrderAutoCancelled($mysqli, 'subscription', $order_id, $rest_id, $cancel_reason);

            $cancelled[] = array(
                'order_type' => 'subscription',
                'delivery_entry_id' => $delivery_entry_id,
                'order_id' => $order_id,
                'user_id' => $user_id,
                'rest_id' => $rest_id,
                'old_rider_id' => $old_rider_id,
                'refund_amount' => $amount,
                'cancel_reason' => $cancel_reason
            );
        }

        return $cancelled;
    }
}

if(!function_exists('processSubscriptionOrderAutoEscalations')) {
    function processSubscriptionOrderAutoEscalations($mysqli, $alert_after_minutes = 5, $cancel_after_minutes = 20, $limit = 20)
    {
        ensureSubscriptionDeliveryColumns($mysqli);
        ensureAdminDeliveryAlertsTable($mysqli);

        seedSubscriptionAutoAssignStartForPendingEntries($mysqli, max(20, intval($limit) * 3));

        return array(
            'admin_alerts' => createAdminNoRiderAlertForSubscriptionEntriesAfterTimeout($mysqli, $alert_after_minutes, $limit),
            // Subscription orders should no longer be auto-cancelled on timeout.
            'auto_cancelled' => array()
        );
    }
}

if(!function_exists('processAllOrderAutoEscalations')) {
    function processAllOrderAutoEscalations($mysqli, $alert_after_minutes = 5, $cancel_after_minutes = 20, $limit = 20)
    {
        return array(
            'regular' => processRegularOrderAutoEscalations($mysqli, $alert_after_minutes, $cancel_after_minutes, $limit),
            'subscription' => processSubscriptionOrderAutoEscalations($mysqli, $alert_after_minutes, $cancel_after_minutes, $limit)
        );
    }
}

if(!function_exists('setRiderAssignState')) {
    function setRiderAssignState($mysqli, $rider_id, $is_assign)
    {
        ensureRiderAssignColumn($mysqli);

        $rider_id = intval($rider_id);
        $is_assign = intval($is_assign) == 1 ? 1 : 0;

        if($rider_id <= 0) {
            return false;
        }

        return (bool)$mysqli->query("UPDATE tbl_rider SET is_assign = {$is_assign} WHERE id = {$rider_id}");
    }
}

if(!function_exists('refreshRiderAssignStateByLoad')) {
    function refreshRiderAssignStateByLoad($mysqli, $rider_id)
    {
        ensureRiderAssignColumn($mysqli);
        ensureSubscriptionDeliveryColumns($mysqli);

        $rider_id = intval($rider_id);
        if($rider_id <= 0) {
            return false;
        }

        $regular_q = $mysqli->query("SELECT COUNT(*) AS cnt FROM tbl_order WHERE rid = {$rider_id} AND o_status IN ('Pending', 'accepted', 'Processing', 'On Route', 'PreOrder')");
        $regular_cnt = ($regular_q && $regular_q->num_rows > 0) ? intval($regular_q->fetch_assoc()['cnt']) : 0;

        $sub_q = $mysqli->query("SELECT COUNT(*) AS cnt FROM subscription_products WHERE delivery_boy_id = {$rider_id} AND delivery_status IN ('assigned', 'accepted', 'picked_up')");
        $sub_cnt = ($sub_q && $sub_q->num_rows > 0) ? intval($sub_q->fetch_assoc()['cnt']) : 0;

        $is_assign = (($regular_cnt + $sub_cnt) > 0) ? 1 : 0;
        return setRiderAssignState($mysqli, $rider_id, $is_assign);
    }
}

if(!function_exists('getNearestAvailableRiderForRestaurant')) {
    function getNearestAvailableRiderForRestaurant($mysqli, $rest_id, $max_km = 5, $fresh_minutes = 5, $exclude_rider_ids = array())
    {
        ensureRiderGeoColumns($mysqli);
        ensureRiderAssignColumn($mysqli);
        ensureSubscriptionDeliveryColumns($mysqli);

        $rest_id = intval($rest_id);
        $max_km = floatval($max_km);
        $fresh_minutes = intval($fresh_minutes);

        if($rest_id <= 0) {
            return [
                'assigned' => false,
                'reason' => 'invalid_restaurant_id'
            ];
        }

        $rest_q = $mysqli->query("SELECT id, lats, longs FROM rest_details WHERE id = {$rest_id} LIMIT 1");
        if(!$rest_q || $rest_q->num_rows == 0) {
            return [
                'assigned' => false,
                'reason' => 'restaurant_not_found'
            ];
        }

        $rest = $rest_q->fetch_assoc();
        $rest_lat = isset($rest['lats']) ? floatval($rest['lats']) : 0;
        $rest_lng = isset($rest['longs']) ? floatval($rest['longs']) : 0;

        $exclude_ids = array();
        if(is_array($exclude_rider_ids)) {
            foreach($exclude_rider_ids as $eid) {
                $eid = intval($eid);
                if($eid > 0) {
                    $exclude_ids[$eid] = $eid;
                }
            }
        }
        $exclude_sql = '';
        if(!empty($exclude_ids)) {
            $exclude_sql = ' AND r.id NOT IN (' . implode(',', $exclude_ids) . ') ';
        }

        if($rest_lat == 0 || $rest_lng == 0) {
            return [
                'assigned' => false,
                'reason' => 'restaurant_location_missing'
            ];
        }

        $rider_q = $mysqli->query(" 
            SELECT 
                r.id,
                r.title,
                r.current_lats,
                r.current_longs,
                r.last_location_at,
                COALESCE(ro.regular_active_orders, 0) + COALESCE(so.subscription_active_orders, 0) AS active_orders,
                (
                    (
                        acos(
                            sin(({$rest_lat} * pi() / 180)) * sin((r.current_lats * pi() / 180)) +
                            cos(({$rest_lat} * pi() / 180)) * cos((r.current_lats * pi() / 180)) *
                            cos((({$rest_lng} - r.current_longs) * pi() / 180))
                        )
                    ) * 180 / pi()
                ) * 60 * 1.1515 * 1.609344 AS distance_km
            FROM tbl_rider r
            LEFT JOIN (
                SELECT rid, COUNT(*) AS regular_active_orders
                FROM tbl_order
                WHERE rid > 0 AND o_status IN ('Pending', 'Processing', 'On Route')
                GROUP BY rid
            ) ro ON ro.rid = r.id
                        LEFT JOIN (
                                SELECT sp.delivery_boy_id, COUNT(*) AS subscription_active_orders
                                FROM subscription_products sp
                                INNER JOIN subscription_orders sox ON sox.id = sp.order_id
                                WHERE sp.delivery_boy_id > 0
                                    AND sox.status = 'active'
                                    AND sp.delivery_status IN ('assigned', 'accepted', 'picked_up')
                                GROUP BY sp.delivery_boy_id
                        ) so ON so.delivery_boy_id = r.id
            WHERE r.status = 1
              AND r.is_online = 1
                            AND COALESCE(r.is_assign, 0) = 0
                            {$exclude_sql}
              AND r.current_lats IS NOT NULL AND r.current_lats != ''
              AND r.current_longs IS NOT NULL AND r.current_longs != ''
            HAVING distance_km <= {$max_km}
            ORDER BY active_orders ASC, distance_km ASC, r.id ASC
            LIMIT 1
        ");

        if(!$rider_q || $rider_q->num_rows == 0) {
            // Small failover mode: fallback to rider profile location if no fresh live location is available.
            $fallback_q = $mysqli->query(" 
                SELECT 
                    r.id,
                    r.title,
                    r.lats,
                    r.longs,
                    COALESCE(ro.regular_active_orders, 0) + COALESCE(so.subscription_active_orders, 0) AS active_orders,
                    (
                        (
                            acos(
                                sin(({$rest_lat} * pi() / 180)) * sin((r.lats * pi() / 180)) +
                                cos(({$rest_lat} * pi() / 180)) * cos((r.lats * pi() / 180)) *
                                cos((({$rest_lng} - r.longs) * pi() / 180))
                            )
                        ) * 180 / pi()
                    ) * 60 * 1.1515 * 1.609344 AS distance_km
                FROM tbl_rider r
                LEFT JOIN (
                    SELECT rid, COUNT(*) AS regular_active_orders
                    FROM tbl_order
                    WHERE rid > 0 AND o_status IN ('Pending', 'Processing', 'On Route')
                    GROUP BY rid
                ) ro ON ro.rid = r.id
                                LEFT JOIN (
                                        SELECT sp.delivery_boy_id, COUNT(*) AS subscription_active_orders
                                        FROM subscription_products sp
                                        INNER JOIN subscription_orders sox ON sox.id = sp.order_id
                                        WHERE sp.delivery_boy_id > 0
                                            AND sox.status = 'active'
                                            AND sp.delivery_status IN ('assigned', 'accepted', 'picked_up')
                                        GROUP BY sp.delivery_boy_id
                                ) so ON so.delivery_boy_id = r.id
                WHERE r.status = 1
                                    AND COALESCE(r.is_assign, 0) = 0
                                    {$exclude_sql}
                  AND r.lats IS NOT NULL AND r.lats != ''
                  AND r.longs IS NOT NULL AND r.longs != ''
                HAVING distance_km <= {$max_km}
                ORDER BY active_orders ASC, distance_km ASC, r.id ASC
                LIMIT 1
            ");

            if(!$fallback_q || $fallback_q->num_rows == 0) {
                // Single-rider safety fallback: if only one active rider exists, assign that rider
                // even when outside the configured radius so orders are not left unassigned.
                $single_q = $mysqli->query(" 
                    SELECT 
                        r.id,
                        r.title,
                        COALESCE(ro.regular_active_orders, 0) + COALESCE(so.subscription_active_orders, 0) AS active_orders,
                        (
                            (
                                acos(
                                    sin(({$rest_lat} * pi() / 180)) * sin((COALESCE(NULLIF(r.current_lats, ''), NULLIF(r.lats, '')) * pi() / 180)) +
                                    cos(({$rest_lat} * pi() / 180)) * cos((COALESCE(NULLIF(r.current_lats, ''), NULLIF(r.lats, '')) * pi() / 180)) *
                                    cos((({$rest_lng} - COALESCE(NULLIF(r.current_longs, ''), NULLIF(r.longs, ''))) * pi() / 180))
                                )
                            ) * 180 / pi()
                        ) * 60 * 1.1515 * 1.609344 AS distance_km
                    FROM tbl_rider r
                    LEFT JOIN (
                        SELECT rid, COUNT(*) AS regular_active_orders
                        FROM tbl_order
                        WHERE rid > 0 AND o_status IN ('Pending', 'Processing', 'On Route')
                        GROUP BY rid
                    ) ro ON ro.rid = r.id
                                        LEFT JOIN (
                                                SELECT sp.delivery_boy_id, COUNT(*) AS subscription_active_orders
                                                FROM subscription_products sp
                                                INNER JOIN subscription_orders sox ON sox.id = sp.order_id
                                                WHERE sp.delivery_boy_id > 0
                                                    AND sox.status = 'active'
                                                    AND sp.delivery_status IN ('assigned', 'accepted', 'picked_up')
                                                GROUP BY sp.delivery_boy_id
                                        ) so ON so.delivery_boy_id = r.id
                    WHERE r.status = 1
                                            AND COALESCE(r.is_assign, 0) = 0
                                            {$exclude_sql}
                      AND (
                        (r.current_lats IS NOT NULL AND r.current_lats != '' AND r.current_longs IS NOT NULL AND r.current_longs != '')
                        OR
                        (r.lats IS NOT NULL AND r.lats != '' AND r.longs IS NOT NULL AND r.longs != '')
                      )
                    ORDER BY active_orders ASC, distance_km ASC, r.id ASC
                    LIMIT 2
                ");

                if($single_q && $single_q->num_rows == 1) {
                    $single = $single_q->fetch_assoc();
                    return [
                        'assigned' => true,
                        'rider_id' => intval($single['id']),
                        'rider_name' => $single['title'],
                        'distance_km' => round(floatval($single['distance_km']), 2),
                        'active_orders' => intval($single['active_orders']),
                        'source' => 'single_rider_fallback'
                    ];
                }

                return [
                    'assigned' => false,
                    'reason' => 'no_live_or_fallback_rider_within_radius'
                ];
            }

            $fallback_rider = $fallback_q->fetch_assoc();

            return [
                'assigned' => true,
                'rider_id' => intval($fallback_rider['id']),
                'rider_name' => $fallback_rider['title'],
                'distance_km' => round(floatval($fallback_rider['distance_km']), 2),
                'active_orders' => intval($fallback_rider['active_orders']),
                'source' => 'fallback_profile_location'
            ];
        }

        $rider = $rider_q->fetch_assoc();

        return [
            'assigned' => true,
            'rider_id' => intval($rider['id']),
            'rider_name' => $rider['title'],
            'distance_km' => round(floatval($rider['distance_km']), 2),
            'active_orders' => intval($rider['active_orders']),
            'source' => 'live_location'
        ];
    }
}

if(!function_exists('autoAssignRegularOrderRider')) {
    function autoAssignRegularOrderRider($mysqli, $order_id, $rest_id, $max_km = 5, $exclude_rider_ids = array())
    {
        ensureRiderAssignColumn($mysqli);
        ensureRegularOrderAssignmentColumns($mysqli);

        $order_id = intval($order_id);
        if($order_id <= 0) {
            return [
                'assigned' => false,
                'reason' => 'invalid_order_id'
            ];
        }

        $existing_order_q = $mysqli->query("SELECT rid FROM tbl_order WHERE id = {$order_id} LIMIT 1");
        $existing_rider_id = 0;
        if($existing_order_q && $existing_order_q->num_rows > 0) {
            $existing_order = $existing_order_q->fetch_assoc();
            $existing_rider_id = intval($existing_order['rid'] ?? 0);
        }

        $nearest = getNearestAvailableRiderForRestaurant($mysqli, $rest_id, $max_km, 5, $exclude_rider_ids);
        if(!$nearest['assigned']) {
            return $nearest;
        }

        $rider_id = intval($nearest['rider_id']);
        $updated = $mysqli->query("UPDATE tbl_order SET rid = {$rider_id}, rider_assigned_at = NOW(), auto_assign_started_at = COALESCE(auto_assign_started_at, vendor_accepted_at, NOW()) WHERE id = {$order_id}");

        if(!$updated) {
            return [
                'assigned' => false,
                'reason' => 'db_update_failed',
                'error' => $mysqli->error
            ];
        }

        setRiderAssignState($mysqli, $rider_id, 1);
        if($existing_rider_id > 0 && $existing_rider_id !== $rider_id) {
            setRiderAssignState($mysqli, $existing_rider_id, 0);
        }

        return [
            'assigned' => true,
            'rider_id' => $rider_id,
            'rider_name' => $nearest['rider_name'],
            'distance_km' => $nearest['distance_km'],
            'active_orders' => $nearest['active_orders'],
            'source' => isset($nearest['source']) ? $nearest['source'] : 'live_location'
        ];
    }
}

if(!function_exists('autoAssignSubscriptionOrderRider')) {
    function autoAssignSubscriptionOrderRider($mysqli, $subscription_order_id, $rest_id, $max_km = 5, $exclude_rider_ids = array())
    {
        ensureRiderAssignColumn($mysqli);
        ensureSubscriptionDeliveryColumns($mysqli);

        $subscription_order_id = intval($subscription_order_id);
        if($subscription_order_id <= 0) {
            return [
                'assigned' => false,
                'reason' => 'invalid_order_id'
            ];
        }

        $entry_q = $mysqli->query("SELECT id, meal_type, delivery_date FROM subscription_products WHERE order_id = {$subscription_order_id} AND is_holiday = 0 AND delivery_boy_id = 0 AND delivery_status = 'pending' ORDER BY delivery_date ASC, FIELD(meal_type, 'breakfast','lunch','dinner') ASC, id ASC LIMIT 1");
        if(!$entry_q || $entry_q->num_rows == 0) {
            return [
                'assigned' => false,
                'reason' => 'no_pending_delivery_entry'
            ];
        }

        $entry = $entry_q->fetch_assoc();
        return autoAssignSubscriptionDeliveryEntry($mysqli, intval($entry['id']), $rest_id, $max_km, $exclude_rider_ids);
    }
}

if(!function_exists('autoAssignSubscriptionDeliveryEntry')) {
    function autoAssignSubscriptionDeliveryEntry($mysqli, $entry_id, $rest_id, $max_km = 5, $exclude_rider_ids = array())
    {
        ensureRiderAssignColumn($mysqli);
        ensureSubscriptionDeliveryColumns($mysqli);

        $entry_id = intval($entry_id);
        $rest_id = intval($rest_id);

        if($entry_id <= 0) {
            return [
                'assigned' => false,
                'reason' => 'invalid_delivery_entry_id'
            ];
        }

        $entry_q = $mysqli->query("SELECT sp.id, sp.order_id, sp.meal_type, sp.delivery_date, sp.delivery_boy_id, sp.delivery_status, so.rest_id FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE sp.id = {$entry_id} LIMIT 1");
        if(!$entry_q || $entry_q->num_rows == 0) {
            return [
                'assigned' => false,
                'reason' => 'delivery_entry_not_found'
            ];
        }

        $entry = $entry_q->fetch_assoc();
        if($rest_id <= 0) {
            $rest_id = intval($entry['rest_id'] ?? 0);
        }

        $current_status = strtolower(trim((string)($entry['delivery_status'] ?? 'pending')));
        if($current_status !== 'pending' && $current_status !== 'assigned') {
            return [
                'assigned' => false,
                'reason' => 'delivery_entry_not_assignable',
                'current_status' => $current_status
            ];
        }

        $existing_rider_id = intval($entry['delivery_boy_id'] ?? 0);
        $allow_reassign_assigned = false;
        if($existing_rider_id > 0 && is_array($exclude_rider_ids)) {
            foreach($exclude_rider_ids as $excluded_rider_id) {
                if(intval($excluded_rider_id) === $existing_rider_id) {
                    $allow_reassign_assigned = true;
                    break;
                }
            }
        }

        if($existing_rider_id > 0 && $current_status === 'assigned' && !$allow_reassign_assigned) {
            return [
                'assigned' => false,
                'reason' => 'already_assigned',
                'rider_id' => $existing_rider_id
            ];
        }

        $nearest = getNearestAvailableRiderForRestaurant($mysqli, $rest_id, $max_km, 5, $exclude_rider_ids);
        if(!$nearest['assigned']) {
            return $nearest;
        }

        $rider_id = intval($nearest['rider_id']);
        if($allow_reassign_assigned) {
            $updated = $mysqli->query("UPDATE subscription_products SET delivery_boy_id = {$rider_id}, delivery_status = 'assigned', assigned_at = NOW(), auto_assign_started_at = COALESCE(auto_assign_started_at, NOW()), updated_at = NOW() WHERE id = {$entry_id} AND delivery_status IN ('pending','assigned')");
        } else {
            $updated = $mysqli->query("UPDATE subscription_products SET delivery_boy_id = {$rider_id}, delivery_status = 'assigned', assigned_at = NOW(), auto_assign_started_at = COALESCE(auto_assign_started_at, NOW()), updated_at = NOW() WHERE id = {$entry_id} AND (delivery_boy_id = 0 OR delivery_boy_id IS NULL)");
        }

        if(!$updated || $mysqli->affected_rows <= 0) {
            return [
                'assigned' => false,
                'reason' => 'db_update_failed',
                'error' => $mysqli->error
            ];
        }

        $order_id = intval($entry['order_id'] ?? 0);
        if($order_id > 0) {
            $delivery_date = $mysqli->real_escape_string((string)($entry['delivery_date'] ?? date('Y-m-d')));
            $mysqli->query("UPDATE subscription_orders SET delivery_boy_id = {$rider_id}, delivery_status = 'pending', delivery_date = '{$delivery_date}', updated_at = NOW() WHERE id = {$order_id}");
        }

        setRiderAssignState($mysqli, $rider_id, 1);
        if($existing_rider_id > 0 && $existing_rider_id !== $rider_id) {
            setRiderAssignState($mysqli, $existing_rider_id, 0);
        }

        return [
            'assigned' => true,
            'delivery_entry_id' => $entry_id,
            'order_id' => $order_id,
            'meal_type' => $entry['meal_type'] ?? '',
            'delivery_date' => $entry['delivery_date'] ?? '',
            'rider_id' => $rider_id,
            'rider_name' => $nearest['rider_name'],
            'distance_km' => $nearest['distance_km'],
            'active_orders' => $nearest['active_orders'],
            'source' => isset($nearest['source']) ? $nearest['source'] : 'live_location'
        ];
    }
}

if(!function_exists('autoReassignTimedOutRegularOrders')) {
    function autoReassignTimedOutRegularOrders($mysqli, $timeout_minutes = 2, $limit = 20)
    {
        ensureRegularOrderAssignmentColumns($mysqli);
        ensureRiderAssignColumn($mysqli);

        $timeout_seconds = max(60, intval($timeout_minutes) * 60);
        $limit = max(1, intval($limit));

        $stale_orders_q = $mysqli->query("SELECT id, rest_id, rid, rider_assigned_at FROM tbl_order WHERE a_status = '1' AND o_status = 'accepted' AND rid > 0 AND rider_assigned_at IS NOT NULL AND TIMESTAMPDIFF(SECOND, rider_assigned_at, NOW()) >= {$timeout_seconds} ORDER BY rider_assigned_at ASC LIMIT {$limit}");
        if(!$stale_orders_q) {
            return array();
        }

        $reassigned = array();
        while($ord = $stale_orders_q->fetch_assoc()) {
            $order_id = intval($ord['id'] ?? 0);
            $rest_id = intval($ord['rest_id'] ?? 0);
            $old_rider_id = intval($ord['rid'] ?? 0);
            if($order_id <= 0 || $rest_id <= 0 || $old_rider_id <= 0) {
                continue;
            }

            $assign = autoAssignRegularOrderRider($mysqli, $order_id, $rest_id, 5, array($old_rider_id));
            if(empty($assign['assigned'])) {
                continue;
            }

            $new_rider_id = intval($assign['rider_id'] ?? 0);
            if($new_rider_id <= 0 || $new_rider_id === $old_rider_id) {
                continue;
            }

            refreshRiderAssignStateByLoad($mysqli, $old_rider_id);
            refreshRiderAssignStateByLoad($mysqli, $new_rider_id);

            $reassigned[] = array(
                'order_id' => $order_id,
                'rest_id' => $rest_id,
                'old_rider_id' => $old_rider_id,
                'new_rider_id' => $new_rider_id,
                'distance_km' => isset($assign['distance_km']) ? $assign['distance_km'] : null,
                'source' => isset($assign['source']) ? $assign['source'] : 'live_location'
            );
        }

        return $reassigned;
    }
}

if(!function_exists('autoReassignTimedOutSubscriptionEntries')) {
    function autoReassignTimedOutSubscriptionEntries($mysqli, $timeout_minutes = 2, $limit = 20)
    {
        ensureSubscriptionDeliveryColumns($mysqli);
        ensureRiderAssignColumn($mysqli);

        $timeout_seconds = max(60, intval($timeout_minutes) * 60);
        $limit = max(1, intval($limit));

        $stale_entries_q = $mysqli->query("SELECT sp.id AS delivery_entry_id, sp.order_id, sp.delivery_boy_id, so.rest_id, sp.assigned_at FROM subscription_products sp INNER JOIN subscription_orders so ON so.id = sp.order_id WHERE so.status = 'active' AND sp.is_holiday = 0 AND sp.delivery_status = 'assigned' AND sp.delivery_boy_id > 0 AND sp.assigned_at IS NOT NULL AND TIMESTAMPDIFF(SECOND, sp.assigned_at, NOW()) >= {$timeout_seconds} ORDER BY sp.assigned_at ASC LIMIT {$limit}");
        if(!$stale_entries_q) {
            return array();
        }

        $reassigned = array();
        while($row = $stale_entries_q->fetch_assoc()) {
            $delivery_entry_id = intval($row['delivery_entry_id'] ?? 0);
            $order_id = intval($row['order_id'] ?? 0);
            $rest_id = intval($row['rest_id'] ?? 0);
            $old_rider_id = intval($row['delivery_boy_id'] ?? 0);
            if($delivery_entry_id <= 0 || $rest_id <= 0 || $old_rider_id <= 0) {
                continue;
            }

            $assign = autoAssignSubscriptionDeliveryEntry($mysqli, $delivery_entry_id, $rest_id, 5, array($old_rider_id));
            if(empty($assign['assigned'])) {
                continue;
            }

            $new_rider_id = intval($assign['rider_id'] ?? 0);
            if($new_rider_id <= 0 || $new_rider_id === $old_rider_id) {
                continue;
            }

            refreshRiderAssignStateByLoad($mysqli, $old_rider_id);
            refreshRiderAssignStateByLoad($mysqli, $new_rider_id);

            $reassigned[] = array(
                'delivery_entry_id' => $delivery_entry_id,
                'order_id' => $order_id,
                'rest_id' => $rest_id,
                'old_rider_id' => $old_rider_id,
                'new_rider_id' => $new_rider_id,
                'distance_km' => isset($assign['distance_km']) ? $assign['distance_km'] : null,
                'source' => isset($assign['source']) ? $assign['source'] : 'live_location'
            );
        }

        return $reassigned;
    }
}
