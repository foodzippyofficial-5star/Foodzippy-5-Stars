<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

header('Content-Type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Validation
if(empty($data['user_id']) || empty($data['rest_id'])) {
    echo json_encode(array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID and Restaurant ID are required!"
    ));
    exit;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $user_id = intval($jwt_claims['uid']);
} else {
    $user_id = intval($data['user_id']);
}
$rest_id = intval($data['rest_id']);

try {
    // Get user details + wallet balance
    $user_query = $mysqli->query("SELECT id, name, mobile, wallet FROM tbl_user WHERE id = " . $user_id . " LIMIT 1");
    if($user_query->num_rows == 0) {
        echo json_encode(array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "User not found!"
        ));
        exit;
    }
    $user = $user_query->fetch_assoc();

    // Get restaurant details
    $rest_query = $mysqli->query("SELECT * FROM rest_details WHERE id = " . $rest_id . " LIMIT 1");
    if($rest_query->num_rows == 0) {
        echo json_encode(array(
            "ResponseCode" => "404",
            "Result" => "false",
            "ResponseMsg" => "Restaurant not found!"
        ));
        exit;
    }
    $restaurant = $rest_query->fetch_assoc();

    // Get cashback percentage for this restaurant from config
    $cashback_percentage = 10; // default
    $config_query = $mysqli->query("SELECT cashback_percentage FROM tbl_cashback_config WHERE rest_id = " . $rest_id . " LIMIT 1");
    if($config_query && $config_query->num_rows > 0) {
        $cashback_percentage = floatval($config_query->fetch_assoc()['cashback_percentage']);
    } else {
        $default_query = $mysqli->query("SELECT cashback_percentage FROM tbl_cashback_config WHERE is_default = 1 LIMIT 1");
        if($default_query && $default_query->num_rows > 0) {
            $cashback_percentage = floatval($default_query->fetch_assoc()['cashback_percentage']);
        }
    }

    // Cashback types to track from wallet_report
    $cashback_types = array(
        'student'   => array('label' => 'Student Cashback',   'keyword' => 'Student Cashback'),
        'sbi'       => array('label' => 'SBI Cashback',       'keyword' => 'SBI Cashback'),
        'corporate' => array('label' => 'Corporate Cashback', 'keyword' => 'Corporate Cashback'),
        'referral'  => array('label' => 'Referral Cashback',  'keyword' => 'Referral Cashback'),
    );

    // Fetch all cashback credit transactions from wallet_report
    $wallet_query = $mysqli->query("
        SELECT message, amt, status, tdate
        FROM wallet_report
        WHERE uid = " . $user_id . "
        AND status = 'Credit'
        AND (
            message LIKE '%Cashback%'
            OR message LIKE '%cashback%'
        )
        ORDER BY id DESC
    ");

    $cashback_breakdown = array();
    $total_cashback_earned = 0;

    // Initialize breakdown
    foreach($cashback_types as $key => $type) {
        $cashback_breakdown[$key] = array(
            'type'   => $type['label'],
            'amount' => 0,
            'count'  => 0
        );
    }

    $cashback_transactions = array();

    while($row = $wallet_query->fetch_assoc()) {
        $amt = floatval($row['amt']);
        $msg = $row['message'];
        $total_cashback_earned += $amt;

        // Categorize
        foreach($cashback_types as $key => $type) {
            if(stripos($msg, $type['keyword']) !== false) {
                $cashback_breakdown[$key]['amount'] += $amt;
                $cashback_breakdown[$key]['count']++;
                break;
            }
        }

        $cashback_transactions[] = array(
            'message' => $msg,
            'amount'  => $amt,
            'date'    => date("jS F, h:i A", strtotime($row['tdate']))
        );
    }

    // Total cashback debited (cashback used in orders)
    $cashback_debit_query = $mysqli->query("
        SELECT SUM(amt) AS total_debit
        FROM wallet_report
        WHERE uid = " . $user_id . "
        AND status = 'Debit'
        AND (
            message LIKE '%Cashback%'
            OR message LIKE '%cashback%'
        )
    ");
    $cashback_debited = 0;
    if($cashback_debit_query && $cashback_debit_query->num_rows > 0) {
        $cashback_debited = floatval($cashback_debit_query->fetch_assoc()['total_debit'] ?? 0);
    }
    $current_cashback_balance = max(0, $total_cashback_earned - $cashback_debited);

    // Current wallet balance of user
    $wallet_balance = floatval($user['wallet']);

    // Build breakdown array (only types with amount > 0)
    $breakdown_list = array();
    foreach($cashback_breakdown as $item) {
        if($item['amount'] > 0) {
            $breakdown_list[] = $item;
        }
    }

    $returnArr = array(
        "ResponseCode" => "200",
        "Result"       => "true",
        "ResponseMsg"  => "Cashback information retrieved successfully!",
        "cashback_data" => array(
            "user_id"                   => $user_id,
            "user_name"                 => $user['name'],
            "user_mobile"               => $user['mobile'],
            "restaurant_id"             => $rest_id,
            "restaurant_name"           => $restaurant['title'],
            "cashback_percentage"       => $cashback_percentage,
            "total_cashback_earned"     => round($total_cashback_earned, 2),
            "current_cashback_balance"  => round($current_cashback_balance, 2),
            "wallet_balance"            => round($wallet_balance, 2),
            "eligible_for_redemption"   => $wallet_balance > 0,
            "redemption_message"        => $wallet_balance > 0
                ? "You have ₹" . round($wallet_balance, 2) . " wallet balance available to spend at " . $restaurant['title']
                : "No wallet balance available. Place orders to earn cashback!",
            "cashback_breakdown"        => $breakdown_list,
            "cashback_transactions"     => $cashback_transactions
        )
    );

} catch(Exception $e) {
    $returnArr = array(
        "ResponseCode" => "500",
        "Result"       => "false",
        "ResponseMsg"  => "Error: " . $e->getMessage()
    );
}

echo json_encode($returnArr);
?>
