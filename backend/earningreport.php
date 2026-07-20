 <?php include 'include/main_header.php';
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
                        <div class="card">
                            <div class="card-header">
							<?php 
							if($_SESSION['ltype'] == 'Restaurant')
	{
							?>
                                <h4 class="card-title">Earning Report</h4>
	<?php } else { ?>
	 <h4 class="card-title">Restaurant Wise Earning Report</h4>
	<?php } ?>
                            </div>
                            <div class="card-body">
							<?php 
							if($_SESSION['ltype'] == 'Restaurant')
	{
		// Get date range from GET parameters
		$start_date = isset($_GET['start_date']) ? $_GET['start_date'] : '';
		$end_date = isset($_GET['end_date']) ? $_GET['end_date'] : '';
		
		// Debug: Show date values
		echo "<!-- Start Date: ".$start_date." | End Date: ".$end_date." -->";
							?>
							<!-- Date Range Filter -->
							<div class="row mb-3">
								<div class="col-md-12">
									<form method="GET" class="form-inline">
										<div class="form-group mr-3">
											<label for="start_date" class="mr-2">Start Date:</label>
											<input type="date" class="form-control" id="start_date" name="start_date" value="<?php echo $start_date; ?>">
										</div>
										<div class="form-group mr-3">
											<label for="end_date" class="mr-2">End Date:</label>
											<input type="date" class="form-control" id="end_date" name="end_date" value="<?php echo $end_date; ?>">
										</div>
										<div style="display:flex; gap:16px;">
											<button type="submit" class="btn btn-primary">Filter</button>
											<a href="earningreport.php" class="btn btn-secondary">Reset</a>
										</div>
									</form>
								</div>
							</div>
							<?php 
							// Show total completed orders count for debugging
							$total_orders = $mysqli->query("SELECT COUNT(*) as cnt FROM `tbl_order` where rest_id=".$sdata['id']." and o_status ='Completed'")->fetch_assoc();
							
							// Get date range of orders in database
							$date_range = $mysqli->query("SELECT MIN(DATE(odate)) as min_date, MAX(DATE(odate)) as max_date FROM `tbl_order` where rest_id=".$sdata['id']." and o_status ='Completed'")->fetch_assoc();
							
							if($total_orders['cnt'] == 0) {
								echo '<div class="alert alert-info"><i class="fa fa-info-circle"></i> <strong>No completed orders yet.</strong> Complete some orders to see them in the earning report.</div>';
							} elseif(!empty($start_date) || !empty($end_date)) {
								$filter_msg = '<div class="alert alert-secondary"><small><i class="fa fa-filter"></i> ';
								$filter_msg .= 'Total completed orders: <strong>'.$total_orders['cnt'].'</strong>';
								if($date_range['min_date'] && $date_range['max_date']) {
									$filter_msg .= ' | Order date range in database: <strong>'.date('M d, Y', strtotime($date_range['min_date'])).'</strong> to <strong>'.date('M d, Y', strtotime($date_range['max_date'])).'</strong>';
								}
								$filter_msg .= '</small></div>';
								echo $filter_msg;
							}
							?>
                                <div class="table-responsive">
                                    <table class="table" id="report">
                                        <thead>
                                            <tr>
                                                <th>Order No.</th>
												<th>Order Date</th>
                                                <th>Customer Name</th>
                                                
                                                
                                                
                                                <th>Amount</th>
												<th>Delivery Charge</th>
												<th>Delivery Tip</th>
												<th>Admin Commission</th>
												<th>Your Earning</th>
                                                
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
										   
										   $rid = $sdata['id'];
										 // Build query based on date filter
										 $query = "SELECT * FROM `tbl_order` where rest_id=".$rid." and o_status ='Completed'";
										 if(!empty($start_date) && !empty($end_date)) {
										 $query .= " AND DATE(odate) BETWEEN '".$start_date."' AND '".$end_date."'";
									 } elseif(!empty($start_date)) {
										 $query .= " AND DATE(odate) >= '".$start_date."'";
									 } elseif(!empty($end_date)) {
										 $query .= " AND DATE(odate) <= '".$end_date."'";
									 }
										 
										 // Debug: Output query in HTML comment
										 echo "<!-- Debug Query: ".$query." -->";
										 
										 $stmt = $mysqli->query($query);
										 // Debug: Check if query executed and count rows
										 if(!$stmt) {
											 echo "<!-- Query Error: ".$mysqli->error." -->";
										 } else {
											 echo "<!-- Query executed successfully. Rows found: ".$stmt->num_rows." -->";
									 }
$subscription_query = "SELECT COUNT(*) as total_orders, SUM(amount) as total_revenue FROM subscription_orders WHERE rest_id=".$rid." AND status IN ('active','completed')";
if(!empty($start_date) && !empty($end_date)) {
	$subscription_query .= " AND DATE(created_at) BETWEEN '".$start_date."' AND '".$end_date."'";
} elseif(!empty($start_date)) {
	$subscription_query .= " AND DATE(created_at) >= '".$start_date."'";
} elseif(!empty($end_date)) {
	$subscription_query .= " AND DATE(created_at) <= '".$end_date."'";
}
$subscription_summary = $mysqli->query($subscription_query);
$subscription_data = $subscription_summary ? $subscription_summary->fetch_assoc() : array('total_orders' => 0, 'total_revenue' => 0);
$subscription_order_count = intval($subscription_data['total_orders'] ?? 0);
$subscription_total_revenue = floatval($subscription_data['total_revenue'] ?? 0);
$total = 0;
while($row = $stmt->fetch_assoc())
{
	$udata = $mysqli->query("select * from tbl_user where id=".$row['uid']."")->fetch_assoc();
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $row['id']; ?>
                                                </td>
                                                <td> <?php echo date("F d, h:i A", strtotime($row['odate'])); ?></td>
                                               <td> <?php echo $udata['name']; ?></td>
											   
											   <td> <?php echo $row['o_total'].' '.$set['currency']; ?></td>
											   <td> <?php echo $row['d_charge'].' '.$set['currency']; ?></td>
											   <td> <?php echo $row['tip'].' '.$set['currency']; ?></td>
											  <td> <?php echo number_format((float)(($row['o_total'] -($row['d_charge']+$row['tip'])) * $row['vcommission']/100), 2, '.', '') .''.$set['currency'].'('.$row['vcommission'].'%)'; ?></td>
                                                
                                               <td> <?php 
											   $total = $total + (($row['o_total']-($row['d_charge']+$row['tip'])) - ($row['o_total'] -($row['d_charge']+$row['tip'])) * $row['vcommission']/100);
											   echo number_format((float)(($row['o_total'] -($row['d_charge']+$row['tip']))- ($row['o_total'] -($row['d_charge']+$row['tip'])) * $row['vcommission']/100), 2, '.', '') .''.$set['currency']; ?></td>

                                                </tr>
<?php } ?>                                           
                                        </tbody>
                                        <tfoot>
										 <tr>
										 <td colspan="7" class="text-right">
												   <h4> Regular Order Earning: </h4>
                                                </td>
										 <td>
													<h4><?php echo  '<b>'.number_format((float)$total, 2, '.', '').''.$set['currency'].'</b>';?></h4>
												</td>
										 </tr>
										 <tr>
										 <td colspan="7" class="text-right">
												   <h4> Subscription Revenue (<?php echo $subscription_order_count; ?> orders): </h4>
												</td>
										 <td>
													<h4><?php echo  '<b>'.number_format((float)$subscription_total_revenue, 2, '.', '').''.$set['currency'].'</b>';?></h4>
												</td>
										 </tr>
										 <tr>
										 <td colspan="7" class="text-right">
												   <h4> Total Earning (Regular + Subscription): </h4>
												</td>
										 <td>
													<h4><?php echo  '<b>'.number_format((float)($total + $subscription_total_revenue), 2, '.', '').''.$set['currency'].'</b>';?></h4>
                                                </td>
										 </tr>
										</tfoot>
                                    </table>
                                </div>
	<?php } else {?>
	
	<div class="table-responsive">
                                    <table class="table" id="example">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
												
                                                <th>Restaurant<br> Name</th>
                                               
                                                
                                                <th>Sale <br> Count</th>
                                                <th>Total <br>Amount</th>
												<th>Delivery <br>Charge</th>
												<th>Delivery <br>Tip</th>
												<th>Your <br>Earning</th>
												<th>Your <br>Payout</th>
                                                <th>Restaurant <br>Remain<br> Amount</th>
												<th>Restaurant <br>Rating</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php
										   $restro = $mysqli->query("select * from rest_details");
										   $i=0;
										   
										   while($row = $restro->fetch_assoc())
										   {					
$i = $i + 1;									   
										   ?>
										   <tr>
										   <td><?php echo $i; ?> </td>
										   <td class="align-middle" style="max-width:80px;">
                                                   <?php echo $row['title']; ?>
                                                </td>
												
												<td class="align-middle" style="max-width:80px;">
                                                   <?php echo $mysqli->query("SELECT *  FROM tbl_order where rest_id=".$row['id']." and o_status='Completed'")->num_rows; ?>
                                                </td>
												
                                               
												<td><?php $sales  = $mysqli->query("select sum(o_total) as rest_total from tbl_order where o_status='completed'  and  rest_id=".$row['id']."")->fetch_assoc(); if($sales['rest_total'] == ''){echo '0.00'.' '.$set['currency'];}else {echo  number_format((float)($sales['rest_total']), 2, '.', '').' '.$set['currency']; }?></td>
												<td><?php $sales  = $mysqli->query("select sum(d_charge) as d_charge from tbl_order where o_status='completed'  and  rest_id=".$row['id']."")->fetch_assoc(); if($sales['d_charge'] == ''){echo '0.00'.' '.$set['currency'];}else {echo  number_format((float)($sales['d_charge']), 2, '.', '').' '.$set['currency']; }?></td>
												<td><?php $sales  = $mysqli->query("select sum(tip) as tip from tbl_order where o_status='completed'  and  rest_id=".$row['id']."")->fetch_assoc(); if($sales['tip'] == ''){echo '0.00'.' '.$set['currency'];}else {echo  number_format((float)($sales['tip']), 2, '.', '').' '.$set['currency']; }?></td>
												<td><?php $sales  = $mysqli->query("select sum((o_total-(d_charge + tip)) * vcommission/100) as commission from tbl_order where o_status='completed'  and  rest_id=".$row['id']."")->fetch_assoc(); if($sales['commission'] == ''){echo '0.00'.' '.$set['currency'];}else {echo  number_format((float)($sales['commission']), 2, '.', '').' '.$set['currency']; }?></td>
												<td><?php $sales  = $mysqli->query("select sum(amt) as full_payout from payout_setting where vid=".$row['id']."")->fetch_assoc(); if($sales['full_payout'] == ''){echo '0.00'.' '.$set['currency'];}else {echo  number_format((float)($sales['full_payout']), 2, '.', '').' '.$set['currency']; }?></td>
												<td><?php $sales  = $mysqli->query("select sum((o_total-(d_charge + tip)) - (o_total-(d_charge + tip)) * vcommission/100) as full_total from tbl_order where o_status='completed'  and  rest_id=".$row['id']."")->fetch_assoc();
             $payout =   $mysqli->query("select sum(amt) as full_payouts from payout_setting where vid=".$row['id']."")->fetch_assoc();
                 
				
				
				 if($sales['full_total'] == ''){echo '0.00'.' '.$set['currency'];}else {echo  number_format((float)($sales['full_total']) - $payout['full_payouts'], 2, '.', '').' '.$set['currency']; } ?></td>
				 <td>
				 <?php 
										$checkrate = $mysqli->query("SELECT *  FROM tbl_order where rest_id=".$row['id']." and o_status='Completed' and rest_store !=0")->num_rows;
		if($checkrate !=0)
		{
			$rdata_rest = $mysqli->query("SELECT sum(rest_store)/count(*) as rate_rest FROM tbl_order where rest_id=".$row['id']." and o_status='Completed' and rest_store !=0")->fetch_assoc();
			echo '<i class="fa fa-star"></i> '.number_format((float)$rdata_rest['rate_rest'], 2, '.', '').'( '.$checkrate.' rating )';
		}
		else 
		{
		echo '<i class="fa fa-star"></i> '.$row['rate'].'( 0 rating )';
		}
		?>
				 </td>
										   </tr>
										   <?php 
	}
										   ?>
                                        </tbody>
                                        
                                    </table>
                                </div>
								
	<?php } ?>
                            </div>
                        </div>
                    </div>
						
							
						</div>
					
            </div>
			
        </div>
      


	</div>
  
    <?php include 'include/eatgft.php';?>
    
	<!-- DataTables -->
	<link rel="stylesheet" type="text/css" href="https://cdn.datatables.net/1.11.5/css/dataTables.bootstrap4.min.css">
	<link rel="stylesheet" type="text/css" href="https://cdn.datatables.net/buttons/2.2.2/css/buttons.bootstrap4.min.css">
	
	<script src="https://cdn.datatables.net/1.11.5/js/jquery.dataTables.min.js"></script>
	<script src="https://cdn.datatables.net/1.11.5/js/dataTables.bootstrap4.min.js"></script>
	<script src="https://cdn.datatables.net/buttons/2.2.2/js/dataTables.buttons.min.js"></script>
	<script src="https://cdn.datatables.net/buttons/2.2.2/js/buttons.bootstrap4.min.js"></script>
	<script src="https://cdnjs.cloudflare.com/ajax/libs/jszip/3.1.3/jszip.min.js"></script>
	<script src="https://cdnjs.cloudflare.com/ajax/libs/pdfmake/0.1.53/pdfmake.min.js"></script>
	<script src="https://cdnjs.cloudflare.com/ajax/libs/pdfmake/0.1.53/vfs_fonts.js"></script>
	<script src="https://cdn.datatables.net/buttons/2.2.2/js/buttons.html5.min.js"></script>
	<script src="https://cdn.datatables.net/buttons/2.2.2/js/buttons.print.min.js"></script>
	
	<style>
	/* Space between DataTable export buttons */
	.dt-buttons { margin-bottom: 12px; }
	.dt-buttons .btn { margin-right: 6px !important; }
	/* Hide DataTable sort arrows from all column headers */
	table.dataTable thead th.sorting::after,
	table.dataTable thead th.sorting::before,
	table.dataTable thead th.sorting_asc::after,
	table.dataTable thead th.sorting_asc::before,
	table.dataTable thead th.sorting_desc::after,
	table.dataTable thead th.sorting_desc::before { display: none !important; }
	</style>
	<script>
	$(document).ready(function() {
		$('#report').DataTable({
			dom: 'Bfrtip',
			buttons: [
				{
					extend: 'excelHtml5',
					text: '<i class="fa fa-file-excel-o"></i> Excel',
					titleAttr: 'Excel',
					className: 'btn btn-success btn-sm mr-2'
				},
				{
					extend: 'pdfHtml5',
					text: '<i class="fa fa-file-pdf-o"></i> PDF',
					titleAttr: 'PDF',
					className: 'btn btn-danger btn-sm mr-2'
				},
				{
					extend: 'print',
					text: '<i class="fa fa-print"></i> Print',
					titleAttr: 'Print',
					className: 'btn btn-info btn-sm mr-2'
				}
			],
			"order": [[ 1, "desc" ]],
			"ordering": false,
			"pageLength": 25,
			"responsive": true
		});
	});
	</script>
									
</body>

</html>