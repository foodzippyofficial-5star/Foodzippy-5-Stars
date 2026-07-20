<?php

require __DIR__ . '/vendor/autoload.php';

use Dompdf\Dompdf;
use Dompdf\Options;

ini_set('memory_limit', '1024M');
set_time_limit(0);

$baseUrl = 'http://zippy.truebasket.in';

$apiGroups = [
    'eapi' => 'User App APIs',
    'sapi' => 'Vendor APIs',
    'rapi' => 'Delivery Boy APIs'
];

function get_php_api_files($dir)
{
    $files = [];

    if (!is_dir($dir)) {
        return $files;
    }

    $excludeExact = [
        '.htaccess',
        'composer.json',
        'composer.lock',
        'error_log',
        'db.php',
        'autoload.php'
    ];

    $items = scandir($dir);
    foreach ($items as $item) {
        if ($item === '.' || $item === '..') {
            continue;
        }

        if (in_array($item, $excludeExact, true)) {
            continue;
        }

        $fullPath = $dir . DIRECTORY_SEPARATOR . $item;

        if (is_dir($fullPath)) {
            continue;
        }

        if (strtolower(pathinfo($item, PATHINFO_EXTENSION)) !== 'php') {
            continue;
        }

        $lower = strtolower($item);
        if (strpos($lower, '-old.php') !== false || strpos($lower, 'bck') !== false) {
            continue;
        }

        $files[] = $item;
    }

    sort($files);
    return $files;
}

function infer_method($content)
{
    $hasJsonBody = strpos($content, "php://input") !== false;
    $hasPost = preg_match('/\$_POST\s*\[/', $content) === 1;
    $hasGet = preg_match('/\$_GET\s*\[/', $content) === 1;

    if ($hasGet && !$hasPost && !$hasJsonBody) {
        return 'GET';
    }

    if ($hasGet && ($hasPost || $hasJsonBody)) {
        return 'POST/GET';
    }

    return 'POST';
}

function extract_fields($content, $type)
{
    $patterns = [
        'data' => '/\$data\s*\[\s*["\']([A-Za-z0-9_]+)["\']\s*\]/',
        'post' => '/\$_POST\s*\[\s*["\']([A-Za-z0-9_]+)["\']\s*\]/',
        'get'  => '/\$_GET\s*\[\s*["\']([A-Za-z0-9_]+)["\']\s*\]/'
    ];

    $requiredPatterns = [
        'data' => [
            '/empty\s*\(\s*\$data\s*\[\s*["\']%s["\']\s*\]\s*\)/i',
            '/!isset\s*\(\s*\$data\s*\[\s*["\']%s["\']\s*\]\s*\)/i'
        ],
        'post' => [
            '/empty\s*\(\s*\$_POST\s*\[\s*["\']%s["\']\s*\]\s*\)/i',
            '/!isset\s*\(\s*\$_POST\s*\[\s*["\']%s["\']\s*\]\s*\)/i'
        ],
        'get' => [
            '/empty\s*\(\s*\$_GET\s*\[\s*["\']%s["\']\s*\]\s*\)/i',
            '/!isset\s*\(\s*\$_GET\s*\[\s*["\']%s["\']\s*\]\s*\)/i'
        ]
    ];

    preg_match_all($patterns[$type], $content, $matches);

    $unique = [];
    foreach ($matches[1] as $name) {
        $unique[$name] = true;
    }

    $fields = [];
    foreach (array_keys($unique) as $field) {
        $isRequired = false;
        foreach ($requiredPatterns[$type] as $pattern) {
            if (preg_match(sprintf($pattern, preg_quote($field, '/')), $content)) {
                $isRequired = true;
                break;
            }
        }

        $fields[] = [
            'name' => $field,
            'required' => $isRequired
        ];
    }

    usort($fields, function ($a, $b) {
        return strcmp($a['name'], $b['name']);
    });

    return $fields;
}

function sample_value_for_field($field)
{
    $f = strtolower($field);

    if (strpos($f, 'email') !== false) return 'user@example.com';
    if (strpos($f, 'password') !== false || strpos($f, 'pass') !== false) return 'Password@123';
    if (strpos($f, 'mobile') !== false || strpos($f, 'phone') !== false) return '9876543210';
    if (strpos($f, 'otp') !== false) return '123456';
    if (strpos($f, 'token') !== false) return 'sample_device_token';
    if (strpos($f, 'date') !== false) return '2026-04-09';
    if (strpos($f, 'time') !== false) return '10:30:00';
    if (strpos($f, 'lat') !== false) return '23.0225';
    if (strpos($f, 'lng') !== false || strpos($f, 'long') !== false) return '72.5714';

    $intHints = ['id', 'uid', 'rid', 'rest_id', 'vendor_id', 'dboy', 'status', 'page', 'limit', 'offset', 'qty', 'quantity', 'amount', 'amt'];
    foreach ($intHints as $hint) {
        if (strpos($f, $hint) !== false) {
            return 1;
        }
    }

    return 'sample_' . $field;
}

function generate_body_example($fields)
{
    if (count($fields) === 0) {
        return '{}';
    }

    $body = [];
    foreach ($fields as $field) {
        $body[$field['name']] = sample_value_for_field($field['name']);
    }

    return json_encode($body, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
}

function extract_response_keys($content)
{
    $keys = [];

    preg_match_all('/json_encode\s*\(\s*\[(.*?)\]\s*\)/si', $content, $blocks);
    if (!empty($blocks[1])) {
        foreach ($blocks[1] as $block) {
            preg_match_all('/["\']([A-Za-z0-9_]+)["\']\s*=>/', $block, $k);
            foreach ($k[1] as $key) {
                $keys[$key] = true;
            }
        }
    }

    return array_keys($keys);
}

function sample_response_for_keys($keys)
{
    if (empty($keys)) {
        return json_encode([
            'ResponseCode' => '200',
            'Result' => 'true',
            'ResponseMsg' => 'Success'
        ], JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
    }

    $prioritized = [];
    $priorityOrder = ['ResponseCode', 'Result', 'ResponseMsg', 'message', 'success', 'data'];
    foreach ($priorityOrder as $p) {
        if (in_array($p, $keys, true)) {
            $prioritized[] = $p;
        }
    }

    foreach ($keys as $k) {
        if (!in_array($k, $prioritized, true)) {
            $prioritized[] = $k;
        }
    }

    $prioritized = array_slice($prioritized, 0, 12);

    $resp = [];
    foreach ($prioritized as $k) {
        $lk = strtolower($k);

        if ($k === 'ResponseCode') {
            $resp[$k] = '200';
        } elseif ($k === 'Result') {
            $resp[$k] = 'true';
        } elseif ($k === 'ResponseMsg') {
            $resp[$k] = 'Sample success response';
        } elseif ($lk === 'success') {
            $resp[$k] = true;
        } elseif ($lk === 'data') {
            $resp[$k] = new stdClass();
        } elseif (strpos($lk, 'id') !== false) {
            $resp[$k] = 1;
        } elseif (strpos($lk, 'amount') !== false || strpos($lk, 'price') !== false || strpos($lk, 'total') !== false || strpos($lk, 'wallet') !== false) {
            $resp[$k] = '100.00';
        } else {
            $resp[$k] = '<value>';
        }
    }

    return json_encode($resp, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
}

function h($value)
{
    return htmlspecialchars((string)$value, ENT_QUOTES, 'UTF-8');
}

$allData = [];
$totalApiCount = 0;

foreach ($apiGroups as $folder => $title) {
    $folderPath = __DIR__ . DIRECTORY_SEPARATOR . $folder;
    $files = get_php_api_files($folderPath);

    $endpoints = [];
    foreach ($files as $file) {
        $content = file_get_contents($folderPath . DIRECTORY_SEPARATOR . $file);
        if ($content === false) {
            continue;
        }

        $method = infer_method($content);
        $dataFields = extract_fields($content, 'data');
        $postFields = extract_fields($content, 'post');
        $getFields = extract_fields($content, 'get');

        $requestFields = !empty($dataFields) ? $dataFields : $postFields;
        $requestType = !empty($dataFields) ? 'json' : 'form';
        if ($method === 'GET') {
            $requestFields = $getFields;
        }

        $responseKeys = extract_response_keys($content);

        $endpoints[] = [
            'file' => $file,
            'endpoint' => '/' . $folder . '/' . $file,
            'method' => $method,
            'requestType' => $requestType,
            'requestFields' => $requestFields,
            'queryFields' => $getFields,
            'bodyExample' => generate_body_example($requestFields),
            'responseExample' => sample_response_for_keys($responseKeys),
            'responseKeys' => $responseKeys
        ];
    }

    $totalApiCount += count($endpoints);

    $allData[] = [
        'folder' => $folder,
        'title' => $title,
        'count' => count($endpoints),
        'endpoints' => $endpoints
    ];
}

$dateNow = date('Y-m-d H:i:s');

$html = '';
$html .= '<html><head><meta charset="utf-8">';
$html .= '<style>
body { font-family: DejaVu Sans, sans-serif; font-size: 11px; color: #222; }
h1 { font-size: 22px; margin-bottom: 4px; }
h2 { font-size: 18px; margin-top: 26px; border-bottom: 1px solid #ccc; padding-bottom: 4px; }
h3 { font-size: 14px; margin: 18px 0 6px 0; color: #0c4a6e; }
.meta { color: #444; margin-bottom: 12px; }
.section-box { border: 1px solid #ddd; padding: 8px 10px; margin-bottom: 10px; }
.small { font-size: 10px; color: #555; }
pre { background: #f5f5f5; border: 1px solid #ddd; padding: 8px; white-space: pre-wrap; word-break: break-word; font-size: 10px; }
table { width: 100%; border-collapse: collapse; margin: 8px 0; }
th, td { border: 1px solid #ddd; padding: 6px; text-align: left; vertical-align: top; }
th { background: #f0f0f0; }
.page-break { page-break-before: always; }
</style>';
$html .= '</head><body>';

$html .= '<h1>FoodZippy API Testing Document (Postman)</h1>';
$html .= '<div class="meta">Single consolidated document for QA testing of User, Vendor, and Delivery Boy APIs.</div>';
$html .= '<div class="meta"><b>Generated On:</b> ' . h($dateNow) . '</div>';
$html .= '<div class="meta"><b>Total APIs Listed:</b> ' . h((string)$totalApiCount) . '</div>';

$html .= '<h2>Base URLs</h2>';
$html .= '<ul>';
$html .= '<li>User APIs: ' . h($baseUrl . '/eapi/') . '</li>';
$html .= '<li>Vendor APIs: ' . h($baseUrl . '/sapi/') . '</li>';
$html .= '<li>Delivery Boy APIs: ' . h($baseUrl . '/rapi/') . '</li>';
$html .= '</ul>';

$html .= '<h2>Testing Notes</h2>';
$html .= '<ul>';
$html .= '<li>Set header Content-Type: application/json for JSON body APIs.</li>';
$html .= '<li>Many endpoints follow the common response format ResponseCode, Result, ResponseMsg.</li>';
$html .= '<li>Sample bodies and sample responses below are source-derived templates for QA execution.</li>';
$html .= '</ul>';

$html .= '<h2>API Summary</h2>';
$html .= '<table><thead><tr><th>Group</th><th>Folder</th><th>API Count</th></tr></thead><tbody>';
foreach ($allData as $group) {
    $html .= '<tr><td>' . h($group['title']) . '</td><td>/' . h($group['folder']) . '/</td><td>' . h((string)$group['count']) . '</td></tr>';
}
$html .= '</tbody></table>';

$firstGroup = true;
foreach ($allData as $group) {
    $html .= $firstGroup ? '' : '<div class="page-break"></div>';
    $firstGroup = false;

    $html .= '<h2>' . h($group['title']) . ' (' . h((string)$group['count']) . ')</h2>';

    foreach ($group['endpoints'] as $api) {
        $html .= '<div class="section-box">';
        $html .= '<h3>' . h($api['file']) . '</h3>';
        $html .= '<div><b>Method:</b> ' . h($api['method']) . '</div>';
        $html .= '<div><b>Full Endpoint:</b> ' . h($baseUrl . $api['endpoint']) . '</div>';

        if (!empty($api['requestFields'])) {
            $html .= '<div style="margin-top:6px;"><b>Request Fields</b></div>';
            $html .= '<table><thead><tr><th>Field</th><th>Required</th></tr></thead><tbody>';
            foreach ($api['requestFields'] as $f) {
                $html .= '<tr><td>' . h($f['name']) . '</td><td>' . ($f['required'] ? 'Yes' : 'No/Conditional') . '</td></tr>';
            }
            $html .= '</tbody></table>';
        } else {
            $html .= '<div style="margin-top:6px;"><b>Request Fields:</b> No explicit fields detected in source (or handled internally).</div>';
        }

        if ($api['method'] === 'GET' || $api['method'] === 'POST/GET') {
            if (!empty($api['queryFields'])) {
                $html .= '<div style="margin-top:6px;"><b>Query Parameters</b></div>';
                $html .= '<pre>' . h(json_encode(array_map(function ($x) { return sample_value_for_field($x['name']); }, $api['queryFields']), JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES)) . '</pre>';
            }
        }

        if ($api['method'] !== 'GET') {
            $html .= '<div style="margin-top:6px;"><b>Sample Request Body (' . h($api['requestType']) . ')</b></div>';
            $html .= '<pre>' . h($api['bodyExample']) . '</pre>';
        }

        $html .= '<div style="margin-top:6px;"><b>Sample Response</b></div>';
        $html .= '<pre>' . h($api['responseExample']) . '</pre>';

        if (!empty($api['responseKeys'])) {
            $html .= '<div class="small"><b>Detected Response Keys:</b> ' . h(implode(', ', array_slice($api['responseKeys'], 0, 20))) . '</div>';
        }

        $html .= '</div>';
    }
}

$html .= '</body></html>';

$options = new Options();
$options->set('isRemoteEnabled', true);
$options->set('isHtml5ParserEnabled', true);

$dompdf = new Dompdf($options);
$dompdf->loadHtml($html, 'UTF-8');
$dompdf->setPaper('A4', 'portrait');
$dompdf->render();

$outputPath = __DIR__ . '/FoodZippy_All_API_Postman_Testing_Guide.pdf';
file_put_contents($outputPath, $dompdf->output());

echo "PDF generated: " . $outputPath . PHP_EOL;
echo "Total APIs: " . $totalApiCount . PHP_EOL;
