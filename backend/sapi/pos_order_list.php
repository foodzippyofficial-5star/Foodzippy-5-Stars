<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

function posOrderListHasColumn($mysqli, $table, $column)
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
$limit = isset($data['limit']) ? intval($data['limit']) : 50; // Default 50 orders
$offset = isset($data['offset']) ? intval($data['offset']) : 0;

if($rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
}
else 
{
    // Verify restaurant exists
    $rest_check = $mysqli->query("SELECT id FROM rest_details WHERE id = ".$rest_id." AND status = 1");
    
    if($rest_check->num_rows == 0)
    {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid restaurant or restaurant is inactive!"
        );
    }
    else
    {
        $hasCreatedAt = posOrderListHasColumn($mysqli, "tbl_porder", "created_at");

        // Get total count
        $count_query = $mysqli->query("SELECT COUNT(*) as total FROM tbl_porder WHERE rest_id = ".$rest_id);
        $count_data = $count_query->fetch_assoc();
        $total_orders = $count_data['total'];
        
        // Get orders list
        $orders_query = $mysqli->query("SELECT * FROM tbl_porder WHERE rest_id = ".$rest_id." ORDER BY id DESC LIMIT ".$limit." OFFSET ".$offset);
        
        $orders_list = array();
        
        if($orders_query->num_rows > 0)
        {
            while($order = $orders_query->fetch_assoc())
            {
                // Get items count for this order
                $items_count_query = $mysqli->query("SELECT COUNT(*) as items_count FROM tbl_porder_item WHERE order_id = ".$order['id']);
                $items_data = $items_count_query->fetch_assoc();
                $items_count = $items_data['items_count'];
                
                $order_timestamp = $order['odate'];
                if($hasCreatedAt && isset($order['created_at']) && $order['created_at'] != '' && $order['created_at'] != '0000-00-00 00:00:00')
                {
                    $order_timestamp = $order['created_at'];
                }

                $timestamp_value = strtotime($order_timestamp);
                $order_date = $timestamp_value ? date("d-m-Y H:i:s", $timestamp_value) : $order_timestamp;
                
                $orders_list[] = array(
                    "order_id" => $order['id'],
                    "customer_name" => $order['name'],
                    "customer_mobile" => $order['mobile'],
                    "payment_type" => $order['payment_type'],
                    "sub_total" => isset($order['sub_total']) ? $order['sub_total'] : $order['total'],
                    "discount_type" => isset($order['discount_type']) && $order['discount_type'] != '' ? $order['discount_type'] : "flat",
                    "discount_value" => isset($order['discount_value']) ? $order['discount_value'] : (isset($order['discount_amount']) ? $order['discount_amount'] : "0"),
                    "discount_amount" => isset($order['discount_amount']) ? $order['discount_amount'] : "0",
                    "tax_type" => isset($order['tax_type']) && $order['tax_type'] != '' ? $order['tax_type'] : "flat",
                    "tax_value" => isset($order['tax_value']) ? $order['tax_value'] : (isset($order['tax_amount']) ? $order['tax_amount'] : "0"),
                    "tax_amount" => isset($order['tax_amount']) ? $order['tax_amount'] : "0",
                    "total" => $order['total'],
                    "order_date" => $order_date,
                    "items_count" => $items_count,
                    "deducted_price" => isset($order['discount_amount']) ? $order['discount_amount'] : "0"
                );
            }
        }
        
        // Get currency
        $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
        $currency = $setting['currency'];
        
        $returnArr = array(
            "OrderList" => $orders_list,
            "total_orders" => $total_orders,
            "returned_orders" => count($orders_list),
            "currency" => $currency,
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Orders list retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
