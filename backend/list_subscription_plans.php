<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-12">
                    <div class="fz-page-header">
                        <div>
                            <h4>Tiffin Subscription Plans List</h4>
                            <p>View and manage all your subscription plans</p>
                        </div>
                        <a href="add_subscription_plan.php" class="btn-fz-primary">
                            <i class="fa fa-plus"></i> Add New Plan
                        </a>
                    </div>
                    <div class="fz-card">
                        <div class="fz-card-body">
                            <div class="table-responsive">
                                <table id="example" class="fz-table w-100">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Plan Title</th>
                                            <th>Description</th>
                                            <th>Days</th>
                                            <th>Total Items</th>
                                            <th>Total Price</th>
                                            <th>Status</th>
                                            <th>Created</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $restaurant_id = $sdata['id'];
                                        $stmt = $mysqli->query("
                                            SELECT tsp.*, COUNT(tspi.id) AS total_items
                                            FROM tiffin_subscription_plans tsp
                                            LEFT JOIN tiffin_subscription_plan_items tspi ON tsp.id = tspi.plan_id
                                            WHERE tsp.restaurant_id = $restaurant_id
                                            GROUP BY tsp.id
                                            ORDER BY tsp.id DESC
                                        ");

                                        $i = 0;
                                        while($row = $stmt->fetch_assoc()) {
                                            $i = $i + 1;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            
                                            <td class="align-middle">
                                                <strong><?php echo htmlspecialchars($row['title']); ?></strong>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php echo htmlspecialchars(substr($row['description'], 0, 40)); ?>...
                                            </td>
                                            
                                            <td class="align-middle">
                                                <span class="fz-badge-info"><?php echo $row['days']; ?> Days</span>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php echo $row['total_items']; ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                ₹<?php echo number_format($row['total_price'], 2); ?>
                                            </td>
                                            
                                            <?php if($row['status'] == 1) { ?>
                                                <td><div class="fz-badge-success">Active</div></td>
                                            <?php } else { ?>
                                                <td><div class="fz-badge-danger">Inactive</div></td>
                                            <?php } ?>
                                            
                                            <td class="align-middle">
                                                <?php echo date('M d, Y', strtotime($row['created_at'])); ?>
                                            </td>
                                            
                                            <td style="display: flex; gap: 8px; align-items: center;">
                                                <a href="edit_subscription_plan.php?id=<?php echo $row['id']; ?>"
                                                   style="display:inline-flex;align-items:center;justify-content:center;width:38px;height:38px;background-color:#7367F0;border-radius:6px;color:#fff;text-decoration:none;transition:all 0.3s ease;"
                                                   onmouseover="this.style.backgroundColor='#5a54d1';this.style.transform='translateY(-2px)'"
                                                   onmouseout="this.style.backgroundColor='#7367F0';this.style.transform='translateY(0)'"
                                                   title="Edit Plan">
                                                    <i class="fa fa-edit" style="font-size:15px;"></i>
                                                </a>
                                                <a href="view_subscription_plan.php?id=<?php echo $row['id']; ?>"
                                                   style="display:inline-flex;align-items:center;justify-content:center;width:38px;height:38px;background-color:#7367F0;border-radius:6px;color:#fff;text-decoration:none;transition:all 0.3s ease;"
                                                   onmouseover="this.style.backgroundColor='#5a54d1';this.style.transform='translateY(-2px)'"
                                                   onmouseout="this.style.backgroundColor='#7367F0';this.style.transform='translateY(0)'"
                                                   title="View Plan">
                                                    <i class="fa fa-eye" style="font-size:15px;"></i>
                                                </a>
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

    <?php include 'include/eatgft.php';?>
</body>
</html>
