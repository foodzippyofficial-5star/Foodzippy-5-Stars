<?php
/**
 * Consumer for 'foodzippy.otp.email' — sends the actual OTP email via SMTP.
 * Replaces the old fastcgi_finish_request "fake async" hack that used to
 * live in e_corporate_cashback_send_otp.php / e_student_cashback_send_otp.php
 * (that trick silently no-ops under some SAPIs/hosting configs — a real
 * queue is the reliable fix).
 * Run continuously (via Supervisor): php workers/otp_email_worker.php
 */

require dirname(__DIR__) . '/include/rabbitmq_config.php';
require dirname(__DIR__) . '/include/restconfig.php'; // provides $set (tbl_setting)
require dirname(__DIR__) . '/include/otp_mailer.php';

rabbitmq_consume('foodzippy.otp.email', function (array $payload) use ($set) {
    $required = ['to_email', 'subject', 'html_body', 'text_body'];
    foreach ($required as $field) {
        if (!isset($payload[$field]) || $payload[$field] === '') {
            throw new \InvalidArgumentException("Missing '{$field}' in message payload");
        }
    }

    $result = send_otp_email_smtp($set, $payload['to_email'], $payload['subject'], $payload['html_body'], $payload['text_body']);

    if (empty($result['success'])) {
        throw new \RuntimeException('OTP email send failed: ' . ($result['error'] ?? 'unknown'));
    }
});
