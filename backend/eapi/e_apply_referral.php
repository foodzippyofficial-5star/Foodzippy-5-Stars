<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/wallet_audit_helper.php';

$data = json_decode(file_get_contents('php://input'), true);

if (empty($data['uid']) || empty($data['referral_code'])) {
    $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "uid and referral_code are required");
} else {
    $jwt_claims = validateJwtOptional();
    if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
        $uid = strip_tags(mysqli_real_escape_string($mysqli, $jwt_claims['uid']));
    } else {
        $uid = strip_tags(mysqli_real_escape_string($mysqli, $data['uid']));
    }
    $referral_code = strip_tags(mysqli_real_escape_string($mysqli, $data['referral_code']));

    // Validation 1: User must exist
    $user_check = $mysqli->query("SELECT id, code, refercode, wallet FROM tbl_user WHERE id=" . $uid);
    if ($user_check->num_rows == 0) {
        $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "User not found");
    } else {
        $user = $user_check->fetch_assoc();

        // Validation 2: Referral code must exist
        $referrer_check = $mysqli->query("SELECT id FROM tbl_user WHERE code=" . $referral_code);
        if ($referrer_check->num_rows == 0) {
            $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "Referral code not found");
        } else {
            $referrer = $referrer_check->fetch_assoc();
            $referrer_uid = $referrer['id'];

            // Validation 3: User cannot use own code
            if ($user['code'] == $referral_code) {
                $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "You cannot use your own referral code");
            }
            // Validation 4: User must not have already applied a code
            else if ($user['refercode'] != 0) {
                $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "You have already applied a referral code");
            }
            // Validation 5: Check if already exists in tbl_referral
            else if ($mysqli->query("SELECT id FROM tbl_referral WHERE referred_uid=" . $uid)->num_rows > 0) {
                $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "You have already benefited from a referral");
            } else {
                // Get scredit amount from dedicated referral settings table
                $setting = $mysqli->query("SELECT scredit, referral_enabled FROM tbl_referral_settings WHERE id=1")->fetch_assoc();

                if(!$setting || $setting['referral_enabled'] == 0) {
                    $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "Referral program is currently disabled");
                } else {
                    $scredit = intval($setting['scredit'] ?? 0);

                    // Update user: set refercode and add wallet credit
                    $mysqli->query("UPDATE tbl_user SET refercode=" . $referral_code . ", wallet=wallet+" . $scredit . " WHERE id=" . $uid);

                    if ($mysqli->error) {
                        $returnArr = array("ResponseCode" => "500", "Result" => "false", "ResponseMsg" => "Database error");
                    } else {
                        // Wallet transaction record — queued (wallet credit above already committed)
                        queueWalletAudit($mysqli, $uid, 'Referral Code Applied - Sign Up Bonus', 'Credit', $scredit);

                        // Insert into tbl_referral to track
                        $mysqli->query("INSERT IGNORE INTO tbl_referral (referrer_uid, referred_uid, referral_code, cashback_status) VALUES (" . $referrer_uid . ", " . $uid . ", '" . $referral_code . "', 'pending')");

                        $returnArr = array(
                            "ResponseCode" => "200",
                            "Result" => "true",
                            "ResponseMsg" => "Referral code applied successfully!",
                            "wallet_credited" => $scredit,
                            "message" => "You earned ₹" . $scredit . " as signup bonus"
                        );
                    }
                }
            }
        }
    }
}

echo json_encode($returnArr);
?>
