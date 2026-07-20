<?php
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';
require dirname( dirname(__FILE__) ).'/include/wallet_audit_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

function posCheckoutHasColumn($mysqli, $table, $column)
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

function posCheckoutAmount($value, $default = 0)
{
    if($value === null || $value === '') {
        return round((float)$default, 2);
    }

    if(!is_numeric($value)) {
        return round((float)$default, 2);
    }

    return round((float)$value, 2);
}

function posCheckoutMethodType($value, $default = 'flat')
{
    $type = strtolower(trim((string)$value));
    if($type !== 'percentage' && $type !== 'flat') {
        return $default;
    }
    return $type;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$customer_id = isset($data['customer_id']) ? $mysqli->real_escape_string($data['customer_id']) : '';
$payment_type = isset($data['payment_type']) ? $mysqli->real_escape_string($data['payment_type']) : '';

if($rest_id == '' || $payment_type == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID and Payment Type are required!"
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
        // Get customer details if customer_id provided
        $customer_name = 'Walk-in Customer';
        $customer_mobile = '';
        $customer_wallet = 0;
        
        if($customer_id != '')
        {
            $customer_check = $mysqli->query("SELECT name, mobile, wallet FROM tbl_customer WHERE id = ".$customer_id." AND rest_id = ".$rest_id);
            if($customer_check->num_rows > 0)
            {
                $customer = $customer_check->fetch_assoc();
                $customer_name = $mysqli->real_escape_string($customer['name']);
                $customer_mobile = $customer['mobile'];
                $customer_wallet = floatval($customer['wallet']);
            }
        }
        
        // Check if cart has items
        $cart_query = $mysqli->query("SELECT * FROM tbl_pos_order WHERE rest_id = ".$rest_id);
        
        if($cart_query->num_rows == 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Cart is empty! Add items before checkout."
            );
        }
        else
        {
            // Calculate cart subtotal
            $total_query = $mysqli->query("SELECT SUM(price * quantity) as total_price FROM tbl_pos_order WHERE rest_id = ".$rest_id);
            $total_data = $total_query->fetch_assoc();

            $cart_subtotal = $total_data['total_price'] ? (float)$total_data['total_price'] : 0;
            $sub_total = posCheckoutAmount(isset($data['sub_total']) ? $data['sub_total'] : (isset($data['price']) ? $data['price'] : $cart_subtotal), $cart_subtotal);

            $discount_type = posCheckoutMethodType(isset($data['discount_type']) ? $data['discount_type'] : 'flat', 'flat');
            $tax_type = posCheckoutMethodType(isset($data['tax_type']) ? $data['tax_type'] : 'flat', 'flat');

            $discount_value = posCheckoutAmount(
                isset($data['discount_value']) ? $data['discount_value'] : (isset($data['discount_amount']) ? $data['discount_amount'] : (isset($data['discount']) ? $data['discount'] : 0)),
                0
            );
            $tax_value = posCheckoutAmount(
                isset($data['tax_value']) ? $data['tax_value'] : (isset($data['tax_amount']) ? $data['tax_amount'] : (isset($data['tax']) ? $data['tax'] : 0)),
                0
            );

            if($sub_total < 0) {
                $sub_total = 0;
            }

            if($discount_value < 0) {
                $discount_value = 0;
            }

            if($tax_value < 0) {
                $tax_value = 0;
            }

            if($discount_type == 'percentage' && $discount_value > 100) {
                $discount_value = 100;
            }

            if($tax_type == 'percentage' && $tax_value > 100) {
                $tax_value = 100;
            }

            if($discount_type == 'percentage') {
                $discount_amount = round(($sub_total * $discount_value) / 100, 2);
            } else {
                $discount_amount = $discount_value;
            }

            if($discount_amount > $sub_total) {
                $discount_amount = $sub_total;
            }

            $taxable_total = max(0, $sub_total - $discount_amount);
            if($tax_type == 'percentage') {
                $tax_amount = round(($taxable_total * $tax_value) / 100, 2);
            } else {
                $tax_amount = $tax_value;
            }

            $computed_total = round(($sub_total - $discount_amount) + $tax_amount, 2);
            if($computed_total < 0) {
                $computed_total = 0;
            }

            $total = posCheckoutAmount(isset($data['final_total']) ? $data['final_total'] : (isset($data['total']) ? $data['total'] : $computed_total), $computed_total);
            if($total < 0) {
                $total = 0;
            }
            
            // Validate wallet payment
            if($payment_type == 'Wallet')
            {
                if($customer_id == '')
                {
                    $returnArr = array(
                        "ResponseCode" => "401",
                        "Result" => "false",
                        "ResponseMsg" => "Please select a customer for wallet payment!"
                    );
                    echo json_encode($returnArr);
                    exit;
                }
                
                if($customer_wallet < $total)
                {
                    $returnArr = array(
                        "ResponseCode" => "401",
                        "Result" => "false",
                        "ResponseMsg" => "Insufficient wallet balance! Customer has ".$customer_wallet." but order total is ".$total
                    );
                    echo json_encode($returnArr);
                    exit;
                }
            }
            
            // Create order
            $timestamp = date("Y-m-d H:i:s");
            $table = "tbl_porder";
            $field_values = array("rest_id", "name", "mobile", "payment_type", "total", "odate");
            $data_values = array("$rest_id", "$customer_name", "$customer_mobile", "$payment_type", "$total", "$timestamp");

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "sub_total"))
            {
                $field_values[] = "sub_total";
                $data_values[] = "$sub_total";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "discount_amount"))
            {
                $field_values[] = "discount_amount";
                $data_values[] = "$discount_amount";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "tax_amount"))
            {
                $field_values[] = "tax_amount";
                $data_values[] = "$tax_amount";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "discount_type"))
            {
                $field_values[] = "discount_type";
                $data_values[] = "$discount_type";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "tax_type"))
            {
                $field_values[] = "tax_type";
                $data_values[] = "$tax_type";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "discount_value"))
            {
                $field_values[] = "discount_value";
                $data_values[] = "$discount_value";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "tax_value"))
            {
                $field_values[] = "tax_value";
                $data_values[] = "$tax_value";
            }

            if(posCheckoutHasColumn($mysqli, "tbl_porder", "created_at"))
            {
                $field_values[] = "created_at";
                $data_values[] = "$timestamp";
            }
            
            // Wrap order creation + items + cart clear + wallet debit in one
            // transaction — previously these were separate un-transacted
            // writes, so a mid-sequence failure (e.g. one item insert fails)
            // could leave an order with missing items, or an uncleared cart.
            $mysqli->begin_transaction();
            $checkout_failed = false;
            $failure_reason = '';

            $h = new Resteggy();
            $order_id = $h->restinsertdata_id($field_values, $data_values, $table);

            if(!$order_id)
            {
                $checkout_failed = true;
                $failure_reason = 'Failed to create order!';
            }
            else
            {
                // Move cart items to order items
                $cart_items = array();
                while($item = $cart_query->fetch_assoc())
                {
                    if($checkout_failed) {
                        break;
                    }

                    $ptitle = $mysqli->real_escape_string($item['ptitle']);
                    $menuid = $item['menuid'];
                    $product_id = $item['product_id'];
                    $price = $item['price'];
                    $addon = $mysqli->real_escape_string($item['addon']);
                    $is_veg = $item['is_veg'];
                    $quantity = $item['quantity'];
                    $product_total = $price * $quantity;

                    // Insert into order items
                    $item_table = "tbl_porder_item";
                    $item_field_values = array("order_id", "ptitle", "menuid", "product_id", "pprice", "addon", "is_veg", "quantity", "product_total");
                    $item_data_values = array("$order_id", "$ptitle", "$menuid", "$product_id", "$price", "$addon", "$is_veg", "$quantity", "$product_total");

                    if(posCheckoutHasColumn($mysqli, "tbl_porder_item", "created_at"))
                    {
                        $item_field_values[] = "created_at";
                        $item_data_values[] = "$timestamp";
                    }

                    $item_insert_ok = $h->restinsertdata_Api($item_field_values, $item_data_values, $item_table);
                    if(!$item_insert_ok) {
                        $checkout_failed = true;
                        $failure_reason = 'Failed to save an order item!';
                        break;
                    }

                    // Prepare cart item for response
                    $cart_items[] = array(
                        "title" => $item['ptitle'],
                        "price" => $price,
                        "quantity" => $quantity,
                        "addon" => $item['addon'],
                        "total" => $product_total
                    );
                }

                if(!$checkout_failed)
                {
                    // Clear cart
                    $clear_table = "tbl_pos_order";
                    $clear_where = "where rest_id = ".$rest_id;
                    if(!$h->RestDeleteData($clear_where, $clear_table)) {
                        $checkout_failed = true;
                        $failure_reason = 'Failed to clear cart!';
                    }
                }

                // Process wallet payment
                if(!$checkout_failed && $payment_type == 'Wallet' && $customer_id != '')
                {
                    // Deduct amount from customer wallet
                    $new_wallet_balance = $customer_wallet - $total;
                    $wallet_debit_ok = $mysqli->query("UPDATE tbl_customer SET wallet = ".$new_wallet_balance." WHERE id = ".$customer_id);
                    if(!$wallet_debit_ok) {
                        $checkout_failed = true;
                        $failure_reason = 'Failed to debit customer wallet!';
                    }
                }
            }

            if($checkout_failed)
            {
                $mysqli->rollback();
                $returnArr = array(
                    "ResponseCode" => "500",
                    "Result" => "false",
                    "ResponseMsg" => $failure_reason
                );
            }
            else
            {
                $mysqli->commit();

                // Record wallet transaction — queued (wallet debit already committed above)
                if($payment_type == 'Wallet' && $customer_id != '')
                {
                    $transaction_msg = "POS Order #".$order_id." payment";
                    $transaction_timestamp = date("Y-m-d H:i:s");
                    queueWalletAudit($mysqli, $customer_id, $transaction_msg, "debit", $total, $transaction_timestamp);
                }

                // Get currency
                $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
                $currency = $setting['currency'];

                $returnArr = array(
                    "order_id" => $order_id,
                    "customer_name" => $customer_name,
                    "customer_mobile" => $customer_mobile,
                    "payment_type" => $payment_type,
                    "sub_total" => number_format($sub_total, 2, '.', ''),
                    "discount_type" => $discount_type,
                    "discount_value" => number_format($discount_value, 2, '.', ''),
                    "discount_amount" => number_format($discount_amount, 2, '.', ''),
                    "tax_type" => $tax_type,
                    "tax_value" => number_format($tax_value, 2, '.', ''),
                    "tax_amount" => number_format($tax_amount, 2, '.', ''),
                    "total" => $total,
                    "currency" => $currency,
                    "order_date" => $timestamp,
                    "items" => $cart_items,
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Order placed successfully!"
                );
            }
        }
    }
}

echo json_encode($returnArr);
?>
