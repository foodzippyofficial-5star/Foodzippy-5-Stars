<?php 
include 'include/main_header.php';
?>

<style>
    .membership-plan-table {
        min-width: 980px;
        border-collapse: separate;
        border-spacing: 0;
        margin-bottom: 0;
    }

    .membership-plan-table thead {
        display: table-header-group !important;
    }

    .membership-plan-table thead tr {
        display: table-row !important;
    }

    .membership-plan-table thead th {
        background: #7367F0 !important;
        color: #fff !important;
        border: none !important;
        padding: 16px 14px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
        vertical-align: middle;
        font-size: 13px;
    }

    .membership-plan-table tbody tr {
        border-bottom: 1px solid #f0f0f0 !important;
        transition: background-color 0.2s ease;
    }

    .membership-plan-table tbody tr:hover {
        background-color: #f8f7fa !important;
    }

    .membership-plan-table tbody tr:last-child {
        border-bottom: none !important;
    }

    .membership-plan-table tbody td {
        padding: 16px 14px !important;
        vertical-align: middle;
        border: none !important;
    }

    .membership-plan-table th:nth-child(1) { min-width: 70px; }
    .membership-plan-table th:nth-child(2) { min-width: 270px; }
    .membership-plan-table th:nth-child(3) { min-width: 130px; }
    .membership-plan-table th:nth-child(4) { min-width: 170px; }
    .membership-plan-table th:nth-child(5) { min-width: 170px; }
    .membership-plan-table th:nth-child(6) { min-width: 120px; }
    .membership-plan-table th:nth-child(7) { min-width: 270px; }

    .membership-plan-title strong {
        display: block;
        margin-bottom: 3px;
        line-height: 1.2;
    }

    .membership-plan-title small {
        display: block;
        line-height: 1.2;
    }

    .membership-plan-price del {
        margin-left: 6px;
    }

    .membership-plan-actions {
        white-space: normal !important;
        display: flex !important;
        flex-direction: row !important;
        gap: 8px !important;
        align-items: center !important;
        flex-wrap: wrap !important;
        justify-content: flex-start !important;
        min-width: 250px !important;
        padding: 0 !important;
    }

    .membership-plan-actions > a,
    .membership-plan-actions > .btn,
    .membership-plan-actions > button {
        margin: 0 !important;
        display: inline-flex !important;
        flex-shrink: 0 !important;
    }

    .membership-plan-actions .btn,
    .membership-plan-actions a {
        padding: 8px 14px !important;
        font-size: 13px !important;
        font-weight: 500;
        border-radius: 6px !important;
        border: none !important;
        transition: all 0.3s ease !important;
        text-decoration: none !important;
        display: inline-flex !important;
        align-items: center !important;
        justify-content: center !important;
        gap: 6px !important;
        min-width: 42px !important;
        min-height: 42px !important;
    }

    .membership-plan-actions .btn-info,
    .membership-plan-actions a.btn-info {
        background-color: #00CFE8 !important;
        color: white !important;
    }

    .membership-plan-actions .btn-info:hover,
    .membership-plan-actions a.btn-info:hover {
        background-color: #00b8c7 !important;
        transform: translateY(-2px) !important;
        box-shadow: 0 4px 12px rgba(0, 207, 232, 0.3) !important;
    }

    .membership-plan-actions .btn-fz-danger,
    .membership-plan-actions .btn-danger {
        background-color: #EA5455 !important;
        color: white !important;
    }

    .membership-plan-actions .btn-fz-danger:hover,
    .membership-plan-actions .btn-danger:hover {
        background-color: #d94344 !important;
        transform: translateY(-2px) !important;
        box-shadow: 0 4px 12px rgba(234, 84, 85, 0.3) !important;
    }

    .membership-plan-actions .btn-xs {
        padding: 8px 14px !important;
        font-size: 13px !important;
    }
</style>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body" style="padding: 2rem;">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header" style="margin-bottom: 2rem;">
                        <div>
                            <h4 style="font-size: 24px; font-weight: 700; color: #1a1a1a; margin: 0 0 0.5rem 0;">Membership Plans</h4>
                            <p style="color: #9095a8; margin: 0; font-size: 14px;">View and manage all your membership plans</p>
                        </div>
                    </div>
                    <div class="fz-card" style="border-radius: 12px; box-shadow: 0 4px 24px rgba(34, 41, 47, 0.1); border: none; overflow: hidden;">
                        <div class="fz-card-body" style="padding: 24px;">
                            <div class="table-responsive">
                                <table class="fz-table w-100 membership-plan-table" style="border-collapse: collapse;">
                                    <thead>
                                        <tr>
                                            <th>#</th>
                                            <th>Plan Name</th>
                                            <th>Duration</th>
                                            <th>Pricing</th>
                                            <th>Discount</th>
                                            <th>Status</th>
                                            <th>Actions</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $plans = $mysqli->query("SELECT * FROM membership_plans ORDER BY sort_order ASC, id DESC");
                                        while($plan = $plans->fetch_assoc()) {
                                        ?>
                                        <tr style="background: linear-gradient(90deg, <?php echo $plan['color_start']; ?>20 0%, <?php echo $plan['color_end']; ?>20 100%);">
                                            <td><?php echo $plan['id']; ?></td>
                                            <td class="membership-plan-title">
                                                <strong><?php echo htmlspecialchars($plan['plan_name']); ?></strong><br>
                                                <small class="text-muted"><?php echo htmlspecialchars($plan['plan_subtitle']); ?></small>
                                            </td>
                                            <td>
                                                <span class="badge badge-info"><?php echo $plan['duration_months']; ?> Months</span>
                                            </td>
                                            <td class="membership-plan-price">
                                                <strong class="text-success">₹<?php echo number_format($plan['offer_price'], 2); ?></strong>
                                                <small class="text-muted"><del>₹<?php echo number_format($plan['original_price'], 2); ?></del></small><br>
                                                <span class="badge badge-success">Save ₹<?php echo number_format($plan['savings'], 2); ?></span>
                                            </td>
                                            <td>
                                                <?php if($plan['discount_percentage']) { ?>
                                                <span class="badge badge-warning"><?php echo $plan['discount_percentage']; ?>% OFF</span><br>
                                                <?php } ?>
                                                <?php if($plan['free_delivery']) { ?>
                                                <span class="badge badge-info">Free Delivery</span>
                                                <?php } ?>
                                            </td>
                                            <td>
                                                <?php if($plan['status'] == 1) { ?>
                                                <span class="badge badge-success">Active</span>
                                                <?php } else { ?>
                                                <span class="badge badge-secondary">Inactive</span>
                                                <?php } ?>
                                            </td>
                                            <td class="membership-plan-actions">
                                                <a href="edit_membership_plan.php?id=<?php echo $plan['id']; ?>" class="btn btn-info btn-xs">
                                                    <i class="fa fa-edit"></i> Edit
                                                </a>
                                                <a href="manage_benefits.php?plan_id=<?php echo $plan['id']; ?>" class="btn-fz-primary btn-xs">
                                                    <i class="fa fa-list"></i> Benefits
                                                </a>
                                                <button class="btn-fz-danger btn-xs" onclick="deletePlan(<?php echo $plan['id']; ?>)">
                                                    <i class="fa fa-trash"></i>
                                                </button>
                                            </td>
                                        </tr>
                                        <?php } ?>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <script>
    function deletePlan(id) {
        if(confirm('Are you sure you want to delete this plan?')) {
            $.post('api/delete_membership_plan.php', {id: id}, function(response) {
                if(response.ResponseCode == '200') {
                    toastr.success('Plan deleted successfully!');
                    setTimeout(function(){ location.reload(); }, 1500);
                } else {
                    toastr.error(response.ResponseMsg);
                }
            }, 'json');
        }
    }
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
