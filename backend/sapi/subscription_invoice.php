<?php
/**
 * Subscription Invoice API for Vendor App
 * GET http://localhost:8080/web.foodzippy.co/sapi/subscription_invoice.php?id=7&format=json
 * Returns: Invoice data in JSON format
 */

header('Content-Type: application/json');
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$response = [];
$data = json_decode(file_get_contents('php://input'), true);
if(!is_array($data)) {
    $data = [];
}

try {
    // Support both browser session and vendor app request parameter.
    $session_rest_id = 0;
    if(!empty($_SESSION['restaurantid'])) {
        $session_rest_id = intval($_SESSION['restaurantid']);
    } elseif(isset($_SESSION['ltype']) && $_SESSION['ltype'] == 'Restaurant' && isset($sdata['id'])) {
        $session_rest_id = intval($sdata['id']);
    }

    $jwt_claims = validateJwtOptional();
    if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
        $request_rest_id = intval($jwt_claims['rest_id']);
    } else {
        $request_rest_id = intval($_GET['rest_id'] ?? ($data['rest_id'] ?? 0));
    }
    $restaurant_id = $session_rest_id > 0 ? $session_rest_id : $request_rest_id;

    if($restaurant_id <= 0) {
        $response = [
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Unauthorized: Restaurant not logged in or rest_id missing"
        ];
        echo json_encode($response);
        exit;
    }

    $order_id = isset($_GET['id']) ? intval($_GET['id']) : 0;
    $format = isset($_GET['format']) ? $_GET['format'] : 'json';

    if($order_id <= 0) {
        $response = [
            "ResponseCode" => "400",
            "Result" => "false",
            "ResponseMsg" => "Invalid order ID"
        ];
        echo json_encode($response);
        exit;
    }

    // Fetch subscription order with authorization check
    $order_query = $mysqli->query("
        SELECT so.*, 
            u.name as customer_name, 
            u.mobile as customer_mobile,
            u.ccode as customer_ccode,
            tsp.title as plan_title,
            tsp.description as plan_description,
            tsp.days as plan_days,
            rd.title as rest_name,
            rd.mobile as rest_mobile,
            rd.full_address as rest_address,
            rd.email as rest_email
        FROM subscription_orders so
        LEFT JOIN tbl_user u ON so.user_id = u.id
        LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
        LEFT JOIN rest_details rd ON so.rest_id = rd.id
        WHERE so.id = $order_id AND so.rest_id = $restaurant_id
    ");

    if($order_query->num_rows == 0) {
        $response = [
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Order not found or access denied"
        ];
        echo json_encode($response);
        exit;
    }

    $order = $order_query->fetch_assoc();

    // Fetch meal schedule
    $meals_query = $mysqli->query("
        SELECT 
            meal_type,
            delivery_date,
            COUNT(*) as meal_count
        FROM subscription_products
        WHERE order_id = $order_id
        GROUP BY delivery_date, meal_type
        ORDER BY delivery_date ASC, FIELD(meal_type, 'breakfast', 'lunch', 'dinner')
    ");

    if(!$meals_query) {
        throw new Exception("Failed to fetch meal schedule: " . $mysqli->error);
    }

    $meals_data = [];
    $by_date = [];
    while($meal = $meals_query->fetch_assoc()) {
        $date = $meal['delivery_date'];
        if(!isset($by_date[$date])) {
            $by_date[$date] = [
                'date' => $date,
                'formatted_date' => date('d M Y (l)', strtotime($date)),
                'meals' => []
            ];
        }
        $by_date[$date]['meals'][$meal['meal_type']] = true;
        $meals_data[] = $meal;
    }

    // Get delivery boy info
    $rider_info = null;
    if($order['delivery_boy_id'] > 0) {
        $rider_q = $mysqli->query("SELECT id, title, mobile FROM tbl_rider WHERE id = " . intval($order['delivery_boy_id']));
        if($rider_q && $rider_q->num_rows > 0) {
            $rider = $rider_q->fetch_assoc();
            $rider_info = [
                'id' => $rider['id'],
                'name' => $rider['title'],
                'mobile' => $rider['mobile']
            ];
        }
    }

    $plan_days = max(1, intval($order['plan_days']));

    // Build invoice response
    $response = [
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Invoice data retrieved successfully",
        "invoice" => [
            "invoice_number" => str_pad($order['id'], 5, "0", STR_PAD_LEFT),
            "invoice_date" => date('d M Y', strtotime($order['created_at'])),
            "invoice_datetime" => date('d M Y h:i A', strtotime($order['created_at'])),
            "from" => [
                "name" => $order['rest_name'],
                "address" => $order['rest_address'],
                "phone" => $order['rest_mobile'],
                "email" => $order['rest_email']
            ],
            "to" => [
                "name" => $order['customer_name'],
                "address" => isset($order['delivery_address']) ? $order['delivery_address'] : 'N/A',
                "phone" => $order['customer_ccode'] . ' ' . $order['customer_mobile'],
                "city" => $order['delivery_city'] ?? 'N/A',
                "state" => $order['delivery_state'] ?? 'N/A',
                "pincode" => $order['delivery_pincode'] ?? 'N/A'
            ],
            "delivery_boy" => $rider_info,
            "plan_details" => [
                "plan_name" => $order['plan_title'],
                "plan_description" => $order['plan_description'],
                "duration_days" => intval($order['plan_days']),
                "start_date" => $order['start_date'],
                "start_date_formatted" => date('d M Y', strtotime($order['start_date'])),
                "end_date" => $order['end_date'],
                "end_date_formatted" => date('d M Y', strtotime($order['end_date'])),
                "status" => $order['status']
            ],
            "financial_summary" => [
                "total_amount" => number_format($order['amount'], 2),
                "per_day_price" => number_format($order['amount'] / $plan_days, 2),
                "currency" => "₹"
            ],
            "meal_schedule" => array_values($by_date),
            "invoice_summary" => [
                "total_days" => count($by_date),
                "total_meals" => count($meals_data),
                "payment_method" => ucfirst($order['method']),
                "transaction_id" => $order['txn_no'],
                "generated_at" => date('d M Y h:i A')
            ]
        ]
    ];

    // If format is HTML, also return HTML version ready to render
    if($format === 'html') {
        $response['html_template'] = 'subscription_invoice.php?id=' . $order_id;
    }

} catch(Exception $e) {
    $response = [
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Error: " . $e->getMessage()
    ];
}

echo json_encode($response, JSON_PRETTY_PRINT);
?>
