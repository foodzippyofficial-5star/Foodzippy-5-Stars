<?php

/**
 * Shared SMTP mailer for OTP emails.
 * Priority: environment variables -> built-in fallback.
 */

function otp_parse_from_header($fromRaw, $fallbackEmail = '', $fallbackName = 'FoodZippy')
{
    $fromRaw = trim((string)$fromRaw);

    if ($fromRaw !== '' && preg_match('/^\s*(.*?)\s*<\s*([^>]+)\s*>\s*$/', $fromRaw, $matches)) {
        $name = trim($matches[1], "\" '");
        $email = trim($matches[2]);

        return [
            'name' => $name !== '' ? $name : $fallbackName,
            'email' => $email !== '' ? $email : $fallbackEmail
        ];
    }

    if (filter_var($fromRaw, FILTER_VALIDATE_EMAIL)) {
        return [
            'name' => $fallbackName,
            'email' => $fromRaw
        ];
    }

    return [
        'name' => $fallbackName,
        'email' => $fallbackEmail
    ];
}

function otp_apex_domain_from_host($host)
{
    $host = strtolower(trim((string)$host));
    if ($host === '' || !preg_match('/^[a-z0-9.-]+$/', $host)) {
        return '';
    }

    $parts = explode('.', $host);
    if (count($parts) >= 2) {
        return $parts[count($parts) - 2] . '.' . $parts[count($parts) - 1];
    }

    return $host;
}

function otp_mailer_value_with_env_aliases(array $settings, $dbKey, array $envKeys, $default = '')
{
    foreach ($envKeys as $envKey) {
        $envValue = getenv($envKey);
        if ($envValue !== false && trim((string)$envValue) !== '') {
            return trim((string)$envValue);
        }
    }

    return $default;
}

function otp_mailer_env_bool($key, $default = false)
{
    $value = getenv($key);
    if ($value === false) {
        return (bool)$default;
    }

    $value = strtolower(trim((string)$value));
    return in_array($value, ['1', 'true', 'yes', 'on'], true);
}

function otp_mailer_env_int($key, $default, $min = 1, $max = 60)
{
    $value = getenv($key);
    if ($value === false || trim((string)$value) === '') {
        $value = $default;
    }

    $value = (int)$value;
    if ($value < $min) {
        $value = $min;
    }

    if ($value > $max) {
        $value = $max;
    }

    return $value;
}

function otp_try_send_mail($smtpConfig, $toEmail, $subject, $htmlBody, $textBody)
{
    $mail = new PHPMailer\PHPMailer\PHPMailer(true);

    $mail->isSMTP();
    $mail->Host = $smtpConfig['host'];
    $mail->Port = (int)$smtpConfig['port'];
    $mail->SMTPAuth = isset($smtpConfig['auth']) ? (bool)$smtpConfig['auth'] : true;
    if ($mail->SMTPAuth) {
        $mail->Username = $smtpConfig['user'];
        $mail->Password = $smtpConfig['pass'];
    }
    $mail->CharSet = 'UTF-8';
    $mail->Timeout = isset($smtpConfig['timeout']) ? max(2, (int)$smtpConfig['timeout']) : 6;
    $secure = isset($smtpConfig['secure']) ? strtolower((string)$smtpConfig['secure']) : 'tls';
    $mail->SMTPAutoTLS = ($secure === 'tls');

    // Shared hosting often has CA/cert issues while connecting to SMTP servers.
    $mail->SMTPOptions = [
        'ssl' => [
            'verify_peer' => false,
            'verify_peer_name' => false,
            'allow_self_signed' => true
        ]
    ];

    if ($secure === 'ssl') {
        $mail->SMTPSecure = PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_SMTPS;
    } elseif ($secure === 'tls') {
        $mail->SMTPSecure = PHPMailer\PHPMailer\PHPMailer::ENCRYPTION_STARTTLS;
    } else {
        $mail->SMTPSecure = '';
    }

    $mail->setFrom($smtpConfig['from_email'], $smtpConfig['from_name']);
    if (!empty($smtpConfig['reply_to'])) {
        $mail->addReplyTo($smtpConfig['reply_to'], $smtpConfig['from_name']);
    }

    $mail->addAddress($toEmail);
    $mail->Subject = $subject;
    $mail->isHTML(true);
    $mail->Body = $htmlBody;
    $mail->AltBody = $textBody !== '' ? $textBody : strip_tags($htmlBody);
    $mail->addCustomHeader('X-Auto-Response-Suppress', 'All');
    $mail->addCustomHeader('Auto-Submitted', 'auto-generated');

    $mail->send();
}

function otp_try_send_with_php_mail($fromEmail, $fromName, $replyTo, $toEmail, $subject, $htmlBody, $textBody)
{
    $mail = new PHPMailer\PHPMailer\PHPMailer(true);
    $mail->isMail();
    $mail->CharSet = 'UTF-8';
    $mail->setFrom($fromEmail, $fromName);

    if (!empty($replyTo)) {
        $mail->addReplyTo($replyTo, $fromName);
    }

    $mail->addAddress($toEmail);
    $mail->Subject = $subject;
    $mail->isHTML(true);
    $mail->Body = $htmlBody;
    $mail->AltBody = $textBody !== '' ? $textBody : strip_tags($htmlBody);
    $mail->addCustomHeader('X-Auto-Response-Suppress', 'All');
    $mail->addCustomHeader('Auto-Submitted', 'auto-generated');
    $mail->send();
}

function send_otp_email_smtp(array $settings, $toEmail, $subject, $htmlBody, $textBody = '')
{
    // Built-in fallback config for live SMTP sending.
    $hardcodedDefaults = [
        'host' => 'smtp.gmail.com',
        'port' => 587,
        'secure' => 'tls',
        'user' => 'foodzippyofficial@gmail.com',
        'pass' => 'iwsa dtez butz zpic',
        'from' => 'FoodZippy <foodzippyofficial@gmail.com>',
        'from_name' => 'FoodZippy',
        'reply_to' => 'foodzippyofficial@gmail.com'
    ];

    $autoloadCandidates = [
        dirname(__DIR__) . '/eapi/vendor/autoload.php',
        dirname(__DIR__) . '/vendor/autoload.php'
    ];

    $autoloadLoaded = false;
    foreach ($autoloadCandidates as $autoloadPath) {
        if (file_exists($autoloadPath)) {
            require_once $autoloadPath;
            $autoloadLoaded = true;
            break;
        }
    }

    if (!$autoloadLoaded) {
        return [
            'success' => false,
            'error' => 'Composer autoload file not found for PHPMailer.'
        ];
    }

    if (!class_exists('PHPMailer\\PHPMailer\\PHPMailer')) {
        return [
            'success' => false,
            'error' => 'PHPMailer is not installed.'
        ];
    }

    $smtpHost = otp_mailer_value_with_env_aliases($settings, 'smtp_host', ['SMTP_HOST'], $hardcodedDefaults['host']);
    $smtpPort = (int) otp_mailer_value_with_env_aliases($settings, 'smtp_port', ['SMTP_PORT'], $hardcodedDefaults['port']);
    $smtpUser = otp_mailer_value_with_env_aliases($settings, 'smtp_username', ['SMTP_USERNAME', 'SMTP_USER'], $hardcodedDefaults['user']);
    $smtpPass = otp_mailer_value_with_env_aliases($settings, 'smtp_password', ['SMTP_PASSWORD', 'SMTP_PASS'], $hardcodedDefaults['pass']);
    $smtpSecure = strtolower(otp_mailer_value_with_env_aliases($settings, 'smtp_secure', ['SMTP_SECURE'], $hardcodedDefaults['secure']));
    $fromRaw = otp_mailer_value_with_env_aliases($settings, 'smtp_from_email', ['SMTP_FROM_EMAIL', 'SMTP_FROM'], $hardcodedDefaults['from']);
    $fromName = otp_mailer_value_with_env_aliases($settings, 'smtp_from_name', ['SMTP_FROM_NAME'], $hardcodedDefaults['from_name']);
    $replyTo = otp_mailer_value_with_env_aliases($settings, 'smtp_reply_to', ['SMTP_REPLY_TO'], $hardcodedDefaults['reply_to']);

    $parsedFrom = otp_parse_from_header($fromRaw, $smtpUser, $fromName);
    $fromEmail = $parsedFrom['email'];
    $fromName = $parsedFrom['name'];

    $httpHost = isset($_SERVER['HTTP_HOST']) ? $_SERVER['HTTP_HOST'] : 'localhost';
    $httpHost = preg_replace('/:\\d+$/', '', $httpHost);
    $httpHost = preg_replace('/^www\./i', '', $httpHost);
    if (!preg_match('/^[A-Za-z0-9.-]+$/', $httpHost)) {
        $httpHost = 'localhost';
    }
    $apexDomain = otp_apex_domain_from_host($httpHost);
    $senderDomain = $apexDomain !== '' ? $apexDomain : $httpHost;
    $localFromEmailDefault = 'noreply@' . $senderDomain;
    if (!filter_var($localFromEmailDefault, FILTER_VALIDATE_EMAIL)) {
        $localFromEmailDefault = $fromEmail;
    }
    $localFromEmail = otp_mailer_value_with_env_aliases($settings, 'smtp_from_email', ['SMTP_LOCAL_FROM_EMAIL'], $localFromEmailDefault);
    if (!filter_var($localFromEmail, FILTER_VALIDATE_EMAIL)) {
        $localFromEmail = $fromEmail;
    }
    $localReplyTo = otp_mailer_value_with_env_aliases($settings, 'smtp_reply_to', ['SMTP_LOCAL_REPLY_TO'], $localFromEmail);
    if (!filter_var($localReplyTo, FILTER_VALIDATE_EMAIL)) {
        $localReplyTo = $localFromEmail;
    }

    if (stripos($smtpHost, 'gmail.com') !== false) {
        $smtpPass = str_replace(' ', '', $smtpPass);
    }

    if ($smtpHost === '' || $smtpPort <= 0 || $smtpUser === '' || $smtpPass === '' || $fromEmail === '') {
        return [
            'success' => false,
            'error' => 'SMTP is not configured. Please set environment variables or hardcoded defaults.'
        ];
    }

    $smtpTimeout = otp_mailer_env_int('OTP_SMTP_TIMEOUT', 6, 2, 30);
    $smtpMaxAttempts = otp_mailer_env_int('OTP_SMTP_MAX_ATTEMPTS', 2, 1, 4);
    $localRelayPort = otp_mailer_env_int('SMTP_LOCAL_PORT', 25, 1, 65535);
    $skipLocalRelay = otp_mailer_env_bool('OTP_SKIP_LOCAL_RELAY', false);

    $attempts = [];
    $attempts[] = [
        'host' => $smtpHost,
        'port' => $smtpPort,
        'secure' => $smtpSecure,
        'user' => $smtpUser,
        'pass' => $smtpPass,
        'from_email' => $fromEmail,
        'from_name' => $fromName,
        'reply_to' => $replyTo,
        'timeout' => $smtpTimeout
    ];

    // Add at most one alternate Gmail transport for fast failover.
    if (stripos($smtpHost, 'gmail.com') !== false || stripos($smtpHost, 'googlemail.com') !== false) {
        if ($smtpPort == 587 && $smtpSecure === 'tls') {
            $attempts[] = [
                'host' => $smtpHost,
                'port' => 465,
                'secure' => 'ssl',
                'user' => $smtpUser,
                'pass' => $smtpPass,
                'from_email' => $fromEmail,
                'from_name' => $fromName,
                'reply_to' => $replyTo,
                'timeout' => $smtpTimeout
            ];
        } elseif ($smtpPort == 465 && $smtpSecure === 'ssl') {
            $attempts[] = [
                'host' => $smtpHost,
                'port' => 587,
                'secure' => 'tls',
                'user' => $smtpUser,
                'pass' => $smtpPass,
                'from_email' => $fromEmail,
                'from_name' => $fromName,
                'reply_to' => $replyTo,
                'timeout' => $smtpTimeout
            ];
        }
    }

    if ($smtpMaxAttempts < count($attempts)) {
        $attempts = array_slice($attempts, 0, $smtpMaxAttempts);
    }

    $lastError = '';
    $sendStartedAt = microtime(true);
    foreach ($attempts as $attempt) {
        try {
            otp_try_send_mail($attempt, $toEmail, $subject, $htmlBody, $textBody);

            $elapsedMs = (int)round((microtime(true) - $sendStartedAt) * 1000);

            return [
                'success' => true,
                'error' => '',
                'transport_used' => $attempt['host'] . ':' . $attempt['port'] . '/' . strtoupper($attempt['secure']),
                'send_ms' => $elapsedMs
            ];
        } catch (Exception $e) {
            $lastError = $attempt['host'] . ':' . $attempt['port'] . '/' . strtoupper($attempt['secure']) . ' -> ' . $e->getMessage();
        }
    }

    // cPanel shared hosting fallback: local Exim relay without auth.
    if (!$skipLocalRelay) {
        $localRelayHost = otp_mailer_value_with_env_aliases($settings, 'smtp_host', ['SMTP_LOCAL_HOST'], 'localhost');
        $localAttempt = [
            'host' => $localRelayHost,
            'port' => $localRelayPort,
            'secure' => 'none',
            'auth' => false,
            'user' => '',
            'pass' => '',
            'from_email' => $localFromEmail,
            'from_name' => $fromName,
            'reply_to' => $localReplyTo,
            'timeout' => max(2, min($smtpTimeout, 5))
        ];

        try {
            otp_try_send_mail($localAttempt, $toEmail, $subject, $htmlBody, $textBody);

            $elapsedMs = (int)round((microtime(true) - $sendStartedAt) * 1000);

            return [
                'success' => true,
                'error' => '',
                'transport_used' => $localAttempt['host'] . ':' . $localAttempt['port'] . '/NONE',
                'send_ms' => $elapsedMs
            ];
        } catch (Exception $e) {
            $lastError = $localAttempt['host'] . ':' . $localAttempt['port'] . '/NONE -> ' . $e->getMessage() . ' | Prev SMTP: ' . $lastError;
        }
    }

    // Final fallback to PHP mail transport if SMTP relay is blocked.
    try {
        otp_try_send_with_php_mail($localFromEmail, $fromName, $localReplyTo, $toEmail, $subject, $htmlBody, $textBody);

        $elapsedMs = (int)round((microtime(true) - $sendStartedAt) * 1000);

        return [
            'success' => true,
            'error' => '',
            'transport_used' => 'PHP_MAIL',
            'send_ms' => $elapsedMs
        ];
    } catch (Exception $e) {
        $lastError = 'PHP_MAIL -> ' . $e->getMessage() . ' | Prev SMTP: ' . $lastError;
    }

    return [
        'success' => false,
        'error' => $lastError !== '' ? $lastError : 'SMTP send failed for all transports.'
    ];
}
