<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized'); 
}

// Get plan data
$plan_id = isset($_GET['id']) ? intval($_GET['id']) : 0;

if($plan_id == 0) {
    header('Location: list_subscription_plans.php');
    exit;
}

$plan_data = $mysqli->query("SELECT * FROM tiffin_subscription_plans WHERE id=$plan_id")->fetch_assoc();

if(!$plan_data) {
    header('Location: list_subscription_plans.php');
    exit;
}

// Get plan items with menu details
$items_query = "SELECT tspi.*, mi.title as item_title, mi.item_img, mi.is_veg, mi.is_egg, mi.price as item_price 
                FROM tiffin_subscription_plan_items tspi 
                LEFT JOIN menu_item mi ON tspi.item_id = mi.id 
                WHERE tspi.plan_id = $plan_id 
                ORDER BY tspi.day_number ASC";
$items_result = $mysqli->query($items_query);
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="row">
                <div class="col-xl-12">
                    <div class="card">
                        <div class="card-header d-flex justify-content-between align-items-center">
                            <h4 class="card-title">View Subscription Plan</h4>
                            <div>
                                <a href="edit_subscription_plan.php?id=<?php echo $plan_id; ?>" class="btn btn-primary btn-sm">
                                    <i class="fa fa-edit"></i> Edit Plan
                                </a>
                                <a href="list_subscription_plans.php" class="btn btn-secondary btn-sm">
                                    <i class="fa fa-arrow-left"></i> Back to List
                                </a>
                            </div>
                        </div>
                        <div class="card-body">
                            
                            <!-- Plan Overview -->
                            <div class="row mb-4">
                                <div class="col-md-12">
                                    <h5 class="h5_set"><i class="fa fa-info-circle"></i> Plan Information</h5>
                                </div>
                                <div class="col-md-6">
                                    <table class="table table-bordered">
                                        <tr>
                                            <th width="40%">Plan Title:</th>
                                            <td><?php echo $plan_data['title']; ?></td>
                                        </tr>
                                        <tr>
                                            <th>Duration:</th>
                                            <td><?php echo $plan_data['days']; ?> Days</td>
                                        </tr>
                                        <tr>
                                            <th>Total Price:</th>
                                            <td><strong>₹<?php echo number_format($plan_data['total_price'], 2); ?></strong></td>
                                        </tr>
                                        <tr>
                                            <th>Price Per Day:</th>
                                            <td>₹<?php echo number_format($plan_data['total_price'] / $plan_data['days'], 2); ?></td>
                                        </tr>
                                    </table>
                                </div>
                                <div class="col-md-6">
                                    <table class="table table-bordered">
                                        <tr>
                                            <th width="40%">Status:</th>
                                            <td>
                                                <?php if($plan_data['status'] == 1) { ?>
                                                    <span class="badge badge-success">Active</span>
                                                <?php } else { ?>
                                                    <span class="badge badge-danger">Inactive</span>
                                                <?php } ?>
                                            </td>
                                        </tr>
                                        <tr>
                                            <th>Created Date:</th>
                                            <td><?php echo date('d M Y, h:i A', strtotime($plan_data['created_at'])); ?></td>
                                        </tr>
                                        <tr>
                                            <th>Last Updated:</th>
                                            <td><?php echo date('d M Y, h:i A', strtotime($plan_data['updated_at'])); ?></td>
                                        </tr>
                                        <tr>
                                            <th>Total Items:</th>
                                            <td><?php echo $items_result->num_rows; ?> Items</td>
                                        </tr>
                                    </table>
                                </div>
                                <div class="col-md-12 mt-3">
                                    <h6><strong>Description:</strong></h6>
                                    <p class="text-muted">
                                        <?php echo $plan_data['description'] ? $plan_data['description'] : 'No description available'; ?>
                                    </p>
                                </div>
                            </div>

                            <hr>

                            <!-- Daily Menu Items -->
                            <div class="row">
                                <div class="col-md-12">
                                    <h5 class="h5_set"><i class="fa fa-calendar"></i> Daily Menu Schedule (<?php echo $plan_data['days']; ?> Days)</h5>
                                </div>
                                <div class="col-md-12">
                                    <div class="table-responsive">
                                        <table class="table table-bordered table-striped">
                                            <thead class="bg-primary text-white">
                                                <tr>
                                                    <th width="8%">Day</th>
                                                    <th width="15%">Image</th>
                                                    <th width="25%">Item Name</th>
                                                    <th width="12%">Meal Type</th>
                                                    <th width="10%">Type</th>
                                                    <th width="15%">Price</th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                <?php 
                                                $items_result->data_seek(0); // Reset pointer
                                                $total_items_price = 0;
                                                if($items_result->num_rows > 0) {
                                                    while($item = $items_result->fetch_assoc()) {
                                                        $total_items_price += $item['price'];
                                                ?>
                                                <tr>
                                                    <td class="text-center">
                                                        <span class="badge badge-info" style="font-size: 14px;">Day <?php echo $item['day_number']; ?></span>
                                                    </td>
                                                    <td class="text-center">
                                                        <?php if($item['item_img'] && file_exists($item['item_img'])) { ?>
                                                            <img src="<?php echo $item['item_img']; ?>" alt="<?php echo $item['item_title']; ?>" 
                                                                 style="width: 60px; height: 60px; object-fit: cover; border-radius: 5px;">
                                                        <?php } else { ?>
                                                            <img src="images/no-image.png" alt="No Image" 
                                                                 style="width: 60px; height: 60px; object-fit: cover; border-radius: 5px;">
                                                        <?php } ?>
                                                    </td>
                                                    <td>
                                                        <strong><?php echo $item['item_title']; ?></strong>
                                                    </td>
                                                    <td>
                                                        <span class="badge badge-<?php 
                                                            echo $item['meal_type'] == 'breakfast' ? 'warning' : 
                                                                ($item['meal_type'] == 'lunch' ? 'success' : 'dark'); 
                                                        ?>">
                                                            <?php echo ucfirst($item['meal_type']); ?>
                                                        </span>
                                                    </td>
                                                    <td class="text-center">
                                                        <?php if($item['is_veg'] == 1) { ?>
                                                            <span class="badge badge-success">
                                                                <i class="fa fa-circle"></i> Veg
                                                            </span>
                                                        <?php } elseif($item['is_egg'] == 1) { ?>
                                                            <span class="badge badge-warning">
                                                                <i class="fa fa-circle"></i> Egg
                                                            </span>
                                                        <?php } else { ?>
                                                            <span class="badge badge-danger">
                                                                <i class="fa fa-circle"></i> Non-Veg
                                                            </span>
                                                        <?php } ?>
                                                    </td>
                                                    <td class="text-right">
                                                        <strong>₹<?php echo number_format($item['price'], 2); ?></strong>
                                                    </td>
                                                </tr>
                                                <?php 
                                                    }
                                                } else { 
                                                ?>
                                                <tr>
                                                    <td colspan="6" class="text-center text-muted">No items found in this plan</td>
                                                </tr>
                                                <?php } ?>
                                            </tbody>
                                            <tfoot class="bg-light">
                                                <tr>
                                                    <th colspan="5" class="text-right">Total Plan Price:</th>
                                                    <th class="text-right">₹<?php echo number_format($plan_data['total_price'], 2); ?></th>
                                                </tr>
                                            </tfoot>
                                        </table>
                                    </div>
                                </div>
                            </div>

                            <!-- Summary Cards -->
                            <div class="row mt-4">
                                <div class="col-md-3">
                                    <div class="card bg-primary text-white">
                                        <div class="card-body text-center">
                                            <h3><?php echo $plan_data['days']; ?></h3>
                                            <p class="mb-0">Total Days</p>
                                        </div>
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div class="card bg-success text-white">
                                        <div class="card-body text-center">
                                            <h3><?php echo $items_result->num_rows; ?></h3>
                                            <p class="mb-0">Total Items</p>
                                        </div>
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div class="card bg-warning text-white">
                                        <div class="card-body text-center">
                                            <h3>₹<?php echo number_format($plan_data['total_price'], 0); ?></h3>
                                            <p class="mb-0">Total Price</p>
                                        </div>
                                    </div>
                                </div>
                                <div class="col-md-3">
                                    <div class="card bg-info text-white">
                                        <div class="card-body text-center">
                                            <h3>₹<?php echo number_format($plan_data['total_price'] / $plan_data['days'], 0); ?></h3>
                                            <p class="mb-0">Per Day Cost</p>
                                        </div>
                                    </div>
                                </div>
                            </div>

                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
