<?php
include 'include/main_header.php';
if($_SESSION['ltype'] == 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>
    .loader-wrapper { display:none; }
    </style>
    <?php
    exit('You are not authorized');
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
                    <div class="card" style="border-radius: 12px; box-shadow: 0 4px 24px rgba(34, 41, 47, 0.1); border: none;">
                        <div class="card-header" style="background: #ffffff; border-bottom: 1px solid #f0f0f0; padding: 20px 24px;">
                            <h4 class="card-title" style="margin: 0; font-size: 18px; font-weight: 700; color: #1a1a1a;">Cashback Redemption Settings</h4>
                        </div>
                        <div class="card-body" style="padding: 24px;">
                            <style>
                                .cashback-config-table {
                                    border-collapse: collapse;
                                    width: 100%;
                                }
                                .cashback-config-table thead {
                                    background-color: #7367F0;
                                    color: white;
                                }
                                .cashback-config-table th {
                                    padding: 16px 14px;
                                    text-align: left;
                                    font-weight: 600;
                                    border: none;
                                    font-size: 13px;
                                }
                                .cashback-config-table td {
                                    padding: 16px 14px;
                                    border-bottom: 1px solid #f0f0f0;
                                    vertical-align: middle;
                                }
                                .cashback-config-table tbody tr:hover {
                                    background-color: #f5f5f5;
                                }
                                .cashback-percentage-input {
                                    width: 120px;
                                    padding: 8px 12px;
                                    border: 1px solid #e8e8e8;
                                    border-radius: 6px;
                                    font-size: 14px;
                                }
                                .btn-save {
                                    background-color: #7367F0 !important;
                                    color: white;
                                    padding: 8px 16px;
                                    border: none;
                                    border-radius: 6px;
                                    cursor: pointer;
                                    font-weight: 600;
                                    transition: all 0.3s ease;
                                }
                                .btn-save:hover {
                                    background-color: #5a54d1 !important;
                                    transform: translateY(-2px);
                                    box-shadow: 0 4px 12px rgba(115, 103, 240, 0.4);
                                }
                            </style>

                            <div class="table-responsive">
                                <table class="cashback-config-table">
                                    <thead>
                                        <tr>
                                            <th style="width: 40%;">Restaurant Name</th>
                                            <th style="width: 30%;">Cashback Percentage (%)</th>
                                            <th style="width: 20%;">Type</th>
                                            <th style="width: 10%;">Action</th>
                                        </tr>
                                    </thead>
                                    <tbody id="cashback-config-body">
                                        <?php
                                        // Auto-create table if not exists
                                        $mysqli->query("CREATE TABLE IF NOT EXISTS tbl_cashback_config (
                                            id INT PRIMARY KEY AUTO_INCREMENT,
                                            rest_id INT,
                                            restaurant_name VARCHAR(255),
                                            cashback_percentage DECIMAL(5,2) NOT NULL DEFAULT 10,
                                            is_default TINYINT(1) DEFAULT 0,
                                            status INT DEFAULT 1,
                                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                            updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
                                        )");

                                        // Insert default rows if table is empty
                                        $count = $mysqli->query("SELECT COUNT(*) as cnt FROM tbl_cashback_config")->fetch_assoc();
                                        if($count['cnt'] == 0) {
                                            $mysqli->query("INSERT INTO tbl_cashback_config (rest_id, restaurant_name, cashback_percentage, is_default) VALUES
                                                (NULL, 'Zippy Caffe', 20, 0),
                                                (NULL, 'Other Restaurants', 10, 1)
                                            ");
                                        }

                                        // Fetch all restaurants for dropdown
                                        $all_restaurants = [];
                                        $rest_result = $mysqli->query("SELECT id, title FROM rest_details WHERE status = 1 ORDER BY title ASC");
                                        while($r = $rest_result->fetch_assoc()) {
                                            $all_restaurants[] = $r;
                                        }

                                        $configs = $mysqli->query("SELECT * FROM tbl_cashback_config ORDER BY is_default ASC, id ASC");
                                        while($config = $configs->fetch_assoc()) {
                                            $type = $config['is_default'] ? 'Default (Other Restaurants)' : 'Specific Restaurant';
                                            ?>
                                            <tr>
                                                <td>
                                                    <?php if($config['is_default']): ?>
                                                        <strong>Other Restaurants</strong>
                                                        <small class="d-block text-muted">All restaurants without specific cashback</small>
                                                    <?php else: ?>
                                                        <select class="form-control cashback-rest-select"
                                                                data-id="<?php echo $config['id']; ?>"
                                                                style="border-radius:6px; border:1px solid #e8e8e8; padding:8px 12px; font-size:14px; max-width:260px;">
                                                            <option value="">-- Select Restaurant --</option>
                                                            <?php foreach($all_restaurants as $rest): ?>
                                                                <option value="<?php echo $rest['id']; ?>"
                                                                    <?php echo ($config['rest_id'] == $rest['id']) ? 'selected' : ''; ?>>
                                                                    <?php echo htmlspecialchars($rest['title']); ?>
                                                                </option>
                                                            <?php endforeach; ?>
                                                        </select>
                                                    <?php endif; ?>
                                                </td>
                                                <td>
                                                    <input type="number" class="cashback-percentage-input cashback-input"
                                                           data-id="<?php echo $config['id']; ?>"
                                                           value="<?php echo $config['cashback_percentage']; ?>"
                                                           min="0" max="100" step="0.01" placeholder="0.00">
                                                    %
                                                </td>
                                                <td>
                                                    <span class="badge <?php echo $config['is_default'] ? 'badge-info' : 'badge-success'; ?>">
                                                        <?php echo $type; ?>
                                                    </span>
                                                </td>
                                                <td>
                                                    <button class="btn-save btn-update-cashback"
                                                            data-id="<?php echo $config['id']; ?>"
                                                            data-is-default="<?php echo $config['is_default']; ?>">
                                                        Save
                                                    </button>
                                                </td>
                                            </tr>
                                            <?php
                                        }
                                        ?>
                                    </tbody>
                                </table>
                            </div>

                            <div style="margin-top: 24px; padding-top: 24px; border-top: 1px solid #f0f0f0;">
                                <h5 style="font-weight: 700; color: #1a1a1a; margin-bottom: 16px;">How Cashback Works</h5>
                                <ul style="margin: 0; padding-left: 20px; line-height: 1.8; color: #6b7280;">
                                    <li>When a customer places an order, cashback is automatically calculated based on the restaurant's percentage</li>
                                    <li>Cashback amount = Order Total × (Cashback % / 100)</li>
                                    <li>Customers can view and redeem their cashback balance</li>
                                    <li>Different restaurants can have different cashback percentages</li>
                                    <li>Use the "Default (Other Restaurants)" row to set cashback for all restaurants without specific settings</li>
                                </ul>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php';?>

    <script>
    $(document).ready(function() {
        // Update cashback percentage
        $('.btn-update-cashback').click(function() {
            const id = $(this).data('id');
            const isDefault = $(this).data('is-default');
            const $row = $(this).closest('tr');
            const percentage = $row.find('.cashback-input').val();

            if(percentage === '' || percentage < 0 || percentage > 100) {
                toastr.error('Please enter a valid percentage (0-100)', 'Error');
                return;
            }

            const payload = {
                id: id,
                cashback_percentage: parseFloat(percentage)
            };

            // If specific restaurant row, also send rest_id
            if(!isDefault || isDefault == '0') {
                const $select = $row.find('.cashback-rest-select');
                const restId = $select.val();
                const restName = $select.find('option:selected').text();

                if(!restId) {
                    toastr.error('Please select a restaurant!', 'Error');
                    return;
                }

                payload.rest_id = parseInt(restId);
                payload.restaurant_name = restName;
            }

            $.ajax({
                url: 'api/update_cashback_config.php',
                type: 'POST',
                contentType: 'application/json',
                data: JSON.stringify(payload),
                success: function(response) {
                    if(response.ResponseCode == '200') {
                        toastr.success('Cashback settings saved successfully!', 'Success');
                    } else {
                        toastr.error(response.ResponseMsg, 'Error');
                    }
                },
                error: function() {
                    toastr.error('Error saving cashback settings', 'Error');
                }
            });
        });
    });
    </script>

</body>
</html>
