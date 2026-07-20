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
                        <div class="card" style="border-radius: 12px; box-shadow: 0 4px 24px rgba(34, 41, 47, 0.1); border: none; overflow: hidden;">
                            <div class="card-header">
                                
								
					<h4 class="card-title" style="margin: 0; font-size: 18px; font-weight: 700; color: #1a1a1a;">Edit Settings</h4>
					
                            </div>
                            <div class="card-body" style="padding: 24px;">
                                <div class="basic-form">
								<?php

					$data = $mysqli->query("select * from tbl_setting where id=1")->fetch_assoc();
					$decoded = json_decode($data['surcharge'] ?? '[]', true);
					$surcharge_data = (is_array($decoded)) ? $decoded : [];
					?>
                                <h5 class="h5_set"><i class="fa fa-gear fa-spin"></i>  General  Information</h5>
				<form method="post" enctype="multipart/form-data">
                                       <div class="row">
									    <div class="form-group col-4">
                                            <label><span class="text-danger">*</span> Website Name</label>
                                            <input type="text" class="form-control " placeholder="Enter Store Name" value="<?php echo $data['webname'];?>" name="webname" required="">
                                        </div>
										
                                      <div class="form-group col-4" style="margin-bottom: 48px;">
                                            <label><span class="text-danger">*</span> Website Image</label>
                                            <div class="custom-file">
                                                <input type="file" name="weblogo" class="custom-file-input form-control">
                                                <label class="custom-file-label">Choose Website Image</label>
												<br>
												<img src="<?php echo $data['weblogo'];?>" width="60" height="60"/>
                                            </div>
                                        </div>
										
										<div class="form-group col-4">
									<label for="cname">Select Timezone</label>
									<select name="timezone" class="form-control" required>
									<option value="">Select Timezone</option>
									<?php 
								$tzlist = DateTimeZone::listIdentifiers(DateTimeZone::ALL);
								$limit =  count($tzlist);
								?>
									<?php 
									for($k=0;$k<$limit;$k++)
									{
									?>
									<option <?php echo $tzlist[$k];?> <?php if($tzlist[$k] == $data['timezone']) {echo 'selected';}?>><?php echo $tzlist[$k];?></option>
									<?php } ?>
									</select>
								</div>
										
										<div class="form-group col-4">
                                            <label><span class="text-danger">*</span> Currency</label>
                                            <input type="text" class="form-control" placeholder="Enter Currency"  value="<?php echo $data['currency'];?>" name="currency" required="">
                                        </div>
										
										
										<div class="form-group col-4">
                                            <label>Wallet Name</label>
                                            <input type="text" class="form-control " placeholder="Enter Wallet Name" value="<?php echo $data['wname'];?>"  name="wname">
                                        </div>
										
										<?php /* Minimum Payout fields - hidden for now, uncomment to re-enable
										<div class="form-group col-4">
                                            <label><span class="text-danger">*</span> Minimum Payout for Store</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Payout for Store"  value="<?php echo $data['pstore'];?>" name="pstore" required="">
                                        </div>

										<div class="form-group col-4">
                                            <label><span class="text-danger">*</span> Minimum Payout for Delivery Boy</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Payout for Delivery Boy"  value="<?php echo $data['pdboy'];?>" name="pdboy" required="">
                                        </div>
										*/ ?>

										<div class="form-group col-12">
                                            <label>Surcharge Management</label>
                                            <table class="table table-sm" id="surcharge-table" style="border-collapse: collapse; margin-bottom: 16px;">
                                                <thead class="table-light">
                                                    <tr>
                                                        <th style="width: 50%;">Condition Name</th>
                                                        <th style="width: 30%;">Amount (₹)</th>
                                                        <th style="width: 20%;">Action</th>
                                                    </tr>
                                                </thead>
                                                <tbody id="surcharge-rows">
                                                    <?php
                                                    if (count($surcharge_data) > 0) {
                                                        foreach ($surcharge_data as $idx => $surcharge) {
                                                            echo '<tr class="surcharge-row">';
                                                            echo '<td><input type="text" class="form-control" placeholder="e.g., Rain Surcharge" name="surcharge_title[]" value="' . htmlspecialchars($surcharge['title'] ?? '') . '" required></td>';
                                                            echo '<td><input type="number" class="form-control" placeholder="e.g., 40" step="0.01" name="surcharge_amount[]" value="' . htmlspecialchars($surcharge['amount'] ?? '') . '" required></td>';
                                                            echo '<td><button type="button" class="btn btn-danger btn-sm" onclick="removeSurchargeRow(this)">Remove</button></td>';
                                                            echo '</tr>';
                                                        }
                                                    }
                                                    ?>
                                                </tbody>
                                            </table>
                                            <button type="button" class="btn btn-primary btn-sm" onclick="addSurchargeRow()">+ Add Surcharge</button>
                                        </div>
										
	
	<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-signal"></i> Onesignal Information</h5>
										</div>
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> User App Onesignal App Id</label>
                                            <input type="text" class="form-control " placeholder="Enter User App Onesignal App Id"  value="<?php echo $data['one_key'];?>" name="one_key" required="">
                                        </div>
										
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> User  App Onesignal Rest Api Key</label>
                                            <input type="text" class="form-control " placeholder="Enter User Boy App Onesignal Rest Api Key"  value="<?php echo $data['one_hash'];?>" name="one_hash" required="">
                                        </div>
	
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Delivery Boy App Onesignal App Id</label>
                                            <input type="text" class="form-control " placeholder="Enter Delivery Boy App Onesignal App Id"  value="<?php echo $data['d_key'];?>" name="d_key" required="">
                                        </div>
										
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Delivery Boy App Onesignal Rest Api Key</label>
                                            <input type="text" class="form-control " placeholder="Enter Delivery Boy App Onesignal Rest Api Key"  value="<?php echo $data['d_hash'];?>" name="d_hash" required="">
                                        </div>
										
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Restaurant App Onesignal App Id</label>
                                            <input type="text" class="form-control " placeholder="Enter Restaurant App Onesignal App Id"  value="<?php echo $data['s_key'];?>" name="s_key" required="">
                                        </div>
										
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Restaurant  App Onesignal Rest Api Key</label>
                                            <input type="text" class="form-control " placeholder="Enter Restaurant App Onesignal Rest Api Key"  value="<?php echo $data['s_hash'];?>" name="s_hash" required="">
                                        </div>
										
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-user-plus" aria-hidden="true"></i> Refer And Earn Information</h5>
										</div>
										
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Sign Up Credit</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Sign Up Credit"  value="<?php echo $data['scredit'];?>" name="scredit" required="">
                                        </div>
										
										<div class="form-group col-6">
                                            <label><span class="text-danger">*</span> Refer Credit</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Refer Credit"  value="<?php echo $data['rcredit'];?>" name="rcredit" required="">
                                        </div>
										
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-building" aria-hidden="true"></i> Development Information</h5>
										</div>
										<div class="form-group col-12">
										<label>Development Mode?</label>
										<br>
										<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="is_dmode" id="status" <?php if($data['is_dmode'] == 1){echo 'checked';}?>>
	<span class="lable"></span></label>
	</div>
	
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-calculator" aria-hidden="true"></i> Tax Information</h5>
										</div>
										<div class="form-group col-12">
										<label>Tax?</label>
										<br>
										<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="is_tax" id="status" <?php if($data['is_tax'] == 1){echo 'checked';}?>>
	<span class="lable"></span></label>
	</div>
										
										<div class="form-group col-12">
                                            <label><span class="text-danger">*</span> Tax</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Tax"  value="<?php echo $data['tax'];?>" name="tax" required="">
                                        </div>
										
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-money" aria-hidden="true"></i> Tip Information</h5>
										</div>
										<div class="form-group col-12">
										<label>Tip?</label>
										<br>
										<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="is_tip" id="status" <?php if($data['is_tip'] == 1){echo 'checked';}?>>
	<span class="lable"></span></label>
	</div>
										
										<div class="form-group col-12">
                                            <label><span class="text-danger">*</span> Tip</label>
                                            <input type="text" class="form-control numberonly"   value="<?php echo $data['tip'];?>" name="tip" id="tip" required="">
                                        </div>
										
										
										<div class="form-group col-12">
										<h5 class="h5_set"><i class="fa fa-money" aria-hidden="true"></i> Note Information</h5>
										</div>
										<div class="form-group col-12">
										<label>Notes?</label>
										<br>
										<label class="label-switch switch-success">
	<input type="checkbox" class="switch switch-bootstrap status" name="s_note" id="status" <?php if($data['s_note'] == 1){echo 'checked';}?>>
	<span class="lable"></span></label>
	</div>
										
										<div class="form-group col-12">
                                            <label><span class="text-danger">*</span> Note</label>
                                            <input type="text" class="form-control"   value="<?php echo $data['note'];?>" name="note" id="note" required="">
                                        </div>
										
										<div class="form-group mb-3 col-4">
                                            <label><span class="text-danger">*</span> Sms Type</label>
                                           <select class="form-control" name="sms_type">
										   <option value="">select sms type</option>
										   <option value="Msg91" <?php if($set['sms_type'] == 'Msg91'){echo 'selected';}?>>Msg91</option>
										   <option value="Twilio" <?php if($set['sms_type'] == 'Twilio'){echo 'selected';}?>>Twilio</option>
										  
										   </select>
                                        </div>
										
										<div class="form-group mb-3 col-12">
										<h5 class="h5_set"><i class="fas fa-sms"></i> Msg91 Sms Configurations</h5>
										</div>
	                                    
										<div class="form-group mb-3 col-6">
                                            <label><span class="text-danger">*</span>Msg91 Auth Key</label>
                                            <input type="text" class="form-control " placeholder="Msg91 Auth Key"  value="<?php echo $set['auth_key'];?>" name="auth_key" required="">
                                        </div>
										
										<div class="form-group mb-3 col-6">
                                            <label><span class="text-danger">*</span> Msg91 Otp Template Id</label>
                                            <input type="text" class="form-control " placeholder="Msg91 Otp Template Id"  value="<?php echo $set['otp_id'];?>" name="otp_id" required="">
                                        </div>
										
										
										<div class="form-group mb-3 col-12">
										<h5 class="h5_set"><i class="fas fa-sms"></i> Twilio Sms Configurations </h5>
										</div>
										
										<div class="form-group mb-3 col-4">
                                            <label><span class="text-danger">*</span>Twilio Account SID</label>
                                            <input type="text" class="form-control " placeholder="Twilio Account SID"  value="<?php echo $set['acc_id'];?>" name="acc_id" required="">
                                        </div>
										
										<div class="form-group mb-3 col-4">
                                            <label><span class="text-danger">*</span> Twilio Auth Token</label>
                                            <input type="text" class="form-control " placeholder="Twilio Auth Token"  value="<?php echo $set['auth_token'];?>" name="auth_token" required="">
                                        </div>
										
										<div class="form-group mb-3 col-4">
                                            <label><span class="text-danger">*</span> Twilio Phone Number</label>
                                            <input type="text" class="form-control " placeholder="Twilio Phone Number"  value="<?php echo $set['twilio_number'];?>" name="twilio_number" required="">
                                        </div>
										
										
										<div class="form-group mb-3 col-12">
										<h5 class="h5_set"><i class="fa fa-phone"></i> Otp Configurations</h5>
										</div>
										
										<div class="form-group mb-3 col-4">
                                            <label><span class="text-danger">*</span> Otp Auth In Sign up ? </label>
                                            <select class="form-control" name="otp_auth">
										   <option value="">Select Option</option>
										   <option value="Yes" <?php if($set['otp_auth'] == 'Yes'){echo 'selected';}?>>Yes</option>
										   <option value="No" <?php if($set['otp_auth'] == 'No'){echo 'selected';}?>>No</option>
										   
										   </select>
                                        </div>
										
										
										<div class="col-12">
                                                <button type="submit" name="edit_setting" class="btn btn-primary mb-2" style="background-color: #7367F0; color: white; border: none; padding: 10px 24px; font-weight: 600; border-radius: 8px; transition: all 0.3s ease;">Edit Settings</button>
                                            </div>
											</div>
                                    </form>  
				
                                </div>
                            </div>
                        </div>
					</div>
						
							
						</div>
					
            </div>
			
        </div>
      


	</div>
  
    <?php include 'include/eatgft.php';?>
	<script>
$('#tip').tagsinput('items');

$('#tip').on('beforeItemAdd', function(event) {
  // check item contents
  if (!/^\d*$/.test(event.item)) {
    // set to true to prevent the item getting added
    event.cancel = true;
  }
});

function addSurchargeRow() {
  const tbody = document.getElementById('surcharge-rows');
  const newRow = document.createElement('tr');
  newRow.className = 'surcharge-row';
  newRow.innerHTML = '<td><input type="text" class="form-control" placeholder="e.g., Rain Surcharge" name="surcharge_title[]" required></td>' +
    '<td><input type="number" class="form-control" placeholder="e.g., 40" step="0.01" name="surcharge_amount[]" required></td>' +
    '<td><button type="button" class="btn btn-danger btn-sm" onclick="removeSurchargeRow(this)">Remove</button></td>';
  tbody.appendChild(newRow);
}

function removeSurchargeRow(btn) {
  btn.closest('.surcharge-row').remove();
}

// Form submission validation
document.querySelector('form')?.addEventListener('submit', function(e) {
  const titleInputs = document.querySelectorAll('input[name="surcharge_title[]"]');
  const amountInputs = document.querySelectorAll('input[name="surcharge_amount[]"]');

  // Validate each surcharge row
  let hasError = false;
  titleInputs.forEach((input, idx) => {
    if (input.value.trim() === '' && amountInputs[idx] && amountInputs[idx].value.trim() !== '') {
      alert('Please fill in the condition name for row ' + (idx + 1));
      hasError = true;
    }
  });

  amountInputs.forEach((input, idx) => {
    if (input.value.trim() === '' && titleInputs[idx] && titleInputs[idx].value.trim() !== '') {
      alert('Please fill in the amount for row ' + (idx + 1));
      hasError = true;
    }
  });

  if (hasError) {
    e.preventDefault();
    return false;
  }
});
</script>

    <?php
	if(isset($_POST['edit_setting']))
	{
		// Ensure surcharge column exists on live DB
		$col_check = $mysqli->query("SHOW COLUMNS FROM tbl_setting LIKE 'surcharge'");
		if($col_check && $col_check->num_rows == 0) {
			$mysqli->query("ALTER TABLE tbl_setting ADD COLUMN surcharge TEXT DEFAULT '[]' AFTER pdboy");
		}

		// Fix checkboxes - unchecked boxes are NOT in POST, so use isset on $_POST directly
		$is_dmode     = isset($_POST['is_dmode'])  ? '1' : '0';
		$is_tax       = isset($_POST['is_tax'])    ? '1' : '0';
		$s_note       = isset($_POST['s_note'])    ? '1' : '0';
		$is_tip       = isset($_POST['is_tip'])    ? '1' : '0';

		// Build surcharge JSON safely - completely separate from RestupdateData
		$titles  = isset($_POST['surcharge_title'])  ? (array)$_POST['surcharge_title']  : [];
		$amounts = isset($_POST['surcharge_amount']) ? (array)$_POST['surcharge_amount'] : [];
		$surcharge_arr = [];
		foreach ($titles as $i => $title) {
			$t = trim($title);
			$a = isset($amounts[$i]) ? trim($amounts[$i]) : '';
			if ($t !== '' && $a !== '') {
				$surcharge_arr[] = ['title' => $t, 'amount' => floatval($a)];
			}
		}
		// Encode and escape properly for direct SQL save
		$surcharge_json   = json_encode($surcharge_arr, JSON_UNESCAPED_UNICODE);
		$surcharge_safe   = $mysqli->real_escape_string($surcharge_json);

		$webname      = $mysqli->real_escape_string($_POST['webname'] ?? '');
		$timezone     = $mysqli->real_escape_string($_POST['timezone'] ?? '');
		$currency     = $mysqli->real_escape_string($_POST['currency'] ?? '');
		$wname        = $mysqli->real_escape_string($_POST['wname'] ?? '');
		$pstore       = $mysqli->real_escape_string($_POST['pstore'] ?? '');
		$pdboy        = $mysqli->real_escape_string($_POST['pdboy'] ?? '');
		$note         = $mysqli->real_escape_string($_POST['note'] ?? '');
		$one_key      = $mysqli->real_escape_string($_POST['one_key'] ?? '');
		$one_hash     = $mysqli->real_escape_string($_POST['one_hash'] ?? '');
		$d_key        = $mysqli->real_escape_string($_POST['d_key'] ?? '');
		$d_hash       = $mysqli->real_escape_string($_POST['d_hash'] ?? '');
		$s_key        = $mysqli->real_escape_string($_POST['s_key'] ?? '');
		$s_hash       = $mysqli->real_escape_string($_POST['s_hash'] ?? '');
		$scredit      = $mysqli->real_escape_string($_POST['scredit'] ?? '');
		$rcredit      = $mysqli->real_escape_string($_POST['rcredit'] ?? '');
		$tax          = $mysqli->real_escape_string($_POST['tax'] ?? '');
		$tip          = $mysqli->real_escape_string($_POST['tip'] ?? '');
		$sms_type     = $mysqli->real_escape_string($_POST['sms_type'] ?? '');
		$auth_key     = $mysqli->real_escape_string($_POST['auth_key'] ?? '');
		$otp_id       = $mysqli->real_escape_string($_POST['otp_id'] ?? '');
		$acc_id       = $mysqli->real_escape_string($_POST['acc_id'] ?? '');
		$auth_token   = $mysqli->real_escape_string($_POST['auth_token'] ?? '');
		$twilio_number= $mysqli->real_escape_string($_POST['twilio_number'] ?? '');
		$otp_auth     = $mysqli->real_escape_string($_POST['otp_auth'] ?? '');
		$rid = 1;

		// Handle logo upload
		$logo_sql = '';
		if (!empty($_FILES['weblogo']['name'])) {
			$target_dir = "images/website/";
			$temp = explode(".", $_FILES["weblogo"]["name"]);
			$newfilename = round(microtime(true)) . '.' . end($temp);
			$target_file = $target_dir . basename($newfilename);
			move_uploaded_file($_FILES["weblogo"]["tmp_name"], $target_file);
			$target_file_safe = $mysqli->real_escape_string($target_file);
			$logo_sql = ", weblogo='$target_file_safe'";
		}

		// Single direct SQL UPDATE — surcharge saved safely with real_escape_string
		$sql = "UPDATE tbl_setting SET
			webname='$webname',
			timezone='$timezone',
			currency='$currency',
			wname='$wname',
			pstore='$pstore',
			pdboy='$pdboy',
			surcharge='$surcharge_safe',
			one_key='$one_key',
			one_hash='$one_hash',
			d_key='$d_key',
			d_hash='$d_hash',
			s_key='$s_key',
			s_hash='$s_hash',
			scredit='$scredit',
			rcredit='$rcredit',
			is_dmode='$is_dmode',
			is_tax='$is_tax',
			tax='$tax',
			is_tip='$is_tip',
			tip='$tip',
			s_note='$s_note',
			note='$note',
			sms_type='$sms_type',
			auth_key='$auth_key',
			otp_id='$otp_id',
			acc_id='$acc_id',
			auth_token='$auth_token',
			twilio_number='$twilio_number',
			otp_auth='$otp_auth'
			$logo_sql
			WHERE id=$rid";

		$check = $mysqli->query($sql);

		if($check)
		{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Settings Updated Successfully!!", "Setting Section", {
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
	 window.location.href="setting.php"},3000);
  });
  </script>
<?php
		}
	}
		?>
	 
	
</body>

</html>