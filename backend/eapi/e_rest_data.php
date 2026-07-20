<?php 
require dirname( dirname(__FILE__) ).'/include/restconfig.php';

ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
error_reporting(E_ALL);
header('Content-type: text/json');

$data = json_decode(file_get_contents('php://input'), true);

$rid = $data['rid'];
$lats = $data['lats'];
$longs = $data['longs'];
$fid = $data['fid']; // Veg filter: 1 = veg only, 0 = all
$sid = isset($data['sid']) ? $data['sid'] : -1;  // Subscription filter: 1 = subscription only, 0 = non-subscription, -1 = all
$delivery_type = isset($data['delivery_type']) ? trim($data['delivery_type']) : ''; // ✅ food, flash, high-protein
$uid = $data['uid'];

if($rid == '') {
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went wrong try again !");
} else {
    
    // ✅ Check if restaurant supports requested delivery type
    $rest_check = $mysqli->query("SELECT delivery_types, title FROM rest_details WHERE id=".$rid."")->fetch_assoc();
    
    if(!$rest_check) {
        $returnArr = array(
            "ResponseCode"=>"404",
            "Result"=>"false",
            "ResponseMsg"=>"Restaurant not found!"
        );
        echo json_encode($returnArr);
        exit;
    }
    
    $supported_delivery_types = !empty($rest_check['delivery_types']) ? explode(',', $rest_check['delivery_types']) : [];
    $restaurant_name = $rest_check['title'];
    
    // ✅ Delivery type validation
    $delivery_type_supported = true;
    $show_restaurant = true;
    
    if(!empty($delivery_type)) {
        // Check if requested delivery type is supported
        if(!in_array($delivery_type, $supported_delivery_types)) {
            $delivery_type_supported = false;
            $show_restaurant = false;
            
            // ✅ Return error response - Restaurant doesn't support this delivery type
            $delivery_type_label = '';
            switch($delivery_type) {
                case 'food': $delivery_type_label = 'Food Delivery'; break;
                case 'flash': $delivery_type_label = 'Flash Delivery'; break;
                case 'high-protein': $delivery_type_label = 'High-Protein Meals'; break;
                default: $delivery_type_label = ucfirst($delivery_type); break;
            }
            
            $returnArr = array(
                "ResponseCode"=>"200",
                "Result"=>"false",
                "ResponseMsg"=>"'".$restaurant_name."' does not support '".$delivery_type_label."' delivery type.",
                "RestData"=>array(
                    "Coupon"=>array(),
                    "Product_Data"=>array(),
                    "restuarant_data"=>array(),
                    "Gallery_Data"=>array(),
                    "Review_Data"=>array()
                ),
                "filters_applied" => array(
                    "veg_filter" => $fid,
                    "subscription_filter" => $sid,
                    "delivery_type_filter" => $delivery_type,
                    "delivery_type_supported" => false,
                    "supported_delivery_types" => $supported_delivery_types,
                    "available_types_labels" => array_map(function($type) {
                        switch($type) {
                            case 'food': return array('type'=>'food', 'label'=>'Food Delivery', 'icon'=>'🍔');
                            case 'flash': return array('type'=>'flash', 'label'=>'Flash Delivery', 'icon'=>'⚡');
                            case 'high-protein': return array('type'=>'high-protein', 'label'=>'High-Protein', 'icon'=>'💪');
                            default: return array('type'=>$type, 'label'=>ucfirst($type), 'icon'=>'🍽️');
                        }
                    }, $supported_delivery_types)
                )
            );
            
            echo json_encode($returnArr);
            exit;
        }
    }

    // ✅ If we reach here, restaurant is valid and supports delivery type (or no filter applied)
    
    $v = array();
    $cp = array(); 
    $d = array();
    $pop = array();
    $sec = array();

    function distance($lat1, $lon1, $lat2, $lon2, $unit) {
        $theta = $lon1 - $lon2;
        $dist = sin(deg2rad($lat1)) * sin(deg2rad($lat2)) + cos(deg2rad($lat1)) * cos(deg2rad($lat2)) * cos(deg2rad($theta));
        $dist = acos($dist);
        $dist = rad2deg($dist);
        $miles = $dist * 60 * 1.1515;
        $unit = strtoupper($unit);

        if ($unit == "K") {
            return ($miles * 1.609344);
        } else if ($unit == "N") {
            return ($miles * 0.8684);
        } else {
            return $miles;
        }
    }

    function parseOfferPercentage($raw_offer)
    {
        $offer_percentage = floatval(preg_replace('/[^0-9.]/', '', (string)$raw_offer));
        if($offer_percentage < 0) {
            $offer_percentage = 0;
        }
        if($offer_percentage > 100) {
            $offer_percentage = 100;
        }
        return $offer_percentage;
    }

    $restaurant_offer_percentage = 0;
    $restaurant_offer_source = '';

    // Priority 1: Admin offer popup linked to restaurant.
    $rest_offer_q = $mysqli->query("SELECT offer_text FROM tbl_offer_popup WHERE status = 1 AND banner_type = 'restaurant' AND restaurant_id = ".intval($rid)." ORDER BY id DESC LIMIT 1");
    if($rest_offer_q && $rest_offer_q->num_rows > 0) {
        $rest_offer_row = $rest_offer_q->fetch_assoc();
        $restaurant_offer_percentage = parseOfferPercentage($rest_offer_row['offer_text']);
        if($restaurant_offer_percentage > 0) {
            $restaurant_offer_source = 'admin';
        }
    }

    // Priority 2: Vendor offer from tbl_offers, used only when admin offer is not active.
    if($restaurant_offer_percentage <= 0) {
        $has_vendor_offer_col = false;
        $vendor_col_q = $mysqli->query("SHOW COLUMNS FROM tbl_offers LIKE 'offer_percentage'");
        if($vendor_col_q && $vendor_col_q->num_rows > 0) {
            $has_vendor_offer_col = true;
        }

        if($has_vendor_offer_col) {
            $vendor_offer_q = $mysqli->query("SELECT offer_percentage FROM tbl_offers WHERE rest_id = ".intval($rid)." AND status = 1 AND offer_percentage > 0 ORDER BY id DESC LIMIT 1");
            if($vendor_offer_q && $vendor_offer_q->num_rows > 0) {
                $vendor_offer_row = $vendor_offer_q->fetch_assoc();
                $restaurant_offer_percentage = parseOfferPercentage($vendor_offer_row['offer_percentage']);
                if($restaurant_offer_percentage > 0) {
                    $restaurant_offer_source = 'vendor';
                }
            }
        }
    }

    // Coupon Section
    $timestamp = date("Y-m-d"); 
    $sel = $mysqli->query("select * from tbl_coupon where status=1 and restid REGEXP '[[:<:]]".$rid."[[:>:]]'");
    while($row = $sel->fetch_assoc()) {
        if($row['cdate'] < $timestamp) {
            $mysqli->query("update tbl_coupon set status=0 where id=".$row['id']." and restid REGEXP '[[:<:]]".$rid."[[:>:]]'");
        } else {
            $pol['id'] = $row['id'];
            $pol['c_img'] = $row['c_img'];
            $pol['cdate'] = $row['cdate'];
            $pol['c_desc'] = $row['c_desc'];
            $pol['subtitle'] = $row['subtitle'];
            $pol['c_value'] = $row['c_value'];
            $pol['coupon_code'] = $row['c_title'];
            $pol['coupon_title'] = $row['ctitle'];
            $pol['min_amt'] = $row['min_amt'];
            $v[] = $pol;
        }    
    }

    // Category and Items Section with Filters
    $cato = $mysqli->query("select * from rest_cat where status=1 and rid=".$rid."");
    while($row = $cato->fetch_assoc()) {
        // ✅ Build counter query with all filters
        $counter_sql = "select * from menu_item where status=1 and rid=".$rid." and menuid=".$row['id'];
        
        // Apply veg filter
        if($fid == 1) {
            $counter_sql .= " and is_veg=1";
        }
        
        // Apply subscription filter
        if($sid == 1) {
            $counter_sql .= " and is_subscription=1";
        } elseif($sid == 0) {
            $counter_sql .= " and is_subscription=0";
        }
        
        $ckcounter = $mysqli->query($counter_sql)->num_rows;

        if($ckcounter != 0) {
            $cat['id'] = $row['id'];
            $cat['title'] = $row['title'];
            
            // ✅ Build items query with all filters
            $item_sql = "select * from menu_item where status=1 and rid=".$rid." and menuid=".$cat['id'];
            
            // Apply veg filter
            if($fid == 1) {
                $item_sql .= " and is_veg=1";
            }
            
            // Apply subscription filter
            if($sid == 1) {
                $item_sql .= " and is_subscription=1";
            } elseif($sid == 0) {
                $item_sql .= " and is_subscription=0";
            }
            
            $mitem = $mysqli->query($item_sql);
            
            $product = array();
            $polk = array();
            while($rol = $mitem->fetch_assoc()) {
                $item_base_price = floatval($rol['price']);
                $item_offer_percentage = $restaurant_offer_percentage;
                $item_discount_amount = ($item_base_price * $item_offer_percentage) / 100;
                $item_final_price = $item_base_price - $item_discount_amount;
                if($item_final_price < 0) {
                    $item_final_price = 0;
                }

                $product['id'] = $rol['id'];
                $product['title'] = $rol['title'];
                $product['item_img'] = $rol['item_img'];
                $product['price'] = $rol['price'];
                $product['original_price'] = number_format((float)$item_base_price, 2, '.', '');
                $product['offer_percentage'] = $item_offer_percentage;
                $product['offer_percentage_text'] = ($item_offer_percentage > 0 ? rtrim(rtrim(number_format($item_offer_percentage, 2, '.', ''), '0'), '.').'%' : '');
                $product['discount_amount'] = number_format((float)$item_discount_amount, 2, '.', '');
                $product['final_price'] = number_format((float)$item_final_price, 2, '.', '');
                $product['has_offer'] = $item_offer_percentage > 0 ? 1 : 0;
                $product['is_subscription'] = $rol['is_subscription'];
                
                $product['is_veg'] = $rol['is_veg'];
                
                $product['is_customize'] = $rol['is_customize'];
                $product['cdesc'] = $rol['cdesc'];
                
                $cpol = array();
                $kol = array();
                
                if($rol['addon'] != '') {
                    $ip = 0; 
                    $madd = $mysqli->query("select * from addon_cat where status=1 and rid=".$rid." and id IN(".$rol['addon'].") ORDER BY FIELD(id,".$rol['addon'].")");
                    while($add = $madd->fetch_assoc()) {
                        $cpol['id'] = $add['id'];
                        $cpol['title'] = $add['title'];
                        $cpol['addon_is_radio'] = $add['atype'];
                        $cpol['addon_is_quantity'] = $add['mtype'];
                        $cpol['addon_limit'] = $add['limits'];
                        $cpol['addon_is_required'] = $add['reqs'];
                        
                        if($add['mtype'] == 2) {
                            $ip = $ip + 1;  
                        }
                        
                        $madditem = $mysqli->query("select * from addon_item where status=1 and rid=".$rid." and addid=".$cpol['id']."");
                        $padd = array();
                        $paddp = array();
                        
                        while($rop = $madditem->fetch_assoc()) {
                            $padd['id'] = $rop['id'];
                            $padd['title'] = $rop['title'];
                            $padd['price'] = $rop['price'];
                            
                            $cpols = array();
                            $kols = array();
                            $subadd = $mysqli->query("select * from addcat_cat where status=1 and rid=".$rid." and addid=".$rop['id']."");
                            
                            while($rows = $subadd->fetch_assoc()) {
                                $cpols['id'] = $rows['id'];
                                $cpols['title'] = $rows['title'];
                                $cpols['addon_is_radio'] = $rows['atype'];
                                $cpols['addon_limit'] = $rows['limits'];
                                $cpols['addon_is_required'] = $rows['reqs'];
                                
                                $check_item = $mysqli->query("select * from addon_item where status=1 and is_customize=1 and id=".$rop['id']."")->num_rows;
                                
                                if($check_item != 0) {
                                    $madditems = $mysqli->query("select * from addoncat_item where status=1 and rid=".$rid." and addid=".$rows['id']."");
                                    $padds = array();
                                    $paddps = array();
                                    
                                    while($rops = $madditems->fetch_assoc()) {
                                        $padds['id'] = $rops['id'];
                                        $padds['title'] = $rops['title'];
                                        $padds['price'] = $rops['price'];
                                        $paddps[] = $padds;
                                    }
                                    $cpols['subon_item_data'] = $paddps;
                                    $kols[] = $cpols;
                                } else {
                                    $cpols['subon_item_data'] = [];
                                }
                            }
                            
                            $padd['subaddondata'] = $kols;
                            $paddp[] = $padd;
                        }
                        
                        $cpol['addon_item_data'] = $paddp;
                        $kol[] = $cpol;
                    }
                    $product['required_step'] = $ip;
                }
                $product['addondata'] = $kol;
                
                $polk[] = $product;
            }
            
            $cat['Menuitem_Data'] = $polk;
            $cp[] = $cat;
        }
    }

    // Restaurant Details
    $query = $mysqli->query("select * from rest_details where id=".$rid."");
    $pop = array();
    while($lol = $query->fetch_assoc()) {
        $pol['rest_id'] = $lol['id'];
        $pol['rest_title'] = $lol['title'];
        
        if($lol['rstatus'] == 1) {
            $pol['rest_img'] = $lol['rimg'];
        } else {
            $pol['rest_img'] = $lol['close_img'];
        }
        
        $pol['rest_logo'] = $lol['rlogo'];
        
        $checkrate = $mysqli->query("SELECT * FROM tbl_order where rest_id=".$lol['id']." and o_status='Completed' and rest_store !=0")->num_rows;
        
        if($checkrate !=0) {
            $rdata_rest = $mysqli->query("SELECT sum(rest_store)/count(*) as rate_rest FROM tbl_order where rest_id=".$lol['id']." and o_status='Completed' and rest_store !=0")->fetch_assoc();
            $pol['rest_rating'] = number_format((float)$rdata_rest['rate_rest'], 2, '.', '');
        } else {
            $pol['rest_rating'] = $lol['rate'];
        }
        
        $pol['rest_deliverytime'] = $lol['dtime'];
        $pol['rest_costfortwo'] = $lol['atwo'];
        $pol['rest_is_veg'] = $lol['is_pure'];
        $pol['rest_full_address'] = $lol['full_address'];
        $pol['rest_landmark'] = $lol['landmark'];
        $pol['rest_mobile'] = $lol['mobile'];
        $pol['rest_lats'] = $lol['lats'];
        $pol['rest_longs'] = $lol['longs'];
        $pol['rest_charge'] = $lol['store_charge'];
        $pol['restaurant_offer_percentage'] = $restaurant_offer_percentage;
        $pol['restaurant_offer_source'] = $restaurant_offer_source;
        $pol['rest_licence'] = $lol['lcode'];
        $pol['rest_dcharge'] = $lol['dcharge'];
        $pol['rest_morder'] = $lol['morder'];
        $pol['rest_is_open'] = $lol['rstatus'];
        $pol['is_preorder'] = intval($lol['is_preorder'] ?? 0);
        $pol['open_time'] = $lol['open_time'] ?? '';
        $pol['close_time'] = $lol['close_time'] ?? '';
        $pol['rest_sdesc'] = $lol['sdesc'];
        $pol['rest_distance'] = number_format((float)distance($lol['lats'], $lol['longs'], $lats, $longs, "K"), 2, '.', '').' Kms';
        $pol['IS_FAVOURITE'] = $mysqli->query("select * from tbl_fav where uid=".$uid." and rest_id=".$lol['id']."")->num_rows;
        
        // ✅ NEW: Supported delivery types from rest_details table
        $pol['delivery_types'] = $supported_delivery_types;
        $pol['delivery_types_labels'] = array();
        
        foreach($supported_delivery_types as $dtype) {
            $label = '';
            $icon = '';
            switch($dtype) {
                case 'food':
                    $label = 'Food Delivery';
                    $icon = '🍔';
                    break;
                case 'flash':
                    $label = 'Flash Delivery';
                    $icon = '⚡';
                    break;
                case 'high-protein':
                    $label = 'High-Protein';
                    $icon = '💪';
                    break;
            }
            $pol['delivery_types_labels'][] = array(
                'type' => $dtype,
                'label' => $label,
                'icon' => $icon
            );
        }
        
        $pop[] = $pol;
    }

    // Gallery
    $vps = array();
    $banner = $mysqli->query("select * from tbl_gallery where gallery_status=1 and sid=".$rid."");
    while($row = $banner->fetch_assoc()) {
        $vps[] = $row['gallery_img'];
    }

    // Reviews
    $review = array();
    $order = $mysqli->query("select * from tbl_order where rider_rate != 0 and rest_id=".$rid."");
    while($row = $order->fetch_assoc()) {
        $udata = $mysqli->query("select * from tbl_user where id=".$row['uid']."")->fetch_assoc();
        $dop = array();
        $dop['rest_review'] = $row['rest_store'];
        $dop['review_title'] = $row['rest_title'];
        $dop['order_complete_date'] = date("F d, h:i A", strtotime($row['delivertime']));
        $dop['name'] = strtoupper(strtolower($udata['name']));
        
        $item = array();
        $itemlist = $mysqli->query("select * from tbl_order_product where oid=".$row['id']."");
        while($ilist = $itemlist->fetch_assoc()) {
            $item[] = $ilist['ptitle'].' x '.$ilist['pquantity'];
        }
        $dop['order_items'] = implode(',',$item);
        $review[] = $dop;
    }

    $kp = array(
        'Coupon'=>$v,
        'Product_Data'=>$cp,
        "restuarant_data"=>$pop,
        "Gallery_Data"=>$vps,
        "Review_Data"=>$review
    );
    
    $returnArr = array(
        "ResponseCode"=>"200",
        "Result"=>"true",
        "ResponseMsg"=>"Restaurant Data Get Successfully!",
        "RestData"=>$kp,
        "filters_applied" => array(
            "veg_filter" => $fid,
            "subscription_filter" => $sid,
            "delivery_type_filter" => $delivery_type,
            "delivery_type_supported" => $delivery_type_supported,
            "supported_delivery_types" => $supported_delivery_types
        )
    );
}

echo json_encode($returnArr);
?>
