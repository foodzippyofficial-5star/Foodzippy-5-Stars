<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = $jwt_claims['uid'];
} else {
    $uid = isset($_GET['uid']) ? $_GET['uid'] : '';
}

if (empty($uid)) {
    $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "uid is required");
} else {
    $uid = strip_tags(mysqli_real_escape_string($mysqli, $uid));

    // Check if user exists
    $user_check = $mysqli->query("SELECT id FROM tbl_user WHERE id=" . $uid);
    if ($user_check->num_rows == 0) {
        $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "User not found");
    } else {
        // Get users referred BY this user (people who used their code)
        $referred_by_me = array();
        $query1 = $mysqli->query("
            SELECT
                r.id,
                r.referral_code,
                r.applied_date,
                r.cashback_status,
                r.cashback_amount,
                r.cashback_date,
                u.name as referred_user_name,
                u.mobile as referred_user_mobile
            FROM tbl_referral r
            JOIN tbl_user u ON r.referred_uid = u.id
            WHERE r.referrer_uid = " . $uid . "
            ORDER BY r.applied_date DESC
        ");

        if ($query1 && $query1->num_rows > 0) {
            while ($row = $query1->fetch_assoc()) {
                $referred_by_me[] = array(
                    "type" => "referred_by_me",
                    "user_name" => $row['referred_user_name'],
                    "user_mobile" => $row['referred_user_mobile'],
                    "referral_code_used" => $row['referral_code'],
                    "applied_date" => $row['applied_date'],
                    "status" => $row['cashback_status'],
                    "cashback_amount" => intval($row['cashback_amount']),
                    "cashback_date" => $row['cashback_date'],
                    "description" => $row['referred_user_name'] . " joined with your code, earned ₹" . intval($row['cashback_amount'])
                );
            }
        }

        // Get user who referred THIS user (if any)
        $referred_by_them = array();
        $current_user = $mysqli->query("SELECT refercode FROM tbl_user WHERE id=" . $uid)->fetch_assoc();

        if ($current_user['refercode'] != 0) {
            $query2 = $mysqli->query("
                SELECT
                    r.id,
                    r.applied_date,
                    r.cashback_status,
                    u.name as referrer_name,
                    u.mobile as referrer_mobile
                FROM tbl_referral r
                JOIN tbl_user u ON r.referrer_uid = u.id
                WHERE r.referred_uid = " . $uid . "
            ");

            if ($query2 && $query2->num_rows > 0) {
                while ($row = $query2->fetch_assoc()) {
                    $referred_by_them[] = array(
                        "type" => "referred_by_them",
                        "referrer_name" => $row['referrer_name'],
                        "referrer_mobile" => $row['referrer_mobile'],
                        "applied_date" => $row['applied_date'],
                        "status" => $row['cashback_status'],
                        "description" => "You were referred by " . $row['referrer_name']
                    );
                }
            }
        }

        // Combine both arrays
        $all_history = array_merge($referred_by_them, $referred_by_me);

        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Referral history retrieved successfully",
            "history" => $all_history,
            "total_referrals" => count($referred_by_me),
            "referred_by_count" => count($referred_by_them)
        );
    }
}

echo json_encode($returnArr);
?>
