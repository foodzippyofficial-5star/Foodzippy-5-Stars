<?php 
include 'include/main_header.php';

if($_SESSION['ltype'] != 'Restaurant') {
    header('HTTP/1.1 401 Unauthorized');
    ?>
    <style>.loader-wrapper { display:none; }</style>
    <?php 
    exit('You are not authorized'); 
}

$prep_col_check = $mysqli->query("SHOW COLUMNS FROM menu_item LIKE 'preparation_time'");
if(!$prep_col_check || $prep_col_check->num_rows == 0) {
    $mysqli->query("ALTER TABLE menu_item ADD COLUMN preparation_time INT(11) NOT NULL DEFAULT 0 AFTER price");
}

$imp_col_check = $mysqli->query("SHOW COLUMNS FROM menu_item LIKE 'is_important'");
if(!$imp_col_check || $imp_col_check->num_rows == 0) {
    $mysqli->query("ALTER TABLE menu_item ADD COLUMN is_important TINYINT(1) NOT NULL DEFAULT 0 AFTER is_subscription");
}
?>

<body>
    <?php include 'include/nav_header.php'; ?>
    
    <?php include 'include/header.php'; ?>
    
    <?php include 'include/sidebar.php'; ?>

    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div>
                    <h4><?php if(isset($_GET['id'])) { echo 'Edit Menu Item'; } else { echo 'Add Menu Item'; } ?></h4>
                    <p>Fill in the item details below</p>
                </div>
                <a href="list_item.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                            <div class="basic-form">
                                <?php 
                                if(isset($_GET['id'])) {
                                    $data = $mysqli->query("select * from menu_item where id=".$_GET['id']."")->fetch_assoc();
                                ?>
                                    <br>
                                    <span style="color:red;">Notes:-</span><br>
                                    <span style="color:red;">* If Item is Egg Related No need To Enable Veg Switch.</span><br>
                                    <span style="color:red;">* If Item is Customize Switch On Must Select Add On Category At Least One.</span><br>

                                    <h5 class="h5_set"><i class="fas fa-store"></i> Item Information</h5>
                                    <form method="post" enctype="multipart/form-data" id="menu-item-edit-form">
                                        <div class="row">
                                            <div class="form-group col-4">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Item Name</label>
                                                <input type="text" class="fz-form-control" placeholder="Enter Menu Item Name" value="<?php echo $data['title'];?>" name="cname" pattern="[A-Za-z ]+" title="Menu item name should contain letters and spaces only." required="">
                                            </div>

                                            <div class="form-group col-4">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Item Image(500*500)</label>
                                                <div class="custom-file">
                                                    <input type="file" name="cat_img" class="custom-file-input fz-form-control" accept="image/*">
                                                    <input type="hidden" name="existing_item_img" value="<?php echo htmlspecialchars((string)($data['item_img'] ?? ''), ENT_QUOTES, 'UTF-8');?>">
                                                    <label class="custom-file-label">Choose Menu Item Image</label>
                                                    <br>
                                                    <?php if($data['item_img'] != '') { ?>
                                                        <img src="<?php echo $data['item_img'];?>" width="100" height="100"/>
                                                    <?php } ?>
                                                </div>
                                            </div>

                                            <div class="form-group col-4">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Item Status</label>
                                                <select name="status" class="fz-form-control" required>
                                                    <option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Publish</option>
                                                    <option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>UnPublish</option>
                                                </select>
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Price</label>
                                                <input type="text" class="fz-form-control numberonly" placeholder="Enter Price" value="<?php echo $data['price'];?>" name="price" required="">
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Preparation Time (in minutes)</label>
                                                <input type="number" class="fz-form-control" placeholder="Enter Preparation Time" value="<?php echo intval($data['preparation_time'] ?? 0);?>" name="preparation_time" min="1" step="1" required="">
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Veg?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_veg" id="is_veg" <?php if($data['is_veg'] == 1){echo 'checked';}?> value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Customize?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_customize" id="is_customize" <?php if($data['is_customize'] == 1){echo 'checked';}?> value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Egg?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_egg" id="is_egg" <?php if($data['is_egg'] == 1){echo 'checked';}?> value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Subscription?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_subscription" id="is_subscription" <?php if($data['is_subscription'] == 1){echo 'checked';}?> value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <?php if(isset($sdata['is_zippy_cafe']) && $sdata['is_zippy_cafe'] == 1) { ?>
                                            <div class="form-group col-3">
                                                <label>Is Important?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_important" id="is_important" <?php if(($data['is_important'] ?? 0) == 1){echo 'checked';}?> value="1">
                                                    <span class="lable"></span>
                                                </label>
                                                <small class="text-muted d-block" style="font-size:11px;">Zippy Cafe featured item</small>
                                            </div>
                                            <?php } ?>

                                            <div class="col-md-12 col-lg-12 col-xs-12 col-sm-12">
                                                <div class="form-group">
                                                    <label class="fz-form-label">Item Description</label>
                                                    <textarea class="fz-form-control" rows="5" name="cdesc" style="resize: none;"><?php echo $data['cdesc'];?></textarea>
                                                </div>
                                            </div>

                                            <div class="form-group col-12">
                                                <h5 class="h5_set"><i class="fas fa-store"></i> Menu Item Category Information</h5>
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label">Add On Category(Multiple Select)</label>
                                                <select name="addon[]" id="product" class="select2-multi-select-addon fz-form-control" multiple>
                                                    <?php 
                                                    if($data['addon'] == '') {
                                                        $clist = $mysqli->query("select * from addon_cat where status=1 and rid=".$sdata['id']."");
                                                    } else {
                                                        $clist = $mysqli->query("select * from addon_cat where status=1 and rid=".$sdata['id']." ORDER BY FIELD(id,".$data['addon'].")");
                                                    }
                                                    $people = explode(',',$data['addon']);
                                                    while($row = $clist->fetch_assoc()) {
                                                    ?>
                                                        <option value="<?php echo $row['id'];?>" <?php if(in_array($row['id'], $people)){echo 'selected';}?>><?php echo $row['title'];?></option>
                                                    <?php } ?>
                                                </select>
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Category</label>
                                                <select name="menu" id="product" class="fz-form-control" required>
                                                    <option value="">Select Menu Category</option>
                                                    <?php
                                                    $clist = $mysqli->query("select * from rest_cat where status=1 and rid=".$sdata['id']."");
                                                    while($row = $clist->fetch_assoc()) {
                                                    ?>
                                                        <option value="<?php echo $row['id'];?>" <?php if($row['id'] == $data['menuid']){echo 'selected';}?>><?php echo $row['title'];?></option>
                                                    <?php } ?>
                                                </select>
                                            </div>

                                            <div class="col-12">
                                                <button type="submit" name="edit_item" class="btn-fz-primary mb-2">Update Menu Item</button>
                                            </div>
                                        </div>
                                    </form> 
                                <?php } else { ?>
                                    <!-- ADD FORM (same structure, empty values) -->
                                    <br>
                                    <span style="color:red;">Notes:-</span><br>
                                    <span style="color:red;">* If Item is Egg Related No need To Enable Veg Switch.</span><br>
                                    <span style="color:red;">* If Item is Customize Switch On Must Select Add On Category At Least One.</span><br>

                                    <h5 class="h5_set"><i class="fas fa-store"></i> Item Information</h5>
                                    <form method="post" enctype="multipart/form-data" id="menu-item-add-form">
                                        <div class="row">
                                            <div class="form-group col-4">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Item Name</label>
                                                <input type="text" class="fz-form-control" placeholder="Enter Menu Item Name" name="cname" pattern="[A-Za-z ]+" title="Menu item name should contain letters and spaces only." required="">
                                            </div>

                                            <div class="form-group col-4">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Item Image(500*500)</label>
                                                <div class="custom-file">
                                                    <input type="file" name="cat_img" class="custom-file-input fz-form-control" accept="image/*" required>
                                                    <label class="custom-file-label">Choose Menu Item Image</label>
                                                </div>
                                            </div>

                                            <div class="form-group col-4">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Item Status</label>
                                                <select name="status" class="fz-form-control" required>
                                                    <option value="1">Publish</option>
                                                    <option value="0">UnPublish</option>
                                                </select>
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Price</label>
                                                <input type="text" class="fz-form-control numberonly" placeholder="Enter Price" name="price" required="">
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Preparation Time (in minutes)</label>
                                                <input type="number" class="fz-form-control" placeholder="Enter Preparation Time" name="preparation_time" min="1" step="1" required="">
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Veg?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_veg" id="is_veg_add" value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Customize?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_customize" id="is_customize_add" value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Egg?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_egg" id="is_egg_add" value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <div class="form-group col-3">
                                                <label>Is Subscription?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_subscription" id="is_subscription_add" value="1">
                                                    <span class="lable"></span>
                                                </label>
                                            </div>

                                            <?php if(isset($sdata['is_zippy_cafe']) && $sdata['is_zippy_cafe'] == 1) { ?>
                                            <div class="form-group col-3">
                                                <label>Is Important?</label><br>
                                                <label class="label-switch switch-success">
                                                    <input type="checkbox" class="switch switch-bootstrap status" name="is_important" id="is_important_add" value="1">
                                                    <span class="lable"></span>
                                                </label>
                                                <small class="text-muted d-block" style="font-size:11px;">Zippy Cafe featured item</small>
                                            </div>
                                            <?php } ?>

                                            <div class="col-md-12 col-lg-12 col-xs-12 col-sm-12">
                                                <div class="form-group">
                                                    <label class="fz-form-label">Item Description</label>
                                                    <textarea class="fz-form-control" rows="5" name="cdesc" style="resize: none;"></textarea>
                                                </div>
                                            </div>

                                            <div class="form-group col-12">
                                                <h5 class="h5_set"><i class="fas fa-store"></i> Menu Item Category Information</h5>
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label">Add On Category(Multiple Select)</label>
                                                <select name="addon[]" id="product_add" class="select2-multi-select-addon fz-form-control" multiple>
                                                    <?php 
                                                    $clist = $mysqli->query("select * from addon_cat where status=1 and rid=".$sdata['id']."");
                                                    while($row = $clist->fetch_assoc()) {
                                                    ?>
                                                        <option value="<?php echo $row['id'];?>"><?php echo $row['title'];?></option>
                                                    <?php } ?>
                                                </select>
                                            </div>

                                            <div class="form-group col-12">
                                                <label class="fz-form-label"><span class="text-danger">*</span> Menu Category</label>
                                                <select name="menu" id="product_menu_add" class="fz-form-control" required>
                                                    <option value="">Select Menu Category</option>
                                                    <?php
                                                    $clist = $mysqli->query("select * from rest_cat where status=1 and rid=".$sdata['id']."");
                                                    while($row = $clist->fetch_assoc()) {
                                                    ?>
                                                        <option value="<?php echo $row['id'];?>"><?php echo $row['title'];?></option>
                                                    <?php } ?>
                                                </select>
                                            </div>

                                            <div class="col-12">
                                                <button type="submit" name="add_item" class="btn-fz-primary mb-2">Add Menu Item</button>
                                            </div>
                                        </div>
                                    </form>
                                <?php } ?>
                            </div>
                        </div>
                    </div>
        </div>
    </div>

    <script>
    document.addEventListener('DOMContentLoaded', function () {
        function bindMenuItemRules(formId, eggId, vegId, customizeId, enforceImageRequired) {
            var form = document.getElementById(formId);
            if (!form) {
                return;
            }

            var eggSwitch = document.getElementById(eggId);
            var vegSwitch = document.getElementById(vegId);
            var customizeSwitch = document.getElementById(customizeId);
            var addonSelect = form.querySelector('select[name="addon[]"]');
            var nameInput = form.querySelector('input[name="cname"]');
            var imageInput = form.querySelector('input[name="cat_img"]');
            var existingImageInput = form.querySelector('input[name="existing_item_img"]');

            function syncVegWithEgg() {
                if (!eggSwitch || !vegSwitch) {
                    return;
                }

                if (eggSwitch.checked) {
                    vegSwitch.checked = false;
                    vegSwitch.disabled = true;
                } else {
                    vegSwitch.disabled = false;
                }
            }

            function syncAddonRequirement() {
                if (!customizeSwitch || !addonSelect) {
                    return;
                }

                addonSelect.required = customizeSwitch.checked;
            }

            if (eggSwitch) {
                eggSwitch.addEventListener('change', syncVegWithEgg);
            }

            if (customizeSwitch) {
                customizeSwitch.addEventListener('change', syncAddonRequirement);
            }

            form.addEventListener('submit', function (e) {
                if (nameInput) {
                    var itemName = nameInput.value.trim();
                    if (!/^[A-Za-z ]+$/.test(itemName)) {
                        e.preventDefault();
                        if (window.toastr) {
                            toastr.error('Menu item name should contain letters and spaces only.', 'Menu Item Section');
                        } else {
                            alert('Menu item name should contain letters and spaces only.');
                        }
                        return;
                    }
                }

                if (!customizeSwitch || !addonSelect) {
                    return;
                }

                if (customizeSwitch.checked) {
                    var hasAddon = Array.from(addonSelect.options).some(function (option) {
                        return option.selected;
                    });

                    if (!hasAddon) {
                        e.preventDefault();
                        if (window.toastr) {
                            toastr.error('If Customize is enabled, select at least one Add On Category.', 'Menu Item Section');
                        } else {
                            alert('If Customize is enabled, select at least one Add On Category.');
                        }
                        return;
                    }
                }

                var hasExistingImage = existingImageInput && existingImageInput.value && existingImageInput.value.trim() !== '';
                if (enforceImageRequired && imageInput && (!imageInput.files || imageInput.files.length === 0) && !hasExistingImage) {
                    e.preventDefault();
                    if (window.toastr) {
                        toastr.error('Please add item image.', 'Menu Item Section');
                    } else {
                        alert('Please add item image.');
                    }
                }
            });

            syncVegWithEgg();
            syncAddonRequirement();
        }

        bindMenuItemRules('menu-item-edit-form', 'is_egg', 'is_veg', 'is_customize', true);
        bindMenuItemRules('menu-item-add-form', 'is_egg_add', 'is_veg_add', 'is_customize_add', true);
    });
    </script>

    <?php include 'include/eatgft.php';?>

    <?php 
    // ✅ FIXED EDIT HANDLING
    if(isset($_POST['edit_item'])) {
        $raw_cname = trim($_POST['cname'] ?? '');
        $cname = mysqli_real_escape_string($mysqli,$raw_cname);
        $status = $_POST['status'];
        $price = $_POST['price'];
        $preparation_time = intval($_POST['preparation_time'] ?? 0);
        $cdesc = mysqli_real_escape_string($mysqli,$_POST['cdesc']);
        $addon_ids = isset($_POST['addon']) && is_array($_POST['addon']) ? array_filter(array_map('intval', $_POST['addon'])) : array();
        $addon = !empty($addon_ids) ? implode(',', $addon_ids) : '';
        $menu = $_POST['menu'];
        $rid = $_GET['id'];
        $existing_item_img = trim((string)($_POST['existing_item_img'] ?? ''));

        if($raw_cname === '' || !preg_match('/^[A-Za-z ]+$/', $raw_cname)) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Menu item name should contain letters and spaces only.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        if($preparation_time <= 0) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Preparation time must be a required integer greater than 0.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        // ✅ FIXED CHECKBOX HANDLING - SIMPLE & CLEAN
        $is_veg = isset($_POST['is_veg']) ? 1 : 0;
        $is_customize = isset($_POST['is_customize']) ? 1 : 0;
        $is_egg = isset($_POST['is_egg']) ? 1 : 0;
        $is_subscription = isset($_POST['is_subscription']) ? 1 : 0;
        $is_important = isset($_POST['is_important']) ? 1 : 0;

        if($is_egg == 1) {
            $is_veg = 0;
        }

        if($is_customize == 1 && $addon == '') {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("If Customize is enabled, select at least one Add On Category.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        if((!isset($_FILES['cat_img']) || $_FILES['cat_img']['name'] == '') && $existing_item_img === '') {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Please add item image.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        $target_dir = "images/mitem/";
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);

        if($_FILES["cat_img"]["name"] != '') {
            move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
            $table="menu_item";
            $field = array(
                'status'=>$status,
                'item_img'=>$target_file,
                'title'=>$cname,
                'price'=>$price,
                'preparation_time'=>$preparation_time,
                'is_veg'=>$is_veg,
                'is_customize'=>$is_customize,
                'is_egg'=>$is_egg,
                'is_subscription'=>$is_subscription,
                'is_important'=>$is_important,
                'cdesc'=>$cdesc,
                'addon'=>$addon,
                'menuid'=>$menu
            );
            $where = "where id=".$rid."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
            $mysqli->close();
        } else {
            $table="menu_item";
            $field = array(
                'status'=>$status,
                'title'=>$cname,
                'price'=>$price,
                'preparation_time'=>$preparation_time,
                'is_veg'=>$is_veg,
                'is_customize'=>$is_customize,
                'is_egg'=>$is_egg,
                'is_subscription'=>$is_subscription,
                'is_important'=>$is_important,
                'cdesc'=>$cdesc,
                'addon'=>$addon,
                'menuid'=>$menu
            );
            $where = "where id=".$rid."";
            $h = new Resteggy();
            $check = $h->RestupdateData($field,$table,$where);
            $mysqli->close();
        }

        if($check == 1) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.success("Menu Item Update Successfully!!", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
                setTimeout(function(){ window.location.href="list_item.php"},3000);
            });
            </script>
    <?php 
        }
    }

    // ✅ FIXED ADD HANDLING
    if(isset($_POST['add_item'])) {
        $raw_cname = trim($_POST['cname'] ?? '');
        $cname = mysqli_real_escape_string($mysqli,$raw_cname);
        $status = $_POST['status'];
        $price = $_POST['price'];
        $preparation_time = intval($_POST['preparation_time'] ?? 0);
        $cdesc = mysqli_real_escape_string($mysqli,$_POST['cdesc']);
        $addon_ids = isset($_POST['addon']) && is_array($_POST['addon']) ? array_filter(array_map('intval', $_POST['addon'])) : array();
        $addon = !empty($addon_ids) ? implode(',', $addon_ids) : '';
        $menu = $_POST['menu'];
        $rid = $sdata['id'];

        if($raw_cname === '' || !preg_match('/^[A-Za-z ]+$/', $raw_cname)) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Menu item name should contain letters and spaces only.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        if($preparation_time <= 0) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Preparation time must be a required integer greater than 0.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        // ✅ FIXED CHECKBOX HANDLING - SIMPLE & CLEAN
        $is_veg = isset($_POST['is_veg']) ? 1 : 0;
        $is_customize = isset($_POST['is_customize']) ? 1 : 0;
        $is_egg = isset($_POST['is_egg']) ? 1 : 0;
        $is_subscription = isset($_POST['is_subscription']) ? 1 : 0;
        $is_important = isset($_POST['is_important']) ? 1 : 0;

        if($is_egg == 1) {
            $is_veg = 0;
        }

        if($is_customize == 1 && $addon == '') {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("If Customize is enabled, select at least one Add On Category.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        if(!isset($_FILES['cat_img']) || $_FILES['cat_img']['name'] == '') {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Please add item image.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        $target_dir = "images/mitem/";
        $temp = explode(".", $_FILES["cat_img"]["name"]);
        $newfilename = round(microtime(true)) . '.' . end($temp);
        $target_file = $target_dir . basename($newfilename);

        if(!move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file)) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.error("Unable to upload item image. Please try again.", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
            });
            </script>
    <?php
            return;
        }

        $table="menu_item";
        $field_values=array(
            "item_img","status","title","price",
            "preparation_time",
            "is_veg","is_egg","is_customize","is_subscription","is_important",
            "cdesc","addon","menuid","rid"
        );
        $data_values=array(
            "$target_file","$status","$cname","$price",
            "$preparation_time",
            "$is_veg","$is_egg","$is_customize","$is_subscription","$is_important",
            "$cdesc","$addon","$menu","$rid"
        );
        $h = new Resteggy();
        $check = $h->restinsertdata($field_values,$data_values,$table);
        $mysqli->close();

        if($check == 1) {
    ?>
            <script type="text/javascript">
            $(document).ready(function() {
                toastr.success("Menu Item Add Successfully!!", "Menu Item Section", {
                    timeOut: 5e3, closeButton: !0, debug: !1, newestOnTop: !0,
                    progressBar: !0, preventDuplicates: !0, onclick: null,
                    showDuration: "300", hideDuration: "1000", extendedTimeOut: "1000",
                    showEasing: "swing", hideEasing: "linear", showMethod: "fadeIn",
                    hideMethod: "fadeOut", tapToDismiss: !1
                })
                setTimeout(function(){ window.location.href="add_item.php"},3000);
            });
            </script>
    <?php 
        }
    }
    ?>

</body>
</html>
