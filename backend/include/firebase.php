<?php

require dirname(__DIR__) . '/vendor/autoload.php';

use Google\Auth\Credentials\ServiceAccountCredentials;

function getAccessToken() {

    $keyFilePath = dirname(__DIR__) . '/firebase-key.json';

    $scopes = ['https://www.googleapis.com/auth/firebase.messaging'];

    $credentials = new ServiceAccountCredentials($scopes, $keyFilePath);

    $token = $credentials->fetchAuthToken();

    return $token['access_token'];
}

function sendFCMNotification($deviceToken, $title, $body, $data = []) {

    $accessToken = getAccessToken();

    $projectId = 'foodzippy-java-2025';

    $url = "https://fcm.googleapis.com/v1/projects/$projectId/messages:send";

    // ✅ Ensure data is always key-value string
    if(!empty($data)) {
        $data = array_map('strval', $data);
        $data = (object)$data;
    } else {
        $data = (object)[];
    }

    $message = [
        "message" => [
            "token" => $deviceToken,
            "notification" => [
                "title" => $title,
                "body" => $body
            ],
            "data" => $data
        ]
    ];

    $headers = [
        "Authorization: Bearer " . $accessToken,
        "Content-Type: application/json"
    ];

    $ch = curl_init();

    curl_setopt($ch, CURLOPT_URL, $url);
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($message));

    $response = curl_exec($ch);

    if (curl_errno($ch)) {
        return 'Curl Error: ' . curl_error($ch);
    }

    curl_close($ch);

    return $response;
}

/**
 * Send a data-only FCM push (no notification block).
 * Required for incoming call notifications when the app is killed/background,
 * so the app's background service can handle the call screen itself.
 *
 * Uses FCM HTTP v1 API with android HIGH priority and apns content-available.
 *
 * @param  string $deviceToken  FCM device token of the target device
 * @param  array  $data         Key-value pairs (all values will be cast to string)
 * @return string               Raw FCM API response JSON
 */
function sendFCMDataOnlyNotification($deviceToken, $data = []) {
    $accessToken = getAccessToken();

    $projectId = 'foodzippy-java-2025';
    $url = "https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send";

    // FCM requires all data values to be strings
    $stringData = [];
    foreach ($data as $k => $v) {
        $stringData[(string)$k] = (string)$v;
    }

    $message = [
        "message" => [
            "token"   => $deviceToken,
            "data"    => $stringData,
            "android" => [
                "priority" => "HIGH"
            ],
            "apns" => [
                "headers" => [
                    "apns-priority" => "10"
                ],
                "payload" => [
                    "aps" => [
                        "content-available" => 1
                    ]
                ]
            ]
        ]
    ];

    $headers = [
        "Authorization: Bearer " . $accessToken,
        "Content-Type: application/json"
    ];

    $ch = curl_init();
    curl_setopt($ch, CURLOPT_URL, $url);
    curl_setopt($ch, CURLOPT_POST, true);
    curl_setopt($ch, CURLOPT_HTTPHEADER, $headers);
    curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
    curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($message));

    $response = curl_exec($ch);

    if (curl_errno($ch)) {
        $error = curl_error($ch);
        curl_close($ch);
        return json_encode(['error' => 'Curl Error: ' . $error]);
    }

    curl_close($ch);
    return $response;
}