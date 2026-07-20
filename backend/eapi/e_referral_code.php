<?php
require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$request_method = $_SERVER['REQUEST_METHOD'];
$jwt_claims = validateJwtOptional();

if ($request_method === 'GET') {
    // GET: Retrieve user's existing referral code + cashback amounts
    if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
        $uid = $jwt_claims['uid'];
    } else {
        $uid = isset($_GET['uid']) ? $_GET['uid'] : '';
    }

    if (empty($uid)) {
        $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "uid is required");
    } else {
        $uid = strip_tags(mysqli_real_escape_string($mysqli, $uid));

        $user_check = $mysqli->query("SELECT code FROM tbl_user WHERE id=" . $uid);
        if ($user_check->num_rows == 0) {
            $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "User not found");
        } else {
            $user = $user_check->fetch_assoc();
            $settings = $mysqli->query("SELECT scredit, rcredit, referral_enabled, redirect_link FROM tbl_referral_settings WHERE id=1")->fetch_assoc();

            if(!$settings) {
                $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "Referral settings not found");
            } else {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Referral code retrieved successfully",
                    "referral_code" => $user['code'],
                    "scredit" => intval($settings['scredit'] ?? 0),
                    "rcredit" => intval($settings['rcredit'] ?? 0),
                    "referral_enabled" => intval($settings['referral_enabled'] ?? 1),
                    "redirect_link" => $settings['redirect_link'] ?? "referral_offer"
                );
            }
        }
    }
}
else if ($request_method === 'POST') {
    // POST: Generate/create referral code for user (if not exists)
    $data = json_decode(file_get_contents('php://input'), true);
    if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
        $uid = $jwt_claims['uid'];
    } else {
        $uid = isset($data['uid']) ? $data['uid'] : '';
    }

    if (empty($uid)) {
        $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "uid is required");
    } else {
        $uid = strip_tags(mysqli_real_escape_string($mysqli, $uid));

        $user_check = $mysqli->query("SELECT code FROM tbl_user WHERE id=" . $uid);
        if ($user_check->num_rows == 0) {
            $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "User not found");
        } else {
            $user = $user_check->fetch_assoc();
            $settings = $mysqli->query("SELECT redirect_link FROM tbl_referral_settings WHERE id=1")->fetch_assoc();
            $redirect_link = ($settings && !empty($settings['redirect_link'])) ? $settings['redirect_link'] : "referral_offer";

            // Check if user already has a code
            if (!empty($user['code']) && $user['code'] != 0) {
                $returnArr = array(
                    "ResponseCode" => "200",
                    "Result" => "true",
                    "ResponseMsg" => "Referral code already exists",
                    "referral_code" => $user['code'],
                    "is_new" => false,
                    "redirect_link" => $redirect_link
                );
            } else {
                // Generate a new 6-digit random code
                function generate_random() {
                    return rand(100000, 999999);
                }

                $new_code = generate_random();

                // Check if code is unique
                while ($mysqli->query("SELECT id FROM tbl_user WHERE code=" . $new_code)->num_rows > 0) {
                    $new_code = generate_random();
                }

                // Update user with new code
                $update_result = $mysqli->query("UPDATE tbl_user SET code=" . $new_code . " WHERE id=" . $uid);

                if ($update_result) {
                    $returnArr = array(
                        "ResponseCode" => "200",
                        "Result" => "true",
                        "ResponseMsg" => "Referral code generated successfully",
                        "referral_code" => $new_code,
                        "is_new" => true,
                        "redirect_link" => $redirect_link
                    );
                } else {
                    $returnArr = array("ResponseCode" => "500", "Result" => "false", "ResponseMsg" => "Failed to generate code");
                }
            }
        }
    }
}
else {
    $returnArr = array("ResponseCode" => "401", "Result" => "false", "ResponseMsg" => "Invalid request method");
}

echo json_encode($returnArr);
?>
