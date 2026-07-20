<?php
include 'include/main_header.php';

$id = isset($_GET['id']) ? intval($_GET['id']) : 0;
if($id <= 0) {
    echo '<script>alert("Invalid payout ID"); window.location.href="list_dboy_payout_request.php";</script>';
    exit;
}

$payout = $mysqli->query("SELECT prs.*, tr.title as rider_name FROM payout_ride_setting prs LEFT JOIN tbl_rider tr ON prs.rid = tr.id WHERE prs.id={$id}")->fetch_assoc();
if(!$payout) {
    echo '<script>alert("Payout not found"); window.location.href="list_dboy_payout_request.php";</script>';
    exit;
}

function fmt($val, $currency) {
    return number_format(floatval($val), 2) . ' ' . $currency;
}

?>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header d-flex justify-content-between align-items-center">
                            <h4 class="card-title">Payout Request Details</h4>
                            <a href="list_dboy_payout_request.php" class="btn btn-secondary btn-sm">Back to List</a>
                        </div>
                        <div class="card-body">
                            <div class="row">
                                <div class="col-md-6">
                                    <h6>Request ID</h6>
                                    <p><strong><?php echo !empty($payout['rid_request_id']) ? $payout['rid_request_id'] : 'N/A'; ?></strong></p>

                                    <h6>Delivery Boy</h6>
                                    <p><?php echo !empty($payout['rider_name']) ? $payout['rider_name'] : '-'; ?></p>

                                    <h6>Amount</h6>
                                    <p class="text-success"><?php echo fmt($payout['amt'], $set['currency']); ?></p>

                                    <h6>Payment Method</h6>
                                    <p><?php echo !empty($payout['payment_method']) ? $payout['payment_method'] : (!empty($payout['p_by']) ? $payout['p_by'] : '-'); ?></p>
                                </div>
                                <div class="col-md-6">
                                    <h6>Request Date</h6>
                                    <p><?php echo !empty($payout['r_date']) ? date("M d, Y h:i A", strtotime($payout['r_date'])) : '-'; ?></p>

                                    <h6>Status</h6>
                                    <p><?php echo ucfirst($payout['status']); ?></p>

                                    <h6>Approved By</h6>
                                    <p><?php echo !empty($payout['p_by']) ? $payout['p_by'] : '-'; ?></p>

                                    <h6>Approval Date</h6>
                                    <p><?php echo !empty($payout['p_date']) ? date("M d, Y h:i A", strtotime($payout['p_date'])) : (!empty($payout['r_date']) ? date("M d, Y h:i A", strtotime($payout['r_date'])) : '-'); ?></p>
                                </div>
                            </div>

                            <div class="mt-3">
                                <h6>Proof / Notes</h6>
                                <div class="card card-body">
                                    <?php echo !empty($payout['proof']) ? nl2br(htmlentities($payout['proof'])) : '<span class="text-muted">-</span>'; ?>
                                </div>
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
