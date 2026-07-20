<?php 
include 'include/main_header.php';

$benefit_id = isset($_GET['id']) ? intval($_GET['id']) : 0;

if($benefit_id == 0) {
    header('Location: list_membership_plans.php');
    exit;
}

// Get benefit details
$benefit = $mysqli->query("SELECT * FROM membership_benefits WHERE id = $benefit_id")->fetch_assoc();

if(!$benefit) {
    header('Location: list_membership_plans.php');
    exit;
}

$plan_id = $benefit['plan_id'];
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
                        <h4>Edit Benefit</h4>
                    </div>
                </div>
                <div class="col-sm-6 p-md-0 justify-content-sm-end mt-2 mt-sm-0 d-flex">
                    <ol class="breadcrumb">
                        <li class="breadcrumb-item"><a href="dashboard.php">Dashboard</a></li>
                        <li class="breadcrumb-item"><a href="list_membership_plans.php">Plans</a></li>
                        <li class="breadcrumb-item"><a href="manage_benefits.php?plan_id=<?php echo $plan_id; ?>">Benefits</a></li>
                        <li class="breadcrumb-item active">Edit Benefit</li>
                    </ol>
                </div>
            </div>

            <div class="row">
                <div class="col-xl-8">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Edit Benefit Details</h4>
                        </div>
                        <div class="card-body">
                            <form method="post">
                                <div class="row">
                                    <!-- Category -->
                                    <div class="form-group col-md-6">
                                        <label><span class="text-danger">*</span> Category</label>
                                        <select class="form-control" name="category" required>
                                            <option value="">Select Category</option>
                                            <option value="Dine-in" <?php echo ($benefit['category'] == 'Dine-in') ? 'selected' : ''; ?>>🍽️ Dine-in</option>
                                            <option value="Take-away" <?php echo ($benefit['category'] == 'Take-away') ? 'selected' : ''; ?>>🛍️ Take-away</option>
                                            <option value="Food Delivery" <?php echo ($benefit['category'] == 'Food Delivery') ? 'selected' : ''; ?>>🚚 Food Delivery</option>
                                            <option value="Subscription" <?php echo ($benefit['category'] == 'Subscription') ? 'selected' : ''; ?>>📅 Subscription</option>
                                            <option value="Drive-thru" <?php echo ($benefit['category'] == 'Drive-thru') ? 'selected' : ''; ?>>🚗 Drive-thru</option>
                                        </select>
                                    </div>

                                    <!-- Icon -->
                                    <div class="form-group col-md-6">
                                        <label>Icon (Emoji)</label>
                                        <input type="text" class="form-control" name="icon" value="<?php echo htmlspecialchars($benefit['icon']); ?>" placeholder="🍕" maxlength="10">
                                        <small class="text-muted">Copy emoji from <a href="https://emojipedia.org" target="_blank">Emojipedia</a></small>
                                    </div>

                                    <!-- Title -->
                                    <div class="form-group col-md-12">
                                        <label><span class="text-danger">*</span> Benefit Title</label>
                                        <input type="text" class="form-control" name="title" value="<?php echo htmlspecialchars($benefit['title']); ?>" placeholder="Unlimited free deliveries" required>
                                    </div>

                                    <!-- Description -->
                                    <div class="form-group col-md-12">
                                        <label>Description</label>
                                        <input type="text" class="form-control" name="description" value="<?php echo htmlspecialchars($benefit['description']); ?>" placeholder="On orders above ₹149">
                                    </div>

                                    <!-- Sort Order -->
                                    <div class="form-group col-md-6">
                                        <label>Sort Order</label>
                                        <input type="number" class="form-control" name="sort_order" value="<?php echo $benefit['sort_order']; ?>">
                                        <small class="text-muted">Lower number appears first</small>
                                    </div>
                                </div>

                                <div class="form-group">
                                    <button type="submit" name="update_benefit" class="btn btn-primary">
                                        <i class="fa fa-save"></i> Update Benefit
                                    </button>
                                    <a href="manage_benefits.php?plan_id=<?php echo $plan_id; ?>" class="btn btn-secondary">
                                        <i class="fa fa-arrow-left"></i> Back
                                    </a>
                                </div>
                            </form>
                        </div>
                    </div>
                </div>

                <!-- Preview Card -->
                <div class="col-xl-4">
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Preview</h4>
                        </div>
                        <div class="card-body">
                            <div class="benefit-preview" style="padding: 15px; border: 1px solid #eee; border-radius: 8px; background: #f9f9f9;">
                                <div style="display: flex; align-items: center; margin-bottom: 15px;">
                                    <span id="preview-icon" style="font-size: 40px; margin-right: 15px;"><?php echo $benefit['icon']; ?></span>
                                    <div>
                                        <h5 id="preview-title" style="margin: 0; font-size: 16px; font-weight: 600;"><?php echo htmlspecialchars($benefit['title']); ?></h5>
                                        <p id="preview-description" style="margin: 5px 0 0 0; font-size: 14px; color: #999;"><?php echo htmlspecialchars($benefit['description']); ?></p>
                                    </div>
                                </div>
                                <span class="badge badge-info" id="preview-category"><?php echo $benefit['category']; ?></span>
                            </div>
                        </div>
                    </div>

                    <!-- Category Icons Guide -->
                    <div class="card">
                        <div class="card-header">
                            <h4 class="card-title">Recommended Icons by Category</h4>
                        </div>
                        <div class="card-body">
                            <div class="category-icons">
                                <h6 class="text-primary">🍽️ Dine-in</h6>
                                <div style="font-size: 24px; margin-bottom: 15px;">
                                    <span onclick="setIcon('🍽️')" style="cursor: pointer; margin: 5px;" title="Plate">🍽️</span>
                                    <span onclick="setIcon('🍴')" style="cursor: pointer; margin: 5px;" title="Fork & Knife">🍴</span>
                                    <span onclick="setIcon('🥘')" style="cursor: pointer; margin: 5px;" title="Food">🥘</span>
                                    <span onclick="setIcon('🎉')" style="cursor: pointer; margin: 5px;" title="Party">🎉</span>
                                    <span onclick="setIcon('⭐')" style="cursor: pointer; margin: 5px;" title="Star">⭐</span>
                                </div>

                                <h6 class="text-success">🛍️ Take-away</h6>
                                <div style="font-size: 24px; margin-bottom: 15px;">
                                    <span onclick="setIcon('🛍️')" style="cursor: pointer; margin: 5px;" title="Shopping Bag">🛍️</span>
                                    <span onclick="setIcon('📦')" style="cursor: pointer; margin: 5px;" title="Package">📦</span>
                                    <span onclick="setIcon('🍱')" style="cursor: pointer; margin: 5px;" title="Bento">🍱</span>
                                    <span onclick="setIcon('🥡')" style="cursor: pointer; margin: 5px;" title="Takeout">🥡</span>
                                    <span onclick="setIcon('🎁')" style="cursor: pointer; margin: 5px;" title="Gift">🎁</span>
                                </div>

                                <h6 class="text-info">🚚 Food Delivery</h6>
                                <div style="font-size: 24px; margin-bottom: 15px;">
                                    <span onclick="setIcon('🚚')" style="cursor: pointer; margin: 5px;" title="Delivery Truck">🚚</span>
                                    <span onclick="setIcon('🏍️')" style="cursor: pointer; margin: 5px;" title="Bike">🏍️</span>
                                    <span onclick="setIcon('⚡')" style="cursor: pointer; margin: 5px;" title="Fast">⚡</span>
                                    <span onclick="setIcon('🚀')" style="cursor: pointer; margin: 5px;" title="Rocket">🚀</span>
                                    <span onclick="setIcon('💨')" style="cursor: pointer; margin: 5px;" title="Fast">💨</span>
                                </div>

                                <h6 class="text-warning">📅 Subscription</h6>
                                <div style="font-size: 24px; margin-bottom: 15px;">
                                    <span onclick="setIcon('📅')" style="cursor: pointer; margin: 5px;" title="Calendar">📅</span>
                                    <span onclick="setIcon('♻️')" style="cursor: pointer; margin: 5px;" title="Recurring">♻️</span>
                                    <span onclick="setIcon('🔄')" style="cursor: pointer; margin: 5px;" title="Repeat">🔄</span>
                                    <span onclick="setIcon('📆')" style="cursor: pointer; margin: 5px;" title="Calendar">📆</span>
                                    <span onclick="setIcon('⏰')" style="cursor: pointer; margin: 5px;" title="Clock">⏰</span>
                                </div>

                                <h6 class="text-danger">🚗 Drive-thru</h6>
                                <div style="font-size: 24px; margin-bottom: 15px;">
                                    <span onclick="setIcon('🚗')" style="cursor: pointer; margin: 5px;" title="Car">🚗</span>
                                    <span onclick="setIcon('🚘')" style="cursor: pointer; margin: 5px;" title="Car Front">🚘</span>
                                    <span onclick="setIcon('🏎️')" style="cursor: pointer; margin: 5px;" title="Race Car">🏎️</span>
                                    <span onclick="setIcon('🚙')" style="cursor: pointer; margin: 5px;" title="SUV">🚙</span>
                                    <span onclick="setIcon('⚡')" style="cursor: pointer; margin: 5px;" title="Fast">⚡</span>
                                </div>

                                <h6 class="text-secondary">💰 General Benefits</h6>
                                <div style="font-size: 24px;">
                                    <span onclick="setIcon('💰')" style="cursor: pointer; margin: 5px;" title="Money">💰</span>
                                    <span onclick="setIcon('💎')" style="cursor: pointer; margin: 5px;" title="Diamond">💎</span>
                                    <span onclick="setIcon('🏆')" style="cursor: pointer; margin: 5px;" title="Trophy">🏆</span>
                                    <span onclick="setIcon('🎯')" style="cursor: pointer; margin: 5px;" title="Target">🎯</span>
                                    <span onclick="setIcon('✨')" style="cursor: pointer; margin: 5px;" title="Sparkles">✨</span>
                                    <span onclick="setIcon('🔥')" style="cursor: pointer; margin: 5px;" title="Fire">🔥</span>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php 
    if(isset($_POST['update_benefit'])) {
        $category = mysqli_real_escape_string($mysqli, $_POST['category']);
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $description = mysqli_real_escape_string($mysqli, $_POST['description']);
        $icon = mysqli_real_escape_string($mysqli, $_POST['icon']);
        $sort_order = intval($_POST['sort_order']);
        
        $update = $mysqli->prepare("UPDATE membership_benefits SET category = ?, title = ?, description = ?, icon = ?, sort_order = ? WHERE id = ?");
        $update->bind_param("ssssii", $category, $title, $description, $icon, $sort_order, $benefit_id);
        
        if($update->execute()) {
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Benefit updated successfully!", "Success");
                setTimeout(function(){ window.location.href="manage_benefits.php?plan_id=<?php echo $plan_id; ?>"; }, 2000);
            });
            </script>
            <?php
        } else {
            ?>
            <script>
            $(document).ready(function() {
                toastr.error("Failed to update benefit!", "Error");
            });
            </script>
            <?php
        }
    }
    ?>

    <script>
    // Live preview update
    $('input[name="title"]').on('input', function() {
        $('#preview-title').text($(this).val());
    });

    $('input[name="description"]').on('input', function() {
        $('#preview-description').text($(this).val());
    });

    $('input[name="icon"]').on('input', function() {
        $('#preview-icon').text($(this).val());
    });

    $('select[name="category"]').on('change', function() {
        $('#preview-category').text($(this).val());
    });

    // Set icon from quick selection
    function setIcon(emoji) {
        $('input[name="icon"]').val(emoji);
        $('#preview-icon').text(emoji);
    }
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
