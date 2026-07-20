<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

function posGetOrderHasColumn($mysqli, $table, $column)
{
    static $columnCache = array();
    $cacheKey = $table . '.' . $column;

    if(isset($columnCache[$cacheKey])) {
        return $columnCache[$cacheKey];
    }

    $tableEsc = $mysqli->real_escape_string($table);
    $columnEsc = $mysqli->real_escape_string($column);
    $check = $mysqli->query("SHOW COLUMNS FROM `".$tableEsc."` LIKE '".$columnEsc."'");
    $columnCache[$cacheKey] = ($check && $check->num_rows > 0);

    return $columnCache[$cacheKey];
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$order_id = isset($data['order_id']) ? $mysqli->real_escape_string($data['order_id']) : '';

if($rest_id == '' || $order_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID and Order ID are required!"
    );
}
else 
{
    $hasCreatedAt = posGetOrderHasColumn($mysqli, "tbl_porder", "created_at");

    // Get order details
    $order_query = $mysqli->query("SELECT * FROM tbl_porder WHERE id = ".$order_id." AND rest_id = ".$rest_id);
    
    if($order_query->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Order not found!"
        );
    }
    else
    {
        $order = $order_query->fetch_assoc();
        
        // Get order items
        $items_query = $mysqli->query("SELECT * FROM tbl_porder_item WHERE order_id = ".$order_id);
        
        $order_items = array();
        $items_count = 0;
        
        while($item = $items_query->fetch_assoc())
        {
            $items_count++;
            $order_items[] = array(
                "sr_no" => $items_count,
                "product_name" => $item['ptitle'],
                "addon" => $item['addon'],
                "price" => $item['pprice'],
                "quantity" => $item['quantity'],
                "is_veg" => $item['is_veg'],
                "item_total" => $item['product_total']
            );
        }
        
        // Get currency
        $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
        $currency = $setting['currency'];

        // Get restaurant details for receipt header
        $rest_q = $mysqli->query("SELECT title, full_address, mobile FROM rest_details WHERE id=".intval($rest_id)." LIMIT 1");
        $rest_info = ($rest_q && $rest_q->num_rows > 0) ? $rest_q->fetch_assoc() : [];
        
        $order_timestamp = $order['odate'];
        if($hasCreatedAt && isset($order['created_at']) && $order['created_at'] != '' && $order['created_at'] != '0000-00-00 00:00:00')
        {
            $order_timestamp = $order['created_at'];
        }

        $timestamp_value = strtotime($order_timestamp);
        $order_date = $timestamp_value ? date("d-m-Y h:i:s A", $timestamp_value) : $order_timestamp;
        
        $returnArr = array(
            "order_id" => $order['id'],
            "customer_name" => $order['name'],
            "customer_mobile" => $order['mobile'],
            "payment_type" => $order['payment_type'],
            "order_date" => $order_date,
            "order_date_raw" => $order_timestamp,
            "sub_total" => isset($order['sub_total']) ? $order['sub_total'] : $order['total'],
            "discount_type" => isset($order['discount_type']) && $order['discount_type'] != '' ? $order['discount_type'] : "flat",
            "discount_value" => isset($order['discount_value']) ? $order['discount_value'] : (isset($order['discount_amount']) ? $order['discount_amount'] : "0"),
            "discount_amount" => isset($order['discount_amount']) ? $order['discount_amount'] : "0",
            "tax_type" => isset($order['tax_type']) && $order['tax_type'] != '' ? $order['tax_type'] : "flat",
            "tax_value" => isset($order['tax_value']) ? $order['tax_value'] : (isset($order['tax_amount']) ? $order['tax_amount'] : "0"),
            "tax_amount" => isset($order['tax_amount']) ? $order['tax_amount'] : "0",
            "total" => $order['total'],
            "currency" => $currency,
            "rest_name" => $rest_info['title'] ?? '',
            "rest_address" => $rest_info['full_address'] ?? '',
            "rest_phone" => $rest_info['mobile'] ?? '',
            "items" => $order_items,
            "total_items" => count($order_items),
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Order details retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
