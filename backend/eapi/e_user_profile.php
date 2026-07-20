<?php

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

$data = json_decode(file_get_contents("php://input"), true);

// Phase 2 (JWT rollout): if a valid Authorization: Bearer token is present,
// trust its uid over whatever the body claims — this is what actually
// prevents one user from reading another user's profile by just changing
// the uid in the request body. If no token is sent (every currently-live
// app request today), fall back to the body uid exactly as before — never
// breaks existing behavior.
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = trim((string) $jwt_claims['uid']);
} else {
    $uid = isset($data['uid']) ? trim($data['uid']) : '';
}

if ($uid == '') {

    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "User ID Required!"
    );

} else {

    $check = $mysqli->query("SELECT * FROM tbl_user WHERE id = '$uid'");

    if ($check->num_rows > 0) {

        $user = $check->fetch_assoc();

        $returnArr = array(
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "User Profile Get Successfully!",
            "UserDetails" => array(
                "id" => $user['id'],
                "name" => $user['name'],
                "email" => isset($user['email']) ? $user['email'] : null,
                "mobile" => $user['mobile'],
                "code" => $user['code'],
                "wallet" => $user['wallet'],
                "image" => !empty($user['image'])
                    ? 'images/user/'.$user['image']
                    : 'images/default_user.png',
                "status" => $user['status'],
                "created_at" => $user['rdate']
            )
        );

    } else {

        $returnArr = array(
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "User Not Found!"
        );
    }
}

echo json_encode($returnArr);
