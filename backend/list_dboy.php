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

<style>
    #example.dboy-table,
    #example.dboy-log-table {
        border-collapse: separate;
        border-spacing: 0;
    }

    #example.dboy-table thead th,
    #example.dboy-log-table thead th {
        padding: 14px 16px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
    }

    #example.dboy-table tbody td,
    #example.dboy-log-table tbody td {
        padding: 12px 16px !important;
        vertical-align: middle;
    }

    #example.dboy-table th:nth-child(1) { min-width: 70px; }
    #example.dboy-table th:nth-child(2) { min-width: 170px; }
    #example.dboy-table th:nth-child(3) { min-width: 160px; }
    #example.dboy-table th:nth-child(4) { min-width: 160px; }
    #example.dboy-table th:nth-child(5) { min-width: 140px; }
    #example.dboy-table th:nth-child(6) { min-width: 140px; }
    #example.dboy-table th:nth-child(7) { min-width: 130px; }
    #example.dboy-table th:nth-child(8) { min-width: 170px; }

    .dboy-name {
        font-weight: 600;
        color: #2f3a4c;
    }

    .dboy-avatar {
        width: 88px;
        height: 88px;
        object-fit: cover;
        border-radius: 10px;
        border: 1px solid #e6ebf2;
        background: #f4f7fb;
        display: block;
    }

    .dboy-cash {
        font-weight: 600;
        color: #41506a;
    }

    .dboy-status {
        font-weight: 600;
        padding: 7px 10px;
    }

    .dboy-actions .btn.btn-xs {
        margin-right: 4px;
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
                        <div class="card">
						<?php 
						if(isset($_GET['cid']))
						{
							?>
							<div class="card-header">
                                <h4 class="card-title">Manage Cash</h4>
                            </div>
                            <div class="card-body">
							<form method="post" enctype="multipart/form-data">
                                       
									   <?php $sales  = $mysqli->query("select sum(o_total) as full_total from tbl_order where o_status='completed'  and p_method_id=2 and  rid=".$_GET['cid']."")->fetch_assoc();
             $payout =   $mysqli->query("select sum(amt) as full_payouts from tbl_cash where rid=".$_GET['cid']."")->fetch_assoc();
                 
				
				$pb = 0;
				 if($sales['full_total'] == ''){$pb =  '0';}else {$pb  = number_format((float)($sales['full_total']) - $payout['full_payouts'], 2, '.', ''); } ?>
				 
									   <div class="form-group">
                                            <label><span class="text-danger">*</span> Remain  Cash</label>
                                            <input type="text" class="fz-form-control" value="<?php echo $pb;?>"  name="remain" required="" readonly>
                                        </div>
										
										 <div class="form-group">
                                            <label><span class="text-danger">*</span> Received Cash</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Received Cash"  name="rcash" required="">
                                        </div>
										
										 <div class="form-group">
                                            <label><span class="text-danger">*</span> Message</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Message"  name="message" required="" >
                                        </div>
										
                                     
										
										
										<div class="col-12">
                                                <button type="submit" name="add_cash" class="btn-fz-primary mb-2">Add Cash Collection</button>
                                            </div>
                                    </form>
									</div>
							<?php
						}
						else if(isset($_GET['hid']))
						{
							?>
							 <div class="card-header">
                                <h4 class="card-title">Delivery Boy Cash Collection Log</h4>
                            </div>
                            <div class="card-body">
							
                                <div class="table-responsive">
                                    <table id="example" class="dboy-log-table">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
												<th>Delivery Boy Name</th>
                                                
												 
											 <th>Received Cash</th>
												 <th>Message</th>
											 <th>Received Date</th>
                                                

                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php 
											 $stmts = $mysqli->query("SELECT * FROM `tbl_rider` where id =".$_GET['hid']."")->fetch_assoc();
											 $stmt = $mysqli->query("SELECT * FROM `tbl_cash` where rid =".$_GET['hid']."");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
                                                <td class="align-middle">
                                                   <?php echo $stmts['title']; ?>
                                                </td>
												
                                                <td class="align-middle">
                                                  <?php echo $row['amt'].' '.$set['currency']; ?>
                                                </td>
                                                
                                               
				 <td class="align-middle">
                                                  <?php echo $row['message']; ?>
                                                </td>
												
												 <td class="align-middle">
                                                  <?php echo date("d M Y, h:i a", strtotime($row['pdate'])); ?>
                                                </td>
												
                                                </tr>
<?php } ?> 
                                        </tbody>
                                        
                                    </table>
                                </div>
                            </div>
							<?php 
						}
						else {
						?>
                            <div class="fz-page-header">
                                <div>
                                    <h4>Delivery Boy List</h4>
                                    <p>View and manage all delivery boys</p>
                                </div>
								<a href="add_dboy.php" class="btn-fz-primary">
									<i class="fa fa-plus"></i> Add Delivery Boy
								</a>
                            </div>
                            <div class="fz-card">
                                <div class="fz-card-body">
                                    <div class="table-responsive">
                                        <table id="example" class="fz-table w-100 dboy-table">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
												<th>Delivery Boy Name</th>
                                                <th>Delivery Boy Image</th>
											 <th>On Hand Cash</th>
											 <th>Received Cash</th>
											 <th>Remain Cash</th>
                                                <th>Status</th>
                                                <th>Action</th>

                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php 
											 $stmt = $mysqli->query("SELECT * FROM `tbl_rider`");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                            <tr>
                                                <td><?php echo $i; ?></td>
                                                <td class="align-middle dboy-name"><?php echo htmlspecialchars($row['title']); ?></td>
                                                <td class="align-middle">
                                                    <img src="<?php echo htmlspecialchars($row['rimg']); ?>" width="88" height="88" class="dboy-avatar" onerror="this.onerror=null; this.src='images/default.png';"/>
                                                </td>
                                                <td class="dboy-cash">
                                                    <?php
                                                    $sales = $mysqli->query("select sum(o_total) as rest_totals from tbl_order where o_status='completed' and p_method_id=2 and rid=".$row['id'])->fetch_assoc();
                                                    if($sales['rest_totals'] == '') {
                                                        echo '0.00 '.$set['currency'];
                                                    } else {
                                                        echo number_format((float)($sales['rest_totals']), 2, '.', '').' '.$set['currency'];
                                                    }
                                                    ?>
                                                </td>
                                                <td class="dboy-cash">
                                                    <?php
                                                    $received = $mysqli->query("select sum(amt) as received from tbl_cash where rid=".$row['id'])->fetch_assoc();
                                                    if($received['received'] == '') {
                                                        echo '0.00 '.$set['currency'];
                                                    } else {
                                                        echo number_format((float)($received['received']), 2, '.', '').' '.$set['currency'];
                                                    }
                                                    ?>
                                                </td>
                                                <td class="dboy-cash">
                                                    <?php
                                                    $sales_total = $mysqli->query("select sum(o_total) as full_total from tbl_order where o_status='completed' and p_method_id=2 and rid=".$row['id'])->fetch_assoc();
                                                    $payout = $mysqli->query("select sum(amt) as full_payouts from tbl_cash where rid=".$row['id'])->fetch_assoc();
                                                    if($sales_total['full_total'] == '') {
                                                        echo '0.00 '.$set['currency'];
                                                    } else {
                                                        echo number_format((float)($sales_total['full_total']) - $payout['full_payouts'], 2, '.', '').' '.$set['currency'];
                                                    }
                                                    ?>
                                                </td>
                                                <?php if($row['status'] == 1) { ?>
                                                    <td><div class="badge light badge-success dboy-status">Active</div></td>
                                                <?php } else { ?>
                                                    <td><div class="badge light badge-danger dboy-status">Inactive</div></td>
                                                <?php } ?>
                                                <td class="dboy-actions">
                                                    <a href="add_dboy.php?id=<?php echo $row['id']; ?>" data-toggle="tooltip" data-placement="bottom" title="Edit" class="btn-fz-primary shadow btn-xs sharp mr-1"><i class="fa fa-edit"></i></a>
                                                    <a href="?cid=<?php echo $row['id']; ?>" data-toggle="tooltip" data-placement="bottom" title="Manage Cash" class="btn btn-info shadow btn-xs sharp mr-1"><i class="fa fa-money"></i></a>
                                                    <a href="?hid=<?php echo $row['id']; ?>" data-toggle="tooltip" data-placement="bottom" title="Cash Collection Log" class="btn btn-secondary shadow btn-xs sharp mr-1"><i class="fa fa-history"></i></a>
                                                </td>
                                            </tr>
<?php } ?> 
                                        </tbody>
                                        
                                    </table>
                                </div>
                            </div>
						<?php } ?>
                        </div>
                    </div>
						
							
						</div>
					
            </div>
			
        </div>
      


	</div>
  
    <?php include 'include/eatgft.php';?>
    
	<?php 
	if(isset($_POST['add_cash']))
	{
		$rcash = $_POST['rcash'];
		$message = $_POST['message'];
		$rid = $_GET['cid'];
$timestamp = date("Y-m-d H:i:s");
	   
	   $table="tbl_cash";
  $field_values=array("rid","message","amt","pdate");
  $data_values=array("$rid","$message","$rcash","$timestamp");
   
      $h = new Resteggy();
	  $checks = $h->restinsertdata($field_values,$data_values,$table);
	  
	  if($checks == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Cash Received Successfully!!", "Cash Collection Section", {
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
	?>
	
</body>

</html>