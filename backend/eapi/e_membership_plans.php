<?php 
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

header('Content-Type: application/json');
header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
header('Pragma: no-cache');
header('Expires: 0');

try {
    // Get all active plans with benefits grouped by category
    $plans = $mysqli->query("
        SELECT * FROM membership_plans 
        WHERE status = 1 
        ORDER BY sort_order ASC, offer_price ASC
    ");
    
    if (!$plans) {
        throw new Exception("Query failed: " . $mysqli->error);
    }
    
    $result = [];
    
    while ($plan = $plans->fetch_assoc()) {
        // Get benefits grouped by category
        $benefits_by_category = [];
        $categories = ['Dine-in', 'Take-away', 'Food Delivery', 'Subscription', 'Drive-thru'];
        
        foreach($categories as $category) {
            $benefits_query = $mysqli->query("
                SELECT * FROM membership_benefits 
                WHERE plan_id = {$plan['id']} 
                AND category = '$category'
                ORDER BY sort_order ASC
            ");
            
            if($benefits_query && $benefits_query->num_rows > 0) {
                $category_benefits = [];
                while ($benefit = $benefits_query->fetch_assoc()) {
                    $category_benefits[] = [
                        'id' => (int)$benefit['id'],
                        'title' => $benefit['title'],
                        'description' => $benefit['description'],
                        'icon' => $benefit['icon']
                    ];
                }
                
                $benefits_by_category[] = [
                    'category' => $category,
                    'benefits' => $category_benefits
                ];
            }
        }
        
        $result[] = [
            'id' => (int)$plan['id'],
            'plan_name' => $plan['plan_name'],
            'plan_subtitle' => $plan['plan_subtitle'],
            'duration_months' => (int)$plan['duration_months'],
            'original_price' => (float)$plan['original_price'],
            'offer_price' => (float)$plan['offer_price'],
            'savings' => (float)$plan['savings'],
            'free_delivery' => (bool)$plan['free_delivery'],
            'min_order_amount' => (float)$plan['min_order_amount'],
            'discount_percentage' => $plan['discount_percentage'] ? (float)$plan['discount_percentage'] : null,
            'max_discount' => $plan['max_discount'] ? (float)$plan['max_discount'] : null,
            'no_surge_fee' => (bool)$plan['no_surge_fee'],
            'prebook_offer' => [
                'title' => $plan['prebook_offer_title'],
                'discount' => $plan['prebook_discount'] ? (float)$plan['prebook_discount'] : null,
                'image' => $plan['prebook_image']
            ],
            'has_coupon' => (bool)$plan['has_coupon'],
            'coupon_text' => $plan['coupon_text'],
            'color_start' => $plan['color_start'],
            'color_end' => $plan['color_end'],
            'icon' => $plan['icon'],
            'benefits_by_category' => $benefits_by_category
        ];
    }
    
    echo json_encode([
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Plans fetched successfully!",
        "total_plans" => count($result),
        "membership_plans" => $result
    ]);
    
} catch(Exception $e) {
    echo json_encode([
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Server error: " . $e->getMessage()
    ]);
}
?>
