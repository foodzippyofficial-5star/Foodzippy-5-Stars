<?php 

include 'include/main_header.php';

function ensureRestaurantDeliveryRadiusColumn($mysqli)
{
	$check = $mysqli->query("SHOW COLUMNS FROM rest_details LIKE 'delivery_radius_km'");
	if(!$check || $check->num_rows == 0) {
		$mysqli->query("ALTER TABLE rest_details ADD COLUMN delivery_radius_km DECIMAL(10,2) NULL DEFAULT NULL AFTER dradius");
		$mysqli->query("UPDATE rest_details SET delivery_radius_km = dradius WHERE (delivery_radius_km IS NULL OR delivery_radius_km = 0) AND dradius IS NOT NULL AND dradius != ''");
	}
}

ensureRestaurantDeliveryRadiusColumn($mysqli);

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
?>

<body>
    <?php include 'include/nav_header.php';?>
	
	<!--**********************************
        Header start
    ***********************************-->
    <?php include 'include/header.php';?>
    <!--**********************************
        Header end ti-comment-alt
    ***********************************-->

    <!--**********************************
        Sidebar start
    ***********************************-->
    <?php include 'include/sidebar.php';?>
    <!--**********************************
        Sidebar end
    ***********************************-->
	
	<!--**********************************
        Content body start
    ***********************************-->
    <div class="content-body">
        <!-- row -->
		<div class="container-fluid">
			<div class="row">
				<div class="col-xl-12 col-lg-12">
					<div class="fz-page-header">
						<div>
						<?php
							if(isset($_GET['id']))
							{
							?>
								<h4>Edit Restaurant</h4>
								<p>Update the restaurant details</p>
							<?php
							}
							else
							{
							?>
								<h4>Add Restaurant</h4>
								<p>Create a new restaurant listing</p>
							<?php } ?>
						</div>
						<a href="list_rest.php" class="btn-fz-outline">← Back</a>
					</div>
					<div class="fz-card">
						<div class="fz-card-body">
                            <div class="basic-form">
							<?php 
								if(isset($_GET['id']))
								{
									$data = $mysqli->query("select * from rest_details where id=".$_GET['id']."")->fetch_assoc();
									?>
                                <h5 class="h5_set"><i class="fa fa-cutlery"></i>  Restaurant  Information</h5>
							<form method="post" enctype="multipart/form-data" class="restaurant-form">
                                <div class="row">
								    <div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Name</label>
                                        <input type="text" class="form-control " placeholder="Enter Restaurant Name" value="<?php echo $data['title'];?>" name="cname" required="">
                                    </div>
									
                                    <div class="form-group col-4" style="margin-bottom: 48px;">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image</label>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input form-control">
                                            <label class="custom-file-label">Choose Restaurant Image</label>
											<br>
											<img src="<?php echo $data['rimg'];?>" width="100" height="100"/>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label">Restaurant Logo</label>
                                        <div class="custom-file">
                                            <input type="file" name="rest_logo" class="custom-file-input form-control">
                                            <label class="custom-file-label">Choose Restaurant Logo</label>
											<br>
											<?php if(!empty($data['rlogo'])) { ?>
												<img src="<?php echo $data['rlogo'];?>" width="100" height="100"/>
											<?php } else { ?>
												<span class="text-muted">No logo uploaded</span>
											<?php } ?>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image 1</label>
                                        <div class="custom-file">
                                            <input type="file" name="rimg1" class="custom-file-input form-control">
                                            <label class="custom-file-label">Choose Restaurant Image 1</label>
											<br>
											<?php if(!empty($data['rimg1'])) { ?>
												<img src="<?php echo $data['rimg1'];?>" width="100" height="100"/>
											<?php } else { ?>
												<span class="text-muted">No image uploaded</span>
											<?php } ?>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image 2</label>
                                        <div class="custom-file">
                                            <input type="file" name="rimg2" class="custom-file-input form-control">
                                            <label class="custom-file-label">Choose Restaurant Image 2</label>
											<br>
											<?php if(!empty($data['rimg2'])) { ?>
												<img src="<?php echo $data['rimg2'];?>" width="100" height="100"/>
											<?php } else { ?>
												<span class="text-muted">No image uploaded</span>
											<?php } ?>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image 3</label>
                                        <div class="custom-file">
                                            <input type="file" name="rimg3" class="custom-file-input form-control">
                                            <label class="custom-file-label">Choose Restaurant Image 3</label>
											<br>
											<?php if(!empty($data['rimg3'])) { ?>
												<img src="<?php echo $data['rimg3'];?>" width="100" height="100"/>
											<?php } else { ?>
												<span class="text-muted">No image uploaded</span>
											<?php } ?>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"> <span class="text-danger">*</span> Restaurant Status</label>
                                        <select name="status" class="fz-form-control" required>
											<option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Publish</option>
											<option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>UnPublish</option>
										</select>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><i class="fa fa-trophy text-warning"></i> Sponsored Listing Amount (₹)</label>
                                        <input type="number" step="0.01" class="fz-form-control" placeholder="Enter Amount for Priority Listing" value="<?php echo $data['list_amount'] ?? 0;?>" name="list_amount">
                                        <small class="form-text text-muted">Higher amount = Higher ranking in user app (Enter 0 for no sponsorship)</small>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Rating</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Rating"  value="<?php echo $data['rate'];?>" name="arate" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Approx Delivery Time</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Approx Delivery Time"  value="<?php echo $data['dtime'];?>" name="adtime" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Approx Price for Two</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Approx Price for Two" value="<?php echo $data['atwo'];?>"  name="aptwo" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label">Certificate/License Code</label>
                                        <input type="text" class="form-control " placeholder="Enter Certificate/License Code" value="<?php echo $data['lcode'];?>"  name="lcode">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Mobile number(With country code + sign)</label>
										<input type="text" class="form-control mobile" placeholder="Enter Mobile number"  value="<?php echo $data['mobile'];?>" name="mobile" maxlength="10" minlength="10" pattern="[0-9]{10}" inputmode="numeric" oninput="this.value=this.value.replace(/[^0-9]/g,'').slice(0,10);" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Short Description</label>
                                        <input type="text" class="fz-form-control" placeholder="Enter Short Description"  value="<?php echo $data['sdesc'];?>" name="sdesc" required="">
                                    </div>
									
									<?php
									$servicesArr = !empty($data['services']) ? explode(',', $data['services']) : [];
									$deliveryTypesArr = !empty($data['delivery_types']) ? explode(',', $data['delivery_types']) : [];
									?>

									<div class="form-group col-12">
										<label class="fz-form-label"><span class="text-danger">*</span> Restaurant Services (Multiple Select)</label>
										<select name="services[]" id="services-select" class="select2-multi-select form-control" multiple required>
											<?php
											$services = ['Dine-In','Take-Away','Food Delivery','Subscription','Drive-Thru'];
											foreach ($services as $service) {
												$selected = in_array($service, $servicesArr) ? 'selected' : '';
												echo "<option value='$service' $selected>$service</option>";
											}
											?>
										</select>
									</div>

									<!-- Delivery Type Options (Show only when Food Delivery is selected) -->
									<div class="form-group col-12" id="delivery-type-container" style="display: none;">
										<label class="fz-form-label"><span class="text-danger">*</span> Food Delivery Types (Multiple Select)</label>
										<select name="delivery_types[]" id="delivery-types-select" class="select2-multi-select form-control" multiple>
											<option value="food" <?php echo in_array('food', $deliveryTypesArr) ? 'selected' : ''; ?>>🍔 Food Delivery</option>
											<option value="flash" <?php echo in_array('flash', $deliveryTypesArr) ? 'selected' : ''; ?>>⚡ Flash Delivery (Quick)</option>
											<option value="high-protein" <?php echo in_array('high-protein', $deliveryTypesArr) ? 'selected' : ''; ?>>💪 High-Protein Meals</option>
										</select>
										<small class="text-muted">Select the types of food delivery services this restaurant offers</small>
									</div>

									<!-- NEW: Restaurant Facilities Section -->
									<div class="form-group col-12">
										<label class="fz-form-label">Select Facilities (Multiple Select)</label>
										<select name="facilities[]" id="facilities-select" class="select2-multi-select form-control" multiple>
											<?php 
											$facilities_list = $mysqli->query("SELECT * FROM tbl_facility WHERE status=1 ORDER BY title ASC");
											
											// Get selected facilities from rest_details table
											$selected_facility_ids = !empty($data['facility_ids']) ? explode(',', $data['facility_ids']) : array();
											
											while($facility = $facilities_list->fetch_assoc()) {
											?>
												<option value="<?php echo $facility['id']; ?>" 
													<?php if(in_array($facility['id'], $selected_facility_ids)) { echo 'selected'; } ?>>
													<?php echo $facility['title']; ?>
												</option>
											<?php } ?>
										</select>
										<small class="text-muted">Select all facilities available at this restaurant (WiFi, Parking, Rooftop, etc.)</small>
									</div>
									
									<div class="form-group col-12">
									<label class="fz-form-label">Is Pure Veg?</label>
									<br>
									<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="Veg" id="status" <?php if($data['is_pure'] == 1){echo 'checked';}?>>
	<span class="lable"></span></label>
	</div>
	
	<div class="form-group col-12">
									<label class="fz-form-label">Is Popular?</label>
									<br>
									<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="Popular" id="status" <?php if($data['is_popular'] == 1){echo 'checked';}?>>
	<span class="lable"></span></label>
	</div>
	
	<div class="form-group col-12">
									<label class="fz-form-label"><span class="text-danger">*</span> Is Important (99 Store)?</label>
									<select name="is_important" class="fz-form-control" required>
										<option value="0" <?php if($data['is_important'] == 0){echo 'selected';}?>>False</option>
										<option value="1" <?php if($data['is_important'] == 1){echo 'selected';}?>>True</option>
									</select>
									<small class="text-muted">Only one restaurant can be marked as Important at a time. This will be shown in the 99 Store section.</small>
	</div>
	
	<div class="form-group col-12">
									<label class="fz-form-label"><span class="text-danger">*</span> Is Zippy Cafe?</label>
									<select name="is_zippy_cafe" class="fz-form-control" required>
										<option value="0" <?php if($data['is_zippy_cafe'] == 0){echo 'selected';}?>>False</option>
										<option value="1" <?php if($data['is_zippy_cafe'] == 1){echo 'selected';}?>>True</option>
									</select>
									<small class="text-muted">Only one restaurant can be marked as Zippy Cafe at a time. This will be shown in the Zippy Cafe section below 99 Store.</small>
	</div>

	<div class="form-group col-12">
									<label class="fz-form-label"><span class="text-danger">*</span> Is Pre-Order Enabled?</label>
									<select name="is_preorder" id="is_preorder" class="fz-form-control" required>
										<option value="0" <?php if(($data['is_preorder'] ?? 0) == 0){echo 'selected';}?>>No</option>
										<option value="1" <?php if(($data['is_preorder'] ?? 0) == 1){echo 'selected';}?>>Yes</option>
									</select>
									<small class="text-muted">When enabled, orders placed during closed hours will be marked as Pre-Order.</small>
	</div>

	<div class="form-group col-6">
									<label class="fz-form-label">Open Time</label>
									<input type="time" class="fz-form-control" id="open_time" name="open_time" value="<?php echo htmlspecialchars($data['open_time'] ?? ''); ?>">
									<small class="text-muted">Restaurant opening time (required when Pre-Order is enabled).</small>
	</div>

	<div class="form-group col-6">
									<label class="fz-form-label">Close Time</label>
									<input type="time" class="fz-form-control" id="close_time" name="close_time" value="<?php echo htmlspecialchars($data['close_time'] ?? ''); ?>">
									<small class="text-muted">Restaurant closing time. For overnight hours (e.g. close at 02:00), enter next-day time.</small>
	</div>
	
	<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-sign-in"></i> Restaurant  Login Information</h5>
									</div>
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Email Address</label>
                                        <input type="email" class="form-control " placeholder="Enter Email Address"  value="<?php echo $data['email'];?>" name="email" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Password</label>
                                        <input type="text" class="form-control " placeholder="Enter Password"  value="<?php echo $data['password'];?>" name="password" required="">
                                    </div>
	<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-list-alt"></i> Restaurant  Category Information</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label"> <span class="text-danger">*</span> Restaurant Category(Multiple Select)</label>
                                       
                                    <select name="catsearch[]" id="product" class="select2-multi-select form-control" required multiple>
								   <?php 
								   $clist = $mysqli->query("select * from tbl_category where cat_status=1");
								   $people = explode(',',$data['catid']);
								   while($row = $clist->fetch_assoc())
								   {
									   ?>
									   <option value="<?php echo $row['id'];?>" <?php if(in_array($row['id'], $people)){echo 'selected';}?>><?php echo $row['cat_name'];?></option>
									   <?php 
								   }
								   ?>
								   </select>
                                    </div>
									
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-map-pin"></i> Restaurant  Address Information</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Full Address</label>
                                        <input type="text" class="form-control " placeholder="Enter Full Address" value="<?php echo $data['full_address'];?>"  name="FullAddress" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Pincode</label>
                                        <input type="text" class="form-control " placeholder="Enter Pincode"  value="<?php echo $data['pincode'];?>" name="pincode" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Landmark</label>
                                        <input type="text" class="form-control " placeholder="Enter Landmark"  value="<?php echo $data['landmark'];?>" name="landmark" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Latitude</label>
                                        <input type="text" class="form-control " placeholder="Enter Latitude"  value="<?php echo $data['lats'];?>" name="latitude" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Longitude</label>
                                        <input type="text" class="form-control " placeholder="Enter Longitude" value="<?php echo $data['longs'];?>"  name="longitude" required="">
                                    </div>

                                    <!-- Add this after the Landmark field in the Address Information section -->

                                    <div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Search Location</label>
										<input id="pac-input" name="search_location" class="fz-form-control" type="text" placeholder="Search for a location..." value="<?php echo htmlspecialchars($data['full_address'] ?? '', ENT_QUOTES, 'UTF-8'); ?>" required>
                                    </div>

                                    <div class="form-group col-12">
                                        <button type="button" id="get-current-location" class="btn btn-sm btn-primary mb-2">
                                            <i class="fa fa-location-arrow"></i> Use My Current Location
                                        </button>
                                    </div>

                                    <div class="form-group col-12">
                                        <div id="map" style="height: 400px; width: 100%; border-radius: 5px;"></div>
                                    </div>

									
									<div class="form-group col-12">
									<span class="text-muted">You can use services like: <a href="https://www.mapcoordinates.net/en" target="_blank">https://www.mapcoordinates.net/en</a></span><br>
If you enter an invalid Latitude/Longitude the map system might crash with a white screen.
</div>
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-motorcycle"></i> Select  Delivery Charge Type</h5>
									</div>
									
									<div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Delivery Charge Type</label>
                                         <select name="charge_type" id="ctype" class="fz-form-control" required>
										 <option value="">Select Type</option>
											<option value="1" <?php if($data['charge_type'] == 1){echo 'selected';}?>>Fixed Charge</option>
											<option value="2" <?php if($data['charge_type'] == 2){echo 'selected';}?>>Dynamic Charge</option>
										</select>
                                    </div>
									
									<div class="form-group col-12">
                                        <label id="no1"><span class="text-danger">*</span> Delivery Charge</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Delivery Charge"  id="dcharge" value="<?php echo $data['dcharge'];?>" name="dcharge">
                                    </div>
									
									<div class="form-group col-4">
                                        <label id="no2"><span class="text-danger">*</span> Base Delivery Distance</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Base Delivery Distance" value="<?php echo $data['ukm'];?>"  id="ukms" name="ukms">
                                    </div>
									
									<div class="form-group col-4">
                                        <label id="no3"><span class="text-danger">*</span> Base Delivery Charge</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Base Delivery Charge"  id="uprice" value="<?php echo $data['uprice'];?>" name="uprice">
                                    </div>
									
									
									<div class="form-group col-4">
                                        <label id="no4"><span class="text-danger">*</span> Extra Delivery Charge</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Delivery Charge"  id="aprice" value="<?php echo $data['aprice'];?>" name="aprice">
                                    </div>
									
<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-motorcycle"></i> Restaurant  Delivery Information</h5>
									</div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Store Charge (Packing/Extra)</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Store Charge (Packing/Extra)"  value="<?php echo $data['store_charge'];?>" name="scharge" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Delivery Radius in Km</label>
										<input type="text" class="form-control numberonly" placeholder="Enter Delivery Radius in Km"  value="<?php echo (isset($data['delivery_radius_km']) && $data['delivery_radius_km'] !== '') ? $data['delivery_radius_km'] : $data['dradius'];?>" name="dkm" required="">
                                    </div>
									
									
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Min.Order Price</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Min.Order Price"  value="<?php echo $data['morder'];?>" name="morder" required="">
                                    </div>
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-percent"></i> Restaurant  Admin Commission</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Commission Rate %</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Commission Rate %"  name="commission" value="<?php echo $data['commission'];?>" required="">
                                    </div>
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-list"></i> Restaurant  Coupon Show</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label">Select Coupon</label>
                                         <select name="coupon" id="coupon" class="fz-form-control">
								   <?php 
								   $restid =$_GET['id'];
								   $clist = $mysqli->query("select * from tbl_coupon where status=1 and restid REGEXP  '[[:<:]]".$restid."[[:>:]]'");
								   ?>
								   <option value="0">Select Coupon To Show</option>
								   <?php 
								   while($row = $clist->fetch_assoc())
								   {
									   ?>
									   <option value="<?php echo $row['id'];?>" <?php if($row['id'] == $data['coupon_display']){echo 'selected';}?>><?php echo $row['ctitle'];?></option>
									   <?php 
								   }
								   ?>
								   </select>
                                    </div>
									
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-money"></i> Restaurant  Payout Information</h5>
									</div>
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Bank Name</label>
                                        <input type="text" class="form-control " placeholder="Enter Bank Name"  name="bname" value="<?php echo $data['bank_name'];?>" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Bank Code/IFSC</label>
                                        <input type="text" class="form-control " placeholder="Enter Bank Code/IFSC"  name="ifsc" value="<?php echo $data['ifsc'];?>" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Recipient Name</label>
                                        <input type="text" class="form-control " placeholder="Enter Recipient Name"  name="rname" value="<?php echo $data['receipt_name'];?>" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Account Number</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Account Number"  name="ano" value="<?php echo $data['acc_number'];?>" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Paypal ID</label>
                                        <input type="text" class="form-control " placeholder="Enter Paypal ID"  name="paypal" value="<?php echo $data['paypal_id'];?>" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>UPI ID</label>
                                        <input type="text" class="form-control " placeholder="Enter UPI ID"  name="upi" value="<?php echo $data['upi_id'];?>" required="">
                                    </div>
									<div class="col-12">
                                            <button type="submit" name="edit_rest" class="btn-fz-primary mb-2">Edit Restaurant</button>
                                        </div>
										</div>
                                </form>  
							<?php } else { ?>
							<h5 class="h5_set"><i class="fa fa-cutlery"></i>  Restaurant  Information</h5>
							<form method="post" enctype="multipart/form-data" class="restaurant-form">
                                <div class="row">
								    <div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Name</label>
                                        <input type="text" class="form-control " placeholder="Enter Restaurant Name"  name="cname" required="">
                                    </div>
									
                                    <div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image</label>
                                        <div class="custom-file">
                                            <input type="file" name="cat_img" class="custom-file-input form-control" required>
                                            <label class="custom-file-label">Choose Restaurant Image</label>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label">Restaurant Logo</label>
                                        <div class="custom-file">
                                            <input type="file" name="rest_logo" class="custom-file-input form-control">
                                            <label class="custom-file-label">Choose Restaurant Logo</label>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image 1</label>
                                        <div class="custom-file">
                                            <input type="file" name="rimg1" class="custom-file-input form-control" required>
                                            <label class="custom-file-label">Choose Restaurant Image 1</label>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image 2</label>
                                        <div class="custom-file">
                                            <input type="file" name="rimg2" class="custom-file-input form-control" required>
                                            <label class="custom-file-label">Choose Restaurant Image 2</label>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Restaurant Image 3</label>
                                        <div class="custom-file">
                                            <input type="file" name="rimg3" class="custom-file-input form-control" required>
                                            <label class="custom-file-label">Choose Restaurant Image 3</label>
                                        </div>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"> <span class="text-danger">*</span> Restaurant Status</label>
                                        <select name="status" class="fz-form-control" required>
											<option value="1">Publish</option>
											<option value="0">UnPublish</option>
										</select>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><i class="fa fa-trophy text-warning"></i> Sponsored Listing Amount (₹)</label>
                                        <input type="number" step="0.01" class="fz-form-control" placeholder="Enter Amount for Priority Listing" name="list_amount" value="0">
                                        <small class="form-text text-muted">Higher amount = Higher ranking in user app (Enter 0 for no sponsorship)</small>
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Rating</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Rating"  name="arate" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Approx Delivery Time</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Approx Delivery Time"  name="adtime" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Approx Price for Two</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Approx Price for Two"  name="aptwo" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label">Certificate/License Code</label>
                                        <input type="text" class="form-control " placeholder="Enter Certificate/License Code"  name="lcode">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Mobile number(With country code + sign)</label>
										<input type="text" class="form-control mobile" placeholder="Enter Mobile number"  name="mobile" maxlength="10" minlength="10" pattern="[0-9]{10}" inputmode="numeric" oninput="this.value=this.value.replace(/[^0-9]/g,'').slice(0,10);" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Short Description</label>
                                        <input type="text" class="fz-form-control" placeholder="Enter Short Description"  name="sdesc" required="">
                                    </div>
									
									<div class="form-group col-12">
										<label class="fz-form-label"><span class="text-danger">*</span> Restaurant Services (Multiple Select)</label>
										<select name="services[]" id="services-select" class="select2-multi-select form-control" multiple required>
											<option value="Dine-In">Dine-In</option>
											<option value="Take-Away">Take-Away</option>
											<option value="Food Delivery">Food Delivery</option>
											<option value="Subscription">Subscription</option>
											<option value="Drive-Thru">Drive-Thru</option>
										</select>
									</div>

									<!-- Delivery Type Options (Show only when Food Delivery is selected) -->
									<div class="form-group col-12" id="delivery-type-container" style="display: none;">
										<label class="fz-form-label"><span class="text-danger">*</span> Food Delivery Types (Multiple Select)</label>
										<select name="delivery_types[]" id="delivery-types-select" class="select2-multi-select form-control" multiple>
											<option value="food">🍔 Food Delivery</option>
											<option value="flash">⚡ Flash Delivery (Quick)</option>
											<option value="high-protein">💪 High-Protein Meals</option>
										</select>
										<small class="text-muted">Select the types of food delivery services this restaurant offers</small>
									</div>

									<!-- NEW: Restaurant Facilities Section -->
									<div class="form-group col-12">
										<label class="fz-form-label">Select Facilities (Multiple Select)</label>
										<select name="facilities[]" id="facilities-select-add" class="select2-multi-select form-control" multiple>
											<?php 
											$facilities_list = $mysqli->query("SELECT * FROM tbl_facility WHERE status=1 ORDER BY title ASC");
											while($facility = $facilities_list->fetch_assoc()) {
											?>
												<option value="<?php echo $facility['id']; ?>">
													<?php echo $facility['title']; ?>
												</option>
											<?php } ?>
										</select>
										<small class="text-muted">Select all facilities available at this restaurant</small>
									</div>

									
									<div class="form-group col-12">
									<label class="fz-form-label">Is Pure Veg?</label>
									<br>
									<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="Veg" id="status">
	<span class="lable"></span></label>
	</div>
	
	<div class="form-group col-12">
									<label class="fz-form-label">Is Popular?</label>
									<br>
									<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="Popular" id="status">
	<span class="lable"></span></label>
	</div>
	
	<div class="form-group col-12">
									<label class="fz-form-label"><span class="text-danger">*</span> Is Important (99 Store)?</label>
									<select name="is_important" class="fz-form-control" required>
										<option value="0" selected>False</option>
										<option value="1">True</option>
									</select>
									<small class="text-muted">Only one restaurant can be marked as Important at a time. This will be shown in the 99 Store section.</small>
	</div>
	
	<div class="form-group col-12">
									<label class="fz-form-label"><span class="text-danger">*</span> Is Zippy Cafe?</label>
									<select name="is_zippy_cafe" class="fz-form-control" required>
										<option value="0" selected>False</option>
										<option value="1">True</option>
									</select>
									<small class="text-muted">Only one restaurant can be marked as Zippy Cafe at a time. This will be shown in the Zippy Cafe section below 99 Store.</small>
	</div>

	<div class="form-group col-12">
									<label class="fz-form-label"><span class="text-danger">*</span> Allow Pre-Order?</label>
									<select name="is_preorder" id="is_preorder" class="fz-form-control" required>
										<option value="0" selected>Disabled</option>
										<option value="1">Enabled</option>
									</select>
									<small class="text-muted">When enabled, orders placed while the restaurant is closed will be queued as Pre-Order and automatically become Pending when the restaurant opens.</small>
	</div>

	<div class="form-group col-6">
									<label class="fz-form-label">Restaurant Opening Time</label>
									<input type="time" class="fz-form-control" id="open_time" name="open_time">
									<small class="text-muted">Required for Pre-Order (e.g. 10:00 AM)</small>
	</div>

	<div class="form-group col-6">
									<label class="fz-form-label">Restaurant Closing Time</label>
									<input type="time" class="fz-form-control" id="close_time" name="close_time">
									<small class="text-muted">Required for Pre-Order (e.g. 11:00 PM)</small>
	</div>
	
	<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-sign-in"></i> Restaurant  Login Information</h5>
									</div>
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Email Address</label>
                                        <input type="email" class="form-control " placeholder="Enter Email Address"  name="email" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Password</label>
                                        <input type="text" class="form-control " placeholder="Enter Password"  name="password" required="">
                                    </div>
	<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-list-alt"></i> Restaurant  Category Information</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label"> <span class="text-danger">*</span> Restaurant Category(Multiple Select)</label>
                                       
                                    <select name="catsearch[]" id="product" class="select2-multi-select form-control" required multiple>
								   <?php 
								   $clist = $mysqli->query("select * from tbl_category where cat_status=1");
								   while($row = $clist->fetch_assoc())
								   {
									   ?>
									   <option value="<?php echo $row['id'];?>"><?php echo $row['cat_name'];?></option>
									   <?php 
								   }
								   ?>
								   </select>
                                    </div>
									
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-map-pin"></i> Restaurant  Address Information</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Full Address</label>
                                        <input type="text" class="form-control " placeholder="Enter Full Address"  name="FullAddress" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Pincode</label>
                                        <input type="text" class="form-control " placeholder="Enter Pincode"  name="pincode" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Landmark</label>
                                        <input type="text" class="form-control " placeholder="Enter Landmark"  name="landmark" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Latitude</label>
                                        <input type="text" class="form-control " placeholder="Enter Latitude"  name="latitude" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Longitude</label>
                                        <input type="text" class="form-control " placeholder="Enter Longitude"  name="longitude" required="">
                                    </div>
                                    

                                    <!-- Add this after the Landmark field in the Address Information section -->

                                    <div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Search Location</label>
										<input id="pac-input" name="search_location" class="fz-form-control" type="text" placeholder="Search for a location..." required>
                                    </div>

                                    <div class="form-group col-12">
                                        <button type="button" id="get-current-location" class="btn btn-sm btn-primary mb-2">
                                            <i class="fa fa-location-arrow"></i> Use My Current Location
                                        </button>
                                    </div>

                                    <div class="form-group col-12">
                                        <div id="map" style="height: 400px; width: 100%; border-radius: 5px;"></div>
                                    </div>

									
									<div class="form-group col-12">
									<span class="text-muted">You can use services like: <a href="https://www.mapcoordinates.net/en" target="_blank">https://www.mapcoordinates.net/en</a></span><br>
If you enter an invalid Latitude/Longitude the map system might crash with a white screen.
</div>
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-motorcycle"></i> Select  Delivery Charge Type</h5>
									</div>
									
									<div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Delivery Charge Type</label>
                                         <select name="charge_type" id="ctype" class="fz-form-control" required>
										 <option value="">Select Type</option>
											<option value="1">Fixed Charge</option>
											<option value="2">Dynamic Charge</option>
										</select>
                                    </div>
									
									<div class="form-group col-12">
                                        <label id="no1"><span class="text-danger">*</span> Delivery Charge</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Delivery Charge" value="0" id="dcharge" name="dcharge">
                                    </div>
									
									<div class="form-group col-4">
                                        <label id="no2"><span class="text-danger">*</span> Base Delivery Distance</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Base Delivery Distance" value="0" id="ukms" name="ukms">
                                    </div>
									
									<div class="form-group col-4">
                                        <label id="no3"><span class="text-danger">*</span> Base Delivery Charge</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Base Delivery Charge" value="0" id="uprice" name="uprice">
                                    </div>
									
									<div class="form-group col-4">
                                        <label id="no4"><span class="text-danger">*</span> Extra Delivery Charge</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Delivery Charge" value="0" id="aprice" name="aprice">
                                    </div>
									
<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-motorcycle"></i> Restaurant  Delivery Information</h5>
									</div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Store Charge (Packing/Extra)</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Store Charge (Packing/Extra)"  name="scharge" required="">
                                    </div>
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span> Delivery Radius in Km</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Delivery Radius in Km"  name="dkm" required="">
                                    </div>
									
									
									
									<div class="form-group col-4">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Min.Order Price</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Min.Order Price"  name="morder" required="">
                                    </div>
									
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-percent"></i> Restaurant  Admin Commission</h5>
									</div>
									<div class="form-group col-12">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Commission Rate %</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Commission Rate %"  name="commission" required="">
                                    </div>
									<div class="form-group col-12">
									<h5 class="h5_set"><i class="fa fa-money"></i> Restaurant  Payout Information</h5>
									</div>
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Bank Name</label>
                                        <input type="text" class="form-control " placeholder="Enter Bank Name"  name="bname" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Bank Code/IFSC</label>
                                        <input type="text" class="form-control " placeholder="Enter Bank Code/IFSC"  name="ifsc" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Recipient Name</label>
                                        <input type="text" class="form-control " placeholder="Enter Recipient Name"  name="rname" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Account Number</label>
                                        <input type="text" class="form-control numberonly" placeholder="Enter Account Number"  name="ano" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>Paypal ID</label>
                                        <input type="text" class="form-control " placeholder="Enter Paypal ID"  name="paypal" required="">
                                    </div>
									
									<div class="form-group col-6">
                                        <label class="fz-form-label"><span class="text-danger">*</span>UPI ID</label>
                                        <input type="text" class="form-control " placeholder="Enter UPI ID"  name="upi" required="">
                                    </div>
									<div class="col-12">
                                            <button type="submit" name="add_rest" class="btn-fz-primary mb-2">Add Restaurant</button>
                                        </div>
										</div>
                                </form>
							<?php } ?>
                            </div>
                        </div>
                    </div>
				</div>
					
						
				</div>
				
        </div>
		
    </div>
  
    <?php include 'include/eatgft.php';?>

    <?php 
	if(isset($_POST['edit_rest']))
	{
		$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$status = $_POST['status'];
			$list_amount = isset($_POST['list_amount']) ? floatval($_POST['list_amount']) : 0;
			$coupon = $_POST['coupon'];
			$arate = $_POST['arate'];
			$adtime = $_POST['adtime'];
			$aptwo = $_POST['aptwo'];
			$lcode = $_POST['lcode'];
			$Veg = $_POST['Veg'];
			$Popular = $_POST['Popular'];
			$is_important = $_POST['is_important'];
			$is_zippy_cafe = isset($_POST['is_zippy_cafe']) ? $_POST['is_zippy_cafe'] : 0;
			$is_preorder = isset($_POST['is_preorder']) ? intval($_POST['is_preorder']) : 0;
			$open_time = isset($_POST['open_time']) ? mysqli_real_escape_string($mysqli, $_POST['open_time']) : '';
			$close_time = isset($_POST['close_time']) ? mysqli_real_escape_string($mysqli, $_POST['close_time']) : '';
			$mobile = preg_replace('/\D+/', '', (string)($_POST['mobile'] ?? ''));
			$sdesc = $_POST['sdesc'];
			$services = isset($_POST['services']) ? implode(',', $_POST['services']) : '';
			$delivery_types = isset($_POST['delivery_types']) ? implode(',', $_POST['delivery_types']) : '';
			$facility_ids = isset($_POST['facilities']) ? implode(',', $_POST['facilities']) : '';

			if(isset($Popular)) {
			$Popular = '1';
			}
			else 
			{
				$Popular = '0';
			}
			
			if(isset($Veg)) {
			$Veg = '1';
			}
			else 
			{
				$Veg = '0';
			}
			
			
			$catsearch = implode(',',$_POST['catsearch']);
			$FullAddress = mysqli_real_escape_string($mysqli,$_POST['FullAddress']);
			$pincode = $_POST['pincode'];
			$landmark = mysqli_real_escape_string($mysqli,$_POST['landmark']);
			$latitude = $_POST['latitude'];
			$longitude = $_POST['longitude'];
			$scharge = $_POST['scharge'];
			$dkm = isset($_POST['dkm']) ? trim($_POST['dkm']) : '';
			$delivery_radius_km = is_numeric($dkm) ? number_format((float)$dkm, 2, '.', '') : '0.00';
			$dkm = $delivery_radius_km;
			$dcharge = $_POST['dcharge'];
			$ukms = $_POST['ukms'];
			$uprice = $_POST['uprice'];
			$aprice = $_POST['aprice'];
			$charge_type = $_POST['charge_type'];
			$morder = $_POST['morder'];
			$commission = $_POST['commission'];
			$bname = mysqli_real_escape_string($mysqli,$_POST['bname']);
			$ifsc = $_POST['ifsc'];
			$rname = mysqli_real_escape_string($mysqli,$_POST['rname']);
			$ano = $_POST['ano'];
			$paypal = $_POST['paypal'];
			$upi = $_POST['upi'];
			$email = strtolower(trim((string)($_POST['email'] ?? '')));
			$password = trim((string)($_POST['password'] ?? ''));
			$search_location = trim((string)($_POST['search_location'] ?? ''));
			if($is_preorder !== 1) {
				$open_time = '';
				$close_time = '';
			}
			$validation_error = '';
			if($search_location === '') {
				$validation_error = 'Please search and select location before submitting!';
			} else if(!filter_var($email, FILTER_VALIDATE_EMAIL)) {
				$validation_error = 'Please enter a valid email address!';
			} else if(strlen($mobile) !== 10) {
				$validation_error = 'Mobile number must be exactly 10 digits!';
			} else if($is_preorder === 1 && ($open_time === '' || $close_time === '')) {
				$validation_error = 'Opening and closing time are required when Pre-Order is enabled!';
			}
			$rid = $_GET['id'];
			$target_dir = "images/rest/";
			$temp = explode(".", $_FILES["cat_img"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);


			$email_safe = mysqli_real_escape_string($mysqli, $email);
			$check_details = ($validation_error === '') ? $mysqli->query("select email from rest_details where email='".$email_safe."' and id!=".$rid."")->num_rows : 0;
			if($validation_error !== '')
			{
				?>
				<script type="text/javascript">
	$(document).ready(function() {
		toastr.error("<?php echo addslashes($validation_error); ?>", "Restaurant Section", {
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
		 window.location.href="add_rest.php?id="+<?php echo $_GET['id'];?>},3000);
	});
	</script>
				<?php
			}
			else if($check_details != 0)
			{
				?>
				<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Restaurant Email Already Used!!", "Restaurant Section", {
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
	 window.location.href="add_rest.php?id="+<?php echo $_GET['id'];?>},3000);
  });
  </script>
				<?php 
			}
			else 
			{
			// Check if trying to set as important
			if($is_important == 1) {
				// Check if another restaurant is already marked as important
				$check_important = $mysqli->query("SELECT id FROM rest_details WHERE is_important=1 AND id!=".$_GET['id']."");
				if($check_important->num_rows > 0) {
					// Unset the other restaurant as important
					$mysqli->query("UPDATE rest_details SET is_important=0 WHERE is_important=1 AND id!=".$_GET['id']."");
				}
			}
			
			// Check if trying to set as Zippy Cafe
			if($is_zippy_cafe == 1) {
				// Check if another restaurant is already marked as Zippy Cafe
				$check_zippy = $mysqli->query("SELECT id FROM rest_details WHERE is_zippy_cafe=1 AND id!=".$_GET['id']."");
				if($check_zippy->num_rows > 0) {
					// Unset the other restaurant as Zippy Cafe
					$mysqli->query("UPDATE rest_details SET is_zippy_cafe=0 WHERE is_zippy_cafe=1 AND id!=".$_GET['id']."");
				}
			}
			
			// Handle logo upload
			$logo_uploaded = false;
			$logo_file = '';
			if($_FILES["rest_logo"]["name"] != '') {
				$logo_dir = "images/rest/";
				$logo_temp = explode(".", $_FILES["rest_logo"]["name"]);
				$logo_newfilename = "logo_" . round(microtime(true)) . '.' . end($logo_temp);
				$logo_file = $logo_dir . basename($logo_newfilename);
				move_uploaded_file($_FILES["rest_logo"]["tmp_name"], $logo_file);
				$logo_uploaded = true;
			}
			
			// Handle rimg1 upload
			$rimg1_uploaded = false;
			$rimg1_file = '';
			if($_FILES["rimg1"]["name"] != '') {
				$rimg1_dir = "images/rest/";
				$rimg1_temp = explode(".", $_FILES["rimg1"]["name"]);
				$rimg1_newfilename = "rimg1_" . round(microtime(true)) . '.' . end($rimg1_temp);
				$rimg1_file = $rimg1_dir . basename($rimg1_newfilename);
				move_uploaded_file($_FILES["rimg1"]["tmp_name"], $rimg1_file);
				$rimg1_uploaded = true;
			}
			
			// Handle rimg2 upload
			$rimg2_uploaded = false;
			$rimg2_file = '';
			if($_FILES["rimg2"]["name"] != '') {
				$rimg2_dir = "images/rest/";
				$rimg2_temp = explode(".", $_FILES["rimg2"]["name"]);
				$rimg2_newfilename = "rimg2_" . round(microtime(true)) . '.' . end($rimg2_temp);
				$rimg2_file = $rimg2_dir . basename($rimg2_newfilename);
				move_uploaded_file($_FILES["rimg2"]["tmp_name"], $rimg2_file);
				$rimg2_uploaded = true;
			}
			
			// Handle rimg3 upload
			$rimg3_uploaded = false;
			$rimg3_file = '';
			if($_FILES["rimg3"]["name"] != '') {
				$rimg3_dir = "images/rest/";
				$rimg3_temp = explode(".", $_FILES["rimg3"]["name"]);
				$rimg3_newfilename = "rimg3_" . round(microtime(true)) . '.' . end($rimg3_temp);
				$rimg3_file = $rimg3_dir . basename($rimg3_newfilename);
				move_uploaded_file($_FILES["rimg3"]["tmp_name"], $rimg3_file);
				$rimg3_uploaded = true;
			}
			
			if($_FILES["cat_img"]["name"] != '')
	{
						
			move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
		
		if(end($temp) == 'png')
		{
		$img = imagecreatefrompng($target_file);
imagefilter($img, IMG_FILTER_GRAYSCALE); //first, convert to grayscale
imagefilter($img, IMG_FILTER_CONTRAST, 1); //then, apply a full contrast
$resizeFileName = uniqid().time();
$uploadPath = "images/rest/";
$fileExt = end($temp);
$closimg = $uploadPath."thump_".$resizeFileName.'.'. $fileExt;
imagepng($img,$closimg);
		}
		else 
		{
		$img = imagecreatefromjpeg($target_file);
imagefilter($img, IMG_FILTER_GRAYSCALE); //first, convert to grayscale
imagefilter($img, IMG_FILTER_CONTRAST, 1); //then, apply a full contrast
$resizeFileName = uniqid().time();
$uploadPath = "images/rest/";
$fileExt = end($temp);
$closimg = $uploadPath."thump_".$resizeFileName.'.'. $fileExt;
imagejpeg($img,$closimg);	
		}
		
		$table="rest_details";
  $field = array('services'=>$services,'delivery_types'=>$delivery_types,'charge_type'=>$charge_type,'ukm'=>$ukms,'aprice'=>$aprice,'uprice'=>$uprice,'coupon_display'=>$coupon,'sdesc'=>$sdesc,'status'=>$status,'list_amount'=>$list_amount,'rimg'=>$target_file,'title'=>$cname,'rate'=>$arate,'dtime'=>$adtime,'atwo'=>$aptwo,'lcode'=>$lcode,'is_pure'=>$Veg,'is_popular'=>$Popular,'is_important'=>$is_important,'is_zippy_cafe'=>$is_zippy_cafe,'is_preorder'=>$is_preorder,'open_time'=>$open_time,'close_time'=>$close_time,'catid'=>$catsearch,'full_address'=>$FullAddress,'pincode'=>$pincode,'landmark'=>$landmark,'lats'=>$latitude,'longs'=>$longitude,'store_charge'=>$scharge,'dradius'=>$dkm,'delivery_radius_km'=>$delivery_radius_km,'dcharge'=>$dcharge,'morder'=>$morder,'commission'=>$commission,'bank_name'=>$bname,'ifsc'=>$ifsc,'receipt_name'=>$rname,'acc_number'=>$ano,'paypal_id'=>$paypal,'upi_id'=>$upi,'email'=>$email,'password'=>$password,'mobile'=>$mobile,'close_img'=>$closimg,'facility_ids'=>$facility_ids);
  // Only update logo if a new one was uploaded
  if($logo_uploaded) {
    $field['rlogo'] = $logo_file;
  }
  // Only update rimg1 if a new one was uploaded
  if($rimg1_uploaded) {
    $field['rimg1'] = $rimg1_file;
  }
  // Only update rimg2 if a new one was uploaded
  if($rimg2_uploaded) {
    $field['rimg2'] = $rimg2_file;
  }
  // Only update rimg3 if a new one was uploaded
  if($rimg3_uploaded) {
    $field['rimg3'] = $rimg3_file;
  }
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Restaurant Update Successfully!!", "Restaurant Section", {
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
	 window.location.href="list_rest.php"},3000);
  });
  </script>
  
<?php 
}
}
else 
{
	$table="rest_details";
  $field_update = array('services'=>$services,'delivery_types'=>$delivery_types,'charge_type'=>$charge_type,'ukm'=>$ukms,'aprice'=>$aprice,'uprice'=>$uprice,'coupon_display'=>$coupon,'sdesc'=>$sdesc,'status'=>$status,'list_amount'=>$list_amount,'title'=>$cname,'rate'=>$arate,'dtime'=>$adtime,'atwo'=>$aptwo,'lcode'=>$lcode,'is_pure'=>$Veg,'is_popular'=>$Popular,'is_important'=>$is_important,'is_zippy_cafe'=>$is_zippy_cafe,'is_preorder'=>$is_preorder,'open_time'=>$open_time,'close_time'=>$close_time,'catid'=>$catsearch,'full_address'=>$FullAddress,'pincode'=>$pincode,'landmark'=>$landmark,'lats'=>$latitude,'longs'=>$longitude,'store_charge'=>$scharge,'dradius'=>$dkm,'delivery_radius_km'=>$delivery_radius_km,'dcharge'=>$dcharge,'morder'=>$morder,'commission'=>$commission,'bank_name'=>$bname,'ifsc'=>$ifsc,'receipt_name'=>$rname,'acc_number'=>$ano,'paypal_id'=>$paypal,'upi_id'=>$upi,'email'=>$email,'password'=>$password,'mobile'=>$mobile,'facility_ids'=>$facility_ids);
  if($logo_uploaded) {
    $field_update['rlogo'] = $logo_file;
  }
  // Add rimg1 if uploaded
  if($rimg1_uploaded) {
    $field_update['rimg1'] = $rimg1_file;
  }
  // Add rimg2 if uploaded
  if($rimg2_uploaded) {
    $field_update['rimg2'] = $rimg2_file;
  }
  // Add rimg3 if uploaded
  if($rimg3_uploaded) {
    $field_update['rimg3'] = $rimg3_file;
  }
  $field = $field_update;
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Restaurant Update Successfully!!", "Restaurant Section", {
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
	 window.location.href="list_rest.php"},3000);
  });
  </script>
  
<?php 
}
}	
			}
	}
		if(isset($_POST['add_rest']))
		{
			$services = isset($_POST['services']) ? implode(',', $_POST['services']) : '';
			$delivery_types = isset($_POST['delivery_types']) ? implode(',', $_POST['delivery_types']) : '';
			$facility_ids = isset($_POST['facilities']) ? implode(',', $_POST['facilities']) : '';
			$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$status = $_POST['status'];
			$list_amount = isset($_POST['list_amount']) ? floatval($_POST['list_amount']) : 0;
			$arate = $_POST['arate'];
			$adtime = $_POST['adtime'];
			$aptwo = $_POST['aptwo'];
			$lcode = $_POST['lcode'];
			$Veg = $_POST['Veg'];
			$Popular = $_POST['Popular'];
			$is_important = $_POST['is_important'];
			$is_zippy_cafe = $_POST['is_zippy_cafe'];
			$is_preorder = isset($_POST['is_preorder']) ? intval($_POST['is_preorder']) : 0;
			$open_time = isset($_POST['open_time']) ? mysqli_real_escape_string($mysqli, $_POST['open_time']) : '';
			$close_time = isset($_POST['close_time']) ? mysqli_real_escape_string($mysqli, $_POST['close_time']) : '';
			$mobile = preg_replace('/\D+/', '', (string)($_POST['mobile'] ?? ''));
			$sdesc = $_POST['sdesc'];
			if(isset($Popular)) {
			$Popular = '1';
			}
			else 
			{
				$Popular = '0';
			}
			
			if(isset($Veg)) {
			$Veg = '1';
			}
			else 
			{
				$Veg = '0';
			}
			
			
			$catsearch = implode(',',$_POST['catsearch']);
			$FullAddress = mysqli_real_escape_string($mysqli,$_POST['FullAddress']);
			$pincode = $_POST['pincode'];
			$landmark = mysqli_real_escape_string($mysqli,$_POST['landmark']);
			$latitude = $_POST['latitude'];
			$longitude = $_POST['longitude'];
			$scharge = $_POST['scharge'];
			$dkm = isset($_POST['dkm']) ? trim($_POST['dkm']) : '';
			$delivery_radius_km = is_numeric($dkm) ? number_format((float)$dkm, 2, '.', '') : '0.00';
			$dkm = $delivery_radius_km;
			$dcharge = $_POST['dcharge'];
			$ukms = $_POST['ukms'];
			$uprice = $_POST['uprice'];
			$aprice = $_POST['aprice'];
			$charge_type = $_POST['charge_type'];
			$morder = $_POST['morder'];
			$commission = $_POST['commission'];
			$bname = mysqli_real_escape_string($mysqli,$_POST['bname']);
			$ifsc = $_POST['ifsc'];
			$rname = mysqli_real_escape_string($mysqli,$_POST['rname']);
			$ano = $_POST['ano'];
			$paypal = $_POST['paypal'];
			$upi = $_POST['upi'];
			$email = strtolower(trim((string)($_POST['email'] ?? '')));
			$password = trim((string)($_POST['password'] ?? ''));
			$search_location = trim((string)($_POST['search_location'] ?? ''));
			if($is_preorder !== 1) {
				$open_time = '';
				$close_time = '';
			}
			$validation_error = '';
			if($search_location === '') {
				$validation_error = 'Please search and select location before submitting!';
			} else if(!filter_var($email, FILTER_VALIDATE_EMAIL)) {
				$validation_error = 'Please enter a valid email address!';
			} else if(strlen($mobile) !== 10) {
				$validation_error = 'Mobile number must be exactly 10 digits!';
			} else if($is_preorder === 1 && ($open_time === '' || $close_time === '')) {
				$validation_error = 'Opening and closing time are required when Pre-Order is enabled!';
			}
			$target_dir = "images/rest/";
			$temp = explode(".", $_FILES["cat_img"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);
			
			
			$email_safe = mysqli_real_escape_string($mysqli, $email);
	 $check_details = ($validation_error === '') ? $mysqli->query("select email from rest_details where email='".$email_safe."'")->num_rows : 0;
			if($validation_error !== '')
			{
				?>
				<script type="text/javascript">
	$(document).ready(function() {
		toastr.error("<?php echo addslashes($validation_error); ?>", "Restaurant Section", {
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
		 window.location.href="add_rest.php"},3000);
	});
	</script>
				<?php
			}
			else if($check_details != 0)
			{
				?>
				<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Restaurant Email Already Used!!", "Restaurant Section", {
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
	 window.location.href="add_rest.php"},3000);
  });
  </script>
				<?php 
			}
			else 
			{
			// Check if trying to set as important
			if($is_important == 1) {
				// Check if another restaurant is already marked as important
				$check_important = $mysqli->query("SELECT id FROM rest_details WHERE is_important=1");
				if($check_important->num_rows > 0) {
					// Unset the other restaurant as important
					$mysqli->query("UPDATE rest_details SET is_important=0 WHERE is_important=1");
				}
			}	
			
			// Check if trying to set as Zippy Cafe
			if($is_zippy_cafe == 1) {
				// Check if another restaurant is already marked as Zippy Cafe
				$check_zippy = $mysqli->query("SELECT id FROM rest_details WHERE is_zippy_cafe=1");
				if($check_zippy->num_rows > 0) {
					// Unset the other restaurant as Zippy Cafe
					$mysqli->query("UPDATE rest_details SET is_zippy_cafe=0 WHERE is_zippy_cafe=1");
				}
			}
			
		// Handle logo upload for add restaurant
		$logo_file_add = '';
		if($_FILES["rest_logo"]["name"] != '') {
			$logo_dir_add = "images/rest/";
			$logo_temp_add = explode(".", $_FILES["rest_logo"]["name"]);
			$logo_newfilename_add = "logo_" . round(microtime(true)) . '.' . end($logo_temp_add);
			$logo_file_add = $logo_dir_add . basename($logo_newfilename_add);
			move_uploaded_file($_FILES["rest_logo"]["tmp_name"], $logo_file_add);
		}
		
		// Handle rimg1 upload for add restaurant
		$rimg1_file_add = '';
		if($_FILES["rimg1"]["name"] != '') {
			$rimg1_dir_add = "images/rest/";
			$rimg1_temp_add = explode(".", $_FILES["rimg1"]["name"]);
			$rimg1_newfilename_add = "rimg1_" . round(microtime(true)) . '.' . end($rimg1_temp_add);
			$rimg1_file_add = $rimg1_dir_add . basename($rimg1_newfilename_add);
			move_uploaded_file($_FILES["rimg1"]["tmp_name"], $rimg1_file_add);
		}
		
		// Handle rimg2 upload for add restaurant
		$rimg2_file_add = '';
		if($_FILES["rimg2"]["name"] != '') {
			$rimg2_dir_add = "images/rest/";
			$rimg2_temp_add = explode(".", $_FILES["rimg2"]["name"]);
			$rimg2_newfilename_add = "rimg2_" . round(microtime(true)) . '.' . end($rimg2_temp_add);
			$rimg2_file_add = $rimg2_dir_add . basename($rimg2_newfilename_add);
			move_uploaded_file($_FILES["rimg2"]["tmp_name"], $rimg2_file_add);
		}
		
		// Handle rimg3 upload for add restaurant
		$rimg3_file_add = '';
		if($_FILES["rimg3"]["name"] != '') {
			$rimg3_dir_add = "images/rest/";
			$rimg3_temp_add = explode(".", $_FILES["rimg3"]["name"]);
			$rimg3_newfilename_add = "rimg3_" . round(microtime(true)) . '.' . end($rimg3_temp_add);
			$rimg3_file_add = $rimg3_dir_add . basename($rimg3_newfilename_add);
			move_uploaded_file($_FILES["rimg3"]["tmp_name"], $rimg3_file_add);
		}
			
		move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
		if(end($temp) == 'png')
		{
		$img = imagecreatefrompng($target_file);
imagefilter($img, IMG_FILTER_GRAYSCALE); //first, convert to grayscale
imagefilter($img, IMG_FILTER_CONTRAST, 1); //then, apply a full contrast
$resizeFileName = uniqid().time();
$uploadPath = "images/rest/";
$fileExt = end($temp);
$closimg = $uploadPath."thump_".$resizeFileName.'.'. $fileExt;
imagepng($img,$closimg);

		}
		else 
		{
		$img = imagecreatefromjpeg($target_file);
imagefilter($img, IMG_FILTER_GRAYSCALE); //first, convert to grayscale
imagefilter($img, IMG_FILTER_CONTRAST, 1); //then, apply a full contrast
$resizeFileName = uniqid().time();
$uploadPath = "images/rest/";
$fileExt = end($temp);
$closimg = $uploadPath."thump_".$resizeFileName.'.'. $fileExt;
imagejpeg($img,$closimg);	
		}
$table="rest_details";
	$field_values=array("sdesc","services","delivery_types","rimg","rlogo","rimg1","rimg2","rimg3","status","list_amount","title","rate","dtime","atwo","lcode","is_pure","is_popular","is_important","is_zippy_cafe","is_preorder","open_time","close_time","catid","full_address","pincode","landmark","lats","longs","store_charge","dradius","delivery_radius_km","dcharge","morder","commission","bank_name","ifsc","receipt_name","acc_number","paypal_id","upi_id","email","password","mobile","close_img","charge_type","ukm","uprice","aprice","facility_ids");
	$data_values=array("$sdesc","$services","$delivery_types","$target_file","$logo_file_add","$rimg1_file_add","$rimg2_file_add","$rimg3_file_add","$status","$list_amount","$cname","$arate","$adtime","$aptwo","$lcode","$Veg","$Popular","$is_important","$is_zippy_cafe","$is_preorder","$open_time","$close_time","$catsearch","$FullAddress","$pincode","$landmark","$latitude","$longitude","$scharge","$dkm","$delivery_radius_km","$dcharge","$morder","$commission","$bname","$ifsc","$rname","$ano","$paypal","$upi","$email","$password","$mobile","$closimg","$charge_type","$ukms","$uprice","$aprice","$facility_ids");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Restaurant Add Successfully!!", "Restaurant Section", {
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
	 window.location.href="add_rest.php"},3000);
  });
  </script>
  
<?php 
}
}
		}
		?>
	 
<?php 
	 if(isset($_GET['id']))
	 {
		 if($data['charge_type'] == 1)
		 {
			 ?>
			  <script>
	 	$("#no1").show();
	$("#no2").hide();
	$("#no3").hide();
	$("#no4").hide();
	$("#dcharge").show();
		$("#ukms").hide();
		$("#uprice").hide();
		$("#aprice").hide();
		$("#dcharge").attr("required","required");
		$("#ukms").removeAttr("required");
	$("#uprice").removeAttr("required");
	$("#aprice").removeAttr("required");
	 </script>
			 <?php 
		 }
		 else if($data['charge_type'] == 2)
		 {
			 ?>
			 <script>
	 	$("#no1").hide();
	$("#no2").show();
	$("#no3").show();
	$("#no4").show();
	$("#dcharge").hide();
		$("#ukms").show();
		$("#uprice").show();
		$("#aprice").show();
		$("#dcharge").removeAttr("required");
		$("#ukms").attr("required","required");
	$("#uprice").attr("required","required");
	$("#aprice").attr("required","required");
	 </script>
			 <?php 
		 }
		 else 
		 {
		 
	 
	 ?>
	 <script>
	 	$("#no1").hide();
	$("#no2").hide();
	$("#no3").hide();
	$("#no4").hide();
	$("#dcharge").hide();
		$("#ukms").hide();
		$("#uprice").hide();
		$("#aprice").hide();
		$("#dcharge").removeAttr("required");
		$("#ukms").removeAttr("required");
	$("#uprice").removeAttr("required");
	$("#aprice").removeAttr("required");
	 </script>
	 <?php } } else {?>
	  <script>
	 	$("#no1").hide();
	$("#no2").hide();
	$("#no3").hide();
	$("#no4").hide();
	$("#dcharge").hide();
		$("#ukms").hide();
		$("#uprice").hide();
		$("#aprice").hide();
		$("#dcharge").removeAttr("required");
		$("#ukms").removeAttr("required");
	$("#uprice").removeAttr("required");
	$("#aprice").removeAttr("required");
	 </script>
	 <?php } ?>
	<script>

	$(document).on('change','#ctype',function(){
	if($(this).val() == 1)
	{
		$("#dcharge").show();
		$("#ukms").hide();
		$("#uprice").hide();
		$("#aprice").hide();
		$("#no1").show();
	$("#no2").hide();
	$("#no3").hide();
	$("#no4").hide();
	$("#dcharge").attr("required","required");
	$("#ukms").removeAttr("required");
	$("#uprice").removeAttr("required");
	$("#aprice").removeAttr("required");
	}
	else if($(this).val() == 2)
	{
		$("#dcharge").hide();
		$("#ukms").show();
		$("#uprice").show();
		$("#aprice").show();
		$("#no1").hide();
	$("#no2").show();
	$("#no3").show();
	$("#no4").show();
	$("#dcharge").removeAttr("required");
	$("#ukms").attr("required","required");
	$("#uprice").attr("required","required");
	$("#aprice").attr("required","required");
	}
	else 
	{
		$("#no1").hide();
	$("#no2").hide();
	$("#no3").hide();
	$("#no4").hide();
	$("#dcharge").hide();
		$("#ukms").hide();
		$("#uprice").hide();
		$("#aprice").hide();
		$("#dcharge").removeAttr("required");
		$("#ukms").removeAttr("required");
	$("#uprice").removeAttr("required");
	$("#aprice").removeAttr("required");
	}
	});
	</script>	

<!-- Select2 JS (required for styled multi-selects) -->
<script src="rainwire/rainwire.js"></script>

<!-- JavaScript for Delivery Types Toggle -->
<script>
$(document).ready(function() {

    // Initialize Select2 for Facilities
    if ($.fn.select2) {
        $('#facilities-select, #facilities-select-add').select2({
            placeholder: "Select Facilities",
            allowClear: true,
            width: '100%'
        });
        $('#services-select').select2({
            placeholder: 'Select Services',
            allowClear: true,
            width: '100%'
        });
        $('#delivery-types-select').select2({
            placeholder: 'Select Delivery Types',
            allowClear: true,
            width: '100%'
        });
        $('#product').select2({
            placeholder: 'Select Categories',
            allowClear: true,
            width: '100%'
        });
    }

    // Show/hide Food Delivery sub-options
    function checkFoodDeliverySelected() {
        var selectedServices = $('#services-select').val() || [];
        var hasFoodDelivery = (selectedServices.indexOf('Food Delivery') !== -1);

        if (hasFoodDelivery) {
            $('#delivery-type-container').show();
            $('#delivery-types-select').prop('required', true);
        } else {
            $('#delivery-type-container').hide();
            $('#delivery-types-select').prop('required', false);
            if ($.fn.select2) {
                $('#delivery-types-select').val(null).trigger('change');
            } else {
                $('#delivery-types-select').val([]);
            }
        }
    }

    // Check on page load (after Select2 finishes rendering)
    setTimeout(function() {
        checkFoodDeliverySelected();
    }, 100);

    // Fire on any change — works for both native select and Select2
    $('#services-select').on('change select2:select select2:unselect', function() {
        checkFoodDeliverySelected();
    });

	function togglePreOrderTimeRequirement() {
		var preOrderEnabled = parseInt($('[name="is_preorder"]').val() || '0', 10) === 1;
		$('[name="open_time"]').prop('required', preOrderEnabled);
		$('[name="close_time"]').prop('required', preOrderEnabled);
	}

	togglePreOrderTimeRequirement();
	$(document).on('change', '[name="is_preorder"]', togglePreOrderTimeRequirement);

	$('.restaurant-form').on('submit', function(e) {
		var form = $(this);
		var mobile = ((form.find('[name="mobile"]').val() || '').replace(/\D/g, ''));
		var isPreOrder = parseInt(form.find('[name="is_preorder"]').val() || '0', 10);
		var openTime = (form.find('[name="open_time"]').val() || '').trim();
		var closeTime = (form.find('[name="close_time"]').val() || '').trim();
		var searchLocation = (form.find('[name="search_location"]').val() || '').trim();

		if (searchLocation === '') {
			e.preventDefault();
			toastr.error('Please search and select location before submitting!', 'Validation Error');
			return false;
		}

		if (mobile.length !== 10) {
			e.preventDefault();
			toastr.error('Mobile number must be exactly 10 digits!', 'Validation Error');
			return false;
		}

		form.find('[name="mobile"]').val(mobile);

		if (isPreOrder === 1 && (openTime === '' || closeTime === '')) {
			e.preventDefault();
			toastr.error('Opening and closing time are required when Pre-Order is enabled!', 'Validation Error');
			return false;
		}

		return true;
	});
});
</script>

    <!-- Google Maps API -->
<script src="https://maps.googleapis.com/maps/api/js?key=AIzaSyC_Atv9XAJhhehbjEvruoQ8TJH3qozKSDw&libraries=places"></script>

<script>
"use strict";

let map, marker, searchBox;

// Default location (you can change this to your preferred default)
let defaultLat = 26.9124; // Jaipur, India
let defaultLng = 75.7873;

function initMap() {
    // Get existing values if editing
    let existingLat = parseFloat($('input[name="latitude"]').val()) || defaultLat;
    let existingLng = parseFloat($('input[name="longitude"]').val()) || defaultLng;
    
    let center = { lat: existingLat, lng: existingLng };

    // Initialize map
    map = new google.maps.Map(document.getElementById("map"), {
        zoom: 15,
        center: center,
        mapTypeControl: true,
        streetViewControl: true,
        fullscreenControl: true
    });

    // Initialize marker
    marker = new google.maps.Marker({
        position: center,
        map: map,
        draggable: true,
        title: "Restaurant Location"
    });

    // ✅ Marker drag event - Update lat/lng when marker is dragged
    google.maps.event.addListener(marker, 'dragend', function(event) {
        const lat = event.latLng.lat();
        const lng = event.latLng.lng();
        
        $('input[name="latitude"]').val(lat.toFixed(6));
        $('input[name="longitude"]').val(lng.toFixed(6));
        
        // Reverse geocode to get address
        reverseGeocode(lat, lng);
    });

    // ✅ Map click event - Update lat/lng when map is clicked
    google.maps.event.addListener(map, "click", function(event) {
        const lat = event.latLng.lat();
        const lng = event.latLng.lng();
        
        $('input[name="latitude"]').val(lat.toFixed(6));
        $('input[name="longitude"]').val(lng.toFixed(6));
        
        marker.setPosition(event.latLng);
        
        // Reverse geocode to get address
        reverseGeocode(lat, lng);
    });

    // ✅ Setup Search Box
    const input = document.getElementById("pac-input");
    searchBox = new google.maps.places.SearchBox(input);

    // Bias search results towards current map viewport
    map.addListener("bounds_changed", function() {
        searchBox.setBounds(map.getBounds());
    });

    // ✅ Search box event - Update lat/lng when place is selected
    searchBox.addListener("places_changed", function() {
        const places = searchBox.getPlaces();
        
        if (places.length === 0) {
            return;
        }

        let place = places[0];
        
        if (!place.geometry || !place.geometry.location) {
            console.warn("Place has no geometry");
            return;
        }

        const lat = place.geometry.location.lat();
        const lng = place.geometry.location.lng();
        
        // ✅ Update latitude and longitude fields
        $('input[name="latitude"]').val(lat.toFixed(6));
        $('input[name="longitude"]').val(lng.toFixed(6));
        
        // Update marker position
        marker.setPosition(place.geometry.location);
        
        // Center map on selected location
        map.setCenter(place.geometry.location);
        map.setZoom(15);
        
        // Update address field if available
        if (place.formatted_address) {
            $('input[name="FullAddress"]').val(place.formatted_address);
			$('#pac-input').val(place.formatted_address);
        }
        
        // Extract address components
        extractAddressComponents(place);
    });

    // ✅ Current Location Button
    $('#get-current-location').on('click', function() {
        const button = $(this);
        button.prop('disabled', true).html('<i class="fa fa-spinner fa-spin"></i> Getting location...');
        
        if (navigator.geolocation) {
            navigator.geolocation.getCurrentPosition(
                (position) => {
                    const lat = position.coords.latitude;
                    const lng = position.coords.longitude;
                    const pos = { lat: lat, lng: lng };

                    // ✅ Update latitude and longitude fields
                    $('input[name="latitude"]').val(lat.toFixed(6));
                    $('input[name="longitude"]').val(lng.toFixed(6));
                    
                    map.setCenter(pos);
                    map.setZoom(15);
                    marker.setPosition(pos);

                    // Reverse geocode to get address
                    reverseGeocode(lat, lng);
                    
                    button.prop('disabled', false).html('<i class="fa fa-location-arrow"></i> Use My Current Location');
                },
                (error) => {
                    alert("Unable to get your location. Please allow location access or enter manually.");
                    console.error("Geolocation error:", error);
                    button.prop('disabled', false).html('<i class="fa fa-location-arrow"></i> Use My Current Location');
                }
            );
        } else {
            alert("Geolocation is not supported by your browser.");
            button.prop('disabled', false).html('<i class="fa fa-location-arrow"></i> Use My Current Location');
        }
    });
}

// ✅ Reverse Geocoding function to get address from coordinates
function reverseGeocode(lat, lng) {
    const geocoder = new google.maps.Geocoder();
    const latlng = { lat: parseFloat(lat), lng: parseFloat(lng) };
    
    geocoder.geocode({ location: latlng }, function(results, status) {
        if (status === "OK") {
            if (results[0]) {
                $('input[name="FullAddress"]').val(results[0].formatted_address);
				$('#pac-input').val(results[0].formatted_address);
                
                // Extract additional address components
                extractAddressComponents(results[0]);
            }
        }
    });
}

// ✅ Extract address components (pincode, landmark, etc.)
function extractAddressComponents(place) {
    if (!place.address_components) return;
    
    place.address_components.forEach(component => {
        const types = component.types;
        
        // Extract postal code
        if (types.includes('postal_code')) {
            $('input[name="pincode"]').val(component.long_name);
        }
        
        // Extract locality or neighborhood for landmark
        if (types.includes('locality') || types.includes('neighborhood')) {
            if (!$('input[name="landmark"]').val()) {
                $('input[name="landmark"]').val(component.long_name);
            }
        }
    });
}

// ✅ Manual lat/lng input update marker
$('input[name="latitude"], input[name="longitude"]').on('change', function() {
    const lat = parseFloat($('input[name="latitude"]').val());
    const lng = parseFloat($('input[name="longitude"]').val());
    
    if (!isNaN(lat) && !isNaN(lng)) {
        const position = { lat: lat, lng: lng };
        marker.setPosition(position);
        map.setCenter(position);
        map.setZoom(15);
    }
});

// Initialize map when page loads
$(document).ready(function() {
    initMap();
});
</script>

</body>

</html>
