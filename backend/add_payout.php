<?php 
include 'include/main_header.php';
if($_SESSION['ltype'] != 'Restaurant')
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

function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') || 
    $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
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
							<div class="col-12">
                        <div class="fz-page-header">
                            <div>
                                <h4>Earning Report & Payout</h4>
                                <p>View earnings and manage payouts</p>
                            </div>
                            <a href="list_payout.php" class="btn-fz-outline">← Back</a>
                        </div>
                        <div class="fz-card" style="border-radius: 12px; box-shadow: 0 4px 24px rgba(34, 41, 47, 0.1); border: none; overflow: hidden;">
                            <div class="fz-card-body" style="padding: 24px;">
                                
				<div class="row">
				<div class="col-md-4">
			<div class="media-body text-center" style="background: linear-gradient(135deg, #7367F0 0%, #9E95F5 100%); padding: 20px; color: #fff; border-radius: 8px; box-shadow: 0 4px 12px rgba(115, 103, 240, 0.2);">
                <h6 style="color:#fff;"><?php 
				// Regular order earnings (vendor share after admin commission)
				$sales = $mysqli->query("SELECT SUM((o_total - (d_charge + tip)) - (o_total - (d_charge + tip)) * vcommission/100) as full_total FROM tbl_order WHERE o_status='completed' AND rest_id=".$sdata['id']."  ")->fetch_assoc();

				// Subscription revenue (same as payout_api.php calculateVendorWallet)
				$sub_sales = $mysqli->query("SELECT SUM(amount) as full_total FROM subscription_orders WHERE rest_id=".$sdata['id']." AND status IN ('active','completed')")->fetch_assoc();

				// Total payouts already made
				$payout = $mysqli->query("SELECT SUM(amt) as full_payout FROM payout_setting WHERE vid=".$sdata['id']."")->fetch_assoc();

				$total_sales   = floatval($sales['full_total'] ?? 0);
				$total_sub     = floatval($sub_sales['full_total'] ?? 0);
				$total_payouts = floatval($payout['full_payout'] ?? 0);
				$wallet = ($total_sales + $total_sub) - $total_payouts;
				
				// Display formatted balance
				echo number_format($wallet, 2, '.', '').' '.$set['currency']; 
				?></h6>
                <span>Wallet Balance</span>
              </div>
			  </div>
			  <div class="col-md-4">
			  </div>
			  <div class="col-md-4">
			<div class="media-body text-center" style="background: linear-gradient(135deg, #7367F0 0%, #9E95F5 100%); padding: 20px; color: #fff; border-radius: 8px; box-shadow: 0 4px 12px rgba(115, 103, 240, 0.2);">
                <h6 class="mb-1" style="color:#fff;"><?php echo $set['pstore'].' '.$set['currency'];?></h6>
                <span>Wallet Min Balance For Withdraw</span>
              </div>
			  </div>
			  </div>
				<br>
				
				<?php 
				// Show helpful message if wallet balance is 0
				if($wallet <= 0) {
				?>
				<div class="alert alert-info alert-dismissible fade show" role="alert">
					<strong><i class="fa fa-info-circle"></i> No Balance Available</strong>
					<p class="mb-0">Your current wallet balance is <strong><?php echo number_format($wallet, 2).' '.$set['currency']; ?></strong>. You need to complete orders to earn money before you can request a payout.</p>
					<p class="mb-0 mt-2"><small><strong>How earnings work:</strong> When customers place orders and the orders are marked as "Completed", the earnings will be added to your wallet balance after deducting the platform commission.</small></p>
					<button type="button" class="close" data-dismiss="alert" aria-label="Close">
						<span aria-hidden="true">&times;</span>
					</button>
				</div>
				<?php } elseif($wallet < $set['pstore']) { ?>
				<div class="alert alert-warning alert-dismissible fade show" role="alert">
					<strong><i class="fa fa-exclamation-triangle"></i> Minimum Withdrawal Not Met</strong>
					<p class="mb-0">Your current balance is <strong><?php echo number_format($wallet, 2).' '.$set['currency']; ?></strong>, but the minimum withdrawal amount is <strong><?php echo $set['pstore'].' '.$set['currency']; ?></strong>.</p>
					<p class="mb-0 mt-2"><small>You need <strong><?php echo number_format($set['pstore'] - $wallet, 2).' '.$set['currency']; ?></strong> more to request a payout.</small></p>
					<button type="button" class="close" data-dismiss="alert" aria-label="Close">
						<span aria-hidden="true">&times;</span>
					</button>
				</div>
				<?php } else { ?>
				<div class="alert alert-success alert-dismissible fade show" role="alert">
					<strong><i class="fa fa-check-circle"></i> You Can Request Payout</strong>
					<p class="mb-0">Your wallet balance is <strong><?php echo number_format($wallet, 2).' '.$set['currency']; ?></strong>. You can request a payout of any amount between <strong><?php echo $set['pstore'].' '.$set['currency']; ?></strong> and <strong><?php echo number_format($wallet, 2).' '.$set['currency']; ?></strong>.</p>
					<button type="button" class="close" data-dismiss="alert" aria-label="Close">
						<span aria-hidden="true">&times;</span>
					</button>
				</div>
				<?php } ?>
				
				<!-- Bank Details Section -->
				<div class="row mb-4">
					<div class="col-md-12">
						<div class="card">
							<div class="card-header" style="background:#f8f9fa;">
								<h5 class="mb-0"><i class="fa fa-bank"></i> Your Bank Account Details</h5>
								<small class="text-muted">These details will be used for payout transfer</small>
							</div>
							<div class="card-body">
								<div class="row">
									<div class="col-md-6">
										<div class="form-group">
											<label><strong>Bank Name:</strong></label>
											<p class="form-control-static"><?php echo !empty($sdata['bank_name']) ? $sdata['bank_name'] : '<span class="text-danger">Not Set</span>'; ?></p>
										</div>
										<div class="form-group">
											<label><strong>Account Number:</strong></label>
											<p class="form-control-static"><?php echo !empty($sdata['acc_number']) ? $sdata['acc_number'] : '<span class="text-danger">Not Set</span>'; ?></p>
										</div>
										<div class="form-group">
											<label><strong>Account Holder Name:</strong></label>
											<p class="form-control-static"><?php echo !empty($sdata['receipt_name']) ? $sdata['receipt_name'] : '<span class="text-danger">Not Set</span>'; ?></p>
										</div>
									</div>
									<div class="col-md-6">
										<div class="form-group">
											<label><strong>IFSC Code:</strong></label>
											<p class="form-control-static"><?php echo !empty($sdata['ifsc']) ? $sdata['ifsc'] : '<span class="text-danger">Not Set</span>'; ?></p>
										</div>
										<div class="form-group">
											<label><strong>UPI ID:</strong></label>
											<p class="form-control-static"><?php echo !empty($sdata['upi_id']) ? $sdata['upi_id'] : '<span class="text-danger">Not Set</span>'; ?></p>
										</div>
									</div>
								</div>
								<?php 
								// Check if bank details are complete
								$bank_details_complete = !empty($sdata['bank_name']) && !empty($sdata['acc_number']) && !empty($sdata['ifsc']) && !empty($sdata['receipt_name']);
								if(!$bank_details_complete) {
								?>
								<div class="alert alert-warning">
									<i class="fa fa-exclamation-triangle"></i> <strong>Incomplete Bank Details!</strong> 
									Please update your bank account details in your profile to request payouts.
								</div>
								<?php } ?>
							</div>
						</div>
					</div>
				</div>
				
                                <form method="post">
                                    
                                   
                                        
                                        <div class="form-group">
                                            <label>Payout Amount</label>
                                            <input type="number" min="<?php echo $set['pstore']; ?>" max="<?php echo $wallet; ?>" step="0.01" class="fz-form-control" name="amt" placeholder="Enter amount between <?php echo $set['pstore'].' and '.number_format($wallet, 2); ?>" required="" <?php echo (!$bank_details_complete || $wallet < $set['pstore']) ? 'disabled' : ''; ?>>
											<?php if(!$bank_details_complete) { ?>
											<small class="text-danger">Please complete your bank details first</small>
											<?php } elseif($wallet < $set['pstore']) { ?>
											<small class="text-danger">Insufficient balance. Minimum withdrawal is <?php echo $set['pstore'].' '.$set['currency']; ?></small>
											<?php } else { ?>
											<small class="text-muted">You can withdraw between <?php echo $set['pstore'].' '.$set['currency']; ?> and <?php echo number_format($wallet, 2).' '.$set['currency']; ?></small>
											<?php } ?>
                                        </div>
										 
                                        
										
                                    
                                    <div class="text-left">
                                        <button name="icat" class="btn-fz-primary" <?php echo (!$bank_details_complete || $wallet < $set['pstore']) ? 'disabled' : ''; ?>>Request Payout</button>
										<?php if($wallet >= $set['pstore'] && $bank_details_complete) { ?>
										<button type="button" class="btn btn-info" onclick="document.getElementsByName('amt')[0].value = <?php echo $wallet; ?>">Request Full Amount (<?php echo number_format($wallet, 2).' '.$set['currency']; ?>)</button>
										<?php } ?>
                                    </div>
                                </form>
				
                            
                            </div>
                        </div>
                    </div>
						
							
						</div>
					
            </div>
			
        </div>
      


	</div>
  
    <?php include 'include/eatgft.php';?>
    
	<?php 
		if(isset($_POST['icat']))
		{
			$amt = $_POST['amt'];
			
			// IMPORTANT: Recalculate wallet balance for validation (includes tip deduction)
			$sales  = $mysqli->query("select sum((o_total - (d_charge + tip)) - (o_total - (d_charge + tip)) * vcommission/100) as full_total from tbl_order where o_status='completed'  and  rest_id=".$sdata['id']."")->fetch_assoc();
			$payout = $mysqli->query("select sum(amt) as full_payout from payout_setting where vid=".$sdata['id']."")->fetch_assoc();
			
			$total_sales = floatval($sales['full_total'] ?? 0);
			$total_payouts = floatval($payout['full_payout'] ?? 0);
			$wallet = $total_sales - $total_payouts;
			
			// Debug: Show values (comment out in production)
			// echo "<!-- DEBUG: Total Sales: $total_sales | Total Payouts: $total_payouts | Wallet: $wallet | Requested: $amt -->";
			
if($set['pstore'] > $amt)
{
?>

	 <script type="text/javascript">
	  
  $(document).ready(function() {
	  var currency = "<?php echo $set['currency'];?>";
	var limit = "<?php echo $set['pstore']; ?>";
    toastr.error('Minimum '+limit+currency+' for withdraw amount.!!', "Limit Cross REQUEST!!", {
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
	 window.location.href="add_payout.php"},3000);
  });
  </script>
	 
	<?php 
}
else if($wallet < $amt)
{
	?>
	<script type="text/javascript">
	  
  $(document).ready(function() {
	var walletBalance = "<?php echo number_format($wallet, 2); ?>";
	var requestedAmount = "<?php echo number_format($amt, 2); ?>";
	var currency = "<?php echo $set['currency']; ?>";

    toastr.error('Your wallet balance is '+walletBalance+currency+'. You requested '+requestedAmount+currency+'. Please enter an amount equal to or less than your wallet balance.', "Insufficient Wallet Balance!", {
                     timeOut: 7e3,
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
	 window.location.href="add_payout.php"},3000);
  });
  </script>
  
	<?php 
}
else 
{
	$timestamp = date("Y-m-d H:i:s");
	$rand = substr(md5(microtime()),rand(0,26),3).'-'.$timestamp;
$store_id = $sdata['id'];
 $table="payout_setting";
  $field_values=array("amt","status","vid","r_date","rid");
  $data_values=array("$amt",'pending',"$store_id","$timestamp","$rand");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>

<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Payout Submit Successfully!!", "Payout Section!!", {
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
	 window.location.href="add_payout.php"},3000);
  });
  </script>
  

  
<?php 
}
 
}
}
		?>
	
									
</body>

</html>