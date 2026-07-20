<?php include 'include/main_header.php';
function siteURL() {
  $protocol = ((!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] != 'off') ||
    $_SERVER['SERVER_PORT'] == 443) ? "https://" : "http://";
  $domainName = $_SERVER['HTTP_HOST'];
  return $protocol.$domainName;
}
?>
<style>
@media print {
    /* Hide everything on the page when printing */
    body * { visibility: hidden; }
    /* Show only the invoice content */
    #divprint, #divprint * { visibility: visible; }
    #divprint {
        position: fixed;
        top: 0;
        left: 0;
        width: 100%;
        padding: 20px;
    }
    /* Hide print button itself from printout */
    #printInvoiceBtn { display: none !important; }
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
		
		<?php 
        $order_id = isset($_GET['orderid']) ? intval($_GET['orderid']) : 0;
        $stmt = array();
        if($order_id > 0) {
            $stmt_q = $mysqli->query("SELECT * FROM `tbl_order` where id=".$order_id." LIMIT 1");
            if($stmt_q && $stmt_q->num_rows > 0) {
                $stmt = $stmt_q->fetch_assoc();
            }
        }

        if(empty($stmt)) {
        ?>
        <div class="content-body">
            <div class="container-fluid">
                <div class="row">
                    <div class="col-xl-12 col-md-12">
                        <div class="card">
                            <div class="card-body text-center">
                                <h4>Invalid or missing order.</h4>
                                <p>Please open invoice with valid orderid.</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
        <?php include 'include/eatgft.php'; ?>
        </body>
        </html>
        <?php
        exit;
        }

		$uid = $stmt['uid'];
		$p_method_id = $stmt['p_method_id'];
		$rid = $stmt['rid'];
		$udata = $mysqli->query("select * from tbl_user where id=".$uid."")->fetch_assoc();
		$pdata = $mysqli->query("select * from tbl_payment_list where id=".$p_method_id."")->fetch_assoc();
		$restdata = $mysqli->query("select * from rest_details where id=".$stmt['rest_id']."")->fetch_assoc();
		 if($rid == 0){
		 }
		 else 
		 {
			 $ddata = $mysqli->query("select * from tbl_rider where id=".$rid."")->fetch_assoc();
		 }
        $is_restaurant_owner_view = (isset($_SESSION['ltype']) && $_SESSION['ltype'] == 'Restaurant' && isset($sdata) && is_array($sdata) && isset($sdata['id']) && intval($stmt['rest_id']) == intval($sdata['id']));

        // Fetch surcharges from settings (same source as app and orderdetails.php)
        $surcharge_list  = [];
        $total_surcharge = 0;
        $surcharge_setting = $mysqli->query("SELECT surcharge FROM tbl_setting LIMIT 1")->fetch_assoc();
        if(!empty($surcharge_setting['surcharge'])) {
            $decoded_surcharge = json_decode($surcharge_setting['surcharge'], true);
            if(is_array($decoded_surcharge)) {
                foreach($decoded_surcharge as $s) {
                    $s_amt = floatval($s['amount'] ?? 0);
                    if($s_amt > 0) {
                        $surcharge_list[] = ['title' => $s['title'] ?? 'Surcharge', 'amount' => $s_amt];
                        $total_surcharge += $s_amt;
                    }
                }
            }
        }
		?>
        <div class="content-body">
            <!-- row -->
			<div class="container-fluid">
			<?php 
            if($is_restaurant_owner_view)
			{
			?>
                <div class="d-flex mb-3 mb-lg-4 align-items-center">
					<div class="mr-auto d-none d-lg-block">
						
					</div>
					
				</div>
                <div class="row" style=" padding: 50px;">
                    <div class="col-lg-12">

                        <div class="card mt-3">
						<div id="divprint" style="    background: white;">
                            <div class="card-header"> Invoice(#<?php echo $_GET['orderid'];?>) <strong><?php echo date("d/m/Y", strtotime($stmt['odate']));?></strong> <span class="float-right">
                                    <strong>Status:</strong> <?php echo $stmt['o_status'];?></span> </div>
                            <div class="card-body">
                                <div class="row mb-5">
                                    <div class="mt-4 col-xl-3 col-lg-6 col-sm-12">
                                        <h6>From:</h6>
                                        <div> <strong><?php echo $restdata['title'];?></strong> </div>
                                        <div><?php echo $restdata['full_address'];?></div>
                                        <div>Phone: <?php echo $restdata['mobile'];?></div>
                                    </div>
                                    <div class="mt-4 col-xl-3 col-lg-6 col-sm-12">
                                        <h6>To:</h6>
                                        <div> <strong><?php echo $udata['name'];?></strong> </div>
										<?php 
										 if($rid == 0){
		 }
		 else 
		 {
										?>
                                        <div>Deliver By: <?php echo $ddata['title'];?></div>
		 <?php } ?>
                                        <div><?php echo 'Address: '.$stmt['address'];?></div>
                                        
                                        <div>Phone: <?php echo $udata['ccode'].' '.$udata['mobile'];?></div>
                                    </div>
                                    
                                </div>
                                <div class="table-responsive">
                                    <table class="table table-striped">
                                        <thead>
                                            <tr>
                                                <th class="center">#</th>
                                                <th>Item</th>
                                                
                                                <th class="right">Unit Cost</th>
                                                <th class="center">Qty</th>
                                                <th class="right">Total</th>
                                            </tr>
                                        </thead>
                                        <tbody>
										<?php 
													$sel = $mysqli->query("select * from tbl_order_product where oid=".$_GET['orderid']."");
													$i=0;
													while($row = $sel->fetch_assoc())
													{
														$i = $i + 1;
													?>
                                            <tr>
                                                <td class="center"><?php echo $i; ?></td>
                                                <td class="left strong"><?php echo $row['ptitle']; ?> <?php
if($row['addon'] == '')
{
}
else 
{	
																	?>
																	<br>
																	<small class=""><?php echo $row['addon'];?></small>
<?php } ?></td>
                                                
                                                <td class="right"><?php echo $row['pprice'].''.$set['currency'];?></td>
                                                <td class="center"><?php echo $row['pquantity'];?></td>
                                                <td class="right"><?php echo $row['pprice'] * $row['pquantity'].''.$set['currency'] ;?></td>
                                            </tr>
                                           <?php } ?>
                                        </tbody>
                                    </table>
                                </div>
                                <div class="row">
                                    <div class="col-lg-4 col-sm-5"> </div>
                                    <div class="col-lg-4 col-sm-5 ml-auto">
                                        <table class="table table-clear">
                                            <tbody>
                                                <tr>
                                                    <td class="left"><strong>Subtotal</strong></td>
                                                    <td class="right"><?php echo $stmt['subtotal'].''.$set['currency'];?></td>
                                                </tr>
												<?php 
												if($stmt['cou_amt'] != 0)
												{
												?>
                                                <tr>
                                                    <td class="left"><strong>Coupon Discount</strong></td>
                                                    <td class="right"><?php echo $stmt['cou_amt'].''.$set['currency'];?></td>
                                                </tr>
												<?php } ?>
												
												<?php 
												if($stmt['wall_amt'] != 0)
												{
												?>
                                                <tr>
                                                    <td class="left"><strong>Coupon Discount</strong></td>
                                                    <td class="right"><?php echo $stmt['wall_amt'].''.$set['currency'];?></td>
                                                </tr>
												<?php } ?>
												
                                                <tr>
                                                    <td class="left"><strong>Tax</strong></td>
                                                    <td class="right"><?php echo $stmt['tax'].''.$set['currency'];?></td>
                                                </tr>
												
												<tr>
                                                    <td class="left"><strong>Resturant Packaging Charge</strong></td>
                                                    <td class="right"><?php echo $stmt['rest_charge'].''.$set['currency'];?></td>
                                                </tr>
												
												<tr>
                                                    <td class="left"><strong>Delivery Charge</strong></td>
                                                    <td class="right"><?php echo $stmt['d_charge'].''.$set['currency'];?></td>
                                                </tr> 
												
												<tr>
                                                    <td class="left"><strong>Delivery Boy Tip</strong></td>
                                                    <td class="right"><?php echo $stmt['tip'].''.$set['currency'];?></td>
                                                </tr>
												
                                                <?php foreach($surcharge_list as $sc): ?>
                                                <tr>
                                                    <td class="left"><strong><?php echo htmlspecialchars($sc['title']); ?></strong></td>
                                                    <td class="right"><?php echo number_format($sc['amount'], 2).$set['currency']; ?></td>
                                                </tr>
                                                <?php endforeach; ?>
                                                <tr>
                                                    <td class="left"><strong>Total</strong></td>
                                                    <td class="right"><strong><?php
                                                    $calc_total = floatval($stmt['subtotal'] ?? 0) - floatval($stmt['cou_amt'] ?? 0) - floatval($stmt['wall_amt'] ?? 0) + floatval($stmt['tax'] ?? 0) + floatval($stmt['rest_charge'] ?? 0) + floatval($stmt['d_charge'] ?? 0) + floatval($stmt['tip'] ?? 0) + $total_surcharge;
                                                    echo number_format($calc_total, 2, '.', '') . $set['currency'];
                                                    ?></strong><br>
                                                       </td>
                                                </tr>
                                            </tbody>
                                        </table>
                                    </div>
                                </div>
                            </div>
                        </div>
						</div>
                    </div>
                </div>
			<?php } else { if($_SESSION['ltype'] == 'Restaurant')
	{?>
			<div class="row">
							<div class="col-xl-12 col-md-6">
								<div class="card">
									<div class="card-body">
										<div class="text-center order-media">
										<h2> You Can't View Other Resturant Invoice . </h2>
										</div>
									</div>
									</div>
									</div>
									</div>
			<?php } else {?>
			<div class="d-flex mb-3 align-items-center justify-content-between" style="padding: 20px 50px;">
				<div class="d-flex align-items-center">
					<h2 class="text-black mb-0 mr-3" style="font-size:36px; font-weight:700;">#<?php echo $stmt['id'];?></h2>
					<div class="d-flex align-items-center" style="font-size:16px;">
						<a class="text-dark" style="font-weight:700;" href="neworder.php">Orders</a>
						<span class="mx-2" style="font-weight:600;">/</span>
						<a class="text-dark" style="font-weight:700;" href="#">Order Details</a>
					</div>
				</div>
				<div>
					<button id="printInvoiceBtn" class="btn btn-primary" style="padding: 10px 28px; font-weight: 600; font-size: 15px; cursor: pointer;">
						<i class="fa fa-print mr-2"></i>Print Invoice
					</button>
				</div>
			</div>
			 
                <div class="row" style=" padding: 50px;">
                    <div class="col-lg-12">

                        <div class="card mt-3">
						<div id="divprint" style="    background: white;">
                            <div class="card-header"> Invoice(#<?php echo $_GET['orderid'];?>) <strong><?php echo date("d/m/Y", strtotime($stmt['odate']));?></strong> <span class="float-right">
                                    <strong>Status:</strong> <?php echo $stmt['o_status'];?></span> </div>
                            <div class="card-body">
                                <div class="row mb-5">
                                    <div class="mt-4 col-xl-3 col-lg-6 col-sm-12">
                                        <h6>From:</h6>
                                        <div> <strong><?php echo $restdata['title'];?></strong> </div>
                                        <div><?php echo $restdata['full_address'];?></div>
                                        <div>Phone: <?php echo $restdata['mobile'];?></div>
                                    </div>
                                    <div class="mt-4 col-xl-3 col-lg-6 col-sm-12">
                                        <h6>To:</h6>
                                        <div> <strong><?php echo $udata['name'];?></strong> </div>
										<?php 
										 if($rid == 0){
		 }
		 else 
		 {
										?>
                                        <div>Deliver By: <?php echo $ddata['title'];?></div>
		 <?php } ?>
                                        <div><?php echo 'Address: '.$stmt['address'];?></div>
                                        
                                        <div>Phone: <?php echo $udata['ccode'].' '.$udata['mobile'];?></div>
                                    </div>
                                    
                                </div>
                                <div class="table-responsive">
                                    <table class="table table-striped">
                                        <thead>
                                            <tr>
                                                <th class="center">#</th>
                                                <th>Item</th>
                                                
                                                <th class="right">Unit Cost</th>
                                                <th class="center">Qty</th>
                                                <th class="right">Total</th>
                                            </tr>
                                        </thead>
                                        <tbody>
										<?php 
													$sel = $mysqli->query("select * from tbl_order_product where oid=".$_GET['orderid']."");
													$i=0;
													while($row = $sel->fetch_assoc())
													{
														$i = $i + 1;
													?>
                                            <tr>
                                                <td class="center"><?php echo $i; ?></td>
                                                <td class="left strong"><?php echo $row['ptitle']; ?> <?php
if($row['addon'] == '')
{
}
else 
{	
																	?>
																	<br>
																	<small class=""><?php echo $row['addon'];?></small>
<?php } ?></td>
                                                
                                                <td class="right"><?php echo $row['pprice'].''.$set['currency'];?></td>
                                                <td class="center"><?php echo $row['pquantity'];?></td>
                                                <td class="right"><?php echo $row['pprice'] * $row['pquantity'].''.$set['currency'] ;?></td>
                                            </tr>
                                           <?php } ?>
                                        </tbody>
                                    </table>
                                </div>
                                <div class="row">
                                    <div class="col-lg-4 col-sm-5"> </div>
                                    <div class="col-lg-4 col-sm-5 ml-auto">
                                        <table class="table table-clear">
                                            <tbody>
                                                <tr>
                                                    <td class="left"><strong>Subtotal</strong></td>
                                                    <td class="right"><?php echo $stmt['subtotal'].''.$set['currency'];?></td>
                                                </tr>
												<?php 
												if($stmt['cou_amt'] != 0)
												{
												?>
                                                <tr>
                                                    <td class="left"><strong>Coupon Discount</strong></td>
                                                    <td class="right"><?php echo $stmt['cou_amt'].''.$set['currency'];?></td>
                                                </tr>
												<?php } ?>
												
												<?php 
												if($stmt['wall_amt'] != 0)
												{
												?>
                                                <tr>
                                                    <td class="left"><strong>Coupon Discount</strong></td>
                                                    <td class="right"><?php echo $stmt['wall_amt'].''.$set['currency'];?></td>
                                                </tr>
												<?php } ?>
												
                                                <tr>
                                                    <td class="left"><strong>Tax</strong></td>
                                                    <td class="right"><?php echo $stmt['tax'].''.$set['currency'];?></td>
                                                </tr>
												
												<tr>
                                                    <td class="left"><strong>Resturant Packaging Charge</strong></td>
                                                    <td class="right"><?php echo $stmt['rest_charge'].''.$set['currency'];?></td>
                                                </tr>
												
												<tr>
                                                    <td class="left"><strong>Delivery Charge</strong></td>
                                                    <td class="right"><?php echo $stmt['d_charge'].''.$set['currency'];?></td>
                                                </tr> 
												
												<tr>
                                                    <td class="left"><strong>Delivery Boy Tip</strong></td>
                                                    <td class="right"><?php echo $stmt['tip'].''.$set['currency'];?></td>
                                                </tr>
												
                                                <?php foreach($surcharge_list as $sc): ?>
                                                <tr>
                                                    <td class="left"><strong><?php echo htmlspecialchars($sc['title']); ?></strong></td>
                                                    <td class="right"><?php echo number_format($sc['amount'], 2).$set['currency']; ?></td>
                                                </tr>
                                                <?php endforeach; ?>
                                                <tr>
                                                    <td class="left"><strong>Total</strong></td>
                                                    <td class="right"><strong><?php
                                                    $calc_total = floatval($stmt['subtotal'] ?? 0) - floatval($stmt['cou_amt'] ?? 0) - floatval($stmt['wall_amt'] ?? 0) + floatval($stmt['tax'] ?? 0) + floatval($stmt['rest_charge'] ?? 0) + floatval($stmt['d_charge'] ?? 0) + floatval($stmt['tip'] ?? 0) + $total_surcharge;
                                                    echo number_format($calc_total, 2, '.', '') . $set['currency'];
                                                    ?></strong><br>
                                                       </td>
                                                </tr>
                                            </tbody>
                                        </table>
                                    </div>
                                </div>
                            </div>
                        </div>
						</div>
                    </div>
                </div>
			<?php }}?>
            </div>
			
        </div>
      


	</div>
  
    <?php include 'include/eatgft.php';?>
    <script>
    document.addEventListener('DOMContentLoaded', function() {
        var printBtn = document.getElementById('printInvoiceBtn');
        if (printBtn) {
            printBtn.addEventListener('click', function() {
                window.print();
            });
        }
    });
    </script>
    

									
</body>

</html>