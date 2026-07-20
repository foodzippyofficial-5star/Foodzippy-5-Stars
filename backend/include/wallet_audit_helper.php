<?php
/**
 * Shared helper for queuing wallet_report audit-log inserts. The wallet
 * balance itself is always updated synchronously by the caller BEFORE this
 * is used — this only defers the bookkeeping/audit row.
 */

require_once dirname(__FILE__) . '/rabbitmq_config.php';

if (!function_exists('queueWalletAudit')) {
    function queueWalletAudit($mysqli, $uid, $message, $status, $amt, $tdate = null)
    {
        $tdate = $tdate ?: date('Y-m-d H:i:s');

        $queued = rabbitmq_publish('foodzippy.wallet.audit', array(
            'uid'     => intval($uid),
            'message' => $message,
            'status'  => $status,
            'amt'     => floatval($amt),
            'tdate'   => $tdate,
        ));

        if ($queued) {
            return true;
        }

        // RabbitMQ unreachable — insert directly so the audit row is never lost.
        $uidEsc     = intval($uid);
        $messageEsc = $mysqli->real_escape_string($message);
        $statusEsc  = $mysqli->real_escape_string($status);
        $amtEsc     = floatval($amt);

        return (bool) $mysqli->query(
            "INSERT INTO wallet_report (uid, message, status, amt, tdate) VALUES ({$uidEsc}, '{$messageEsc}', '{$statusEsc}', {$amtEsc}, '{$tdate}')"
        );
    }
}
