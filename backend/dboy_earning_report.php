<?php include 'include/main_header.php';
require 'include/delivery_distance_earning_helper.php';
require 'include/subscription_distance_earning_helper.php';
ensureDeliveryDistanceEarningColumns($mysqli);
ensureSubscriptionDistanceEarningColumns($mysqli);

function normalizeReportDate($dateValue) {
    if(!is_string($dateValue) || trim($dateValue) === '') {
        return '';
    }

    $normalized = trim($dateValue);
    $dt = DateTime::createFromFormat('Y-m-d', $normalized);
    if($dt && $dt->format('Y-m-d') === $normalized) {
        return $normalized;
    }

    return '';
}

function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
    $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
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
        <!-- row -->
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Delivery Boy Earning Report</h4>
                            <p class="text-muted"><small>Combined earnings from regular food orders and subscription orders</small></p>
                        </div>
                        <div class="card-body">
                            <!-- Date Range Filter -->
                            <div class="row mb-3">
                                <div class="col-md-12">
                                    <form method="GET" class="form-inline">
                                        <div class="form-group mr-3">
                                            <label for="start_date" class="mr-2">Start Date:</label>
                                            <input type="date" class="form-control" id="start_date" name="start_date" value="<?php echo isset($_GET['start_date']) ? $_GET['start_date'] : ''; ?>">
                                        </div>
                                        <div class="form-group mr-3">
                                            <label for="end_date" class="mr-2">End Date:</label>
                                            <input type="date" class="form-control" id="end_date" name="end_date" value="<?php echo isset($_GET['end_date']) ? $_GET['end_date'] : ''; ?>">
                                        </div>
                                        <button type="submit" class="btn btn-primary mr-2">Filter</button>
                                        <a href="dboy_earning_report.php" class="btn btn-secondary">Reset</a>
                                    </form>
                                </div>
                            </div>

                            <div class="table-responsive">
                                <table class="table table-striped" id="example">
                                    <thead>
                                        <tr style="background:#f8f9fa;">
                                            <th>Sr No.</th>
                                            <th>Delivery Boy Name</th>
                                            <th>Regular Orders</th>
                                            <th>Subscription Orders</th>
                                            <th>Total Orders</th>
                                            <th>Total Travel KM</th>
                                            <th>Regular Earnings</th>
                                            <th>Subscription Earnings</th>
                                            <th>Total Earnings</th>
                                            <th>Total Payout</th>
                                            <th>Remaining Balance</th>
                                            <th>Rating</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $start_date = normalizeReportDate($_GET['start_date'] ?? '');
                                        $end_date = normalizeReportDate($_GET['end_date'] ?? '');

                                        $date_filter = '';
                                        $date_filter_sub = '';
                                        $is_filter_applied = (!empty($start_date) || !empty($end_date));
                                        $has_invalid_range = false;

                                        if(!empty($start_date) && !empty($end_date) && $start_date > $end_date) {
                                            $has_invalid_range = true;
                                            $date_filter = " AND 1=0";
                                            $date_filter_sub = " AND 1=0";
                                        } else {
                                            if(!empty($start_date) && !empty($end_date)) {
                                                $date_filter = " AND DATE(odate) BETWEEN '{$start_date}' AND '{$end_date}'";
                                                $date_filter_sub = " AND DATE(created_at) BETWEEN '{$start_date}' AND '{$end_date}'";
                                            } elseif(!empty($start_date)) {
                                                $date_filter = " AND DATE(odate) >= '{$start_date}'";
                                                $date_filter_sub = " AND DATE(created_at) >= '{$start_date}'";
                                            } elseif(!empty($end_date)) {
                                                $date_filter = " AND DATE(odate) <= '{$end_date}'";
                                                $date_filter_sub = " AND DATE(created_at) <= '{$end_date}'";
                                            }
                                        }

                                        $fare_config = getDeliveryFareConfig($mysqli);
                                        $default_per_km_rate = number_format(floatval($fare_config['per_km_rate'] ?? 0), 2, '.', '');
                                        $default_base_fare = number_format(floatval($fare_config['base_fare'] ?? 0), 2, '.', '');

                                        // Use rest_to_user_distance_km (vendor → user only) for KM and earning calculations
                                        $regular_by_rider = [];
                                        $regular_earning_expr = "CASE WHEN rest_to_user_distance_km > 0 THEN ((rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)) ELSE 0 END";
                                        $regular_query = $mysqli->query("SELECT rid, COUNT(*) as order_count, COALESCE(SUM(rest_to_user_distance_km), 0) as total_km, COALESCE(SUM({$regular_earning_expr}), 0) as earnings, COALESCE(AVG(CASE WHEN rider_rate != 0 THEN rider_rate END), 0) as avg_rate, SUM(CASE WHEN rider_rate != 0 THEN 1 ELSE 0 END) as rating_count FROM tbl_order WHERE LOWER(o_status)='completed'{$date_filter} GROUP BY rid");
                                        if($regular_query) {
                                            while($row = $regular_query->fetch_assoc()) {
                                                $regular_by_rider[intval($row['rid'])] = $row;
                                            }
                                        }

                                        // Subscription earnings - NOW KM-BASED
                                        $sub_by_rider = [];
                                        $sub_check = @$mysqli->query("SHOW TABLES LIKE 'subscription_products'");
                                        if($sub_check && $sub_check->num_rows > 0) {
                                            ensureSubscriptionDistanceEarningColumns($mysqli);
                                            
                                            // Use rest_to_user_distance_km (vendor → user only) for KM and earning
                                            $sub_query = $mysqli->query("
                                                SELECT 
                                                    delivery_boy_id AS rid, 
                                                    COUNT(*) AS order_count,
                                                    COALESCE(SUM(rest_to_user_distance_km), 0) AS total_km,
                                                    COALESCE(SUM(CASE 
                                                        WHEN rest_to_user_distance_km > 0 THEN 
                                                            (rest_to_user_distance_km * (CASE WHEN rider_per_km_rate > 0 THEN rider_per_km_rate ELSE {$default_per_km_rate} END)) + (CASE WHEN rider_base_fare > 0 THEN rider_base_fare ELSE {$default_base_fare} END)
                                                        ELSE 0 
                                                    END), 0) AS earnings
                                                FROM subscription_products 
                                                WHERE delivery_status='delivered'{$date_filter_sub} 
                                                GROUP BY delivery_boy_id
                                            ");
                                            if($sub_query) {
                                                while($row = $sub_query->fetch_assoc()) {
                                                    $sub_by_rider[intval($row['rid'])] = $row;
                                                }
                                            }
                                        }

                                        $payouts_by_rider = [];
                                        $payout_check = @$mysqli->query("SHOW TABLES LIKE 'payout_ride_setting'");
                                        if($payout_check && $payout_check->num_rows > 0) {
                                            $payout_query = $mysqli->query("SELECT rid, COALESCE(SUM(amt), 0) as total_paid FROM payout_ride_setting WHERE status='completed' GROUP BY rid");
                                            if($payout_query) {
                                                while($row = $payout_query->fetch_assoc()) {
                                                    $payouts_by_rider[intval($row['rid'])] = floatval($row['total_paid']);
                                                }
                                            }
                                        }

                                        // Get all riders
                                        $riders_query = $mysqli->query("SELECT id, title FROM tbl_rider ORDER BY title ASC");
                                        
                                        if(!$riders_query) {
                                            echo '<tr><td colspan="13" class="text-center text-danger">Error: Unable to load riders</td></tr>';
                                        } else {
                                            $i = 0;
                                            $has_rows = false;

                                            if($has_invalid_range) {
                                                echo '<tr><td colspan="13" class="text-center text-warning">Start date should be less than or equal to End date.</td></tr>';
                                            }

                                            while($rider = $riders_query->fetch_assoc()) {
                                                $rid = intval($rider['id']);

                                                $reg_data = $regular_by_rider[$rid] ?? ['order_count' => 0, 'total_km' => 0, 'earnings' => 0, 'avg_rate' => 0, 'rating_count' => 0];
                                                $sub_data = $sub_by_rider[$rid] ?? ['order_count' => 0, 'total_km' => 0, 'earnings' => 0];
                                                $total_paid = $payouts_by_rider[$rid] ?? 0;

                                                $reg_cnt = intval($reg_data['order_count']);
                                                $sub_cnt = intval($sub_data['order_count']);
                                                $reg_km = floatval($reg_data['total_km']);
                                                $sub_km = floatval($sub_data['total_km']);
                                                $total_km = $reg_km + $sub_km;
                                                $reg_earnings = floatval($reg_data['earnings']);
                                                $sub_earnings = floatval($sub_data['earnings']);
                                                $total_orders = $reg_cnt + $sub_cnt;
                                                $total_earnings = $reg_earnings + $sub_earnings;
                                                $balance = $total_earnings - $total_paid;
                                                $avg_rate = number_format(floatval($reg_data['avg_rate']), 2);
                                                $rating_cnt = intval($reg_data['rating_count']);

                                                if($is_filter_applied && !$has_invalid_range && $total_orders <= 0) {
                                                    continue;
                                                }

                                                $has_rows = true;
                                                $i++;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            <td><strong><?php echo htmlspecialchars($rider['title']); ?></strong></td>
                                            <td><span class="badge badge-primary"><?php echo $reg_cnt; ?></span></td>
                                            <td><span class="badge badge-info"><?php echo $sub_cnt; ?></span></td>
                                            <td><strong><?php echo $total_orders; ?></strong></td>
                                            <td><strong><?php echo number_format($total_km, 3) . ' km'; ?></strong></td>
                                            <td><?php echo number_format($reg_earnings, 2) . ' ' . $set['currency']; ?></td>
                                            <td><?php echo number_format($sub_earnings, 2) . ' ' . $set['currency']; ?></td>
                                            <td><strong class="text-success"><?php echo number_format($total_earnings, 2) . ' ' . $set['currency']; ?></strong></td>
                                            <td><?php echo number_format($total_paid, 2) . ' ' . $set['currency']; ?></td>
                                            <td>
                                                <?php if($balance > 0) { ?>
                                                    <strong class="text-info"><?php echo number_format($balance, 2) . ' ' . $set['currency']; ?></strong>
                                                <?php } else { ?>
                                                    <span class="text-muted">0.00</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <?php if($rating_cnt > 0) { ?>
                                                    <i class="fa fa-star text-warning"></i> <?php echo $avg_rate; ?> <small class="text-muted">(<?php echo $rating_cnt; ?> ratings)</small>
                                                <?php } else { ?>
                                                    <span class="text-muted">No ratings</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <a href="list_dboy_payout_request.php?rid=<?php echo $rid; ?>" class="btn btn-sm btn-info" title="View Payouts">
                                                    <i class="fa fa-eye"></i> Payouts
                                                </a>
                                            </td>
                                        </tr>
                                        <?php 
                                            }

                                            if(!$has_invalid_range && !$has_rows) {
                                                echo '<tr><td colspan="13" class="text-center text-muted">No delivery boy earnings found for selected filter.</td></tr>';
                                            }
                                        } 
                                        ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>
</body>
</html>
