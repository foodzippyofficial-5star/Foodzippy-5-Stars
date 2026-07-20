<?php 
include 'include/main_header.php';
require 'include/delivery_distance_earning_helper.php';
require 'include/subscription_distance_earning_helper.php';

ensureDeliveryDistanceEarningColumns($mysqli);
ensureSubscriptionDistanceEarningColumns($mysqli);

// Handle form submission
if(isset($_POST['icat']))
{
    $rid = intval($_POST['rid']);
    $amt = floatval($_POST['amt']);
    $payment_method = isset($_POST['payment_method']) ? mysqli_real_escape_string($mysqli, $_POST['payment_method']) : 'Bank Transfer';
    
    // Validate amount
    if($amt <= 0) {
        echo '<script>alert("Invalid amount"); window.location.href="add_dboy_payout_request.php";</script>';
        exit;
    }
    
    // Get rider info
    $rider = $mysqli->query("SELECT * FROM tbl_rider WHERE id={$rid}")->fetch_assoc();
    if(!$rider) {
        echo '<script>alert("Rider not found"); window.location.href="add_dboy_payout_request.php";</script>';
        exit;
    }
    
    // Check balance
    $regular_earnings_res = $mysqli->query("
        SELECT COALESCE(SUM(CASE WHEN rider_distance_earning IS NOT NULL AND rider_distance_earning > 0 THEN rider_distance_earning ELSE (d_charge * dcommission/100) END), 0) as regular_earnings
        FROM tbl_order 
        WHERE rid={$rid} AND o_status='Completed'
    ");
    $regular_earnings = $regular_earnings_res ? $regular_earnings_res->fetch_assoc() : ['regular_earnings' => 0];

    // Get subscription earnings using new KM-based logic
    $sub_earnings_value = 0;
    $sub_table = @$mysqli->query("SHOW TABLES LIKE 'subscription_products'");
    if($sub_table && $sub_table->num_rows > 0) {
        $sub_data = getSubscriptionEarningForRider($mysqli, $rid);
        $sub_earnings_value = floatval($sub_data['total_earnings']);
    }
    
    $total_earnings = floatval($regular_earnings['regular_earnings']) + $sub_earnings_value;
    
    $payouts = $mysqli->query("SELECT COALESCE(SUM(amt), 0) as total FROM payout_ride_setting WHERE rid={$rid} AND status='completed'")->fetch_assoc();
    $total_paid = floatval($payouts['total']);
    
    $available_balance = $total_earnings - $total_paid;
    
    if($amt > $available_balance) {
        echo '<script>alert("Insufficient balance. Maximum available: ' . $set['currency'] . ' ' . number_format($available_balance, 2) . '"); window.location.href="add_dboy_payout_request.php";</script>';
        exit;
    }
    
    // Generate unique request ID
    $request_id = 'DBOY-' . date('YmdHis') . '-' . $rid;

    // Insert payout request with schema-aware columns
    $payout_columns = [];
    $payout_col_res = $mysqli->query("SHOW COLUMNS FROM payout_ride_setting");
    if($payout_col_res) {
        while($col = $payout_col_res->fetch_assoc()) {
            $payout_columns[] = strtolower($col['Field']);
        }
    }

    $insert_cols = ['rid', 'amt', 'r_date', 'status'];
    $insert_vals = [intval($rid), floatval($amt), 'NOW()', "'pending'"];

    if(in_array('riderid', $payout_columns, true)) {
        $insert_cols[] = 'riderid';
        $insert_vals[] = intval($rid);
    }
    if(in_array('payment_method', $payout_columns, true)) {
        $insert_cols[] = 'payment_method';
        $insert_vals[] = "'{$payment_method}'";
    }
    if(in_array('p_by', $payout_columns, true)) {
        $insert_cols[] = 'p_by';
        $insert_vals[] = "'{$payment_method}'";
    }
    if(in_array('rid_request_id', $payout_columns, true)) {
        $insert_cols[] = 'rid_request_id';
        $insert_vals[] = "'{$request_id}'";
    }
    if(in_array('proof', $payout_columns, true)) {
        $insert_cols[] = 'proof';
        $insert_vals[] = "''";
    }

    $cols_sql = implode(', ', $insert_cols);
    $vals_sql = implode(', ', $insert_vals);
    $insert = $mysqli->query("INSERT INTO payout_ride_setting ({$cols_sql}) VALUES ({$vals_sql})");
    
    if($insert) {
        echo '<script>alert("Payout request created successfully. Request ID: ' . $request_id . '"); window.location.href="list_dboy_payout_request.php";</script>';
    } else {
        echo '<script>alert("Error creating payout request: ' . $mysqli->error . '"); window.location.href="add_dboy_payout_request.php";</script>';
    }
}

function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS'] && $_SERVER['HTTPS'] != 'off')) || $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
}
?>
<body>
    <?php include 'include/nav_header.php';?>
    <!--**********************************
        Header start
    ***********************************-->
    <?php include 'include/header.php';?>
    <!--**********************************
        Header end
    ***********************************-->

    <!--**********************************
        Sidebar start
    ***********************************-->
    <?php include 'include/sidebar.php';?>
    <!--**********************************
        Sidebar end
    ***********************************-->

    <!--**********************************
        Content body start
    ***********************************-->
    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Create Payout Request for Delivery Boy</h4>
                        </div>
                        <div class="card-body">
                            <form method="post" id="payoutForm">
                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label for="rid"><strong>Select Delivery Boy</strong></label>
                                            <select class="form-control" id="rid" name="rid" required onchange="updateBalance()">
                                                <option value="">-- Select Delivery Boy --</option>
                                                <?php
                                                $riders = $mysqli->query("SELECT * FROM tbl_rider ORDER BY title ASC");
                                                while($rider = $riders->fetch_assoc()) {
                                                    echo '<option value="'.$rider['id'].'">'.$rider['title'].'</option>';
                                                }
                                                ?>
                                            </select>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label><strong>Current Balance</strong></label>
                                            <input type="text" class="form-control" id="balance" readonly style="background: #f0f0f0; font-weight: bold; color: #28a745;">
                                        </div>
                                    </div>
                                </div>

                                <div class="row">
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label for="payment_method"><strong>Payment Method</strong></label>
                                            <select class="form-control" id="payment_method" name="payment_method" required>
                                                <option value="Bank Transfer">Bank Transfer</option>
                                                <option value="UPI">UPI Transfer</option>
                                                <option value="Cash">Cash Payment</option>
                                            </select>
                                        </div>
                                    </div>
                                    <div class="col-md-6">
                                        <div class="form-group">
                                            <label for="amt"><strong>Payout Amount</strong></label>
                                            <input type="number" class="form-control" id="amt" name="amt" step="0.01" placeholder="Enter amount" required>
                                            <small class="text-muted" id="max_amount"></small>
                                        </div>
                                    </div>
                                </div>

                                <div class="alert alert-info" id="earning_breakdown" style="display: none;">
                                    <h6><i class="fa fa-info-circle"></i> Earning Breakdown</h6>
                                    <table class="table table-sm table-borderless" style="margin-bottom: 0;">
                                        <tr>
                                            <td>Regular Orders Earnings:</td>
                                            <td id="regular_earnings">-</td>
                                        </tr>
                                        <tr>
                                            <td>Subscription Orders Earnings:</td>
                                            <td id="subscription_earnings">-</td>
                                        </tr>
                                        <tr>
                                            <td>Total Earnings:</td>
                                            <td><strong id="total_earnings">-</strong></td>
                                        </tr>
                                        <tr>
                                            <td>Total Paid Out:</td>
                                            <td><strong id="total_paid">-</strong></td>
                                        </tr>
                                        <tr style="border-top: 2px solid #007bff; padding-top: 10px;">
                                            <td><strong>Available Balance:</strong></td>
                                            <td><strong class="text-success" id="available_balance">-</strong></td>
                                        </tr>
                                    </table>
                                </div>

                                <div class="text-left">
                                    <button type="submit" name="icat" class="btn btn-primary"><i class="fa fa-paper-plane"></i> Create Payout Request</button>
                                    <a href="list_dboy_payout_request.php" class="btn btn-secondary"><i class="fa fa-arrow-left"></i> Back to List</a>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <script>
    function updateBalance() {
        var rid = document.getElementById('rid').value;
        if(!rid) return;
        
        // AJAX to get rider balance
        var xhr = new XMLHttpRequest();
        xhr.open('POST', 'rapi/r_dboy_balance.php', true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onreadystatechange = function() {
            if(xhr.readyState === 4 && xhr.status === 200) {
                var response = JSON.parse(xhr.responseText);
                if(response.Result === 'true') {
                    document.getElementById('balance').value = response.balance + ' ' + response.currency;
                    document.getElementById('regular_earnings').innerHTML = response.regular_earnings + ' ' + response.currency;
                    document.getElementById('subscription_earnings').innerHTML = response.subscription_earnings + ' ' + response.currency;
                    document.getElementById('total_earnings').innerHTML = response.total_earnings + ' ' + response.currency;
                    document.getElementById('total_paid').innerHTML = response.total_paid + ' ' + response.currency;
                    document.getElementById('available_balance').innerHTML = response.balance + ' ' + response.currency;
                    document.getElementById('max_amount').innerHTML = 'Max: ' + response.balance + ' ' + response.currency;
                    document.getElementById('amt').max = response.balance_numeric;
                    document.getElementById('earning_breakdown').style.display = 'block';
                }
            }
        };
        xhr.send(JSON.stringify({rid: rid}));
    }
    </script>
</body>
</html>
