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
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "uid is required"
    );
} else {
    $uid = strip_tags(mysqli_real_escape_string($mysqli, $uid));

    // Check if user exists
    $user_check = $mysqli->query("SELECT id, name, code FROM tbl_user WHERE id=" . $uid);
    if ($user_check->num_rows == 0) {
        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "User not found"
        );
    } else {
        $user = $user_check->fetch_assoc();
        $referral_code = $user['code'];

        // USER A: Calculate total cashback earned by this user as a referrer
        $user_a_query = $mysqli->query("
            SELECT
                COALESCE(SUM(r.cashback_amount), 0) as total_cashback
            FROM tbl_referral r
            WHERE r.referrer_uid = " . $uid . "
            AND r.cashback_status = 'credited'
        ");

        $user_a_data = $user_a_query->fetch_assoc();
        $user_a_cashback = intval($user_a_data['total_cashback']);

        // USER B: Calculate total cashback earned by this user as a referee (who applied someone's code)
        $user_b_query = $mysqli->query("
            SELECT
                COALESCE(SUM(r.cashback_amount), 0) as total_cashback
            FROM tbl_referral r
            WHERE r.referred_uid = " . $uid . "
            AND r.cashback_status = 'credited'
        ");

        $user_b_data = $user_b_query->fetch_assoc();
        $user_b_cashback = intval($user_b_data['total_cashback']);

        // Generate Play Store link with referral code
        $playstore_link = "https://play.google.com/store/apps/details?id=com.foodzippy&referralCode=" . $referral_code;

        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Cashback details retrieved successfully",
            "user_a" => array(
                "type" => "Referrer",
                "description" => "Cashback earned by inviting friends",
                "total_cashback" => $user_a_cashback,
                "currency" => "₹"
            ),
            "user_b" => array(
                "type" => "Referee",
                "description" => "Cashback earned by using referral code",
                "total_cashback" => $user_b_cashback,
                "currency" => "₹"
            ),
            "total_earned" => $user_a_cashback + $user_b_cashback,
            "referral_code" => $referral_code,
            "playstore_link" => $playstore_link,
            "referral_link" => "https://web.foodzippy.co/?ref=" . $referral_code
        );
    }
}

echo json_encode($returnArr);
?>
