<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';

// Optional filters
$status = isset($_GET['status']) ? $_GET['status'] : ''; // 'pending' or 'paid'
$limit = isset($_GET['limit']) ? intval($_GET['limit']) : 100;
$offset = isset($_GET['offset']) ? intval($_GET['offset']) : 0;

$where_clause = "WHERE 1=1";

// Filter by status if provided
if (!empty($status) && in_array($status, ['pending', 'paid'])) {
    $where_clause .= " AND r.cashback_status='" . mysqli_real_escape_string($mysqli, $status) . "'";
}

// Get total count
$count_result = $mysqli->query("SELECT COUNT(*) as total FROM tbl_referral r " . $where_clause);
$count_row = $count_result->fetch_assoc();
$total_referrals = intval($count_row['total']);

// Get paginated results
$query = $mysqli->query("
    SELECT
        r.id,
        r.referrer_uid,
        r.referred_uid,
        r.referral_code,
        r.cashback_status,
        r.applied_date,
        r.cashback_date,
        r.cashback_amount,
        u_referrer.name as referrer_name,
        u_referrer.mobile as referrer_mobile,
        u_referred.name as referred_name,
        u_referred.mobile as referred_mobile
    FROM tbl_referral r
    JOIN tbl_user u_referrer ON r.referrer_uid = u_referrer.id
    JOIN tbl_user u_referred ON r.referred_uid = u_referred.id
    " . $where_clause . "
    ORDER BY r.applied_date DESC
    LIMIT " . $limit . " OFFSET " . $offset
);

$referrals_data = array();

if ($query && $query->num_rows > 0) {
    while ($row = $query->fetch_assoc()) {
        $referrals_data[] = array(
            "id" => intval($row['id']),
            "referrer" => array(
                "uid" => intval($row['referrer_uid']),
                "name" => $row['referrer_name'],
                "mobile" => $row['referrer_mobile']
            ),
            "referred" => array(
                "uid" => intval($row['referred_uid']),
                "name" => $row['referred_name'],
                "mobile" => $row['referred_mobile']
            ),
            "referral_code" => $row['referral_code'],
            "applied_date" => $row['applied_date'],
            "status" => $row['cashback_status'],
            "cashback_amount" => intval($row['cashback_amount']),
            "cashback_date" => $row['cashback_date']
        );
    }
}

// Calculate statistics
$stats_result = $mysqli->query("
    SELECT
        COUNT(*) as total_referrals,
        SUM(CASE WHEN cashback_status='paid' THEN 1 ELSE 0 END) as paid_referrals,
        SUM(CASE WHEN cashback_status='pending' THEN 1 ELSE 0 END) as pending_referrals,
        SUM(CASE WHEN cashback_status='paid' THEN cashback_amount ELSE 0 END) as total_paid_amount
    FROM tbl_referral
");

$stats = $stats_result->fetch_assoc();

$returnArr = array(
    "ResponseCode" => "200",
    "Result" => "true",
    "ResponseMsg" => "All referral data retrieved successfully",
    "data" => $referrals_data,
    "statistics" => array(
        "total_referrals" => intval($stats['total_referrals']),
        "paid_referrals" => intval($stats['paid_referrals']),
        "pending_referrals" => intval($stats['pending_referrals']),
        "total_paid_amount" => intval($stats['total_paid_amount'])
    ),
    "pagination" => array(
        "limit" => $limit,
        "offset" => $offset,
        "total" => $total_referrals,
        "pages" => ceil($total_referrals / $limit)
    )
);

echo json_encode($returnArr);
?>
