<?php 
include 'include/main_header.php';
if($_SESSION['ltype'] == 'Restaurant')
{
	header('HTTP/1.1 401 Unauthorized');
	?>
	<style>
	.loader-wrapper
	{
		display:none;
	}
	</style>
	<?php 
	exit('You are not authorized'); 
}

function ensureVendorOfferPercentageColumn($mysqli)
{
	$check = $mysqli->query("SHOW COLUMNS FROM tbl_offers LIKE 'offer_percentage'");
	if(!$check || $check->num_rows == 0) {
		$mysqli->query("ALTER TABLE tbl_offers ADD COLUMN offer_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00 AFTER description");
	}
}

function hasActiveVendorRestaurantOfferConflict($mysqli, $restaurant_id)
{
	$restaurant_id = intval($restaurant_id);
	if($restaurant_id <= 0) {
		return false;
	}

	$q = $mysqli->query("SELECT id FROM tbl_offers WHERE rest_id={$restaurant_id} AND status=1 AND offer_percentage > 0 LIMIT 1");
	return ($q && $q->num_rows > 0);
}

function hasActiveAdminRestaurantOfferConflict($mysqli, $restaurant_id, $exclude_popup_id = 0)
{
	$restaurant_id = intval($restaurant_id);
	$exclude_popup_id = intval($exclude_popup_id);
	if($restaurant_id <= 0) {
		return false;
	}

	$where_exclude = $exclude_popup_id > 0 ? " AND id <> {$exclude_popup_id}" : "";
	$q = $mysqli->query("SELECT id FROM tbl_offer_popup WHERE banner_type='restaurant' AND status=1 AND restaurant_id={$restaurant_id} {$where_exclude} LIMIT 1");
	return ($q && $q->num_rows > 0);
}

ensureVendorOfferPercentageColumn($mysqli);
$admin_form_blocked = false;
$admin_form_block_message = '';
$vendor_offer_restaurant_ids = array();
$vendor_offer_rest_q = $mysqli->query("SELECT DISTINCT rest_id FROM tbl_offers WHERE status=1 AND offer_percentage > 0");
if($vendor_offer_rest_q) {
	while($vendor_offer_rest_row = $vendor_offer_rest_q->fetch_assoc()) {
		$vendor_offer_restaurant_ids[] = intval($vendor_offer_rest_row['rest_id'] ?? 0);
	}
}

if(isset($_GET['id'])) {
	$editing = $mysqli->query("SELECT id, banner_type, restaurant_id FROM tbl_offer_popup WHERE id=".intval($_GET['id'])." LIMIT 1");
	if($editing && $editing->num_rows > 0) {
		$ed = $editing->fetch_assoc();
		if(($ed['banner_type'] ?? '') === 'restaurant' && intval($ed['restaurant_id'] ?? 0) > 0 && hasActiveVendorRestaurantOfferConflict($mysqli, intval($ed['restaurant_id']))) {
			$admin_form_blocked = true;
			$admin_form_block_message = 'Vendor already added offer';
		}
	}
}
?>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
	
    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div>
                    <h4><?php echo isset($_GET['id']) ? 'Edit Offer Pop Up' : 'Add Offer Pop Up'; ?></h4>
                    <p>Fill in the details</p>
                </div>
                <a href="list_offer_popup.php" class="btn-fz-outline">← Back</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
							<?php if($admin_form_blocked): ?>
								<div class="alert alert-warning mb-3"><?php echo htmlspecialchars($admin_form_block_message); ?></div>
							<?php endif; ?>
							<?php 
							if(isset($_GET['id']))
							{
								$data = $mysqli->query("select * from tbl_offer_popup where id=".$_GET['id']."")->fetch_assoc();
							?>
                                <form method="post" enctype="multipart/form-data">
								<div id="admin_vendor_conflict_msg" class="alert alert-warning mb-3" style="display:none;">Vendor already added offer</div>
								<fieldset <?php echo $admin_form_blocked ? 'disabled' : ''; ?>>
								    <div class="form-group">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Banner Title</label>
                                        <input type="text" class="form-control admin-offer-dependent" placeholder="Enter Banner Title" value="<?php echo $data['banner_title'];?>" name="banner_title" required="">
                                    </div>
									
									<div class="form-group">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Banner Type</label>
                                        <select name="banner_type" id="banner_type" class="fz-form-control" required>
											<option value="">Select Banner Type</option>
											<option value="restaurant" <?php if($data['banner_type'] == 'restaurant'){echo 'selected';}?>>Link to Restaurant</option>
											<option value="external" <?php if($data['banner_type'] == 'external'){echo 'selected';}?>>External Link</option>
										</select>
                                    </div>
									
									<div class="form-group" id="restaurant_section" style="display: none;">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Select Restaurant</label>
                                        <select name="restaurant_id" id="restaurant_id" class="fz-form-control">
											<option value="">Select Restaurant</option>
											<?php 
											$rest_list = $mysqli->query("select id,title from rest_details where status=1 order by title");
											while($row = $rest_list->fetch_assoc())
											{
											?>
											<option value="<?php echo $row['id'];?>" <?php if($data['restaurant_id'] == $row['id']){echo 'selected';}?>><?php echo $row['title'];?></option>
											<?php } ?>
										</select>
                                    </div>
									
									<div class="form-group" id="external_section" style="display: none;">
                                        <label class="fz-form-label"><span class="text-danger">*</span> External Link</label>
											<input type="url" class="form-control admin-offer-dependent" placeholder="https://example.com" value="<?php echo $data['external_link'];?>" name="external_link" id="external_link">
                                    </div>
									
									<div class="form-group">
								        <label class="fz-form-label"><span class="text-danger">*</span> Offer (%)</label>
										    <input type="number" class="form-control admin-offer-dependent" placeholder="Enter Offer Percentage" value="<?php echo preg_replace('/[^0-9.]/', '', $data['offer_text']);?>" name="offer_text" min="1" max="100" step="0.01" required="">
                                    </div>
									
                                    <div class="input-group mb-3 form-group">
                                        <div class="input-group-prepend">
                                            <span class="input-group-text">Upload Banner Image</span>
                                        </div>
                                        <div class="custom-file">
											<input type="file" name="banner_img" class="custom-file-input admin-offer-dependent">
                                            <label class="custom-file-label">Choose file</label>
                                        </div>
										<br>
                                    </div>
									<div class="form-group">
										<img src="<?php echo $data['banner_img'];?>" width="200px"/>
									</div>
									
									<div class="form-group">
                                        <label class="fz-form-label">Status</label>
										<select name="status" class="form-control admin-offer-dependent" required>
											<option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Publish</option>
											<option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>UnPublish</option>
										</select>
                                    </div>
									
									<div class="col-12">
										<button type="submit" id="edit_offer_popup_btn" name="edit_offer_popup" class="btn-fz-primary mb-2">Update Offer Pop Up</button>
                                    </div>
								</fieldset>
                                </form>
							<?php } else { ?>
							<form method="post" enctype="multipart/form-data">
								<div id="admin_vendor_conflict_msg_add" class="alert alert-warning mb-3" style="display:none;">Vendor already added offer</div>
								<fieldset <?php echo $admin_form_blocked ? 'disabled' : ''; ?>>
                                <div class="form-group">
                                    <label class="fz-form-label"><span class="text-danger">*</span> Banner Title</label>
									<input type="text" class="form-control admin-offer-dependent-add" placeholder="Enter Banner Title" name="banner_title" required="">
                                </div>
								
								<div class="form-group">
                                    <label class="fz-form-label"><span class="text-danger">*</span> Banner Type</label>
                                    <select name="banner_type" id="banner_type_add" class="fz-form-control" required>
										<option value="">Select Banner Type</option>
										<option value="restaurant">Link to Restaurant</option>
										<option value="external">External Link</option>
									</select>
                                </div>
								
								<div class="form-group" id="restaurant_section_add" style="display: none;">
                                    <label class="fz-form-label"><span class="text-danger">*</span> Select Restaurant</label>
                                    <select name="restaurant_id" id="restaurant_id_add" class="fz-form-control">
										<option value="">Select Restaurant</option>
										<?php 
										$rest_list = $mysqli->query("select id,title from rest_details where status=1 order by title");
										while($row = $rest_list->fetch_assoc())
										{
										?>
										<option value="<?php echo $row['id'];?>"><?php echo $row['title'];?></option>
										<?php } ?>
									</select>
                                </div>
								
								<div class="form-group" id="external_section_add" style="display: none;">
                                    <label class="fz-form-label"><span class="text-danger">*</span> External Link</label>
                                    <input type="url" class="form-control admin-offer-dependent-add" placeholder="https://example.com" name="external_link" id="external_link_add">
                                </div>
								
								<div class="form-group">
								    <label class="fz-form-label"><span class="text-danger">*</span> Offer (%)</label>
								    <input type="number" class="form-control admin-offer-dependent-add" placeholder="Enter Offer Percentage" name="offer_text" min="1" max="100" step="0.01" required="">
                                </div>
								
                                <div class="input-group mb-3">
                                    <div class="input-group-prepend">
                                        <span class="input-group-text">Upload Banner Image</span>
                                    </div>
                                    <div class="custom-file">
										<input type="file" name="banner_img" class="custom-file-input admin-offer-dependent-add" required>
                                        <label class="custom-file-label">Choose file</label>
                                    </div>
                                </div>
								
								<div class="form-group">
                                    <label class="fz-form-label">Status</label>
									<select name="status" class="form-control admin-offer-dependent-add" required>
										<option value="1">Publish</option>
										<option value="0">UnPublish</option>
									</select>
                                </div>
								
								<div class="col-12">
									<button type="submit" id="add_offer_popup_btn" name="add_offer_popup" class="btn-fz-primary mb-2">Add Offer Pop Up</button>
                                </div>
								</fieldset>
                </form>
                <?php } ?>
            </div>
        </div>
    </div>
	
    <?php include 'include/eatgft.php';?>

    <?php 
	if(isset($_POST['edit_offer_popup']))
	{
		if($admin_form_blocked) {
			?>
			<script type="text/javascript">
			  $(document).ready(function() {
				toastr.error("Vendor already added offer", "Offer Conflict", {timeOut: 5e3, closeButton: !0, progressBar: !0});
			  });
			</script>
			<?php
			exit;
		}

		$banner_title = mysqli_real_escape_string($mysqli,$_POST['banner_title']);
		$banner_type = $_POST['banner_type'];
		$restaurant_id = ($banner_type == 'restaurant') ? intval($_POST['restaurant_id']) : 0;
		$external_link = ($banner_type == 'external') ? mysqli_real_escape_string($mysqli,$_POST['external_link']) : '';
		$offer_percentage = isset($_POST['offer_text']) ? floatval($_POST['offer_text']) : 0;
		if($offer_percentage <= 0 || $offer_percentage > 100)
		{
			?>
			<script type="text/javascript">
			  $(document).ready(function() {
				toastr.error("Offer percentage must be between 1 and 100.", "Validation Error", {
					 timeOut: 5e3,
					closeButton: !0,
					debug: !1,
					newestOnTop: !0,
					progressBar: !0,
					preventDuplicates: !0,
					onclick: null,
					showDuration: "300",
					hideDuration: "1000",
					extendedTimeOut: "1000",
					showEasing: "swing",
					hideEasing: "linear",
					showMethod: "fadeIn",
					hideMethod: "fadeOut",
					tapToDismiss: !1
				})
			  });
			</script>
			<?php
			exit;
		}
		$offer_text = rtrim(rtrim(number_format($offer_percentage, 2, '.', ''), '0'), '.');
		$status = $_POST['status'];
		$id = $_GET['id'];

		if($banner_type == 'restaurant' && $restaurant_id > 0)
		{
			if(hasActiveVendorRestaurantOfferConflict($mysqli, $restaurant_id)) {
				?>
				<script type="text/javascript">
				  $(document).ready(function() {
					toastr.error("Vendor already added offer", "Offer Conflict", {timeOut: 5e3, closeButton: !0, progressBar: !0});
				  });
				</script>
				<?php
				exit;
			}

			if(hasActiveAdminRestaurantOfferConflict($mysqli, $restaurant_id, intval($id))) {
				?>
				<script type="text/javascript">
				  $(document).ready(function() {
					toastr.error("Admin already added offer", "Offer Conflict", {timeOut: 5e3, closeButton: !0, progressBar: !0});
				  });
				</script>
				<?php
				exit;
			}
		}
		
		if($_FILES["banner_img"]["name"] != '')
		{
			$target_dir = "images/offer_popup/";
			if (!file_exists($target_dir)) {
				mkdir($target_dir, 0777, true);
			}
			$temp = explode(".", $_FILES["banner_img"]["name"]);
			$newfilename = round(microtime(true)) . '.' . end($temp);
			$target_file = $target_dir . basename($newfilename);
			move_uploaded_file($_FILES["banner_img"]["tmp_name"], $target_file);
			
			$table="tbl_offer_popup";
			$field = array('banner_title'=>$banner_title,'banner_type'=>$banner_type,'restaurant_id'=>$restaurant_id,'external_link'=>$external_link,'offer_text'=>$offer_text,'banner_img'=>$target_file,'status'=>$status);
			$where = "where id=".$id."";
			$h = new Resteggy();
			$check = $h->RestupdateData($field,$table,$where);
		}
		else 
		{
			$table="tbl_offer_popup";
			$field = array('banner_title'=>$banner_title,'banner_type'=>$banner_type,'restaurant_id'=>$restaurant_id,'external_link'=>$external_link,'offer_text'=>$offer_text,'status'=>$status);
			$where = "where id=".$id."";
			$h = new Resteggy();
			$check = $h->RestupdateData($field,$table,$where);
		}
		
		if($check == 1)
		{
		?>
		<script type="text/javascript">
		  $(document).ready(function() {
			toastr.success("Offer Pop Up Update Successfully!!", "Offer Pop Up Section", {
						 timeOut: 5e3,
						closeButton: !0,
						debug: !1,
						newestOnTop: !0,
						progressBar: !0,
						preventDuplicates: !0,
						onclick: null,
						showDuration: "300",
						hideDuration: "1000",
						extendedTimeOut: "1000",
						showEasing: "swing",
						hideEasing: "linear",
						showMethod: "fadeIn",
						hideMethod: "fadeOut",
						tapToDismiss: !1
					})
					 setTimeout(function(){ 
		 window.location.href="list_offer_popup.php"},3000);
		  });
		  </script>
		<?php 
		}
	}
	
	if(isset($_POST['add_offer_popup']))
	{
		$banner_title = mysqli_real_escape_string($mysqli,$_POST['banner_title']);
		$banner_type = $_POST['banner_type'];
		$restaurant_id = ($banner_type == 'restaurant') ? intval($_POST['restaurant_id']) : 0;
		$external_link = ($banner_type == 'external') ? mysqli_real_escape_string($mysqli,$_POST['external_link']) : '';
		$offer_percentage = isset($_POST['offer_text']) ? floatval($_POST['offer_text']) : 0;
		if($offer_percentage <= 0 || $offer_percentage > 100)
		{
			?>
			<script type="text/javascript">
			  $(document).ready(function() {
				toastr.error("Offer percentage must be between 1 and 100.", "Validation Error", {
					 timeOut: 5e3,
					closeButton: !0,
					debug: !1,
					newestOnTop: !0,
					progressBar: !0,
					preventDuplicates: !0,
					onclick: null,
					showDuration: "300",
					hideDuration: "1000",
					extendedTimeOut: "1000",
					showEasing: "swing",
					hideEasing: "linear",
					showMethod: "fadeIn",
					hideMethod: "fadeOut",
					tapToDismiss: !1
				})
			  });
			</script>
			<?php
			exit;
		}
		$offer_text = rtrim(rtrim(number_format($offer_percentage, 2, '.', ''), '0'), '.');
		$status = $_POST['status'];

		if($banner_type == 'restaurant' && $restaurant_id > 0)
		{
			if(hasActiveVendorRestaurantOfferConflict($mysqli, $restaurant_id)) {
				?>
				<script type="text/javascript">
				  $(document).ready(function() {
					toastr.error("Vendor already added offer", "Offer Conflict", {timeOut: 5e3, closeButton: !0, progressBar: !0});
				  });
				</script>
				<?php
				exit;
			}

			if(hasActiveAdminRestaurantOfferConflict($mysqli, $restaurant_id, 0)) {
				?>
				<script type="text/javascript">
				  $(document).ready(function() {
					toastr.error("Admin already added offer", "Offer Conflict", {timeOut: 5e3, closeButton: !0, progressBar: !0});
				  });
				</script>
				<?php
				exit;
			}
		}
		
		$target_dir = "images/offer_popup/";
		if (!file_exists($target_dir)) {
			mkdir($target_dir, 0777, true);
		}
		$temp = explode(".", $_FILES["banner_img"]["name"]);
		$newfilename = round(microtime(true)) . '.' . end($temp);
		$target_file = $target_dir . basename($newfilename);
		move_uploaded_file($_FILES["banner_img"]["tmp_name"], $target_file);
		
		$table="tbl_offer_popup";
		$field_values=array("banner_title","banner_type","restaurant_id","external_link","offer_text","banner_img","status");
		$data_values=array("$banner_title","$banner_type","$restaurant_id","$external_link","$offer_text","$target_file","$status");
		
		$h = new Resteggy();
		$check = $h->restinsertdata($field_values,$data_values,$table);
		
		if($check == 1)
		{
		?>
		<script type="text/javascript">
		  $(document).ready(function() {
			toastr.success("Offer Pop Up Add Successfully!!", "Offer Pop Up Section", {
						 timeOut: 5e3,
						closeButton: !0,
						debug: !1,
						newestOnTop: !0,
						progressBar: !0,
						preventDuplicates: !0,
						onclick: null,
						showDuration: "300",
						hideDuration: "1000",
						extendedTimeOut: "1000",
						showEasing: "swing",
						hideEasing: "linear",
						showMethod: "fadeIn",
						hideMethod: "fadeOut",
						tapToDismiss: !1
					})
					 setTimeout(function(){ 
		 window.location.href="add_offer_popup.php"},3000);
		  });
		  </script>
		<?php 
		}
	}
	?>
	
	<!-- Toggle sections based on banner type -->
	<script>
	$(document).ready(function() {
		var vendorOfferRestaurantIds = <?php echo json_encode(array_values(array_unique($vendor_offer_restaurant_ids))); ?>;

		function syncAdminConflict(mode)
		{
			var typeVal = $('#banner_type' + mode).val();
			var restVal = parseInt($('#restaurant_id' + mode).val() || '0', 10);
			var conflict = (typeVal === 'restaurant' && vendorOfferRestaurantIds.indexOf(restVal) !== -1);

			if(mode === '') {
				$('#admin_vendor_conflict_msg').toggle(conflict);
				$('.admin-offer-dependent').prop('disabled', conflict);
				$('#edit_offer_popup_btn').prop('disabled', conflict);
			} else {
				$('#admin_vendor_conflict_msg_add').toggle(conflict);
				$('.admin-offer-dependent-add').prop('disabled', conflict);
				$('#add_offer_popup_btn').prop('disabled', conflict);
			}
		}

		// For edit mode
		<?php if(isset($_GET['id']) && !empty($data['banner_type'])) { ?>
			$('#banner_type').trigger('change');
			syncAdminConflict('');
		<?php } ?>
		
		$('#banner_type, #banner_type_add').on('change', function() {
			var type = $(this).val();
			var mode = $(this).attr('id') == 'banner_type' ? '' : '_add';
			
			if(type == 'restaurant') {
				$('#restaurant_section' + mode).show();
				$('#external_section' + mode).hide();
				$('#restaurant_id' + mode).attr('required', true);
				$('#external_link' + mode).removeAttr('required');
			} else if(type == 'external') {
				$('#restaurant_section' + mode).hide();
				$('#external_section' + mode).show();
				$('#restaurant_id' + mode).removeAttr('required');
				$('#external_link' + mode).attr('required', true);
			} else {
				$('#restaurant_section' + mode).hide();
				$('#external_section' + mode).hide();
				$('#restaurant_id' + mode).removeAttr('required');
				$('#external_link' + mode).removeAttr('required');
			}

			syncAdminConflict(mode);
		});

		$('#restaurant_id, #restaurant_id_add').on('change', function() {
			var mode = $(this).attr('id') == 'restaurant_id' ? '' : '_add';
			syncAdminConflict(mode);
		});

		syncAdminConflict('');
		syncAdminConflict('_add');
	});
	</script>
</body>
</html>
