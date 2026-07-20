<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

function posGetCartAmount($value)
{
    if($value === null || $value === '' || !is_numeric($value)) {
        return 0;
    }
    return round((float)$value, 2);
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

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
        // Get cart items
        $cart_query = $mysqli->query("SELECT * FROM tbl_pos_order WHERE rest_id = ".$rest_id." ORDER BY id ASC");
        
        $cart_items = array();
        $subtotal = 0;
        
        if($cart_query->num_rows > 0)
        {
            while($item = $cart_query->fetch_assoc())
            {
                $unit_price = posGetCartAmount($item['price']);

                // Recalculate item unit price from base product + selected addon prices.
                // This keeps old cart rows (created before addon pricing fix) in sync.
                $product_id = intval($item['product_id']);
                if($product_id > 0)
                {
                    $menu_item_q = $mysqli->query("SELECT price, addon FROM menu_item WHERE id = ".$product_id." LIMIT 1");
                    if($menu_item_q && $menu_item_q->num_rows > 0)
                    {
                        $menu_item = $menu_item_q->fetch_assoc();
                        $base_price = posGetCartAmount($menu_item['price']);
                        $computed_price = $base_price;

                        $addon_names = array();
                        $addon_text = trim((string)($item['addon'] ?? ''));
                        if($addon_text !== '')
                        {
                            $addon_parts = explode(',', $addon_text);
                            foreach($addon_parts as $addon_part)
                            {
                                $name = trim($addon_part);
                                if($name !== '') {
                                    $addon_names[] = $name;
                                }
                            }
                        }

                        $allowed_addon_cat_ids = array_filter(array_map('intval', explode(',', (string)($menu_item['addon'] ?? ''))));
                        if(!empty($addon_names) && !empty($allowed_addon_cat_ids))
                        {
                            $addon_name_sql = array();
                            foreach($addon_names as $addon_name)
                            {
                                $addon_name_sql[] = "'".$mysqli->real_escape_string($addon_name)."'";
                            }

                            if(!empty($addon_name_sql))
                            {
                                $allowed_cat_sql = implode(',', $allowed_addon_cat_ids);
                                $addon_names_in_sql = implode(',', $addon_name_sql);

                                $addon_price_q = $mysqli->query(
                                    "SELECT SUM(ai.price) as addon_total
                                     FROM addon_item ai
                                     INNER JOIN addon_cat ac ON ac.id = ai.addid
                                     WHERE ai.title IN (".$addon_names_in_sql.")
                                       AND ai.status = 1
                                       AND ac.status = 1
                                       AND ai.addid IN (".$allowed_cat_sql.")"
                                );

                                if($addon_price_q && $addon_price_q->num_rows > 0)
                                {
                                    $addon_sum_row = $addon_price_q->fetch_assoc();
                                    $addon_total = posGetCartAmount($addon_sum_row['addon_total']);
                                    $computed_price = round($base_price + $addon_total, 2);
                                }
                            }
                        }

                        $unit_price = $computed_price;

                        if(abs($unit_price - posGetCartAmount($item['price'])) > 0.001)
                        {
                            $unit_price_db = number_format($unit_price, 2, '.', '');
                            $mysqli->query("UPDATE tbl_pos_order SET price = '".$unit_price_db."' WHERE id = ".intval($item['id'])." LIMIT 1");
                        }
                    }
                }

                $item_total = $unit_price * $item['quantity'];
                $subtotal += $item_total;
                
                $cart_item = array(
                    "cart_id" => $item['id'],
                    "product_id" => $item['product_id'],
                    "menuid" => $item['menuid'],
                    "title" => $item['ptitle'],
                    "price" => number_format($unit_price, 2, '.', ''),
                    "quantity" => $item['quantity'],
                    "addon" => $item['addon'],
                    "is_veg" => $item['is_veg'],
                    "item_total" => round($item_total, 2)
                );
                
                $cart_items[] = $cart_item;
            }
        }
        
        // Get currency from settings
        $setting = $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc();
        $currency = $setting['currency'];
        
        $returnArr = array(
            "CartItems" => $cart_items,
            "total_items" => count($cart_items),
            "subtotal" => round($subtotal, 2),
            "currency" => $currency,
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Cart retrieved successfully!"
        );
    }
}

echo json_encode($returnArr);
?>
