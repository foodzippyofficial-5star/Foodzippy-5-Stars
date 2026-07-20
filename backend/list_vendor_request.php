<?php 

include 'include/main_header.php';

if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

// Fetch vendor requests from external API
$api_url = 'https://foodzippy-backend-h2ju.onrender.com/api/vendors';
$ch = curl_init($api_url);
curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
curl_setopt($ch, CURLOPT_CONNECTTIMEOUT, 15);
curl_setopt($ch, CURLOPT_TIMEOUT, 60); // Render free-tier cold start can take 30-50s
curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, true);
curl_setopt($ch, CURLOPT_FOLLOWLOCATION, true);
$response   = curl_exec($ch);
$http_code  = curl_getinfo($ch, CURLINFO_HTTP_CODE);
$curl_errno = curl_errno($ch);
$curl_error = curl_error($ch);
curl_close($ch);

$vendors = [];
$total = 0;
$api_error = '';
$api_debug = '';

if ($response === false || $http_code !== 200) {
    $api_error = 'Failed to fetch vendor requests. Please try again later.';

    // Build a precise debug reason
    if ($curl_errno !== 0) {
        $api_debug = "cURL error #{$curl_errno}: {$curl_error}";
    } elseif ($http_code !== 200) {
        $api_debug = "API responded with HTTP {$http_code}";
    } else {
        $api_debug = 'Unknown error (empty response)';
    }

    error_log("[list_vendor_request] Failed to fetch vendor API. " . $api_debug);
} else {
    $data = json_decode($response, true);
    if (json_last_error() !== JSON_ERROR_NONE) {
        $api_error = 'Failed to fetch vendor requests. Please try again later.';
        $api_debug = 'Invalid JSON response: ' . json_last_error_msg();
        error_log("[list_vendor_request] " . $api_debug);
    } elseif (!empty($data['data']) && is_array($data['data'])) {
        $vendors = $data['data'];
        $total = isset($data['total']) ? intval($data['total']) : count($vendors);
    }
}

// Helper: get image URL from restaurantImage (string or object)
function getVendorImageUrl($img) {
    if (empty($img)) return '';
    if (is_string($img)) return $img;
    if (is_array($img)) return $img['secure_url'] ?? $img['url'] ?? '';
    return '';
}

// Helper: format visit status as badge
function visitStatusBadge($status) {
    $map = [
        'pending-visit'               => ['warning', 'Pending Visit'],
        'visited-followup-scheduled'  => ['info',    'Follow-up Scheduled'],
        'followup-rejected'           => ['danger',  'Follow-up Rejected'],
        '2nd-followup-rejected'       => ['danger',  '2nd Follow-up Rejected'],
        'followup-onboarded'          => ['success', 'Onboarded'],
        '2nd-followup-rejected'       => ['danger',  '2nd Followup Rejected'],
        'onboarded'                   => ['success', 'Onboarded'],
        'rejected'                    => ['danger',  'Rejected'],
    ];
    $s = strtolower(trim($status ?? ''));
    if (isset($map[$s])) {
        return '<span class="badge badge-' . $map[$s][0] . '">' . htmlspecialchars($map[$s][1]) . '</span>';
    }
    return '<span class="badge badge-secondary">' . htmlspecialchars(ucwords(str_replace('-', ' ', $s))) . '</span>';
}

// Helper: restaurant status badge
function restaurantStatusBadge($status) {
    if ($status === 'publish') return '<span class="badge badge-success">Published</span>';
    if ($status === 'pending') return '<span class="badge badge-warning">Pending</span>';
    return '<span class="badge badge-secondary">' . htmlspecialchars(ucfirst($status ?? '')) . '</span>';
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
                        <h4>Vendor Requests</h4>
                        <p class="text-muted mb-0">Total: <?php echo $total; ?> vendor request(s)</p>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="#">Restaurant</a></li>
                        <li class="breadcrumb-item active">Vendor Request</li>
                    </ol>
                </div>
            </div>

            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4><i class="fa fa-building-o mr-2"></i>Vendor Request List</h4>
                            <p>View and manage all vendor requests</p>
                        </div>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">

                            <?php if (!empty($api_error)): ?>
                            <div class="alert alert-danger">
                                <i class="fa fa-exclamation-circle mr-2"></i><?php echo htmlspecialchars($api_error); ?>
                                <?php if (!empty($api_debug)): ?>
                                    <br><small class="text-muted">Debug: <?php echo htmlspecialchars($api_debug); ?></small>
                                <?php endif; ?>
                            </div>
                            <?php elseif (empty($vendors)): ?>
                            <div class="alert alert-info">No vendor requests found.</div>
                            <?php else: ?>

                            <div class="table-responsive">
                                <table id="vendor_request_table" class="fz-table w-100" style="min-width:900px">
                                    <thead>
                                        <tr>
                                            <th>S.No</th>
                                            <th>Image</th>
                                            <th>Restaurant Name</th>
                                            <th>Type</th>
                                            <th>City / State</th>
                                            <th>Created By</th>
                                            <th>Visit Status</th>
                                            <th>Listing Type</th>
                                            <th>Restaurant Status</th>
                                            <th>Payment</th>
                                            <th>Created At</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php foreach ($vendors as $i => $v):
                                            $imgUrl       = getVendorImageUrl($v['restaurantImage'] ?? '');
                                            $name         = htmlspecialchars($v['restaurantName'] ?? ($v['formData']['restaurantName'] ?? 'N/A'));
                                            $type         = htmlspecialchars(ucfirst($v['vendorType'] ?? 'N/A'));
                                            $city         = htmlspecialchars($v['formData']['city'] ?? '');
                                            $state        = htmlspecialchars($v['formData']['state'] ?? '');
                                            $createdBy    = htmlspecialchars($v['createdByName'] ?? 'N/A');
                                            $createdRole  = htmlspecialchars(ucfirst($v['createdByRole'] ?? ''));
                                            $visitStatus  = $v['visitStatus'] ?? '';
                                            $restStatus   = $v['restaurantStatus'] ?? ($v['formData']['restaurantStatus'] ?? '');
                                            $listingType  = htmlspecialchars(ucfirst($v['listingType'] ?? 'N/A'));
                                            $payDue       = intval($v['totalPaymentDue'] ?? 0);
                                            $payPaid      = intval($v['totalPaymentPaid'] ?? 0);
                                            $payCompleted = !empty($v['paymentCompleted']);
                                            $createdAt    = !empty($v['createdAt']) ? date('d M Y', strtotime($v['createdAt'])) : 'N/A';
                                        ?>
                                        <tr>
                                            <td><?php echo $i + 1; ?></td>
                                            <td>
                                                <?php if (!empty($imgUrl)): ?>
                                                <img src="<?php echo htmlspecialchars($imgUrl); ?>" width="55" height="55" style="object-fit:cover;border-radius:6px;cursor:pointer;" onclick="window.open(this.src)" title="<?php echo $name; ?>">
                                                <?php else: ?>
                                                <div style="width:55px;height:55px;background:#f0f0f0;border-radius:6px;display:flex;align-items:center;justify-content:center;"><small class="text-muted">N/A</small></div>
                                                <?php endif; ?>
                                            </td>
                                            <td><strong><?php echo $name; ?></strong></td>
                                            <td>
                                                <span class="badge badge-primary"><?php echo $type; ?></span>
                                            </td>
                                            <td>
                                                <?php if ($city || $state): ?>
                                                    <?php echo $city; ?><?php echo ($city && $state) ? ', ' : ''; ?><?php echo $state; ?>
                                                <?php else: ?>
                                                    <span class="text-muted">-</span>
                                                <?php endif; ?>
                                            </td>
                                            <td>
                                                <?php echo $createdBy; ?>
                                                <?php if ($createdRole): ?>
                                                    <br><small class="text-muted"><?php echo $createdRole; ?></small>
                                                <?php endif; ?>
                                            </td>
                                            <td><?php echo visitStatusBadge($visitStatus); ?></td>
                                            <td><?php echo $listingType; ?></td>
                                            <td><?php echo restaurantStatusBadge($restStatus); ?></td>
                                            <td>
                                                <?php if ($payCompleted): ?>
                                                    <span class="text-success"><i class="fa fa-check-circle"></i> Completed</span>
                                                <?php else: ?>
                                                    <span class="text-warning"><i class="fa fa-clock-o"></i> Pending</span>
                                                <?php endif; ?>
                                                <br>
                                                <small>Due: <strong><?php echo $payDue; ?></strong> | Paid: <strong><?php echo $payPaid; ?></strong></small>
                                            </td>
                                            <td><?php echo $createdAt; ?></td>
                                        </tr>
                                        <?php endforeach; ?>
                                    </tbody>
                                </table>
                            </div>

                            <?php endif; ?>

                        </div>
                    </div>
                </div>
            </div>

        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <script>
    $(document).ready(function() {
        if ($.fn.DataTable) {
            $('#vendor_request_table').DataTable({
                responsive: true,
                pageLength: 25,
                order: [[0, 'asc']],
                columnDefs: [
                    { orderable: false, targets: [1] }
                ]
            });
        }
    });
    </script>

</body>
</html>
