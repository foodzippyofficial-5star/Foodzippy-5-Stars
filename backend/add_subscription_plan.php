<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    exit('You are not authorized'); 
}

error_reporting(E_ALL);
ini_set('display_errors', 1);
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    <?php include 'include/header.php'; ?>
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div>
                    <h4>Create Subscription Plan</h4>
                    <p>Select days and products for breakfast, lunch, dinner</p>
                </div>
                <a href="list_subscription_plans.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <div class="basic-form">
                        <span style="color:red;">Notes: Select Days → Choose Products for Breakfast/Lunch/Dinner (All Optional) → Total auto calculate</span>

                        <form method="post" enctype="multipart/form-data">
                            <div class="row">
                                <div class="form-group col-6">
                                    <label class="fz-form-label"><span class="text-danger">*</span> Plan Title</label>
                                    <input type="text" class="fz-form-control" placeholder="Weekly Veg Thali (7 Days)" name="title" required>
                                </div>
                                <div class="form-group col-3">
                                    <label class="fz-form-label"><span class="text-danger">*</span> Days</label>
                                    <select name="days" id="days" class="fz-form-control" required onchange="generateRows()">
                                                <option value="">Select Days</option>
                                                <option value="7">7 Days (Week)</option>
                                                <option value="15">15 Days</option>
                                                <option value="30">30 Days (Month)</option>
                                            </select>
                                        </div>
                                        <div class="form-group col-3">
                                            <label class="fz-form-label">Status</label>
                                            <select name="status" class="fz-form-control">
                                                <option value="1">Active</option>
                                                <option value="0">Inactive</option>
                                            </select>
                                        </div>

                                        <div class="form-group col-12">
                                            <label class="fz-form-label">Description</label>
                                            <textarea class="fz-form-control" rows="3" name="description" placeholder="Plan details..."></textarea>
                                        </div>
                                    </div>

                                    <!-- Dynamic Rows Container -->
                                    <div class="form-group">
                                        <h5 class="h5_set"><i class="fas fa-list"></i> Daily Menu Items</h5>
                                        <div id="plan-items-container"></div>
                                    </div>

                            <div class="row">
                                <div class="form-group col-6">
                                    <label class="fz-form-label">Total Price (₹)</label>
                                    <input type="number" class="fz-form-control" id="total_price" name="total_price" readonly>
                                </div>
                            </div>

                            <div class="col-12">
                                <button type="submit" name="add_plan" class="btn-fz-primary mb-2">Create Plan</button>
                            </div>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <?php 
    if(isset($_POST['add_plan'])) {
        $title = mysqli_real_escape_string($mysqli, $_POST['title']);
        $description = mysqli_real_escape_string($mysqli, $_POST['description']);
        $days = intval($_POST['days']);
        $total_price = floatval($_POST['total_price']);
        $status = intval($_POST['status']);
        
        // Get restaurant ID
        if(isset($sdata['id'])) {
            $rid = $sdata['id'];
        } elseif(isset($_SESSION['rid'])) {
            $rid = $_SESSION['rid'];
        } else {
            $user_query = $mysqli->query("SELECT id FROM rest_user WHERE username='".$_SESSION['uname']."'");
            if($user_query && $user_query->num_rows > 0) {
                $user_data = $user_query->fetch_assoc();
                $rid = $user_data['id'];
            }
        }

        $insert_query = "INSERT INTO tiffin_subscription_plans (restaurant_id, title, description, days, total_price, status) 
                        VALUES ('$rid', '$title', '$description', '$days', '$total_price', '$status')";
        
        $plan_check = $mysqli->query($insert_query);
        
        if($plan_check) {
            $plan_id = $mysqli->insert_id;
            $items_inserted = 0;
            
            // ✅ UPDATED: Process multiple meals per day
            if(isset($_POST['items']) && is_array($_POST['items'])) {
                foreach($_POST['items'] as $item) {
                    // ✅ Skip empty items
                    if(empty($item['item_id'])) continue;
                    
                    $item_id = intval($item['item_id']);
                    $day_number = intval($item['day_number']);
                    $meal_type = mysqli_real_escape_string($mysqli, $item['meal_type']);
                    $price = floatval($item['price']);
                    
                    $item_query = "INSERT INTO tiffin_subscription_plan_items (plan_id, day_number, item_id, meal_type, price) 
                                  VALUES ('$plan_id', '$day_number', '$item_id', '$meal_type', '$price')";
                    
                    if($mysqli->query($item_query)) {
                        $items_inserted++;
                    }
                }
            }
            
            ?>
            <script>
            $(document).ready(function() {
                toastr.success("Subscription Plan Created! (<?php echo $items_inserted; ?> meals added)", "Success");
                setTimeout(function(){ window.location.href="list_subscription_plans.php"}, 3000);
            });
            </script>
            <?php
        }
    }
    ?>

    <script>
    let menuItems = <?php 
        $rest_id = isset($sdata['id']) ? $sdata['id'] : (isset($_SESSION['rid']) ? $_SESSION['rid'] : 0);
        
        if($rest_id > 0) {
            $items_query = "SELECT id, title, price FROM menu_item WHERE rid=$rest_id AND status=1 AND is_subscription=1";
            $items = $mysqli->query($items_query);
            $items_array = [];
            if($items) {
                while($row = $items->fetch_assoc()) {
                    $items_array[] = $row;
                }
            }
            echo json_encode($items_array);
        } else {
            echo "[]";
        }
    ?>;

    let itemCounter = 0; // Global counter for unique names

    function generateRows() {
        const days = document.getElementById('days').value;
        const container = document.getElementById('plan-items-container');
        
        if(!days) return;
        
        if(menuItems.length === 0) {
            container.innerHTML = '<div class="alert alert-warning">No subscription menu items found!</div>';
            return;
        }
        
        container.innerHTML = '';
        itemCounter = 0; // Reset counter
        
        for(let i = 1; i <= parseInt(days); i++) {
            container.innerHTML += `
                <div class="card mb-3">
                    <div class="card-header bg-light">
                        <h6 class="mb-0"><i class="fas fa-calendar-day"></i> Day ${i}</h6>
                    </div>
                    <div class="card-body" id="day-${i}-meals">
                        <div class="meal-row" data-day="${i}">
                            ${createMealRow(i, 'breakfast', itemCounter++)}
                        </div>
                        <button type="button" class="btn btn-sm btn-outline-primary mt-2" onclick="addMeal(${i}, 'lunch')">
                            <i class="fas fa-plus"></i> Add Lunch
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-success mt-2" onclick="addMeal(${i}, 'dinner')">
                            <i class="fas fa-plus"></i> Add Dinner
                        </button>
                    </div>
                </div>
            `;
        }
    }

    function createMealRow(day, mealType, index) {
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
                            `<option value="${item.id}" data-price="${item.price}">${item.title} (₹${item.price})</option>`
                        ).join('')}
                    </select>
                </div>
                <div class="col-md-2">
                    <input type="number" step="0.01" class="form-control price-input" name="items[${index}][price]" value="0" readonly>
                </div>
                <div class="col-md-2">
                    <button type="button" class="btn btn-sm btn-danger" onclick="removeMeal(this)">
                        <i class="fas fa-trash"></i> Remove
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
        btn.closest('.meal-item').remove();
        calculateTotal();
        toastr.info('Meal removed');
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
