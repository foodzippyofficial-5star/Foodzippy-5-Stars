<?php 
include 'include/main_header.php';

// Ensure rider table has latitude/longitude columns for auto assignment.
$check_rider_lats = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'lats'");
if(!$check_rider_lats || $check_rider_lats->num_rows == 0) {
    $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN lats VARCHAR(50) DEFAULT NULL AFTER landmark");
}

$check_rider_longs = $mysqli->query("SHOW COLUMNS FROM tbl_rider LIKE 'longs'");
if(!$check_rider_longs || $check_rider_longs->num_rows == 0) {
    $mysqli->query("ALTER TABLE tbl_rider ADD COLUMN longs VARCHAR(50) DEFAULT NULL AFTER lats");
}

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
					<h4>Edit Delivery Boy</h4>
					<p>Update the delivery boy details</p>
					<?php
				}
				else
				{
				?>
                    <h4>Add Delivery Boy</h4>
                    <p>Create a new delivery boy account</p>
				<?php } ?>
                            </div>
                            <a href="list_dboy.php" class="btn-fz-outline">← Back</a>
                        </div>
                        <div class="fz-card">
                            <div class="fz-card-body">
                                <div class="basic-form">
								<?php 
				if(isset($_GET['id']))
				{
					$data = $mysqli->query("select * from tbl_rider where id=".$_GET['id']."")->fetch_assoc();
					?>
                                <h5 class="h5_set"><i class="fa fa-motorcycle"></i>  Delivery Boy  Information</h5>
				<form method="post" enctype="multipart/form-data">
                                       <div class="row">
									    <div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Delivery Boy Name</label>
                                            <input type="text" class="form-control " placeholder="Enter Delivery Boy Name" value="<?php echo $data['title'];?>" name="cname" required="">
                                        </div>
										
                                      <div class="form-group col-4" style="margin-bottom: 48px;">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Delivery Boy Image</label>
                                            <div class="custom-file">
                                                <input type="file" name="cat_img" class="custom-file-input form-control">
                                                <label class="custom-file-label">Choose Delivery Boy Image</label>
												<br>
												<img src="<?php echo $data['rimg'];?>" width="100" height="100"/>
                                            </div>
                                        </div>
										
										<div class="form-group col-4">
                                            <label class="fz-form-label"> <span class="text-danger">*</span> Delivery Boy Status</label>
                                            <select name="status" class="fz-form-control" required>
											<option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Publish</option>
											<option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>UnPublish</option>
											</select>
                                        </div>
										
										<div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Rating</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Rating"  value="<?php echo $data['rate'];?>" name="arate" required="">
                                        </div>
										
										
										<div class="form-group col-4">
                                            <label class="fz-form-label">Vehicle Number</label>
                                            <input type="text" class="form-control " placeholder="Enter Vehicle Number" value="<?php echo $data['lcode'];?>"  name="lcode">
                                        </div>
										
										<div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Mobile number(With country code + sign)</label>
                                            <input type="text" class="form-control mobile" placeholder="Enter Mobile number"  value="<?php echo $data['mobile'];?>" name="mobile" required="">
                                        </div>
										
										
	
	<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-sign-in"></i> Delivery Boy  Login Information</h5>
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
										<h5 class="h5_set"><i class="fa fa-map-pin"></i> Delivery Boy  Address Information</h5>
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
                                            <input type="text" class="fz-form-control" placeholder="Enter Latitude" value="<?php echo isset($data['lats']) ? $data['lats'] : ''; ?>" name="latitude" required="">
                                        </div>

										<div class="form-group col-6">
                                            <label class="fz-form-label"><span class="text-danger">*</span>Longitude</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Longitude" value="<?php echo isset($data['longs']) ? $data['longs'] : ''; ?>" name="longitude" required="">
                                        </div>

										<div class="form-group col-12">
                                            <label class="fz-form-label"><span class="text-danger">*</span>Search Location</label>
                                            <input id="locationSearch" type="text" class="fz-form-control" placeholder="Search for a location...">
                                        </div>

										<div class="form-group col-12 mb-2">
                                            <button type="button" id="useCurrentLocation" class="btn-fz-primary">
                                                <i class="fa fa-location-arrow"></i> Use My Current Location
                                            </button>
                                        </div>

										<div class="form-group col-12 mb-3">
                                            <div id="map" style="height: 350px; width: 100%; border-radius: 5px;"></div>
                                        </div>
										
										
										
										


										
									
										
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-percent"></i> Delivery Boy  Admin Commission</h5>
										</div>
										<div class="form-group col-12">
                                            <label class="fz-form-label"><span class="text-danger">*</span>Commission Rate %</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Commission Rate %"  name="commission" value="<?php echo $data['commission'];?>" required="">
                                        </div>
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-money"></i> Delivery Boy  Payout Information</h5>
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
                                                <button type="submit" name="edit_dboy" class="btn-fz-primary mb-2">Update Delivery Boy</button>
                                            </div>
											</div>
                                    </form>  
				<?php } else { ?>
				<h5 class="h5_set"><i class="fa fa-motorcycle"></i>  Delivery Boy  Information</h5>
				<form method="post" enctype="multipart/form-data">
                                       <div class="row">
									    <div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Delivery Boy Name</label>
                                            <input type="text" class="form-control " placeholder="Enter Delivery Boy Name"  name="cname" required="">
                                        </div>
										
                                      <div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Delivery Boy Image</label>
                                            <div class="custom-file">
                                                <input type="file" name="cat_img" class="custom-file-input form-control" required>
                                                <label class="custom-file-label">Choose Delivery Boy Image</label>
                                            </div>
                                        </div>
										
										<div class="form-group col-4">
                                            <label class="fz-form-label"> <span class="text-danger">*</span> Delivery Boy Status</label>
                                            <select name="status" class="fz-form-control" required>
											<option value="1">Publish</option>
											<option value="0">UnPublish</option>
											</select>
                                        </div>
										
										<div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Rating</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Rating"  name="arate" required="">
                                        </div>
										
										
										
										<div class="form-group col-4">
                                            <label class="fz-form-label">Vehicle Number</label>
                                            <input type="text" class="form-control " placeholder="Enter Vehicle Number"  name="lcode">
                                        </div>
										
										<div class="form-group col-4">
                                            <label class="fz-form-label"><span class="text-danger">*</span> Mobile number(With country code + sign)</label>
                                            <input type="text" class="form-control mobile" placeholder="Enter Mobile number"  name="mobile" required="">
                                        </div>
										
										
	
	<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-sign-in"></i> Delivery Boy  Login Information</h5>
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
										<h5 class="h5_set"><i class="fa fa-map-pin"></i> Delivery Boy  Address Information</h5>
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
                                            <input type="text" class="fz-form-control" placeholder="Enter Latitude" name="latitude" required="">
                                        </div>

										<div class="form-group col-6">
                                            <label class="fz-form-label"><span class="text-danger">*</span>Longitude</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Longitude" name="longitude" required="">
                                        </div>

										<div class="form-group col-12">
                                            <label class="fz-form-label"><span class="text-danger">*</span>Search Location</label>
                                            <input id="locationSearch" type="text" class="fz-form-control" placeholder="Search for a location...">
                                        </div>

										<div class="form-group col-12 mb-2">
                                            <button type="button" id="useCurrentLocation" class="btn-fz-primary">
                                                <i class="fa fa-location-arrow"></i> Use My Current Location
                                            </button>
                                        </div>

										<div class="form-group col-12 mb-3">
                                            <div id="map" style="height: 350px; width: 100%; border-radius: 5px;"></div>
                                        </div>
										
										


										
										
										
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-percent"></i> Delivery Boy  Admin Commission</h5>
										</div>
										<div class="form-group col-12">
                                            <label class="fz-form-label"><span class="text-danger">*</span>Commission Rate %</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Commission Rate %"  name="commission" required="">
                                        </div>
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-money"></i> Delivery Boy  Payout Information</h5>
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
                                                <button type="submit" name="add_dboy" class="btn-fz-primary mb-2">Add Delivery Boy</button>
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
      


	</div>
  
    <?php include 'include/eatgft.php';?>
    <?php 
	if(isset($_POST['edit_dboy']))
	{
		$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$status = $_POST['status'];
			$arate = $_POST['arate'];
			$lcode = $_POST['lcode'];
			$mobile = $_POST['mobile'];
			$FullAddress = mysqli_real_escape_string($mysqli,$_POST['FullAddress']);
			$pincode = $_POST['pincode'];
			$landmark = mysqli_real_escape_string($mysqli,$_POST['landmark']);
            $latitude = $_POST['latitude'];
            $longitude = $_POST['longitude'];
			
			
			
			$commission = $_POST['commission'];
			$bname = mysqli_real_escape_string($mysqli,$_POST['bname']);
			$ifsc = $_POST['ifsc'];
			$rname = mysqli_real_escape_string($mysqli,$_POST['rname']);
			$ano = $_POST['ano'];
			$paypal = $_POST['paypal'];
			$upi = $_POST['upi'];
			$email = $_POST['email'];
			$password = $_POST['password'];
			$rid = $_GET['id'];
			$target_dir = "images/dboy/";
			$temp = explode(".", $_FILES["cat_img"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);

$check_details = $mysqli->query("select email from tbl_rider where email='".$email."' and id!=".$rid."")->num_rows;
			if($check_details != 0)
			{
				?>
				<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Restuarant Email Already Used!!", "Restuarant Section", {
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
	 window.location.href="add_dboy.php?id=<?php echo $rid;?>"},3000);
  });
  </script>
				<?php 
			}
			else 
			{
			if($_FILES["cat_img"]["name"] != '')
	{
		
			
		move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
		$table="tbl_rider";
        $field = array('status'=>$status,'rimg'=>$target_file,'title'=>$cname,'rate'=>$arate,'lcode'=>$lcode,'full_address'=>$FullAddress,'pincode'=>$pincode,'landmark'=>$landmark,'lats'=>$latitude,'longs'=>$longitude,'commission'=>$commission,'bank_name'=>$bname,'ifsc'=>$ifsc,'receipt_name'=>$rname,'acc_number'=>$ano,'paypal_id'=>$paypal,'upi_id'=>$upi,'email'=>$email,'password'=>$password,'mobile'=>$mobile);
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Delivery Boy Update Successfully!!", "Delivery Boy Section", {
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
	 window.location.href="list_dboy.php"},3000);
  });
  </script>
  
<?php 
}

	}
else 
{
	$table="tbl_rider";
    $field = array('status'=>$status,'title'=>$cname,'rate'=>$arate,'lcode'=>$lcode,'full_address'=>$FullAddress,'pincode'=>$pincode,'landmark'=>$landmark,'lats'=>$latitude,'longs'=>$longitude,'commission'=>$commission,'bank_name'=>$bname,'ifsc'=>$ifsc,'receipt_name'=>$rname,'acc_number'=>$ano,'paypal_id'=>$paypal,'upi_id'=>$upi,'email'=>$email,'password'=>$password,'mobile'=>$mobile);
  $where = "where id=".$rid."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Delivery Boy Update Successfully!!", "Delivery Boy Section", {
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
	 window.location.href="list_dboy.php"},3000);
  });
  </script>
  
<?php 
}

}	
			}
	}
		if(isset($_POST['add_dboy']))
		{
			
			$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$status = $_POST['status'];
			$arate = $_POST['arate'];
			
			$lcode = $_POST['lcode'];
			
			$mobile = $_POST['mobile'];
			
			
			
			
			$FullAddress = mysqli_real_escape_string($mysqli,$_POST['FullAddress']);
			$pincode = $_POST['pincode'];
			$landmark = mysqli_real_escape_string($mysqli,$_POST['landmark']);
            $latitude = $_POST['latitude'];
            $longitude = $_POST['longitude'];
			
			
			
			$commission = $_POST['commission'];
			$bname = mysqli_real_escape_string($mysqli,$_POST['bname']);
			$ifsc = $_POST['ifsc'];
			$rname = mysqli_real_escape_string($mysqli,$_POST['rname']);
			$ano = $_POST['ano'];
			$paypal = $_POST['paypal'];
			$upi = $_POST['upi'];
			$email = $_POST['email'];
			$password = $_POST['password'];
			$target_dir = "images/dboy/";
			$temp = explode(".", $_FILES["cat_img"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);
			
			
   $check_details = $mysqli->query("select email from tbl_rider where email='".$email."'")->num_rows;
			if($check_details != 0)
			{
				?>
				<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Delivery Boy Email Already Used!!", "Delivery Boy Section", {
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
	 window.location.href="add_dboy.php?id="+<?php echo $_GET['id'];?>},3000);
  });
  </script>
				<?php 
			}
			else 
			{
				
			
		move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
		
$table="tbl_rider";
$field_values=array("rimg","status","title","rate","lcode","full_address","pincode","landmark","lats","longs","commission","bank_name","ifsc","receipt_name","acc_number","paypal_id","upi_id","email","password","mobile");
    $data_values=array("$target_file","$status","$cname","$arate","$lcode","$FullAddress","$pincode","$landmark","$latitude","$longitude","$commission","$bname","$ifsc","$rname","$ano","$paypal","$upi","$email","$password","$mobile");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Delivery Boy Add Successfully!!", "Delivery Boy Section", {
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
	 window.location.href="add_dboy.php"},3000);
  });
  </script>
  
<?php 
}
	
		
			}
		}
		?>

<script src="https://maps.googleapis.com/maps/api/js?key=AIzaSyC_Atv9XAJhhehbjEvruoQ8TJH3qozKSDw&libraries=places"></script>
<script>
let map, marker, searchBox;

function initMapForDboy() {
    const mapEl = document.getElementById('map');
    const searchEl = document.getElementById('locationSearch');
    if(!mapEl || !searchEl || typeof google === 'undefined') {
        return;
    }

    const defaultLat = 26.9124;
    const defaultLng = 75.7873;

    let existingLat = parseFloat(document.querySelector('input[name="latitude"]').value) || defaultLat;
    let existingLng = parseFloat(document.querySelector('input[name="longitude"]').value) || defaultLng;

    map = new google.maps.Map(mapEl, {
        center: { lat: existingLat, lng: existingLng },
        zoom: 13,
        mapTypeControl: true,
        streetViewControl: true,
        fullscreenControl: true
    });

    marker = new google.maps.Marker({
        position: { lat: existingLat, lng: existingLng },
        map: map,
        draggable: true,
        title: 'Drag to adjust location'
    });

    google.maps.event.addListener(marker, 'dragend', function(event) {
        const lat = event.latLng.lat();
        const lng = event.latLng.lng();
        document.querySelector('input[name="latitude"]').value = lat.toFixed(6);
        document.querySelector('input[name="longitude"]').value = lng.toFixed(6);
    });

    google.maps.event.addListener(map, 'click', function(event) {
        marker.setPosition(event.latLng);
        document.querySelector('input[name="latitude"]').value = event.latLng.lat().toFixed(6);
        document.querySelector('input[name="longitude"]').value = event.latLng.lng().toFixed(6);
    });

    searchBox = new google.maps.places.SearchBox(searchEl);
    map.addListener('bounds_changed', function() {
        searchBox.setBounds(map.getBounds());
    });

    searchBox.addListener('places_changed', function() {
        const places = searchBox.getPlaces();
        if(!places || places.length === 0) {
            return;
        }

        const place = places[0];
        if(!place.geometry || !place.geometry.location) {
            return;
        }

        const lat = place.geometry.location.lat();
        const lng = place.geometry.location.lng();

        marker.setPosition(place.geometry.location);
        map.setCenter(place.geometry.location);
        map.setZoom(15);

        document.querySelector('input[name="latitude"]').value = lat.toFixed(6);
        document.querySelector('input[name="longitude"]').value = lng.toFixed(6);
    });

    const currentBtn = document.getElementById('useCurrentLocation');
    if(currentBtn) {
        currentBtn.addEventListener('click', function() {
            const btn = this;
            if(!navigator.geolocation) {
                alert('Geolocation is not supported by this browser.');
                return;
            }

            btn.disabled = true;
            btn.innerHTML = '<i class="fa fa-spinner fa-spin"></i> Getting location...';

            navigator.geolocation.getCurrentPosition(function(position) {
                const lat = position.coords.latitude;
                const lng = position.coords.longitude;
                const pos = { lat: lat, lng: lng };

                map.setCenter(pos);
                map.setZoom(15);
                marker.setPosition(pos);

                document.querySelector('input[name="latitude"]').value = lat.toFixed(6);
                document.querySelector('input[name="longitude"]').value = lng.toFixed(6);

                btn.disabled = false;
                btn.innerHTML = '<i class="fa fa-location-arrow"></i> Use My Current Location';
            }, function(error) {
                alert('Unable to retrieve your location. Please allow location permission.');
                btn.disabled = false;
                btn.innerHTML = '<i class="fa fa-location-arrow"></i> Use My Current Location';
            });
        });
    }

    document.querySelector('input[name="latitude"]').addEventListener('change', function() {
        const lat = parseFloat(this.value);
        const lng = parseFloat(document.querySelector('input[name="longitude"]').value);
        if(!isNaN(lat) && !isNaN(lng)) {
            const pos = { lat: lat, lng: lng };
            marker.setPosition(pos);
            map.setCenter(pos);
            map.setZoom(15);
        }
    });

    document.querySelector('input[name="longitude"]').addEventListener('change', function() {
        const lng = parseFloat(this.value);
        const lat = parseFloat(document.querySelector('input[name="latitude"]').value);
        if(!isNaN(lat) && !isNaN(lng)) {
            const pos = { lat: lat, lng: lng };
            marker.setPosition(pos);
            map.setCenter(pos);
            map.setZoom(15);
        }
    });
}

document.addEventListener('DOMContentLoaded', function() {
    initMapForDboy();
});
</script>

	
</body>

</html>