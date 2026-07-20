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
							<div class="col-12">
                        <div class="card" style="border-radius: 12px; box-shadow: 0 4px 24px rgba(34, 41, 47, 0.1); border: none; overflow: hidden;">
						
						<?php 
						if(isset($_GET['uid']))
						{
							$udata = $mysqli->query("select * from tbl_user where id=".$_GET['uid']."")->fetch_assoc();
							if($udata['name'] == '')
							{
								?>
								<script>
						window.location.href="userlist.php";
						</script>
								<?php 
							}
						}
					else 
					{
						?>
						<script>
						window.location.href="userlist.php";
						</script>
						<?php 
					}
						
						?>
                            <style>
                                .dbs {
                                    border-collapse: collapse;
                                    width: 100%;
                                }
                                .dbs thead {
                                    background-color: #7367F0;
                                    color: white;
                                }
                                .dbs th {
                                    padding: 16px 14px;
                                    text-align: left;
                                    font-weight: 600;
                                    font-size: 13px;
                                    letter-spacing: 0.2px;
                                    white-space: nowrap;
                                    border: none;
                                }
                                .dbs td {
                                    padding: 16px 14px;
                                    border: none;
                                    border-bottom: 1px solid #f0f0f0;
                                    word-wrap: break-word;
                                    vertical-align: middle;
                                }
                                .dbs tbody tr:last-child td {
                                    border-bottom: none;
                                }
                                .dbs tbody tr {
                                    transition: background-color 0.2s;
                                }
                                .dbs tbody tr:hover {
                                    background-color: #f8f7fa;
                                }
                            </style>
                            <div class="card-header" style="background: #ffffff; border-bottom: 1px solid #f0f0f0; padding: 20px 24px;">
                                <h4 class="card-title" style="margin: 0; font-size: 18px; font-weight: 700; color: #1a1a1a;"><?php echo htmlspecialchars($udata['name']);?> Card Report</h4>
                            </div>
                            <div class="card-body" style="padding: 24px;">
							<div class="row">
							<div class="col-xl-3 col-xxl-6 col-lg-6 col-sm-6">
							
						<div class="widget-stat card bg-primary">
							<div class="card-body p-4">
								<div class="media">
									<span class="mr-3">
										<i class="fa fa-first-order"></i>
									</span>
									<div class="media-body text-white text-right">
										<p class="mb-1">Total Orders</p>
										<h3 class="text-white"><?php echo $mysqli->query("select * from tbl_order where uid=".$_GET['uid']."")->num_rows;?></h3>
									</div>
								</div>
							</div>
						</div>
						
                    </div>
					
					<div class="col-xl-3 col-xxl-6 col-lg-6 col-sm-6">
						<div class="widget-stat card bg-success">
							<div class="card-body p-4">
								<div class="media">
									<span class="mr-3">
										<div  style="color:white;font-weight:bold;">
                       <?php echo $set['currency'];?>                        </div>
									</span>
									<div class="media-body text-white text-right">
										<p class="mb-1">Wallet Balance</p>
										<h3 class="text-white"><?php echo $udata['wallet'].' '.$set['currency'];?></h3>
									</div>
								</div>
							</div>
						</div>
                    </div>
					
					<div class="col-xl-3 col-xxl-6 col-lg-6 col-sm-6">
						<div class="widget-stat card bg-info">
							<div class="card-body p-4">
								<div class="media">
									<span class="mr-3">
										<div  style="color:white;font-weight:bold;">
                       <?php echo $set['currency'];?>                        </div>
									</span>
									<div class="media-body text-white text-right">
										<p class="mb-1">Wallet Active?</p>
										<h3 class="text-white"><?php if($udata['is_verify'] == 1) {echo 'Yes';}else {echo 'No';}?></h3>
									</div>
								</div>
							</div>
						</div>
                    </div>

					<div class="col-xl-3 col-xxl-6 col-lg-6 col-sm-6">
						<?php
						// Calculate total order value
						$order_result = $mysqli->query("
							SELECT COALESCE(SUM(o_total), 0) as total
							FROM tbl_order
							WHERE uid=" . intval($_GET['uid']) . " AND o_status='Completed'
						");
						$total_order_value = $order_result ? $order_result->fetch_assoc() : ['total' => 0];
						$total_spent = floatval($total_order_value['total'] ?? 0);
						?>
						<div class="widget-stat card bg-warning">
							<div class="card-body p-4">
								<div class="media">
									<span class="mr-3">
										<div  style="color:white;font-weight:bold;">₹</div>
									</span>
									<div class="media-body text-white text-right">
										<p class="mb-1">Total Order Value</p>
										<h3 class="text-white">₹<?php echo number_format($total_spent, 2); ?></h3>
									</div>
								</div>
							</div>
						</div>
                    </div>


					</div>
					</div>


					 <div class="card-header">

								                    <h4 class="card-title">Add Balance OR Substract Balance</h4>
				                            </div>
                            <div class="card-body">
                                <div class="basic-form">
												<form method="post">
                                       
									   <div class="form-group">
                                            <label>Amount</label>
                                            <input type="text" class="form-control numberonly" placeholder="Enter Amount" name="amt" required="">
                                        </div>
										
                                      
										
										<div class="col-12">
                                                <button type="submit" name="add_bal" class="btn btn-success mb-2">+ Add Amount</button>
												<button type="submit" name="sub_bal" class="btn btn-danger mb-2"> - Substract Amount</button>
                                            </div>
                                    </form>
				                                </div>
                            </div>
							
							
							
							
					<?php 
					if($udata['is_verify'] == 1)
					{
					?>
					<div class="card-header">
                                <h4 class="card-title"><?php echo $udata['name'];?> Wallet Verify Data</h4>
                            </div>
							 <div class="card-body">
                                <div class="table-responsive">
                                    <table class="dbs">
                                        <thead>
                                            <tr>
                                               <th class="text-center">
                                                    Sr No.
                                                </th>
												<th class="text-center">
                                                   First Name
                                                </th>
												<th class="text-center">
                                                   Last Name
                                                </th>
												 <th>D.O.B</th>
                                                <th>Goverment Proof Title</th>
												<th>Goverment Proof Number</th>
                                                
                                                
                                                
                                               
												<th>Mobile</th>
                                               
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
											 $stmt = $mysqli->query("SELECT * FROM `tbl_wallet_data` where uid=".$_GET['uid']."");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td class="align-middle">
                                                    <?php echo $i; ?>
                                                </td>
												<td class="align-middle"> <?php echo $row['fname']; ?></td>
												<td><?php echo $row['lname']; ?></td>
                                                <td> <?php echo $row['dob']; ?></td>
												<td> <?php echo $row['title']; ?></td>
												<td> <?php echo $row['gnum']; ?></td>
                                                <td> <?php echo $row['mobile']; ?></td>
												
                                                
                                               
												
												
																								
												
                                                </tr>
<?php } ?>                                           
                                        </tbody>
                                        
                                    </table>
                                </div>
                            </div>
					<?php } ?>
					<div class="card-header">
                                <h4 class="card-title"><?php echo $udata['name'];?> Wallet Transaction Report</h4>
                            </div>
							 <div class="card-body">
                                <div class="table-responsive">
                                    <table class="dbs">
                                        <thead>
                                            <tr>
                                               <th class="text-center">
                                                    Sr No.
                                                </th>
												<th class="text-center">
                                                   Wallet Id
                                                </th>
												 <th>Datetime</th>
                                                <th>Message</th>
                                                
                                                
                                                
                                               
												<th>Status</th>
                                                <th>Amount</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
											 $stmt = $mysqli->query("SELECT * FROM `wallet_report` where uid=".$_GET['uid']." order by id desc");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td class="align-middle">
                                                    <?php echo $i; ?>
                                                </td>
												<td class="align-middle"> <?php echo $row['id']; ?></td>
												<td><?php echo date("F d, h:i A", strtotime($row['tdate'])); ?></td>
                                                <td> <?php echo $row['message']; ?></td>
                                                
												
                                                
                                               
												
												
																								<?php if($row['status'] == 'Credit') { ?>
                                                <td><div class="badge badge-success">Credit</div></td>
												<?php } else { ?>
												<td><div class="badge badge-danger">Debit</div></td>
												<?php } ?>
												
												<?php if($row['status'] == 'Credit') { ?>
                                                <td><div class="text text-success">+ <?php echo $row['amt'];?></div></td>
												<?php } else { ?>
												<td><div class="text text-danger">- <?php echo $row['amt'];?></div></td>
												<?php } ?>
												
                                                </tr>
<?php } ?>                                           
                                        </tbody>
                                        
                                    </table>
                                </div>
                            </div>
							
							<div class="card-header">
                                <h4 class="card-title"><?php echo $udata['name'];?> Order Report</h4>
                            </div>

							<!-- Total Order Value -->
							<div style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); padding: 30px; border-radius: 8px; color: white; text-align: center; margin: 20px;">
								<h5 style="font-size: 16px; margin: 0 0 10px 0; opacity: 0.9;">💰 Total Order Value</h5>
								<h2 style="font-size: 40px; margin: 0; font-weight: bold;">₹<?php
									$tq = $mysqli->query("SELECT COALESCE(SUM(o_total), 0) as ttl FROM tbl_order WHERE uid=" . intval($_GET['uid']) . " AND o_status='Completed'");
									$td = $tq ? $tq->fetch_assoc() : ['ttl' => 0];
									echo number_format(floatval($td['ttl'] ?? 0), 2);
								?></h2>
								<p style="margin: 10px 0 0 0; font-size: 13px; opacity: 0.85;">Total spent on completed orders</p>
							</div>

							<!-- Weekly Spending Bar Chart -->
							<?php
							$uid = intval($_GET['uid']);

							// Determine the filter type
							$filter_type = isset($_POST['filter_type']) ? $_POST['filter_type'] : 'last4weeks';
							$selected_month = isset($_POST['month']) ? $_POST['month'] : date('Y-m');
							$selected_week = isset($_POST['week']) ? intval($_POST['week']) : 1;

							// Build the query based on filter type
							if($filter_type == 'custom') {
								// Custom: Month and Week selection
								$month_year = explode('-', $selected_month);
								$year = intval($month_year[0]);
								$month = intval($month_year[1]);

								// Calculate start and end dates for the selected week
								$first_day = strtotime("$year-$month-01");
								$week_start_day = $first_day + (($selected_week - 1) * 7 * 86400);
								$week_end_day = $week_start_day + (6 * 86400);

								$week_start_date = date('Y-m-d', $week_start_day);
								$week_end_date = date('Y-m-d', $week_end_day);

								$query = "
								SELECT
									WEEK(odate) as week_of_year,
									YEAR(odate) as year_num,
									DATE_FORMAT(MIN(odate), '%b %d') as week_start,
									COALESCE(SUM(o_total), 0) as total_spent,
									COUNT(*) as order_count
								FROM tbl_order
								WHERE uid = $uid AND o_status = 'Completed'
									AND DATE(odate) BETWEEN '$week_start_date' AND '$week_end_date'
								GROUP BY DATE_FORMAT(odate, '%Y-%m-%d')
								ORDER BY odate ASC
								";
							} else if($filter_type == 'last8weeks') {
								$query = "
								SELECT
									YEARWEEK(odate) as week_num,
									WEEK(odate) as week_of_year,
									YEAR(odate) as year_num,
									DATE_FORMAT(MIN(odate), '%b %d') as week_start,
									COALESCE(SUM(o_total), 0) as total_spent,
									COUNT(*) as order_count
								FROM tbl_order
								WHERE uid = $uid AND o_status = 'Completed'
									AND odate >= DATE_SUB(NOW(), INTERVAL 8 WEEK)
								GROUP BY YEARWEEK(odate)
								ORDER BY YEARWEEK(odate) DESC
								";
							} else if($filter_type == 'last3months') {
								$query = "
								SELECT
									DATE_FORMAT(odate, '%Y-%m') as month_year,
									DATE_FORMAT(MIN(odate), '%b %Y') as month_display,
									COALESCE(SUM(o_total), 0) as total_spent,
									COUNT(*) as order_count
								FROM tbl_order
								WHERE uid = $uid AND o_status = 'Completed'
									AND odate >= DATE_SUB(NOW(), INTERVAL 3 MONTH)
								GROUP BY DATE_FORMAT(odate, '%Y-%m')
								ORDER BY DATE_FORMAT(odate, '%Y-%m') DESC
								";
							} else {
								// Default: Last 4 weeks
								$query = "
								SELECT
									YEARWEEK(odate) as week_num,
									WEEK(odate) as week_of_year,
									YEAR(odate) as year_num,
									DATE_FORMAT(MIN(odate), '%b %d') as week_start,
									COALESCE(SUM(o_total), 0) as total_spent,
									COUNT(*) as order_count
								FROM tbl_order
								WHERE uid = $uid AND o_status = 'Completed'
									AND odate >= DATE_SUB(NOW(), INTERVAL 4 WEEK)
								GROUP BY YEARWEEK(odate)
								ORDER BY YEARWEEK(odate) DESC
								";
							}

							$weekly_data = [];
							$max_amount = 0;
							$result = $mysqli->query($query);

							if($result) {
								while($row = $result->fetch_assoc()) {
									$weekly_data[] = $row;
									if($row['total_spent'] > $max_amount) {
										$max_amount = $row['total_spent'];
									}
								}
							}
							$weekly_data = array_reverse($weekly_data);
							?>

							<div style="padding: 30px; margin: 20px; background: #f8f9fa; border-radius: 8px;">
								<h5 style="font-size: 16px; margin: 0 0 20px 0; color: #333; font-weight: 600;">📊 Weekly Spending Breakdown</h5>

								<!-- Filter Controls -->
								<form method="POST" style="margin-bottom: 20px;">
									<div style="display: flex; gap: 10px; flex-wrap: wrap; align-items: center;">
										<!-- Quick Filter Buttons -->
										<button type="submit" name="filter_type" value="last4weeks" style="padding: 8px 15px; border: 1px solid #7367F0; background: <?php echo $filter_type == 'last4weeks' ? '#7367F0' : 'white'; ?>; color: <?php echo $filter_type == 'last4weeks' ? 'white' : '#7367F0'; ?>; border-radius: 4px; cursor: pointer; font-size: 13px; font-weight: 600;">Last 4 Weeks</button>
										<button type="submit" name="filter_type" value="last8weeks" style="padding: 8px 15px; border: 1px solid #7367F0; background: <?php echo $filter_type == 'last8weeks' ? '#7367F0' : 'white'; ?>; color: <?php echo $filter_type == 'last8weeks' ? 'white' : '#7367F0'; ?>; border-radius: 4px; cursor: pointer; font-size: 13px; font-weight: 600;">Last 8 Weeks</button>
										<button type="submit" name="filter_type" value="last3months" style="padding: 8px 15px; border: 1px solid #7367F0; background: <?php echo $filter_type == 'last3months' ? '#7367F0' : 'white'; ?>; color: <?php echo $filter_type == 'last3months' ? 'white' : '#7367F0'; ?>; border-radius: 4px; cursor: pointer; font-size: 13px; font-weight: 600;">Last 3 Months</button>

										<!-- Custom Filter -->
										<div style="display: flex; gap: 10px; align-items: center;">
											<input type="hidden" name="filter_type" value="custom">
											<select name="month" style="padding: 8px 10px; border: 1px solid #ddd; border-radius: 4px; font-size: 13px;">
												<?php
												for($i = 12; $i >= 0; $i--) {
													$date = date('Y-m', strtotime("-$i months"));
													$display = date('F Y', strtotime($date));
													$selected = $date == $selected_month ? 'selected' : '';
													echo "<option value='$date' $selected>$display</option>";
												}
												?>
											</select>
											<select name="week" style="padding: 8px 10px; border: 1px solid #ddd; border-radius: 4px; font-size: 13px;">
												<option value="1" <?php echo $selected_week == 1 ? 'selected' : ''; ?>>Week 1</option>
												<option value="2" <?php echo $selected_week == 2 ? 'selected' : ''; ?>>Week 2</option>
												<option value="3" <?php echo $selected_week == 3 ? 'selected' : ''; ?>>Week 3</option>
												<option value="4" <?php echo $selected_week == 4 ? 'selected' : ''; ?>>Week 4</option>
											</select>
											<button type="submit" style="padding: 8px 15px; background: #7367F0; color: white; border: none; border-radius: 4px; cursor: pointer; font-size: 13px; font-weight: 600;">Apply</button>
										</div>
									</div>
								</form>

								<?php if(count($weekly_data) > 0): ?>
								<div class="table-responsive">
									<table class="dbs" style="background: white;">
										<thead>
											<tr>
												<th style="background: #7367F0; color: white; padding: 15px 12px;">
													<?php
													if($filter_type == 'last3months') {
														echo 'Month';
													} else {
														echo 'Week';
													}
													?>
												</th>
												<th style="background: #7367F0; color: white; padding: 15px 12px; text-align: right;">Amount (₹)</th>
												<th style="background: #7367F0; color: white; padding: 15px 12px; text-align: center;">Order Count</th>
											</tr>
										</thead>
										<tbody>
											<?php foreach($weekly_data as $week): ?>
											<tr style="background: #fafafa;">
												<td style="padding: 12px 12px; border: 1px solid #e0e0e0;">
													<?php
													if($filter_type == 'last3months') {
														echo isset($week['month_display']) ? $week['month_display'] : $week['week_start'];
													} else {
														echo $week['week_start'];
													}
													?>
												</td>
												<td style="padding: 12px 12px; border: 1px solid #e0e0e0; text-align: right; font-weight: 600; color: #667eea;">₹<?php echo number_format($week['total_spent'], 2); ?></td>
												<td style="padding: 12px 12px; border: 1px solid #e0e0e0; text-align: center; color: #555;"><?php echo $week['order_count']; ?></td>
											</tr>
											<?php endforeach; ?>
										</tbody>
									</table>
								</div>
								<?php else: ?>
								<div style="text-align: center; padding: 20px; color: #999; font-size: 13px;">
									No completed orders in the last 4 weeks
								</div>
								<?php endif; ?>
							</div>

							 <div class="card-body">
                                <div class="table-responsive">
                                    <table class="dbs">
                                        <thead>
                                            <tr>
                                                <th>Order No.</th>
												<th>Order Date</th>
												
		<th>Restaurant Name</th>
		
                                                <th>Customer Name</th>
                                                
                                                <th>Customer Address</th>
                                                
                                                <th>Amount</th>
												<th>Order Status</th>
                                                <th></th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
											$stmt = $mysqli->query("SELECT * FROM `tbl_order` where uid=".$_GET['uid']." order by id desc ");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$udata = $mysqli->query("select * from tbl_user where id=".$row['uid']."")->fetch_assoc();
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $row['id']; ?>
                                                </td>
                                                <td> <?php echo date("F d, h:i A", strtotime($row['odate'])); ?></td>
                                               
											   <?php 
												
		$restdata = $mysqli->query("select * from rest_details where id=".$row['rest_id']."")->fetch_assoc();
		?>
		
											   <td> <?php echo $restdata['title']; ?></td>
											
<td> <?php echo $udata['name']; ?></td>												
											   <td> <?php echo $row['address']; ?></td>
											   <td> <?php echo $row['o_total'].' '.$set['currency']; ?></td>
											   <td>

															<a class="btn text-info bgl-info" href="javascript:void(0);"><?php echo $row['o_status'];?></a>
														</td>
											   <td>
															<div class="dropdown">
																<a class="btn-link" href="javascript:void(0)" data-toggle="dropdown" aria-expanded="false">
																	<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="24px" height="24px" viewBox="0 0 24 24" version="1.1"><g stroke="none" stroke-width="1" fill="none" fill-rule="evenodd"><rect x="0" y="0" width="24" height="24"></rect><circle fill="#000000" cx="12" cy="5" r="2"></circle><circle fill="#000000" cx="12" cy="12" r="2"></circle><circle fill="#000000" cx="12" cy="19" r="2"></circle></g></svg>
																</a>
																<div class="dropdown-menu dropdown-menu-right">
																
																	<a href="orderdetails.php?orderid=<?php echo $row['id'];?>"  class="dropdown-item text-success">View Order Details</a>
																</div>
															</div>
														</td>
                                                
                                               
												
												
												
                                                
												
												</td>
                                                </tr>
<?php } ?>                                           
                                        </tbody>
                                        
                                    </table>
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
							
							if(isset($_POST['add_bal']))
							{
								$uid = $_GET['uid'];
								$amt = $_POST['amt'];
								 $vp = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
	  
  $table="tbl_user";
  $field = array('wallet'=>$vp['wallet']+$amt);
  $where = "where id=".$uid."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
	   $timestamp = date("Y-m-d H:i:s");
	   
	   $table="wallet_report";
  $field_values=array("uid","message","status","amt","tdate");
  $data_values=array("$uid",'Wallet Balance Added by '.$set['webname'].'.','Credit',"$amt","$timestamp");
   
      $h = new Resteggy();
	  $checks = $h->restinsertdata($field_values,$data_values,$table);
	  if($checks == 1)
{
	?>
	  <script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Wallet Balance Added Successfully!!", "Wallet Section!!", {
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
	 window.location.href="ureport.php?uid="+<?php echo $_GET['uid'];?>},3000);
  });  
  
  </script>
	  <?php 
}

							}
							?>
							
							<?php 
							if(isset($_POST['sub_bal']))
							{
								$uid = $_GET['uid'];
								$amt = $_POST['amt'];
								 $vp = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
	  if($vp['wallet'] >= $amt)
	  {
  $table="tbl_user";
  $field = array('wallet'=>$vp['wallet'] - $amt);
  $where = "where id=".$uid."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
	   $timestamp = date("Y-m-d H:i:s");
	   
	   $table="wallet_report";
  $field_values=array("uid","message","status","amt","tdate");
  $data_values=array("$uid",'Wallet Balance Substract by '.$set['webname'].'.','Debit',"$amt","$timestamp");
   
      $h = new Resteggy();
	  $checks = $h->restinsertdata($field_values,$data_values,$table);
	 if($checks == 1)
{
?>
	  <script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Wallet Substract Successfully!!", "Wallet Section!!", {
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
	 window.location.href="ureport.php?uid="+<?php echo $_GET['uid'];?>},3000);
  }); 
 
  </script>
	  <?php 
}

							}
							else 
							{
								 ?>
	  <script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Wallet Not Substract Because Your Amount High As Per User Available Balance!!", "Wallet Section!!", {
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
	 window.location.href="ureport.php?uid="+<?php echo $_GET['uid'];?>},3000);
  }); 	 
  
  </script>
	  <?php 
							}
							}
							?>
</body>

</html>