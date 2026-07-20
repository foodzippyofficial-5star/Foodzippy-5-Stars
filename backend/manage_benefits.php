<?php 
include 'include/main_header.php';

$plan_id = isset($_GET['plan_id']) ? intval($_GET['plan_id']) : 0;

if($plan_id == 0) {
    header('Location: list_membership_plans.php');
    exit;
}

// Get plan details
$plan = $mysqli->query("SELECT * FROM membership_plans WHERE id = $plan_id")->fetch_assoc();

if(!$plan) {
    header('Location: list_membership_plans.php');
    exit;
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
                        <h4>Manage Benefits - <?php echo htmlspecialchars($plan['plan_name']); ?></h4>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="list_membership_plans.php">Plans</a></li>
                        <li class="breadcrumb-item active">Benefits</li>
                    </ol>
                </div>
            </div>

            <!-- Add New Benefit -->
            <div class="row">
                <div class="col-xl-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Add New Benefit</h4>
                        </div>
                        <div class="card-body">
                            <form method="post">
                                <div class="row">
                                   <!-- In the Add New Benefit form section -->
                                    <div class="form-group col-md-3">
                                        <label><span class="text-danger">*</span> Category</label>
                                        <select class="form-control" name="category" required>
                                            <option value="">Select Category</option>
                                            <option value="Dine-in">🍽️ Dine-in</option>
                                            <option value="Take-away">🛍️ Take-away</option>
                                            <option value="Food Delivery">🚚 Food Delivery</option>
                                            <option value="Subscription">📅 Subscription</option>
                                            <option value="Drive-thru">🚗 Drive-thru</option>
                                        </select>
                                    </div>


                                    <div class="form-group col-md-3">
                                        <label><span class="text-danger">*</span> Benefit Title</label>
                                        <input type="text" class="form-control" name="title" placeholder="Unlimited free deliveries" required>
                                    </div>

                                    <div class="form-group col-md-3">
                                        <label>Description</label>
                                        <input type="text" class="form-control" name="description" placeholder="On orders above ₹149">
                                    </div>

                                    <div class="form-group col-md-2">
                                        <label>Icon (Emoji)</label>
                                        <input type="text" class="form-control" name="icon" placeholder="🍕" maxlength="10">
                                    </div>

                                    <div class="form-group col-md-1">
                                        <label>&nbsp;</label>
                                        <button type="submit" name="add_benefit" class="btn btn-primary btn-block">
                                            <i class="fa fa-plus"></i> Add
                                        </button>
                                    </div>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Benefits List by Category -->
            <?php 
            $categories = ['Dine-in', 'Take-away', 'Food Delivery', 'Subscription', 'Drive-thru'];

            // Also include any legacy/custom categories already present in DB so nothing is hidden.
            $existing_categories = $mysqli->query("SELECT DISTINCT category FROM membership_benefits WHERE plan_id = $plan_id");
            if($existing_categories) {
                while($ec = $existing_categories->fetch_assoc()) {
                    $cat_name = trim((string)$ec['category']);
                    if($cat_name !== '' && !in_array($cat_name, $categories, true)) {
                        $categories[] = $cat_name;
                    }
                }
            }

            foreach($categories as $category) {
                $benefits = $mysqli->query("SELECT * FROM membership_benefits WHERE plan_id = $plan_id AND category = '$category' ORDER BY sort_order ASC");
                
                if($benefits->num_rows > 0) {
            ?>
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title"><?php echo $category; ?> Benefits</h4>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table class="table table-striped">
                                    <thead>
                                        <tr>
                                            <th width="50">Icon</th>
                                            <th>Title</th>
                                            <th>Description</th>
                                            <th width="100">Sort Order</th>
                                            <th width="150">Actions</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php while($benefit = $benefits->fetch_assoc()) { ?>
                                        <tr>
                                            <td style="font-size: 24px;"><?php echo $benefit['icon']; ?></td>
                                            <td><strong><?php echo htmlspecialchars($benefit['title']); ?></strong></td>
                                            <td><?php echo htmlspecialchars($benefit['description']); ?></td>
                                            <td>
                                                <input type="number" class="form-control form-control-sm" value="<?php echo $benefit['sort_order']; ?>" 
                                                       onchange="updateOrder(<?php echo $benefit['id']; ?>, this.value)">
                                            </td>
                                            <td>
                                                <button class="btn btn-info btn-xs" onclick="editBenefit(<?php echo $benefit['id']; ?>)">
                                                    <i class="fa fa-edit"></i>
                                                </button>
                                                <button class="btn btn-danger btn-xs" onclick="deleteBenefit(<?php echo $benefit['id']; ?>)">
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
            <?php 
                }
            } 
            ?>

            <div class="row">
                <div class="col-12">
                    <a href="list_membership_plans.php" class="btn btn-secondary">
                        <i class="fa fa-arrow-left"></i> Back to Plans
                    </a>
                </div>
            </div>
        </div>
    </div>

    <?php 
    if(isset($_POST['add_benefit'])) {
        $category = mysqli_real_escape_string($mysqli, $_POST['category']);
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $description = mysqli_real_escape_string($mysqli, $_POST['description']);
        $icon = mysqli_real_escape_string($mysqli, $_POST['icon']);

        // Prevent duplicate titles in the same plan/category (case-insensitive).
        $dup_stmt = $mysqli->prepare("SELECT id FROM membership_benefits WHERE plan_id = ? AND category = ? AND LOWER(TRIM(title)) = LOWER(TRIM(?)) LIMIT 1");
        $dup_stmt->bind_param("iss", $plan_id, $category, $title);
        $dup_stmt->execute();
        $dup_result = $dup_stmt->get_result();

        if($dup_result && $dup_result->num_rows > 0) {
            ?>
            <script>
            $(document).ready(function() {
                toastr.error("Benefit title already exists in this category.", "Duplicate Benefit");
            });
            </script>
            <?php
        } else {
        
        // Get max sort order
        $max_order = $mysqli->query("SELECT MAX(sort_order) as max_order FROM membership_benefits WHERE plan_id = $plan_id")->fetch_assoc();
        $sort_order = ($max_order['max_order'] ?? 0) + 1;
        
        $insert = $mysqli->prepare("INSERT INTO membership_benefits (plan_id, category, title, description, icon, sort_order) VALUES (?, ?, ?, ?, ?, ?)");
        $insert->bind_param("issssi", $plan_id, $category, $title, $description, $icon, $sort_order);
        
        if($insert->execute()) {
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Benefit added successfully!", "Success");
                setTimeout(function(){ location.reload(); }, 1500);
            });
            </script>
            <?php
        }
        }
    }
    ?>

    <script>
    function updateOrder(id, order) {
        $.post('api/update_benefit_order.php', {id: id, sort_order: order}, function(response) {
            if(response.ResponseCode == '200') {
                toastr.success('Order updated!');
            }
        }, 'json');
    }

    function deleteBenefit(id) {
        if(confirm('Delete this benefit?')) {
            $.post('api/delete_benefit.php', {id: id}, function(response) {
                if(response.ResponseCode == '200') {
                    toastr.success('Benefit deleted!');
                    setTimeout(function(){ location.reload(); }, 1500);
                }
            }, 'json');
        }
    }

    function editBenefit(id) {
        // You can implement edit modal here
        window.location.href = 'edit_benefit.php?id=' + id;
    }
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
