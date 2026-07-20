<?php 
include 'include/main_header.php';

if(!isset($_SESSION['ltype']) || $_SESSION['ltype'] == 'Delivery') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
    $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
}

$order_id = isset($_GET['id']) ? intval($_GET['id']) : 0;
$is_restaurant_user = ($_SESSION['ltype'] == 'Restaurant');
$restaurant_id = $is_restaurant_user ? intval($sdata['id']) : 0;

$order_scope = $is_restaurant_user ? (" AND so.rest_id = " . $restaurant_id) : "";

if($order_id == 0) {
    ?>
    <body>
    <h3 style="padding:50px; color:red;">Invalid Order ID</h3>
    </body>
    <?php
    exit;
}

// Get subscription order details
$order_query = $mysqli->query("
    SELECT so.*, 
        u.name as customer_name, 
        u.mobile as customer_mobile,
        u.ccode as customer_ccode,
        tsp.title as plan_title,
        tsp.description as plan_description,
        tsp.days as plan_days,
        rd.title as rest_name,
        rd.mobile as rest_mobile,
        rd.full_address as rest_address
    FROM subscription_orders so
    LEFT JOIN tbl_user u ON so.user_id = u.id
    LEFT JOIN tiffin_subscription_plans tsp ON so.sid = tsp.id
    LEFT JOIN rest_details rd ON so.rest_id = rd.id
    WHERE so.id = $order_id {$order_scope}
");

if(!$order_query || $order_query->num_rows == 0) {
    ?>
    <body>
    <h3 style="padding:50px; color:red;">Order Not Found or Access Denied</h3>
    </body>
    <?php
    exit;
}

$order = $order_query->fetch_assoc();

// Subscription invoice numbers and meal stats.
$plan_days = max(1, intval($order['plan_days']));
$subtotal = floatval($order['amount']);
$tax = 0.00;
$rest_charge = 0.00;
$delivery_charge = 0.00;
$tip = 0.00;
$grand_total = $subtotal + $tax + $rest_charge + $delivery_charge + $tip;

$meal_stats = array('breakfast' => 0, 'lunch' => 0, 'dinner' => 0);
$meal_stats_q = $mysqli->query(" 
    SELECT meal_type, COUNT(*) as total
    FROM subscription_products
    WHERE order_id = $order_id
    GROUP BY meal_type
");

if($meal_stats_q) {
    while($ms = $meal_stats_q->fetch_assoc()) {
        $type = strtolower($ms['meal_type']);
        if(isset($meal_stats[$type])) {
            $meal_stats[$type] = intval($ms['total']);
        }
    }
}

$total_meals = $meal_stats['breakfast'] + $meal_stats['lunch'] + $meal_stats['dinner'];
$unit_cost = ($total_meals > 0) ? ($subtotal / $total_meals) : ($subtotal / $plan_days);

// Get delivery boy info
$rider_info = '';
if($order['delivery_boy_id'] > 0) {
    $rider_q = $mysqli->query("SELECT title, mobile FROM tbl_rider WHERE id = " . intval($order['delivery_boy_id']) . " LIMIT 1");
    if($rider_q && $rider_q->num_rows > 0) {
        $rider = $rider_q->fetch_assoc();
        $rider_info = '<strong>Delivery Boy:</strong> ' . $rider['title'] . ' (' . $rider['mobile'] . ')';
    }
}

?>
<body>

    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row page-titles mx-0">
                <div class="col-sm-6 p-md-0">
                    <div class="welcome-text">
                        <h4>Subscription Invoice</h4>
                        <p class="mb-0">Order #<?php echo $order_id; ?></p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <button class="btn btn-outline-primary mr-2" onclick="printInvoice()">
                        <i class="fa fa-print"></i> Print Invoice
                    </button>
                    <button class="btn btn-outline-secondary" onclick="window.history.back()">
                        <i class="fa fa-arrow-left"></i> Back
                    </button>
                </div>
            </div>

            <div class="row">
                <div class="col-lg-12">
                    <div class="card" style="background: white;">
                        <div id="invoice_container" style="padding: 50px; background: white;">
                            <!-- Invoice Header -->
                            <div class="row mb-5">
                                <div class="col-md-6">
                                    <h2><strong>INVOICE</strong></h2>
                                    <p>Invoice #<?php echo str_pad($order_id, 5, "0", STR_PAD_LEFT); ?></p>
                                </div>
                                <div class="col-md-6 text-right">
                                    <p><strong>Date:</strong> <?php echo date('d M Y', strtotime($order['created_at'])); ?></p>
                                    <p><strong>Status:</strong> <span class="badge badge-<?php echo ($order['status']=='active'?'success':'warning'); ?>">
                                        <?php echo strtoupper($order['status']); ?>
                                    </span></p>
                                </div>
                            </div>

                            <!-- From & To Info -->
                            <div class="row mb-5">
                                <div class="col-md-6">
                                    <h6><strong>From:</strong></h6>
                                    <div><strong><?php echo htmlspecialchars($order['rest_name']); ?></strong></div>
                                    <div><?php echo htmlspecialchars($order['rest_address']); ?></div>
                                    <div>Phone: <?php echo htmlspecialchars($order['rest_mobile']); ?></div>
                                </div>
                                <div class="col-md-6">
                                    <h6><strong>To:</strong></h6>
                                    <div><strong><?php echo htmlspecialchars($order['customer_name']); ?></strong></div>
                                    <div><?php echo htmlspecialchars(isset($order['delivery_address']) ? $order['delivery_address'] : 'N/A'); ?></div>
                                    <div>Phone: <?php echo $order['customer_ccode'] . ' ' . htmlspecialchars($order['customer_mobile']); ?></div>
                                    <?php if($rider_info) { ?>
                                        <div style="margin-top:15px; background:#f0f0f0; padding:10px; border-radius:5px;">
                                            <?php echo $rider_info; ?>
                                        </div>
                                    <?php } ?>
                                </div>
                            </div>

                            <!-- Plan Details -->
                            <div class="row mb-5">
                                <div class="col-md-3">
                                    <div style="border:1px solid #ddd; padding:15px; border-radius:5px;">
                                        <strong>Plan:</strong><br>
                                        <?php echo htmlspecialchars($order['plan_title']); ?><br>
                                        <span style="color:#666; font-size:14px;">
                                            <?php echo htmlspecialchars($order['plan_description']); ?>
                                        </span>
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div style="border:1px solid #ddd; padding:15px; border-radius:5px;">
                                        <strong>Duration:</strong><br>
                                        <strong><?php echo $order['plan_days']; ?> Days</strong><br>
                                        <span style="color:#666; font-size:14px;">
                                            <?php echo date('d M Y', strtotime($order['start_date'])); ?> to 
                                            <?php echo date('d M Y', strtotime($order['end_date'])); ?>
                                        </span>
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div style="border:1px solid #ddd; padding:15px; border-radius:5px; background:#f9f9f9;">
                                        <strong>Total Amount</strong><br>
                                        <h3 style="color:green; margin:10px 0;">₹<?php echo number_format($order['amount'], 2); ?></h3>
                                        <span style="color:#666; font-size:12px;">Inclusive of all taxes</span>
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div style="border:1px solid #ddd; padding:15px; border-radius:5px;">
                                        <strong>Per Day Price:</strong><br>
                                        <h4 style="margin:10px 0;">₹<?php echo number_format($order['amount']/$plan_days, 2); ?></h4>
                                        <span style="color:#666; font-size:12px;">
                                            <?php echo $plan_days; ?> days plan
                                        </span>
                                    </div>
                                </div>
                            </div>

                            <!-- Order Details Table (regular-invoice style) -->
                            <div class="row mb-5">
                                <div class="col-md-12">
                                    <h6><strong>Order Details</strong></h6>
                                    <div class="table-responsive">
                                        <table class="table table-striped">
                                            <thead>
                                            <tr>
                                                <th class="center">#</th>
                                                <th>Item</th>
                                                <th class="right">Unit Cost</th>
                                                <th class="center">Qty</th>
                                                <th class="right">Total</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <tr>
                                                <td class="center">1</td>
                                                <td class="left strong">
                                                    <?php echo htmlspecialchars($order['plan_title']); ?> Subscription Plan
                                                    <br>
                                                    <small class="text-muted">
                                                        Duration: <?php echo date('d M Y', strtotime($order['start_date'])); ?> to <?php echo date('d M Y', strtotime($order['end_date'])); ?>
                                                    </small>
                                                    <br>
                                                    <small class="text-muted">
                                                        Meals Included: Breakfast (<?php echo $meal_stats['breakfast']; ?>), Lunch (<?php echo $meal_stats['lunch']; ?>), Dinner (<?php echo $meal_stats['dinner']; ?>)
                                                    </small>
                                                </td>
                                                <td class="right"><?php echo number_format($unit_cost, 2).$set['currency']; ?></td>
                                                <td class="center"><?php echo ($total_meals > 0 ? $total_meals : $plan_days); ?></td>
                                                <td class="right"><?php echo number_format($subtotal, 2).$set['currency']; ?></td>
                                            </tr>
                                        </tbody>
                                    </table>
                                </div>
                                <div class="row">
                                    <div class="col-lg-4 col-sm-5"></div>
                                    <div class="col-lg-4 col-sm-5 ml-auto">
                                        <table class="table table-clear">
                                            <tbody>
                                                <tr>
                                                    <td class="left"><strong>Subtotal</strong></td>
                                                    <td class="right"><?php echo number_format($subtotal, 2).$set['currency']; ?></td>
                                                </tr>
                                                <tr>
                                                    <td class="left"><strong>Tax</strong></td>
                                                    <td class="right"><?php echo number_format($tax, 2).$set['currency']; ?></td>
                                                </tr>
                                                <tr>
                                                    <td class="left"><strong>Resturant Packaging Charge</strong></td>
                                                    <td class="right"><?php echo number_format($rest_charge, 2).$set['currency']; ?></td>
                                                </tr>
                                                <tr>
                                                    <td class="left"><strong>Delivery Charge</strong></td>
                                                    <td class="right"><?php echo number_format($delivery_charge, 2).$set['currency']; ?></td>
                                                </tr>
                                                <tr>
                                                    <td class="left"><strong>Delivery Boy Tip</strong></td>
                                                    <td class="right"><?php echo number_format($tip, 2).$set['currency']; ?></td>
                                                </tr>
                                                <tr>
                                                    <td class="left"><strong>Total</strong></td>
                                                    <td class="right"><strong><?php echo number_format($grand_total, 2).$set['currency']; ?></strong></td>
                                                </tr>
                                            </tbody>
                                        </table>
                                    </div>
                                </div>
                            </div>

                            <!-- Footer -->
                            <div class="row mt-5 pt-5" style="border-top:2px solid #ddd;">
                                <div class="col-md-12">
                                    <p style="color:#666; font-size:12px;">
                                        <strong>Terms & Conditions:</strong> This is an automatically generated invoice for subscription meal plan.
                                        All meals will be delivered as per the schedule mentioned above. In case of non-delivery, 
                                        please contact the restaurant immediately.
                                    </p>
                                </div>
                            </div>

                            <!-- Invoice Footer -->
                            <div class="row mt-3">
                                <div class="col-md-12 text-center" style="color:#999; font-size:12px; padding-top:20px; border-top:1px solid #eee;">
                                    <p>Generated on: <?php echo date('d M Y h:i A'); ?></p>
                                    <p>This is a computer-generated invoice and does not require a signature.</p>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <script>
        function printInvoice() {
            // NOTE: include/nav_header.php opens <div id="main-wrapper"> but never
            // closes it, so the browser auto-closes it right before </body>. That
            // means any print container placed statically in this file's HTML ends
            // up nested INSIDE #main-wrapper instead of being a sibling of it, so
            // hiding "everything except the print area" also hides the print area.
            // Fix: build the print container at runtime and attach it directly to
            // document.body via appendChild, which guarantees true body-level
            // placement regardless of that unclosed-div issue.
            var source = document.getElementById('invoice_container');

            var printArea = document.getElementById('invoice_print_area');
            if (!printArea) {
                printArea = document.createElement('div');
                printArea.id = 'invoice_print_area';
                document.body.appendChild(printArea);
            }
            printArea.innerHTML = source.innerHTML;

            document.body.classList.add('printing-invoice');
            window.print();
        }
        window.addEventListener('afterprint', function() {
            document.body.classList.remove('printing-invoice');
        });
    </script>

    <style>
        @media print {
            body.printing-invoice > *:not(#invoice_print_area) {
                display: none !important;
            }
            #invoice_print_area {
                display: none;
            }
            body.printing-invoice #invoice_print_area {
                display: block !important;
                padding: 50px;
                background: #fff;
            }
        }
    </style>
</body>
</html>
