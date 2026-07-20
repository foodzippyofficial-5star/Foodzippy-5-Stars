<?php 
require 'db.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname( dirname(__FILE__) ).'/include/Resteggy.php';

header('Content-type: application/json');

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}
$product_id = isset($data['product_id']) ? $mysqli->real_escape_string($data['product_id']) : '';
$menuid = isset($data['menuid']) ? $mysqli->real_escape_string($data['menuid']) : '';
$quantity = isset($data['quantity']) ? intval($data['quantity']) : 1;
$addon = isset($data['addon']) ? trim((string)$data['addon']) : '';

$addon_item_ids = array();
if(isset($data['addon_item_ids']))
{
    if(is_array($data['addon_item_ids']))
    {
        foreach($data['addon_item_ids'] as $addon_id)
        {
            $addon_id = intval($addon_id);
            if($addon_id > 0) {
                $addon_item_ids[] = $addon_id;
            }
        }
    }
    else if(is_string($data['addon_item_ids']) && trim($data['addon_item_ids']) !== '')
    {
        $temp_ids = explode(',', $data['addon_item_ids']);
        foreach($temp_ids as $addon_id)
        {
            $addon_id = intval(trim($addon_id));
            if($addon_id > 0) {
                $addon_item_ids[] = $addon_id;
            }
        }
    }
}

$addon_item_ids = array_values(array_unique($addon_item_ids));

if($rest_id == '' || $product_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID and Product ID are required!"
    );
}
else 
{
    // Verify restaurant exists and is active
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
        // Get product details
        $product_check = $mysqli->query("SELECT id, title, price, is_veg, addon FROM menu_item WHERE id = ".$product_id." AND status = 1");
        
        if($product_check->num_rows == 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid product or product is inactive!"
            );
        }
        else
        {
            $product = $product_check->fetch_assoc();
            $ptitle = $mysqli->real_escape_string($product['title']);
            $base_price = (float)$product['price'];
            $price = number_format($base_price, 2, '.', '');
            $is_veg = $product['is_veg'];

            // Calculate addon price from selected addon IDs (server-side source of truth)
            if(!empty($addon_item_ids) && !empty($product['addon']))
            {
                $allowed_addon_cat_ids = array_filter(array_map('intval', explode(',', $product['addon'])));

                if(!empty($allowed_addon_cat_ids))
                {
                    $addon_ids_sql = implode(',', $addon_item_ids);
                    $allowed_cat_sql = implode(',', $allowed_addon_cat_ids);

                    $addon_query = $mysqli->query(
                        "SELECT ai.id, ai.title, ai.price
                         FROM addon_item ai
                         INNER JOIN addon_cat ac ON ac.id = ai.addid
                         WHERE ai.id IN (".$addon_ids_sql.")
                           AND ai.status = 1
                           AND ac.status = 1
                           AND ai.addid IN (".$allowed_cat_sql.")
                         ORDER BY ai.id ASC"
                    );

                    $addon_total = 0;
                    $addon_titles = array();

                    if($addon_query && $addon_query->num_rows > 0)
                    {
                        while($addon_row = $addon_query->fetch_assoc())
                        {
                            $addon_total += (float)$addon_row['price'];
                            $addon_titles[] = $addon_row['title'];
                        }

                        if(!empty($addon_titles)) {
                            $addon = implode(', ', $addon_titles);
                        }
                    }

                    $price = number_format($base_price + $addon_total, 2, '.', '');
                }
            }

            $addon = $mysqli->real_escape_string($addon);
            
            // Check if item already exists in cart with same addon
            $existing_check = $mysqli->query("SELECT id, quantity FROM tbl_pos_order 
                WHERE rest_id = ".$rest_id." 
                AND product_id = ".$product_id." 
                AND addon = '".$addon."'");
            
            if($existing_check->num_rows > 0)
            {
                // Update quantity of existing item
                $existing = $existing_check->fetch_assoc();
                $new_quantity = $existing['quantity'] + $quantity;
                
                $table = "tbl_pos_order";
                $field = array('quantity' => $new_quantity, 'price' => $price);
                $where = "where id = ".$existing['id'];
                $h = new Resteggy();
                $h->RestupdateData_Api($field, $table, $where);
                
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Item quantity updated in cart!",
                    "cart_item_id" => $existing['id'],
                    "unit_price" => $price
                );
            }
            else
            {
                // Add new item to cart
                $table = "tbl_pos_order";
                $field_values = array("rest_id", "product_id", "menuid", "ptitle", "price", "quantity", "addon", "is_veg");
                $data_values = array("$rest_id", "$product_id", "$menuid", "$ptitle", "$price", "$quantity", "$addon", "$is_veg");
                
                $h = new Resteggy();
                $cart_id = $h->restinsertdata_id($field_values, $data_values, $table);
                
                if($cart_id)
                {
                    $returnArr = array(
                        "ResponseCode" => "200",
                        "Result" => "true",
                        "ResponseMsg" => "Item added to cart successfully!",
                        "cart_item_id" => $cart_id,
                        "unit_price" => $price
                    );
                }
                else
                {
                    $returnArr = array(
                        "ResponseCode" => "401",
                        "Result" => "false",
                        "ResponseMsg" => "Failed to add item to cart!"
                    );
                }
            }
        }
    }
}

echo json_encode($returnArr);
?>
