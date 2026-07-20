<?php
/**
 * Admin Page: Assign Delivery Boys to Subscription Orders
 * Path: assign_subscription_dboy.php
 * Purpose: Admin can assign delivery boys to subscription orders
 */

require 'include/restconfig.php';

// Handle AJAX assignment before any HTML output
if(isset($_POST['action']) && $_POST['action'] == 'assign_dboy') {
    header('Content-Type: application/json');

    if(!isset($_SESSION['ltype']) || $_SESSION['ltype'] == 'Restaurant' || $_SESSION['ltype'] == 'Delivery') {
        echo json_encode([
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "You are not authorized"
        ]);
        exit;
    }

    $order_id = isset($_POST['order_id']) ? intval($_POST['order_id']) : 0;
    $dboy_id = isset($_POST['dboy_id']) ? intval($_POST['dboy_id']) : 0;

    if($order_id <= 0 || $dboy_id <= 0) {
        echo json_encode([
            "ResponseCode" => "401",
            "Result" => "false",
            "ResponseMsg" => "Invalid order or delivery boy ID"
        ]);
        exit;
    }

    $delivery_boy_col = $mysqli->query("SHOW COLUMNS FROM subscription_orders LIKE 'delivery_boy_id'");
    if(!$delivery_boy_col || $delivery_boy_col->num_rows == 0) {
        echo json_encode([
            "ResponseCode" => "406",
            "Result" => "false",
            "ResponseMsg" => "Database migration required: delivery_boy_id column missing"
        ]);
        exit;
    }

    $update = $mysqli->query("UPDATE subscription_orders SET delivery_boy_id = $dboy_id WHERE id = $order_id");

    if($update) {
        echo json_encode([
            "ResponseCode" => "200",
            "Result" => "true",
            "ResponseMsg" => "Delivery boy assigned successfully"
        ]);
    } else {
        echo json_encode([
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Failed to assign delivery boy: " . $mysqli->error
        ]);
    }
    exit;
}

include 'include/main_header.php';

// Check authorization
if($_SESSION['ltype'] == 'Restaurant' || $_SESSION['ltype'] == 'Delivery') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php
    exit('You are not authorized');
}

?>
<style>
    .loader-wrapper { display: none !important; }

    /* Bootstrap's .table-striped/.table-hover override the global blue
       header background with higher specificity, leaving only the white
       text visible against a white page background. Force it back. */
    .assign-dboy-table thead th {
        background-color: #7367F0 !important;
        color: #ffffff !important;
        font-size: 13px;
        font-weight: 700;
        text-transform: uppercase;
        letter-spacing: 0.5px;
        border: none !important;
        padding: 14px 16px !important;
        vertical-align: middle;
        white-space: nowrap;
    }
</style>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Assign Delivery Boys to Subscription Orders</h4>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table class="table table-striped table-hover assign-dboy-table">
                                    <thead>
                                        <tr>
                                            <th>Order ID</th>
                                            <th>Customer</th>
                                            <th>Restaurant</th>
                                            <th>Start Date</th>
                                            <th>End Date</th>
                                            <th>Status</th>
                                            <th>Assigned Dboy</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php
                                        $delivery_boy_col = $mysqli->query("SHOW COLUMNS FROM subscription_orders LIKE 'delivery_boy_id'");
                                        if(!$delivery_boy_col || $delivery_boy_col->num_rows == 0) {
                                        ?>
                                        <tr>
                                            <td colspan="8" class="text-center text-danger">Please run migration first: delivery_boy_id column is missing in subscription_orders table.</td>
                                        </tr>
                                        <?php
                                        } else {
                                        $orders = $mysqli->query("
                                            SELECT so.*, 
                                                   u.name as cust_name,
                                                   rd.title as rest_name,
                                                   tr.title as dboy_name
                                            FROM subscription_orders so
                                            LEFT JOIN tbl_user u ON so.user_id = u.id
                                            LEFT JOIN rest_details rd ON so.rest_id = rd.id
                                            LEFT JOIN tbl_rider tr ON so.delivery_boy_id = tr.id
                                            WHERE so.status = 'active'
                                            ORDER BY so.created_at DESC
                                        ");

                                        if($orders && $orders->num_rows > 0) {
                                            while($o = $orders->fetch_assoc()) {
                                        ?>
                                        <tr>
                                            <td>#<?php echo $o['id'];?></td>
                                            <td><?php echo $o['cust_name'];?></td>
                                            <td><?php echo $o['rest_name'];?></td>
                                            <td><?php echo date('d M Y', strtotime($o['start_date']));?></td>
                                            <td><?php echo date('d M Y', strtotime($o['end_date']));?></td>
                                            <td>
                                                <span class="badge badge-primary"><?php echo ucfirst($o['delivery_status']);?></span>
                                            </td>
                                            <td>
                                                <span class="dboy-name-<?php echo $o['id'];?>">
                                                    <?php echo $o['dboy_name'] ?? '–';?>
                                                </span>
                                            </td>
                                            <td>
                                                <button type="button" class="btn btn-sm btn-primary" 
                                                        onclick="openAssignModal(<?php echo $o['id'];?>, '<?php echo addslashes($o['cust_name']);?>')">
                                                    Assign
                                                </button>
                                            </td>
                                        </tr>
                                        <?php 
                                            }
                                        } else {
                                        ?>
                                        <tr>
                                            <td colspan="8" class="text-center text-muted">No active subscription orders found</td>
                                        </tr>
                                        <?php }
                                        } ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <!-- Assign Delivery Boy Modal -->
    <div class="modal fade" id="assignModal" tabindex="-1">
        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h5 class="modal-title">Assign Delivery Boy</h5>
                    <button type="button" class="close" data-dismiss="modal" data-bs-dismiss="modal" aria-label="Close">
                        <span aria-hidden="true">&times;</span>
                    </button>
                </div>
                <div class="modal-body">
                    <div class="mb-3">
                        <label class="form-label">Order</label>
                        <input type="text" class="form-control" id="customerDisplay" disabled>
                        <input type="hidden" id="orderId">
                    </div>
                    <div class="mb-3">
                        <label class="form-label">Select Delivery Boy</label>
                        <select class="form-control" id="dboySelect">
                            <option value="">-- Choose a Delivery Boy --</option>
                            <?php
                            $dboys = $mysqli->query("SELECT id, title FROM tbl_rider WHERE status = 1 ORDER BY title ASC");
                            while($db = $dboys->fetch_assoc()) {
                                echo '<option value="'.$db['id'].'">'.$db['title'].'</option>';
                            }
                            ?>
                        </select>
                    </div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-secondary" data-dismiss="modal" data-bs-dismiss="modal">Cancel</button>
                    <button type="button" class="btn btn-primary" id="assignBtn" onclick="submitAssignment()">Assign</button>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>

    <script>
        function openAssignModal(orderId, customerName) {
            document.getElementById('orderId').value = orderId;
            document.getElementById('customerDisplay').value = 'Order #' + orderId + ' - ' + customerName;
            if(window.bootstrap && bootstrap.Modal) {
                new bootstrap.Modal(document.getElementById('assignModal')).show();
            } else if(window.jQuery) {
                $('#assignModal').modal('show');
            }
        }

        function submitAssignment() {
            const orderId = document.getElementById('orderId').value;
            const dboyId = document.getElementById('dboySelect').value;
            const assignBtn = document.getElementById('assignBtn');

            if(!dboyId) {
                alert('Please select a delivery boy');
                return;
            }

            assignBtn.disabled = true;
            assignBtn.textContent = 'Assigning...';

            const formData = new FormData();
            formData.append('action', 'assign_dboy');
            formData.append('order_id', orderId);
            formData.append('dboy_id', dboyId);

            fetch('<?php echo $_SERVER['PHP_SELF'];?>', {
                method: 'POST',
                body: formData,
                headers: {
                    'Accept': 'application/json'
                }
            })
            .then(response => response.text())
            .then(text => {
                let data;
                try {
                    data = JSON.parse(text);
                } catch (e) {
                    throw new Error('Invalid JSON response: ' + text.substring(0, 200));
                }
                return data;
            })
            .then(data => {
                if(data.Result === 'true') {
                    alert('Delivery boy assigned successfully');
                    if(window.jQuery) {
                        $('#assignModal').modal('hide');
                    }
                    window.location.reload();
                } else {
                    alert('Error: ' + data.ResponseMsg);
                }
            })
            .catch(error => {
                console.error('Error:', error);
                alert('An error occurred: ' + error.message);
            })
            .finally(() => {
                assignBtn.disabled = false;
                assignBtn.textContent = 'Assign';
            });
        }
    </script>

</body>
</html>
