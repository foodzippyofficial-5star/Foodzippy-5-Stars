<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

$item_id = isset($_GET['item_id']) ? intval($_GET['item_id']) : 0;

if ($item_id <= 0) {
    echo json_encode([
        'ResponseCode' => '400',
        'Result'       => 'false',
        'ResponseMsg'  => 'item_id is required.',
    ]);
    exit;
}

$result = $mysqli->query("
    SELECT
        mi.id              AS item_id,
        mi.title           AS item_name,
        mi.item_img        AS image,
        mi.price,
        mi.preparation_time,
        mi.cdesc           AS description,
        mi.is_veg,
        mi.is_customize,
        mi.is_egg,
        mi.is_subscription,
        mi.is_important,
        mi.addon,
        mi.status          AS item_status,
        rc.id              AS category_id,
        rc.title           AS category_name,
        rd.id              AS restaurant_id,
        rd.title           AS restaurant_name,
        rd.rimg            AS restaurant_image,
        rd.landmark        AS restaurant_address,
        rd.rate            AS restaurant_rating,
        rd.dtime           AS delivery_time,
        rd.rstatus         AS restaurant_is_open,
        rd.is_zippy_cafe
    FROM menu_item mi
    LEFT JOIN rest_cat rc ON rc.id = mi.menuid
    LEFT JOIN rest_details rd ON rd.id = mi.rid
    WHERE mi.id = $item_id
    LIMIT 1
");

if (!$result || $result->num_rows === 0) {
    echo json_encode([
        'ResponseCode' => '404',
        'Result'       => 'false',
        'ResponseMsg'  => 'Item not found.',
    ]);
    exit;
}

$row = $result->fetch_assoc();

// Fetch addon categories if item has any
$addon_categories = [];
if (!empty($row['addon'])) {
    $addon_ids = implode(',', array_filter(array_map('intval', explode(',', $row['addon']))));
    if ($addon_ids !== '') {
        $addon_result = $mysqli->query("
            SELECT id, title FROM addon_cat
            WHERE id IN ($addon_ids) AND status = 1
            ORDER BY FIELD(id, $addon_ids)
        ");
        if ($addon_result && $addon_result->num_rows > 0) {
            while ($addon = $addon_result->fetch_assoc()) {
                $addon_categories[] = [
                    'addon_cat_id'   => intval($addon['id']),
                    'addon_cat_name' => $addon['title'],
                ];
            }
        }
    }
}

$item = [
    'item_id'           => intval($row['item_id']),
    'item_name'         => $row['item_name'],
    'image'             => $row['image'],
    'price'             => $row['price'],
    'preparation_time'  => intval($row['preparation_time'] ?? 0),
    'description'       => $row['description'] ?? '',
    'is_veg'            => intval($row['is_veg']),
    'is_customize'      => intval($row['is_customize']),
    'is_egg'            => intval($row['is_egg']),
    'is_subscription'   => intval($row['is_subscription']),
    'is_important'      => intval($row['is_important'] ?? 0),
    'item_status'       => intval($row['item_status']),
    'category'          => [
        'category_id'   => intval($row['category_id'] ?? 0),
        'category_name' => $row['category_name'] ?? '',
    ],
    'restaurant'        => [
        'restaurant_id'      => intval($row['restaurant_id'] ?? 0),
        'restaurant_name'    => $row['restaurant_name'] ?? '',
        'restaurant_image'   => $row['restaurant_image'] ?? '',
        'restaurant_address' => $row['restaurant_address'] ?? '',
        'restaurant_rating'  => $row['restaurant_rating'] ?? '',
        'delivery_time'      => $row['delivery_time'] ?? '',
        'restaurant_is_open' => intval($row['restaurant_is_open'] ?? 0),
        'is_zippy_cafe'      => intval($row['is_zippy_cafe'] ?? 0),
    ],
    'addon_categories'  => $addon_categories,
];

echo json_encode([
    'ResponseCode' => '200',
    'Result'       => 'true',
    'ResponseMsg'  => 'Item details fetched successfully!',
    'ItemData'     => $item,
]);
