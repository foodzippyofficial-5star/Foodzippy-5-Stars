  <?php include 'include/main_header.php';?>

<style>
	#example.payout-admin-table {
		border-collapse: separate;
		border-spacing: 0;
	}

	#example.payout-admin-table thead th {
		padding: 14px 12px !important;
		white-space: nowrap;
		font-weight: 600;
		letter-spacing: 0.2px;
	}

	#example.payout-admin-table tbody td {
		padding: 12px 12px !important;
		vertical-align: top;
	}

	#example.payout-admin-table th:nth-child(1) { min-width: 70px; }
	#example.payout-admin-table th:nth-child(2) { min-width: 190px; }
	#example.payout-admin-table th:nth-child(3) { min-width: 110px; }
	#example.payout-admin-table th:nth-child(4) { min-width: 180px; }
	#example.payout-admin-table th:nth-child(5) { min-width: 130px; }
	#example.payout-admin-table th:nth-child(6) { min-width: 190px; }
	#example.payout-admin-table th:nth-child(7) { min-width: 170px; }
	#example.payout-admin-table th:nth-child(8) { min-width: 250px; }
	#example.payout-admin-table th:nth-child(9) { min-width: 130px; }
	#example.payout-admin-table th:nth-child(10) { min-width: 170px; }

	.payout-request-id {
		font-weight: 600;
		color: #2f3a4c;
		line-height: 1.4;
		word-break: break-word;
	}

	.payout-amount {
		font-weight: 700;
		color: #35b942;
	}

	.payout-restaurant,
	.payout-mobile,
	.payout-date,
	.payout-upi {
		color: #4d5c74;
		word-break: break-word;
	}

	.payout-bank-card {
		font-size: 13px;
		line-height: 1.45;
		color: #4f5f78;
		background: #f7f9fc;
		border: 1px solid #e8edf4;
		border-radius: 8px;
		padding: 8px 10px;
		min-width: 230px;
	}

	.payout-bank-card strong {
		color: #37445a;
	}

	.payout-status-badge {
		padding: 8px 14px;
		font-weight: 600;
		border-radius: 6px;
	}

	.payout-process-btn {
		padding: 9px 16px !important;
		border-radius: 10px !important;
		font-weight: 600;
	}

	.payout-completed-note {
		padding: 6px 0;
		line-height: 1.4;
	}
</style>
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
							<?php
							if(isset($_GET['payout']))
							{
								?>
								<h4>Make Payout</h4>
								<p>Process and manage payouts</p>
								<?php
							}
							else
							{
							?>
                                <h4>Payout List</h4>
                                <p>View and manage all payouts</p>
							<?php } ?>
                            </div>
                            <?php if($_SESSION['ltype'] == 'Restaurant') { ?>
                            <a href="add_payout.php" class="btn-fz-primary">
                                <i class="fa fa-plus"></i> Add Payout
                            </a>
                            <?php } ?>
                        </div>
                        <div class="fz-card">
                            <div class="fz-card-body">
                                <div class="table-responsive">
								<?php 
								
								if($_SESSION['ltype'] == 'Restaurant')
	{
		?>
                                    <table id="example">
                                        <thead>
                                                <tr>
                                                <th class="text-center">
                                                    #
                                                </th>
                                               <th>Request Id</th>
                                    <th>Amount</th>
                                   
									<th>Request Date</th>
									<th>Status</th>
									<th>Payment Method</th>
									<th>Payment Proof</th>
                                                </tr>
                                            </thead>
                                        <tbody class="main">
                                            <?php 
                                $sel = $mysqli->query("select * from payout_setting where vid=".$sdata['id']." ORDER BY r_date DESC");
                                $i=0;
                                while($row = $sel->fetch_assoc())
                                {
                                    $i= $i + 1;
                                ?>
                                <tr>
                                    
                                    <td class="text-center"><?php echo $i; ?></td>
			<td><strong><?php echo $row['rid'];?></strong></td> 
                                    <td><strong class="text-success"><?php echo $row['amt'].' '.$set['currency'];?></strong></td>
									
									 <td><?php echo date("M d, Y h:i A", strtotime($row['r_date']));?></td>
									 <td>
										<?php 
										if($row['status'] == 'pending') {
											echo '<span class="badge badge-warning" style="padding:8px 15px;">⏳ Pending</span>';
										} elseif($row['status'] == 'completed') {
											echo '<span class="badge badge-success" style="padding:8px 15px;">✓ Completed</span>';
										} elseif($row['status'] == 'rejected') {
											echo '<span class="badge badge-danger" style="padding:8px 15px;">✗ Rejected</span>';
										} else {
											echo '<span class="badge badge-secondary" style="padding:8px 15px;">'.ucfirst($row['status']).'</span>';
										}
										?>
									</td>
									<td>
										<?php 
										if($row['status'] == 'pending') {
											echo '<span class="text-muted">Awaiting admin approval</span>';
										} else {
											echo !empty($row['p_by']) ? '<span class="badge badge-info">'.$row['p_by'].'</span>' : '<span class="text-muted">-</span>';
										}
										?>
									</td>
									<td>
										<?php if($row['status'] == 'completed' && !empty($row['proof'])) { ?>
										<a href="<?php echo $row['proof'];?>" class="mm" data-exthumbimage="<?php echo $row['proof'];?>" data-src="<?php echo $row['proof'];?>">
											<img src="<?php echo $row['proof'];?>" width="80" height="80" style="border-radius:5px;"/>
										</a>
										<?php } else { ?>
										<span class="text-muted">-</span>
										<?php } ?>
									</td>
                                   
                                   
                                </tr>
								<?php } ?>
                                        </tbody>
                                        
                                    </table>
	<?php } else { ?>
	<?php 
	if(isset($_GET['payout']))
						{
							// Get payout request details
							$payout_id = intval($_GET['payout']);
							$payout_details = $mysqli->query("SELECT * FROM payout_setting WHERE id = {$payout_id}")->fetch_assoc();
							$vdetails = $mysqli->query("SELECT * FROM rest_details WHERE id = {$payout_details['vid']}")->fetch_assoc();
							?>
							
							<!-- Payout Processing Form -->
							<div class="row">
								<div class="col-md-6">
									<div class="card">
										<div class="card-header" style="background:#f8f9fa;">
											<h5 class="mb-0"><i class="fa fa-info-circle"></i> Payout Request Details</h5>
										</div>
										<div class="card-body">
											<table class="table table-borderless">
												<tr>
													<th width="40%">Request ID:</th>
													<td><strong><?php echo $payout_details['rid']; ?></strong></td>
												</tr>
												<tr>
													<th>Amount:</th>
													<td><strong class="text-success"><?php echo $payout_details['amt'].' '.$set['currency']; ?></strong></td>
												</tr>
												<tr>
													<th>Restaurant:</th>
													<td><?php echo $vdetails['title']; ?></td>
												</tr>
												<tr>
													<th>Mobile:</th>
													<td><?php echo $vdetails['mobile']; ?></td>
												</tr>
												<tr>
													<th>Request Date:</th>
													<td><?php echo date("F d, Y h:i A", strtotime($payout_details['r_date'])); ?></td>
												</tr>
												<tr>
													<th>Status:</th>
													<td>
														<span class="badge badge-warning"><?php echo ucfirst($payout_details['status']); ?></span>
													</td>
												</tr>
											</table>
										</div>
									</div>
								</div>
								
								<div class="col-md-6">
									<div class="card">
										<div class="card-header" style="background:#f8f9fa;">
											<h5 class="mb-0"><i class="fa fa-bank"></i> Bank Account Details</h5>
										</div>
										<div class="card-body">
											<table class="table table-borderless">
												<tr>
													<th width="40%">Bank Name:</th>
													<td><?php echo $vdetails['bank_name']; ?></td>
												</tr>
												<tr>
													<th>Account Number:</th>
													<td><strong><?php echo $vdetails['acc_number']; ?></strong></td>
												</tr>
												<tr>
													<th>Account Holder:</th>
													<td><?php echo $vdetails['receipt_name']; ?></td>
												</tr>
												<tr>
													<th>IFSC Code:</th>
													<td><strong><?php echo $vdetails['ifsc']; ?></strong></td>
												</tr>
												<tr>
													<th>UPI ID:</th>
													<td><?php echo !empty($vdetails['upi_id']) ? $vdetails['upi_id'] : '<span class="text-muted">Not provided</span>'; ?></td>
												</tr>
											</table>
										</div>
									</div>
								</div>
							</div>
							
							<div class="row mt-3">
								<div class="col-md-12">
									<div class="card">
										<div class="card-header" style="background:#f8f9fa;">
											<h5 class="mb-0"><i class="fa fa-check-circle"></i> Complete Payout</h5>
										</div>
										<div class="card-body">
											<form class="form" method="post"  enctype="multipart/form-data">
												<div class="form-body">
													<div class="row">
														<div class="col-md-6">
															<div class="form-group">
																<label for="cname"><span class="text-danger">*</span> Payment Method</label>
																<select name="pby" class="fz-form-control" required>
																	<option value="">Select Payment Method</option>
																	<option value="UPI">UPI</option>
																	<option value="BANK_TRANSFER">Bank Transfer</option>
																	<option value="NEFT">NEFT</option>
																	<option value="RTGS">RTGS</option>
																	<option value="IMPS">IMPS</option>
																</select>
															</div>
														</div>
														
														<div class="col-md-6">
															<div class="form-group">
																<label><span class="text-danger">*</span> Payment Proof (Screenshot/Receipt)</label>
																<input type="hidden" name="request_id" value="<?php echo $_GET['payout'];?>"/>
																<div class="custom-file">
																	<input type="file" name="p_proof" class="custom-file-input" required>
																	<label class="custom-file-label">Choose Payment Proof</label>
																</div>
																<small class="text-muted">Upload transaction screenshot or payment receipt</small>
															</div>
														</div>
													</div>
													
													<div class="form-group">
														<label>Transaction Notes (Optional)</label>
														<textarea name="notes" class="fz-form-control" rows="3" placeholder="Enter any transaction notes or reference number"></textarea>
													</div>
												</div>

												<div class="text-left">
													<button name="mark_com" class="btn btn-success btn-lg">
														<i class="fas fa-check"></i> Complete Payout
													</button>
													<a href="list_payout.php" class="btn btn-secondary btn-lg">
														<i class="fas fa-times"></i> Cancel
													</a>
												</div>
											</form>
										</div>
									</div>
								</div>
							</div>
						
						<?php 
						}
						else 
						{
						?>
	  <table id="example" class="payout-admin-table">
                                       <thead>
                                                <tr>
                                                <th class="text-center">
                                                    #
                                                </th>
                                               <th>Request Id</th>
                                    <th>Amount</th>
                                   
									<th>Restaurant Name</th>
									<th>Vendor Mobile</th>
									<th>Request Date</th>
									<th>UPI Address</th>
                                    <th>Bank Details</th>
									 <th>Status</th>
									<th>Action</th>
                                                </tr>
                                            </thead>
                                        <tbody>
                                            <?php 
											 $stmt = $mysqli->query("SELECT * FROM `payout_setting` ORDER BY r_date DESC");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td class="text-center">
                                                    <?php echo $i; ?>
                                                </td>
                                                <td><div class="payout-request-id"><?php echo htmlspecialchars($row['rid']);?></div></td> 
                                    <td><span class="payout-amount"><?php echo $row['amt'].' '.$set['currency'];?></span></td>
									<?php 
									$vdetails = $mysqli->query("select * from rest_details where id=".$row['vid']."")->fetch_assoc();
									?>
									<td><div class="payout-restaurant"><?php echo htmlspecialchars($vdetails['title']);?></div></td>
									 <td><div class="payout-mobile"><?php echo htmlspecialchars($vdetails['mobile']);?></div></td>
									 <td><div class="payout-date"><?php echo date("M d, Y h:i A", strtotime($row['r_date']));?></div></td>
									<td><div class="payout-upi"><?php echo !empty($vdetails['upi_id']) ? htmlspecialchars($vdetails['upi_id']) : '<span class="text-muted">-</span>';?></div></td>
									<td>
										<div class="payout-bank-card">
											<strong>Bank:</strong> <?php echo htmlspecialchars($vdetails['bank_name']);?><br>
											<strong>A/C:</strong> <?php echo htmlspecialchars($vdetails['acc_number']);?><br>
											<strong>Name:</strong> <?php echo htmlspecialchars($vdetails['receipt_name']);?><br>
											<strong>IFSC:</strong> <?php echo htmlspecialchars($vdetails['ifsc']);?>
										</div>
									</td>
									 
									 <td>
										<?php 
										if($row['status'] == 'pending') {
											echo '<span class="badge badge-warning payout-status-badge">Pending</span>';
										} elseif($row['status'] == 'completed') {
											echo '<span class="badge badge-success payout-status-badge">Completed</span>';
										} elseif($row['status'] == 'rejected') {
											echo '<span class="badge badge-danger payout-status-badge">Rejected</span>';
										} else {
											echo '<span class="badge badge-secondary payout-status-badge">'.ucfirst($row['status']).'</span>';
										}
										?>
										<?php if($row['status'] == 'completed' && !empty($row['proof'])) { ?>
										<br><br>
										<a href="<?php echo $row['proof'];?>" target="_blank" class="btn btn-sm btn-info">
											<i class="fa fa-eye"></i> View Proof
										</a>
										<?php } ?>
									</td>
                                     <td>
									 <?php if($row['status'] == 'pending') {?>
									<a href="?payout=<?php echo $row['id'];?>">
										<button class="btn shadow-z-2 btn-success gradient-mint payout-process-btn">
											<i class="fa fa-check"></i> Process Payout
										</button>
									</a>
									 <?php } elseif($row['status'] == 'completed') { ?>
									 <div class="payout-completed-note">
										 <i class="fa fa-check-circle text-success"></i> Completed<br>
										 <small class="text-muted">on <?php echo date("M d, Y", strtotime($row['r_date']));?></small>
									 </div>
									 <?php } else { ?>
									 <p><?php echo ucfirst($row['status']);?></p>
									 <?php } ?>
									</td>
                                                </tr>
<?php } ?>                                           
                                        </tbody>
                                        
                                    </table>
	<?php } }?>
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
						if(isset($_POST['mark_com']))
						{
							$pby = $_POST['pby'];
							$id = $_POST['request_id'];
							
       $target_dir = "images/proof/";
								$temp = explode(".", $_FILES["p_proof"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);
       
        

       move_uploaded_file($_FILES["p_proof"]["tmp_name"], $target_file);
						
						$status = 'completed';
						$table="payout_setting";
  $field = array('proof'=>$target_file,'p_by'=>$pby,'status'=>$status);
  $where = "where id=".$id."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
  <script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Payout Sent Successfully!!", "PayOut Section!!", {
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
	 window.location.href="list_payout.php"},3000);
  });
  </script>
  
<?php 
}

						}
						?>
	
</body>

</html>