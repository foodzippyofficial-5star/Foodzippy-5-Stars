<?php

require_once dirname(__FILE__) . '/firebase.php';
require_once dirname(__FILE__) . '/rabbitmq_config.php';

if(!function_exists('ensureNotificationTokenColumns')) {
    function ensureNotificationTokenColumns($mysqli)
    {
        $targets = array(
            'tbl_user' => 'fcm_token',
            'rest_details' => 'fcm_token',
            'tbl_rider' => 'fcm_token'
        );

        foreach($targets as $table => $column) {
            $check = $mysqli->query("SHOW COLUMNS FROM {$table} LIKE '{$column}'");
            if(!$check || $check->num_rows == 0) {
                $mysqli->query("ALTER TABLE {$table} ADD COLUMN {$column} VARCHAR(600) DEFAULT NULL");
            }
        }
    }
}

if(!function_exists('normalizeFcmToken')) {
    function normalizeFcmToken($token)
    {
        if(!is_string($token)) {
            return '';
        }

        $token = trim($token);
        if($token === '' || strtolower($token) === 'null') {
            return '';
        }

        // If token is stored as comma list, use first valid token.
        if(strpos($token, ',') !== false) {
            $parts = explode(',', $token);
            foreach($parts as $part) {
                $part = trim($part);
                if($part !== '') {
                    return $part;
                }
            }
            return '';
        }

        return $token;
    }
}

if(!function_exists('sendFcmToTokenSafe')) {
    function sendFcmToTokenSafe($token, $title, $body, $data = array())
    {
        $token = normalizeFcmToken($token);
        if($token === '') {
            return array('sent' => false, 'reason' => 'missing_token');
        }

        // Queue the actual FCM send — workers/fcm_notification_worker.php
        // performs it in the background. If RabbitMQ is unreachable, fall
        // back to sending inline so notifications still go out exactly as
        // before (never break/delay existing behavior because the broker
        // is down).
        $queued = rabbitmq_publish('foodzippy.notifications.fcm', array(
            'token' => $token,
            'title' => $title,
            'body'  => $body,
            'data'  => $data,
        ));

        if($queued) {
            return array('sent' => true, 'queued' => true);
        }

        $result = sendFCMNotification($token, $title, $body, $data);
        return array('sent' => true, 'queued' => false, 'response' => $result);
    }
}

if(!function_exists('sendOneSignalNotificationByTag')) {
    function sendOneSignalNotificationByTag($appId, $appHash, $tagKey, $tagValue, $title, $body, $data = array(), $bigPicture = '')
    {
        $appId = trim((string)$appId);
        $appHash = trim((string)$appHash);
        $tagKey = trim((string)$tagKey);
        $tagValue = trim((string)$tagValue);

        if($appId === '' || $appHash === '' || $tagKey === '' || $tagValue === '') {
            return array('sent' => false, 'reason' => 'invalid_onesignal_credentials_or_tag');
        }

        // Queue the actual OneSignal send — workers/onesignal_notification_worker.php
        // performs it in the background. Falls back to sending inline if
        // RabbitMQ is unreachable (see sendFcmToTokenSafe above for the same reasoning).
        $queued = rabbitmq_publish('foodzippy.notifications.onesignal', array(
            'app_id'      => $appId,
            'app_hash'    => $appHash,
            'tag_key'     => $tagKey,
            'tag_value'   => $tagValue,
            'title'       => $title,
            'body'        => $body,
            'data'        => $data,
            'big_picture' => $bigPicture,
        ));

        if($queued) {
            return array('sent' => true, 'queued' => true);
        }

        return sendOneSignalNotificationByTagDirect($appId, $appHash, $tagKey, $tagValue, $title, $body, $data, $bigPicture);
    }
}

/**
 * The actual blocking OneSignal HTTP call — used by the queue consumer
 * worker, and as the synchronous fallback above if RabbitMQ is down.
 */
if(!function_exists('sendOneSignalNotificationByTagDirect')) {
    function sendOneSignalNotificationByTagDirect($appId, $appHash, $tagKey, $tagValue, $title, $body, $data = array(), $bigPicture = '')
    {
        $fields = array(
            'app_id' => $appId,
            'included_segments' => array('Active Users'),
            'filters' => array(array('field' => 'tag', 'key' => $tagKey, 'relation' => '=', 'value' => $tagValue)),
            'contents' => array('en' => $body),
            'headings' => array('en' => $title),
            'data' => $data
        );
        if(!empty($bigPicture)) {
            $fields['big_picture'] = $bigPicture;
        }

        $payload = json_encode($fields);

        $ch = curl_init();
        curl_setopt($ch, CURLOPT_URL, 'https://onesignal.com/api/v1/notifications');
        curl_setopt($ch, CURLOPT_HTTPHEADER, array(
            'Content-Type: application/json; charset=utf-8',
            'Authorization: Basic ' . $appHash
        ));
        curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
        curl_setopt($ch, CURLOPT_HEADER, false);
        curl_setopt($ch, CURLOPT_POST, true);
        curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
        curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);

        $response = curl_exec($ch);
        $curlErr = curl_error($ch);
        curl_close($ch);

        if($curlErr) {
            return array('sent' => false, 'reason' => 'onesignal_curl_error', 'error' => $curlErr);
        }

        return array('sent' => true, 'response' => $response);
    }
}

if(!function_exists('notifyVendorOrderPlaced')) {
    function notifyVendorOrderPlaced($mysqli, $orderType, $orderId, $restId, $userId)
    {
        ensureNotificationTokenColumns($mysqli);
        $restId = intval($restId);
        $orderId = intval($orderId);

        $rest = $mysqli->query("SELECT id, title, fcm_token FROM rest_details WHERE id={$restId} LIMIT 1");
        if(!$rest || $rest->num_rows == 0) {
            return array('sent' => false, 'reason' => 'restaurant_not_found');
        }

        $restData = $rest->fetch_assoc();
        $title = 'New Order Received';
        $body = ($orderType === 'subscription')
            ? 'New subscription order #' . $orderId . ' has been placed.'
            : 'New regular order #' . $orderId . ' has been placed.';

        return sendFcmToTokenSafe($restData['fcm_token'] ?? '', $title, $body, array(
            'event' => 'order_placed',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)$restId,
            'user_id' => (string)intval($userId)
        ));
    }
}

if(!function_exists('notifyRiderVendorAccepted')) {
    function notifyRiderVendorAccepted($mysqli, $orderType, $orderId, $riderId, $restId)
    {
        ensureNotificationTokenColumns($mysqli);
        $riderId = intval($riderId);
        $orderId = intval($orderId);

        if($riderId <= 0) {
            return array('sent' => false, 'reason' => 'rider_not_assigned');
        }

        $rider = $mysqli->query("SELECT id, title, fcm_token FROM tbl_rider WHERE id={$riderId} LIMIT 1");
        if(!$rider || $rider->num_rows == 0) {
            return array('sent' => false, 'reason' => 'rider_not_found');
        }

        $riderData = $rider->fetch_assoc();
        $title = 'Order Accepted By Vendor';
        $body = ($orderType === 'subscription')
            ? 'Subscription order #' . $orderId . ' is accepted and ready for your action.'
            : 'Order #' . $orderId . ' is accepted and ready for pickup.';

        return sendFcmToTokenSafe($riderData['fcm_token'] ?? '', $title, $body, array(
            'event' => 'vendor_accepted',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)intval($restId),
            'rider_id' => (string)$riderId
        ));
    }
}

if(!function_exists('notifyRiderOrderAssigned')) {
    function notifyRiderOrderAssigned($mysqli, $orderType, $orderId, $riderId, $restId)
    {
        ensureNotificationTokenColumns($mysqli);
        $riderId = intval($riderId);
        $orderId = intval($orderId);

        if($riderId <= 0) {
            return array('sent' => false, 'reason' => 'rider_not_assigned');
        }

        $rider = $mysqli->query("SELECT id, title, fcm_token FROM tbl_rider WHERE id={$riderId} LIMIT 1");
        if(!$rider || $rider->num_rows == 0) {
            return array('sent' => false, 'reason' => 'rider_not_found');
        }

        $riderData = $rider->fetch_assoc();
        $title = 'New Order Assigned';
        $body = ($orderType === 'subscription')
            ? 'Subscription order #' . $orderId . ' has been assigned to you.'
            : 'Order #' . $orderId . ' has been assigned to you.';

        $payloadData = array(
            'event' => 'order_assigned',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)intval($restId),
            'rider_id' => (string)$riderId
        );

        $fcmResult = sendFcmToTokenSafe($riderData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT d_key, d_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['d_key'] ?? '',
                $cfg['d_hash'] ?? '',
                'rider_id',
                (string)$riderId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult
        );
    }
}

if(!function_exists('notifyVendorRiderAcceptedWithOtp')) {
    function notifyVendorRiderAcceptedWithOtp($mysqli, $orderType, $orderId, $restId, $riderId, $otp)
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $restId = intval($restId);
        $riderId = intval($riderId);
        $otp = trim((string)$otp);

        if($restId <= 0 || $orderId <= 0 || $riderId <= 0 || $otp === '') {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $riderName = 'Delivery boy';
        $rider = $mysqli->query("SELECT title FROM tbl_rider WHERE id={$riderId} LIMIT 1");
        if($rider && $rider->num_rows > 0) {
            $riderData = $rider->fetch_assoc();
            if(!empty($riderData['title'])) {
                $riderName = $riderData['title'];
            }
        }

        $rest = $mysqli->query("SELECT id, fcm_token FROM rest_details WHERE id={$restId} LIMIT 1");
        if(!$rest || $rest->num_rows == 0) {
            return array('sent' => false, 'reason' => 'restaurant_not_found');
        }
        $restData = $rest->fetch_assoc();

        $title = 'Delivery Boy Accepted Order';
        $body = $riderName . ' has accepted order #' . $orderId . '. OTP is ' . $otp . '.';

        $payloadData = array(
            'event' => 'rider_accepted_with_otp',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)$restId,
            'rider_id' => (string)$riderId,
            'otp' => (string)$otp
        );

        $fcmResult = sendFcmToTokenSafe($restData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT s_key, s_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['s_key'] ?? '',
                $cfg['s_hash'] ?? '',
                'storeid',
                (string)$restId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult
        );
    }
}

if(!function_exists('notifyVendorRiderRejectedReassigning')) {
    function notifyVendorRiderRejectedReassigning($mysqli, $orderType, $orderId, $restId, $riderId, $message)
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $restId = intval($restId);
        $riderId = intval($riderId);
        $message = trim((string)$message);

        if($restId <= 0 || $orderId <= 0 || $riderId <= 0 || $message === '') {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $rest = $mysqli->query("SELECT id, fcm_token FROM rest_details WHERE id={$restId} LIMIT 1");
        if(!$rest || $rest->num_rows == 0) {
            return array('sent' => false, 'reason' => 'restaurant_not_found');
        }
        $restData = $rest->fetch_assoc();

        $title = 'Delivery Boy Rejected Order';
        $body = $message;

        $payloadData = array(
            'event' => 'rider_rejected_reassigning',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)$restId,
            'rider_id' => (string)$riderId
        );

        $fcmResult = sendFcmToTokenSafe($restData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT s_key, s_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['s_key'] ?? '',
                $cfg['s_hash'] ?? '',
                'storeid',
                (string)$restId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult
        );
    }
}

if(!function_exists('notifyUserVendorAccepted')) {
    function notifyUserVendorAccepted($mysqli, $orderType, $orderId, $userId, $restId)
    {
        ensureNotificationTokenColumns($mysqli);
        $userId = intval($userId);
        $orderId = intval($orderId);
        $restId = intval($restId);

        if($userId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_user_id');
        }

        $user = $mysqli->query("SELECT id, name, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }

        $userData = $user->fetch_assoc();
        $restaurantName = 'restaurant';
        if($restId > 0) {
            $rest = $mysqli->query("SELECT title FROM rest_details WHERE id={$restId} LIMIT 1");
            if($rest && $rest->num_rows > 0) {
                $restData = $rest->fetch_assoc();
                if(!empty($restData['title'])) {
                    $restaurantName = $restData['title'];
                }
            }
        }

        $title = 'Order Accepted';
        $body = ($orderType === 'subscription')
            ? 'Your subscription order #' . $orderId . ' has been accepted by ' . $restaurantName . '.'
            : 'Your order #' . $orderId . ' has been accepted by ' . $restaurantName . '.';

        return sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, array(
            'event' => 'vendor_accepted_user',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId,
            'rest_id' => (string)intval($restId)
        ));
    }
}

if(!function_exists('notifyUserVendorNoResponse')) {
    function notifyUserVendorNoResponse($mysqli, $orderType, $orderId, $userId, $restId, $waitMinutes = 5)
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $userId = intval($userId);
        $restId = intval($restId);
        $waitMinutes = max(1, intval($waitMinutes));

        if($orderId <= 0 || $userId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $user = $mysqli->query("SELECT id, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }
        $userData = $user->fetch_assoc();

        $restaurantName = 'restaurant';
        if($restId > 0) {
            $rest = $mysqli->query("SELECT title FROM rest_details WHERE id={$restId} LIMIT 1");
            if($rest && $rest->num_rows > 0) {
                $restData = $rest->fetch_assoc();
                if(!empty($restData['title'])) {
                    $restaurantName = $restData['title'];
                }
            }
        }

        $title = 'Restaurant Response Pending';
        $body = 'We are still waiting for ' . $restaurantName . ' to confirm order #' . $orderId . '. It has been about ' . $waitMinutes . ' minutes.';

        $payloadData = array(
            'event' => 'vendor_no_response_waiting',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId,
            'rest_id' => (string)$restId,
            'wait_minutes' => (string)$waitMinutes
        );

        $fcmResult = sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT one_key, one_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['one_key'] ?? '',
                $cfg['one_hash'] ?? '',
                'userid',
                (string)$userId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult,
            'restaurant_name' => $restaurantName
        );
    }
}

if(!function_exists('notifyUserNoRiderAssignedYet')) {
    function notifyUserNoRiderAssignedYet($mysqli, $orderType, $orderId, $userId, $restId, $waitMinutes = 5)
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $userId = intval($userId);
        $restId = intval($restId);
        $waitMinutes = max(1, intval($waitMinutes));

        if($orderId <= 0 || $userId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $user = $mysqli->query("SELECT id, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }
        $userData = $user->fetch_assoc();

        $title = 'Delivery Partner Update';
        $body = 'Order #' . $orderId . ' is confirmed, and we are still assigning a delivery partner. It has been about ' . $waitMinutes . ' minutes.';

        $payloadData = array(
            'event' => 'no_rider_assigned_waiting',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId,
            'rest_id' => (string)$restId,
            'wait_minutes' => (string)$waitMinutes
        );

        $fcmResult = sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT one_key, one_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['one_key'] ?? '',
                $cfg['one_hash'] ?? '',
                'userid',
                (string)$userId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult
        );
    }
}

if(!function_exists('notifyUserVendorNoResponseAutoCancelled')) {
    function notifyUserVendorNoResponseAutoCancelled($mysqli, $orderType, $orderId, $userId, $restId, $cancelReason = '')
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $userId = intval($userId);
        $restId = intval($restId);
        $cancelReason = trim((string)$cancelReason);

        if($orderId <= 0 || $userId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $user = $mysqli->query("SELECT id, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }
        $userData = $user->fetch_assoc();

        $title = 'Order Cancelled';
        $body = 'Your order #' . $orderId . ' has been cancelled because the restaurant did not respond in time.';
        if($cancelReason !== '') {
            $body .= ' Reason: ' . $cancelReason;
        }

        $payloadData = array(
            'event' => 'vendor_no_response_auto_cancelled',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId,
            'rest_id' => (string)$restId,
            'cancel_reason' => $cancelReason
        );

        $fcmResult = sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT one_key, one_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['one_key'] ?? '',
                $cfg['one_hash'] ?? '',
                'userid',
                (string)$userId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult
        );
    }
}

if(!function_exists('notifyVendorOrderNoResponseAutoCancelled')) {
    function notifyVendorOrderNoResponseAutoCancelled($mysqli, $orderType, $orderId, $restId, $cancelReason = '')
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $restId = intval($restId);
        $cancelReason = trim((string)$cancelReason);

        if($orderId <= 0 || $restId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $rest = $mysqli->query("SELECT id, title, fcm_token FROM rest_details WHERE id={$restId} LIMIT 1");
        if(!$rest || $rest->num_rows == 0) {
            return array('sent' => false, 'reason' => 'restaurant_not_found');
        }
        $restData = $rest->fetch_assoc();

        $title = 'Order Auto Cancelled';
        $body = 'Order #' . $orderId . ' has been auto-cancelled because restaurant confirmation was not received in time.';
        if($cancelReason !== '') {
            $body .= ' Reason: ' . $cancelReason;
        }

        $payloadData = array(
            'event' => 'vendor_no_response_auto_cancelled_store',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)$restId,
            'cancel_reason' => $cancelReason
        );

        $fcmResult = sendFcmToTokenSafe($restData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT s_key, s_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['s_key'] ?? '',
                $cfg['s_hash'] ?? '',
                'storeid',
                (string)$restId,
                $title,
                $body,
                $payloadData
            );
        }

        $title_sql = $mysqli->real_escape_string($title);
        $body_sql = $mysqli->real_escape_string($body);
        $mysqli->query("INSERT INTO tbl_snoti (sid, datetime, title, description) VALUES ({$restId}, NOW(), '{$title_sql}', '{$body_sql}')");

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult
        );
    }
}

if(!function_exists('notifyUserOutForDelivery')) {
    function notifyUserOutForDelivery($mysqli, $orderType, $orderId, $userId)
    {
        $userId = intval($userId);
        $orderId = intval($orderId);

        $user = $mysqli->query("SELECT id, name, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }

        $userData = $user->fetch_assoc();
        $title = 'Order Out For Delivery';
        $body = ($orderType === 'subscription')
            ? 'Your subscription order #' . $orderId . ' is out for delivery.'
            : 'Your order #' . $orderId . ' is out for delivery.';

        return sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, array(
            'event' => 'out_for_delivery',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId
        ));
    }
}

if(!function_exists('notifyUserDelivered')) {
    function notifyUserDelivered($mysqli, $orderType, $orderId, $userId)
    {
        $userId = intval($userId);
        $orderId = intval($orderId);

        $user = $mysqli->query("SELECT id, name, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }

        $userData = $user->fetch_assoc();
        $title = 'Order Delivered';
        $body = ($orderType === 'subscription')
            ? 'Your subscription order #' . $orderId . ' has been delivered.'
            : 'Your order #' . $orderId . ' has been delivered.';

        return sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, array(
            'event' => 'delivered',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId
        ));
    }
}

if(!function_exists('notifyUserOrderAutoCancelled')) {
    function notifyUserOrderAutoCancelled($mysqli, $orderType, $orderId, $userId, $restId, $cancelReason = '')
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $userId = intval($userId);
        $restId = intval($restId);
        $cancelReason = trim((string)$cancelReason);

        if($orderId <= 0 || $userId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $user = $mysqli->query("SELECT id, name, fcm_token FROM tbl_user WHERE id={$userId} LIMIT 1");
        if(!$user || $user->num_rows == 0) {
            return array('sent' => false, 'reason' => 'user_not_found');
        }
        $userData = $user->fetch_assoc();

        $restaurantName = 'restaurant';
        if($restId > 0) {
            $rest = $mysqli->query("SELECT title FROM rest_details WHERE id={$restId} LIMIT 1");
            if($rest && $rest->num_rows > 0) {
                $restData = $rest->fetch_assoc();
                if(!empty($restData['title'])) {
                    $restaurantName = $restData['title'];
                }
            }
        }

        $title = 'Order Cancelled';
        $body = 'Your order #' . $orderId . ' has been cancelled because no delivery boy accepted in time.';
        if($cancelReason !== '') {
            $body .= ' Reason: ' . $cancelReason;
        }

        $payloadData = array(
            'event' => 'order_auto_cancelled',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'user_id' => (string)$userId,
            'rest_id' => (string)$restId,
            'cancel_reason' => $cancelReason
        );

        $fcmResult = sendFcmToTokenSafe($userData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT one_key, one_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['one_key'] ?? '',
                $cfg['one_hash'] ?? '',
                'userid',
                (string)$userId,
                $title,
                $body,
                $payloadData
            );
        }

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult,
            'restaurant_name' => $restaurantName
        );
    }
}

if(!function_exists('notifyVendorOrderAutoCancelled')) {
    function notifyVendorOrderAutoCancelled($mysqli, $orderType, $orderId, $restId, $cancelReason = '')
    {
        ensureNotificationTokenColumns($mysqli);

        $orderId = intval($orderId);
        $restId = intval($restId);
        $cancelReason = trim((string)$cancelReason);

        if($orderId <= 0 || $restId <= 0) {
            return array('sent' => false, 'reason' => 'invalid_input');
        }

        $rest = $mysqli->query("SELECT id, title, fcm_token FROM rest_details WHERE id={$restId} LIMIT 1");
        if(!$rest || $rest->num_rows == 0) {
            return array('sent' => false, 'reason' => 'restaurant_not_found');
        }
        $restData = $rest->fetch_assoc();

        $title = 'Order Auto Cancelled';
        $body = 'Order #' . $orderId . ' has been auto-cancelled because no delivery boy accepted in 20 minutes.';
        if($cancelReason !== '') {
            $body .= ' Reason: ' . $cancelReason;
        }

        $payloadData = array(
            'event' => 'order_auto_cancelled_vendor',
            'order_type' => $orderType,
            'order_id' => (string)$orderId,
            'rest_id' => (string)$restId,
            'cancel_reason' => $cancelReason
        );

        $fcmResult = sendFcmToTokenSafe($restData['fcm_token'] ?? '', $title, $body, $payloadData);

        $settings = $mysqli->query("SELECT s_key, s_hash FROM tbl_setting LIMIT 1");
        $oneSignalResult = array('sent' => false, 'reason' => 'settings_missing');
        if($settings && $settings->num_rows > 0) {
            $cfg = $settings->fetch_assoc();
            $oneSignalResult = sendOneSignalNotificationByTag(
                $cfg['s_key'] ?? '',
                $cfg['s_hash'] ?? '',
                'storeid',
                (string)$restId,
                $title,
                $body,
                $payloadData
            );
        }

        $title_sql = $mysqli->real_escape_string($title);
        $body_sql = $mysqli->real_escape_string($body);
        $mysqli->query("INSERT INTO tbl_snoti (sid, datetime, title, description) VALUES ({$restId}, NOW(), '{$title_sql}', '{$body_sql}')");

        return array(
            'sent' => (!empty($fcmResult['sent']) || !empty($oneSignalResult['sent'])),
            'fcm' => $fcmResult,
            'onesignal' => $oneSignalResult,
            'rest_title' => $restData['title'] ?? ''
        );
    }
}
