<?php
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = intval($jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? intval($data['rest_id']) : 0;
}
$title = isset($data['title']) ? trim((string)$data['title']) : '';
$description = isset($data['description']) ? trim((string)$data['description']) : '';
$offer_percentage = isset($data['offer_percentage']) ? floatval($data['offer_percentage']) : 0;
$status = isset($data['status']) ? intval($data['status']) : 1;
$start_date = isset($data['start_date']) ? trim((string)$data['start_date']) : '';
$end_date = isset($data['end_date']) ? trim((string)$data['end_date']) : '';
$offer_image_base64 = isset($data['offer_image']) ? (string)$data['offer_image'] : '';

if(!function_exists('ensureVendorOfferPercentageColumnApi')) {
    function ensureVendorOfferPercentageColumnApi($mysqli)
    {
        $check = $mysqli->query("SHOW COLUMNS FROM tbl_offers LIKE 'offer_percentage'");
        if(!$check || $check->num_rows == 0) {
            $mysqli->query("ALTER TABLE tbl_offers ADD COLUMN offer_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00 AFTER description");
        }
    }
}

if(!function_exists('hasActiveAdminRestaurantOfferConflictApi')) {
    function hasActiveAdminRestaurantOfferConflictApi($mysqli, $restaurant_id)
    {
        $restaurant_id = intval($restaurant_id);
        if($restaurant_id <= 0) {
            return false;
        }

        $q = $mysqli->query("SELECT id FROM tbl_offer_popup WHERE banner_type='restaurant' AND status=1 AND restaurant_id={$restaurant_id} LIMIT 1");
        return ($q && $q->num_rows > 0);
    }
}

if(!function_exists('hasActiveVendorOfferConflictApi')) {
    function hasActiveVendorOfferConflictApi($mysqli, $restaurant_id)
    {
        $restaurant_id = intval($restaurant_id);
        if($restaurant_id <= 0) {
            return false;
        }

        $q = $mysqli->query("SELECT id FROM tbl_offers WHERE rest_id={$restaurant_id} AND status=1 AND offer_percentage > 0 LIMIT 1");
        return ($q && $q->num_rows > 0);
    }
}

ensureVendorOfferPercentageColumnApi($mysqli);

if($rest_id <= 0 || $title === '' || $description === '' || $offer_percentage <= 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "rest_id, title, description, offer_percentage are required"
    ]);
    exit;
}

if($offer_percentage > 100) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "offer_percentage must be between 1 and 100"
    ]);
    exit;
}

if(!in_array($status, [0, 1], true)) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "status must be 0 or 1"
    ]);
    exit;
}

$rest_check = $mysqli->query("SELECT id, title FROM rest_details WHERE id={$rest_id} LIMIT 1");
if(!$rest_check || $rest_check->num_rows == 0) {
    echo json_encode([
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Invalid restaurant ID"
    ]);
    exit;
}

if($status === 1 && hasActiveAdminRestaurantOfferConflictApi($mysqli, $rest_id)) {
    echo json_encode([
        "ResponseCode" => "409",
        "Result" => "false",
        "ResponseMsg" => "Admin already added offer"
    ]);
    exit;
}

if($status === 1 && hasActiveVendorOfferConflictApi($mysqli, $rest_id)) {
    echo json_encode([
        "ResponseCode" => "409",
        "Result" => "false",
        "ResponseMsg" => "Vendor already added offer"
    ]);
    exit;
}

$image_path = '';
if($offer_image_base64 !== '') {
    if(preg_match('/^data:image\/(\w+);base64,/', $offer_image_base64, $type)) {
        $offer_image_base64 = substr($offer_image_base64, strpos($offer_image_base64, ',') + 1);
        $type = strtolower($type[1]);

        if(!in_array($type, ['jpg', 'jpeg', 'png', 'gif'], true)) {
            echo json_encode([
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid image format. Allowed: jpg, jpeg, png, gif"
            ]);
            exit;
        }

        $decoded = base64_decode($offer_image_base64);
        if($decoded === false) {
            echo json_encode([
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid base64 image"
            ]);
            exit;
        }

        $target_dir = __DIR__ . "/../images/offers/";
        if(!file_exists($target_dir) && !mkdir($target_dir, 0777, true)) {
            echo json_encode([
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Unable to create images/offers directory",
                "save_path" => $target_dir
            ]);
            exit;
        }

        if(!is_writable($target_dir)) {
            echo json_encode([
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "images/offers directory is not writable",
                "save_path" => $target_dir
            ]);
            exit;
        }

        $filename = $rest_id . '_' . time() . '_' . uniqid() . '.' . $type;
        $filepath = $target_dir . $filename;
        if(file_put_contents($filepath, $decoded) !== false) {
            $image_path = 'images/offers/' . $filename;
        } else {
            echo json_encode([
                "ResponseCode" => "500",
                "Result" => "false",
                "ResponseMsg" => "Failed to write image file to images/offers",
                "save_path" => $filepath
            ]);
            exit;
        }
    } else {
        echo json_encode([
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "offer_image must be base64 with data URI format"
        ]);
        exit;
    }
}

$start_date_sql = ($start_date !== '') ? $mysqli->real_escape_string($start_date) : null;
$end_date_sql = ($end_date !== '') ? $mysqli->real_escape_string($end_date) : null;
$title_sql = $mysqli->real_escape_string($title);
$desc_sql = $mysqli->real_escape_string($description);
$offer_sql = number_format($offer_percentage, 2, '.', '');

$columns = "rest_id, title, description, offer_percentage, status";
$values = "{$rest_id}, '{$title_sql}', '{$desc_sql}', {$offer_sql}, {$status}";

if($start_date_sql !== null) {
    $columns .= ", start_date";
    $values .= ", '{$start_date_sql}'";
}

if($end_date_sql !== null) {
    $columns .= ", end_date";
    $values .= ", '{$end_date_sql}'";
}

if($image_path !== '') {
    $img_sql = $mysqli->real_escape_string($image_path);
    $columns .= ", image";
    $values .= ", '{$img_sql}'";
}

$insert_sql = "INSERT INTO tbl_offers ({$columns}) VALUES ({$values})";
$insert = $mysqli->query($insert_sql);

if(!$insert) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Failed to add offer",
        "error" => $mysqli->error
    ]);
    exit;
}

$new_id = intval($mysqli->insert_id);

echo json_encode([
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "Offer added successfully",
    "offer_data" => [
        "id" => $new_id,
        "rest_id" => $rest_id,
        "title" => $title,
        "description" => $description,
        "offer_percentage" => floatval($offer_sql),
        "status" => $status,
        "status_text" => $status === 1 ? "Active" : "Inactive",
        "start_date" => $start_date,
        "end_date" => $end_date,
        "image" => $image_path
    ]
]);
?>