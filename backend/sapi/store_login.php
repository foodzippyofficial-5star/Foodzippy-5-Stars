<?php
header("Content-Type: application/json");
require 'db.php';
require dirname(__DIR__) . '/include/jwt_helper.php';

// ✅ FIXED: Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

// Accept both email and mobile as login identifier.
$login_id = '';
if(isset($data['email'])) {
    $login_id = $data['email'];
} elseif(isset($data['mobile'])) {
    $login_id = $data['mobile'];
}

$login_id = trim((string)$login_id);
$password = trim((string)(isset($data['password']) ? $data['password'] : ''));

if($login_id == '' || $password == '')
{
    $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Something Went Wrong!");
}
else
{
    $login_id = strip_tags($login_id);
    $normalized_email = strtolower($login_id);
    $normalized_mobile = preg_replace('/\D+/', '', $login_id);

    $active_any = $mysqli->query("SELECT id FROM rest_details WHERE status=1 LIMIT 1");
    if(!$active_any || $active_any->num_rows == 0) {
        $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Your Status Deactivate!!!");
    } else {
        $stmt = $mysqli->prepare("SELECT * FROM rest_details WHERE status=1 AND password=? AND (LOWER(TRIM(email))=? OR mobile=?) LIMIT 1");
        if($stmt) {
            $stmt->bind_param("sss", $password, $normalized_email, $normalized_mobile);
            $stmt->execute();
            $result = $stmt->get_result();
            $store = $result ? $result->fetch_assoc() : null;
            $stmt->close();

            if(!empty($store)) {
                $curr = $mysqli->query("SELECT * FROM tbl_setting LIMIT 1")->fetch_assoc();

                // Phase 1 (JWT rollout): issue a token alongside the existing response.
                // Purely additive — current app builds ignore unknown fields.
                $jwt_token = generateJwt([
                    'rest_id' => intval($store['id']),
                    'role'    => 'vendor',
                ]);

                $returnArr = array(
                    "storedata"=>$store,
                    "currency"=>isset($curr['currency']) ? $curr['currency'] : '',
                    "token"=>$jwt_token,
                    "ResponseCode"=>"200",
                    "Result"=>"true",
                    "ResponseMsg"=>"Login successfully!"
                );
            } else {
                $returnArr = array("ResponseCode"=>"401","Result"=>"false","ResponseMsg"=>"Invalid Email/Mobile No or Password!!!");
            }
        } else {
            $returnArr = array("ResponseCode"=>"500","Result"=>"false","ResponseMsg"=>"Unable to process login currently.");
        }
    }
}

echo json_encode($returnArr);