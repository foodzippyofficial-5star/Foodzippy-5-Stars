<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized'); 
}

// Get plan data if editing
$plan_data = null;
$plan_items = [];
if(isset($_GET['id'])) {
    $plan_id = intval($_GET['id']);
    $plan_data = $mysqli->query("SELECT * FROM tiffin_subscription_plans WHERE id=$plan_id")->fetch_assoc();
    
    // Get plan items grouped by day
    $items_result = $mysqli->query("SELECT * FROM tiffin_subscription_plan_items WHERE plan_id=$plan_id ORDER BY day_number, meal_type");
    while($row = $items_result->fetch_assoc()) {
        $plan_items[] = $row;
    }
}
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
                        <div class="card-header">
                            <h4 class="card-title">
                                <?php echo $plan_data ? 'Edit Subscription Plan' : 'Create Subscription Plan'; ?>
                            </h4>
                        </div>
                        <div class="card-body">
                            <div class="basic-form">
                                <span style="color:red;">Notes: Select Days → Add Breakfast/Lunch/Dinner (All Optional) → Total auto calculate</span>
                                
                                <form method="post" enctype="multipart/form-data">
                                    <input type="hidden" name="plan_id" value="<?php echo $plan_data ? $plan_data['id'] : ''; ?>">
                                    
                                    <div class="row">
                                        <div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Plan Title</label>
                                            <input type="text" class="form-control" placeholder="Weekly Veg Thali (7 Days)" 
                                                   name="title" value="<?php echo $plan_data ? htmlspecialchars($plan_data['title']) : ''; ?>" required>
                                        </div>
                                        <div class="form-group col-3">
                                            <label><span class="text-danger">*</span> Days</label>
                                            <select name="days" id="days" class="form-control" required onchange="generateRows()">
                                                <option value="">Select Days</option>
                                                <option value="7" <?php echo ($plan_data && $plan_data['days']==7) ? 'selected' : ''; ?>>7 Days (Week)</option>
                                                <option value="15" <?php echo ($plan_data && $plan_data['days']==15) ? 'selected' : ''; ?>>15 Days</option>
                                                <option value="30" <?php echo ($plan_data && $plan_data['days']==30) ? 'selected' : ''; ?>>30 Days (Month)</option>
                                            </select>
                                        </div>
                                        <div class="form-group col-3">
                                            <label>Status</label>
                                            <select name="status" class="form-control">
                                                <option value="1" <?php echo ($plan_data && $plan_data['status']==1) ? 'selected' : ''; ?>>Active</option>
                                                <option value="0" <?php echo ($plan_data && $plan_data['status']==0) ? 'selected' : ''; ?>>Inactive</option>
                                            </select>
                                        </div>
                                        
                                        <div class="form-group col-12">
                                            <label>Description</label>
                                            <textarea class="form-control" rows="3" name="description" placeholder="Plan details..."><?php echo $plan_data ? htmlspecialchars($plan_data['description']) : ''; ?></textarea>
                                        </div>
                                    </div>

                                    <!-- Dynamic Rows Container -->
                                    <div class="form-group">
                                        <h5 class="h5_set"><i class="fas fa-list"></i> Daily Menu Items</h5>
                                        <div id="plan-items-container"></div>
                                    </div>

                                    <div class="row">
                                        <div class="form-group col-6">
                                            <label>Total Price (₹)</label>
                                            <input type="number" class="form-control" id="total_price" name="total_price" 
                                                   value="<?php echo $plan_data ? $plan_data['total_price'] : ''; ?>" readonly>
                                        </div>
                                    </div>

                                    <div class="col-12">
                                        <?php if($plan_data) { ?>
                                            <button type="submit" name="edit_plan" class="btn btn-primary mb-2">Update Plan</button>
                                        <?php } else { ?>
                                            <button type="submit" name="add_plan" class="btn btn-primary mb-2">Create Plan</button>
                                        <?php } ?>
                                        <a href="list_subscription_plans.php" class="btn btn-secondary mb-2">Cancel</a>
                                    </div>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php 
    // Handle Edit
    if(isset($_POST['edit_plan'])) {
        $plan_id = intval($_POST['plan_id']);
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $description = mysqli_real_escape_string($mysqli, $_POST['description']);
        $days = intval($_POST['days']);
        $total_price = floatval($_POST['total_price']);
        $status = intval($_POST['status']);

        $update_query = "UPDATE tiffin_subscription_plans 
                        SET title='$title', description='$description', days='$days', 
                            total_price='$total_price', status='$status' 
                        WHERE id=$plan_id";
        
        $plan_check = $mysqli->query($update_query);

        if($plan_check) {
            // Delete old items
            $mysqli->query("DELETE FROM tiffin_subscription_plan_items WHERE plan_id=$plan_id");
            
            // Insert new items (multiple meals per day)
            if(isset($_POST['items']) && is_array($_POST['items'])) {
                foreach($_POST['items'] as $item) {
                    if(!empty($item['item_id'])) {
                        $item_id = intval($item['item_id']);
                        $day_number = intval($item['day_number']);
                        $meal_type = mysqli_real_escape_string($mysqli, $item['meal_type']);
                        $price = floatval($item['price']);
                        
                        $item_query = "INSERT INTO tiffin_subscription_plan_items (plan_id, day_number, item_id, meal_type, price) 
                                      VALUES ('$plan_id', '$day_number', '$item_id', '$meal_type', '$price')";
                        $mysqli->query($item_query);
                    }
                }
            }
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Subscription Plan Updated Successfully!!", "Success");
                setTimeout(function(){ window.location.href="list_subscription_plans.php"}, 3000);
            });
            </script>
            <?php
        }
    }

    // Handle Add
    if(isset($_POST['add_plan'])) {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $description = mysqli_real_escape_string($mysqli, $_POST['description']);
        $days = intval($_POST['days']);
        $total_price = floatval($_POST['total_price']);
        $status = intval($_POST['status']);
        
        $rid = isset($sdata['id']) ? $sdata['id'] : $_SESSION['rid'];

        $insert_query = "INSERT INTO tiffin_subscription_plans (restaurant_id, title, description, days, total_price, status) 
                        VALUES ('$rid', '$title', '$description', '$days', '$total_price', '$status')";
        
        $plan_check = $mysqli->query($insert_query);
        $plan_id = $mysqli->insert_id;

        if($plan_check && $plan_id > 0 && isset($_POST['items']) && is_array($_POST['items'])) {
            foreach($_POST['items'] as $item) {
                if(!empty($item['item_id'])) {
                    $item_id = intval($item['item_id']);
                    $day_number = intval($item['day_number']);
                    $meal_type = mysqli_real_escape_string($mysqli, $item['meal_type']);
                    $price = floatval($item['price']);
                    
                    $item_query = "INSERT INTO tiffin_subscription_plan_items (plan_id, day_number, item_id, meal_type, price) 
                                  VALUES ('$plan_id', '$day_number', '$item_id', '$meal_type', '$price')";
                    $mysqli->query($item_query);
                }
            }
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Subscription Plan Created Successfully!!", "Success");
                setTimeout(function(){ window.location.href="list_subscription_plans.php"}, 3000);
            });
            </script>
            <?php
        }
    }
    ?>

    <script>
    let menuItems = <?php 
        $rest_id = isset($sdata['id']) ? $sdata['id'] : $_SESSION['rid'];
        $items_query = "SELECT id, title, price FROM menu_item WHERE rid=$rest_id AND status=1 AND is_subscription=1";
        $items = $mysqli->query($items_query);
        $items_array = [];
        while($row = $items->fetch_assoc()) {
            $items_array[] = $row;
        }
        echo json_encode($items_array);
    ?>;

    let existingItems = <?php echo json_encode($plan_items); ?>;
    let itemCounter = 0;

    // Auto-generate on page load for edit mode
    window.addEventListener('DOMContentLoaded', function() {
        const daysSelect = document.getElementById('days');
        if(daysSelect.value) {
            generateRows();
        }
    });

    function generateRows() {
        const days = document.getElementById('days').value;
        const container = document.getElementById('plan-items-container');
        
        if(!days) return;
        
        if(menuItems.length === 0) {
            container.innerHTML = '<div class="alert alert-warning">No subscription menu items found!</div>';
            return;
        }
        
        container.innerHTML = '';
        itemCounter = 0;
        
        for(let i = 1; i <= parseInt(days); i++) {
            // Get existing items for this day
            let dayItems = existingItems.filter(item => item.day_number == i);
            
            let dayHtml = `
                <div class="card mb-3">
                    <div class="card-header bg-light">
                        <h6 class="mb-0"><i class="fas fa-calendar-day"></i> Day ${i}</h6>
                    </div>
                    <div class="card-body" id="day-${i}-meals">
            `;
            
            // If editing and has existing items, populate them
            if(dayItems.length > 0) {
                dayItems.forEach(existingItem => {
                    dayHtml += createMealRow(i, existingItem.meal_type, itemCounter++, existingItem.item_id, existingItem.price);
                });
            } else {
                // New plan - start with breakfast
                dayHtml += createMealRow(i, 'breakfast', itemCounter++);
            }
            
            dayHtml += `
                    </div>
                    <div class="card-footer bg-light">
                        <button type="button" class="btn btn-sm btn-outline-primary" onclick="addMeal(${i}, 'breakfast')">
                            ☕ Add Breakfast
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-warning" onclick="addMeal(${i}, 'lunch')">
                            🍽️ Add Lunch
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-success" onclick="addMeal(${i}, 'dinner')">
                            🌙 Add Dinner
                        </button>
                    </div>
                </div>
            `;
            
            container.innerHTML += dayHtml;
        }
        
        calculateTotal();
    }

    function createMealRow(day, mealType, index, selectedItemId = '', itemPrice = 0) {
        const mealIcons = {
            'breakfast': '☕',
            'lunch': '🍽️',
            'dinner': '🌙'
        };
        
        return `
            <div class="row mb-2 align-items-center meal-item" data-meal="${mealType}">
                <div class="col-md-2">
                    <strong>${mealIcons[mealType]} ${mealType.charAt(0).toUpperCase() + mealType.slice(1)}</strong>
                </div>
                <div class="col-md-4">
                    <input type="hidden" name="items[${index}][day_number]" value="${day}">
                    <input type="hidden" name="items[${index}][meal_type]" value="${mealType}">
                    <select class="form-control product-select" name="items[${index}][item_id]" onchange="updatePrice(this, ${index})">
                        <option value="">Select Item (Optional)</option>
                        ${menuItems.map(item => 
                            `<option value="${item.id}" data-price="${item.price}" ${item.id == selectedItemId ? 'selected' : ''}>${item.title} (₹${item.price})</option>`
                        ).join('')}
                    </select>
                </div>
                <div class="col-md-2">
                    <input type="number" step="0.01" class="form-control price-input" name="items[${index}][price]" value="${itemPrice}" readonly>
                </div>
                <div class="col-md-2">
                    <button type="button" class="btn btn-sm btn-danger" onclick="removeMeal(this)">
                        <i class="fas fa-trash"></i>
                    </button>
                </div>
            </div>
        `;
    }

    function addMeal(day, mealType) {
        const container = document.getElementById(`day-${day}-meals`);
        
        // Check if meal already exists
        const existingMeal = container.querySelector(`[data-meal="${mealType}"]`);
        if(existingMeal) {
            toastr.warning(`${mealType.charAt(0).toUpperCase() + mealType.slice(1)} already added for Day ${day}`);
            return;
        }
        
        const newMealHtml = createMealRow(day, mealType, itemCounter++);
        container.insertAdjacentHTML('beforeend', newMealHtml);
        toastr.success(`${mealType.charAt(0).toUpperCase() + mealType.slice(1)} added to Day ${day}`);
    }

    function removeMeal(btn) {
        if(confirm('Remove this meal?')) {
            btn.closest('.meal-item').remove();
            calculateTotal();
            toastr.info('Meal removed');
        }
    }

    function updatePrice(select, index) {
        const row = select.closest('.meal-item');
        const priceInput = row.querySelector('.price-input');
        const selectedOption = select.options[select.selectedIndex];
        priceInput.value = selectedOption.dataset.price || 0;
        calculateTotal();
    }

    function calculateTotal() {
        let total = 0;
        document.querySelectorAll('.price-input').forEach(input => {
            total += parseFloat(input.value) || 0;
        });
        document.getElementById('total_price').value = total.toFixed(2);
    }
    </script>

    <?php include 'include/eatgft.php'; ?>
</body>
</html>
