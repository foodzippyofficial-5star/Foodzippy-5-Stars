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
        $current_user_name = $user['name'];
        $referral_code = $user['code'];

        // USER A: Current user - Calculate total cashback earned as a referrer
        $user_a_query = $mysqli->query("
            SELECT
                COALESCE(SUM(r.cashback_amount), 0) as total_cashback
            FROM tbl_referral r
            WHERE r.referrer_uid = " . $uid . "
            AND r.cashback_status IN ('credited', 'pending')
        ");

        $user_a_data = $user_a_query->fetch_assoc();
        $user_a_cashback = intval($user_a_data['total_cashback']);

        // USER B: Get the person who referred THIS user and their cashback from this referral
        $user_b_query = $mysqli->query("
            SELECT
                u.id,
                u.name,
                r.cashback_amount,
                r.cashback_status
            FROM tbl_referral r
            JOIN tbl_user u ON r.referrer_uid = u.id
            WHERE r.referred_uid = " . $uid . "
            AND r.cashback_status IN ('credited', 'pending')
            LIMIT 1
        ");

        $user_b_name = "N/A";
        $user_b_cashback = 0;

        $user_b_status = "N/A";
        if ($user_b_query && $user_b_query->num_rows > 0) {
            $user_b_data = $user_b_query->fetch_assoc();
            $user_b_name = $user_b_data['name'];
            $user_b_cashback = intval($user_b_data['cashback_amount']);
            $user_b_status = $user_b_data['cashback_status'];
        }

        // Generate Play Store link with referral code
        $playstore_link = "https://play.google.com/store/apps/details?id=com.foodzippy&referralCode=" . $referral_code;

        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Cashback details retrieved successfully",
            "current_user" => array(
                "name" => $current_user_name,
                "cashback_as_referrer" => $user_a_cashback,
                "currency" => "₹",
                "description" => "Cashback earned by inviting friends"
            ),
            "who_referred_me" => array(
                "name" => $user_b_name,
                "cashback_given" => $user_b_cashback,
                "currency" => "₹",
                "status" => $user_b_status,
                "description" => "Cashback earned from your referral"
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
