<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') { http_response_code(200); exit; }

$query = $mysqli->query("
    SELECT
        mi.id          AS item_id,
        mi.title       AS item_name,
        mi.item_img    AS image,
        mi.price,
        rd.id          AS restaurant_id,
        rd.title       AS restaurant_name
    FROM menu_item mi
    INNER JOIN rest_details rd ON rd.id = mi.rid
    WHERE mi.is_important = 1
      AND mi.status = 1
      AND rd.status = 1
      AND rd.is_zippy_cafe = 1
    ORDER BY mi.id DESC
");

$items = [];
if ($query && $query->num_rows > 0) {
    while ($row = $query->fetch_assoc()) {
        $items[] = [
            'item_id'         => intval($row['item_id']),
            'item_name'       => $row['item_name'],
            'image'           => $row['image'],
            'price'           => $row['price'],
            'restaurant_id'   => intval($row['restaurant_id']),
            'restaurant_name' => $row['restaurant_name'],
        ];
    }

    echo json_encode([
        'ResponseCode'       => '200',
        'Result'             => 'true',
        'ResponseMsg'        => 'Important items fetched successfully!',
        'total_items'        => count($items),
        'ImportantItemsData' => $items,
    ]);
} else {
    echo json_encode([
        'ResponseCode'       => '200',
        'Result'             => 'true',
        'ResponseMsg'        => 'No important items found!',
        'total_items'        => 0,
        'ImportantItemsData' => [],
    ]);
}
