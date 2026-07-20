<?php
/**
 * Subscription Banner API
 * Fetches active subscription banners for a specific page
 * 
 * Request: POST
 * {
 *   "page_type": "page1"  (optional, default: page1)
 * }
 * 
 * Response:
 * {
 *   "ResponseCode": "200",
 *   "Result": "true",
 *   "ResponseMsg": "Banners fetched successfully!",
 *   "page_type": "page1",
 *   "banners": [
 *     {
 *       "id": "1",
 *       "title": "Weekend Special",
 *       "subtitle": "Get 20% off on subscriptions",
 *       "banner_img": "https://yourdomain.com/images/banner/sample.jpg",
 *       "banner_type": "Restaurant",
 *       "type_id": "5",
 *       "restaurant_name": "Pizza House",
 *       "external_link": null,
 *       "bg_color": "#FF6B6B",
 *       "page_type": "page1"
 *     }
 *   ]
 * }
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-type: application/json');
ini_set('display_errors', 0);

$input = json_decode(file_get_contents('php://input'), true);
$page_type = isset($input['page_type']) && !empty($input['page_type']) ? mysqli_real_escape_string($mysqli, $input['page_type']) : 'page1';

// Fetch active subscription banners for the specified page
$query = "SELECT * FROM tbl_subscription_banner WHERE status = 1 AND page_type = '" . $page_type . "' ORDER BY id DESC";
$stmt = $mysqli->query($query);

if (!$stmt) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database error: " . $mysqli->error
    ]);
    exit;
}

$banners = [];

while ($row = $stmt->fetch_assoc()) {
    $banner = [
        "id" => $row['id'],
        "title" => $row['title'],
        "subtitle" => $row['subtitle'],
        "banner_img" => $set['weburl'] . $row['banner_img'],
        "banner_type" => $row['banner_type'],
        "type_id" => $row['type_id'],
        "external_link" => $row['external_link'],
        "bg_color" => $row['bg_color'],
        "page_type" => $row['page_type']
    ];
    
    // If banner type is Restaurant, fetch restaurant name
    if ($row['banner_type'] == 'Restaurant' && $row['type_id'] != 0) {
        $rest_query = $mysqli->query("SELECT title FROM rest_details WHERE id = " . $row['type_id']);
        if ($rest_query && $rest_query->num_rows > 0) {
            $rest_data = $rest_query->fetch_assoc();
            $banner['restaurant_name'] = $rest_data['title'];
        } else {
            $banner['restaurant_name'] = null;
        }
    } else {
        $banner['restaurant_name'] = null;
    }
    
    $banners[] = $banner;
}

if (count($banners) > 0) {
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Banners fetched successfully!",
        "page_type" => $page_type,
        "banners" => $banners
    ]);
} else {
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "No banners found for this page",
        "page_type" => $page_type,
        "banners" => []
    ]);
}

$mysqli->close();
?>
