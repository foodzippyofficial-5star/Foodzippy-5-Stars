<?php include 'include/main_header.php';
require_once __DIR__ . '/include/auto_assign_delivery.php';

if(isset($_SESSION['ltype']) && $_SESSION['ltype'] != 'Restaurant') {
	processAllOrderAutoEscalations($mysqli, 5, 20, 20);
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
				<?php
				if($_SESSION['ltype'] != 'Restaurant')
	{
		?>
					<!-- Welcome Card -->
					<div class="row">
						<div class="col-12 mb-4">
							<div class="fz-welcome-card">
								<h3>Good afternoon, Admin! 👋</h3>
								<p>Here's what's happening with your Foodzippy platform today.</p>
								<div class="fz-welcome-stats">
									<div class="fz-welcome-stat-item">
										<div class="stat-value"><?php echo $set['currency']; ?> <?php $sale = $mysqli->query("select sum(o_total) as total_sale from tbl_order where o_status='Completed'")->fetch_assoc(); if($sale['total_sale'] == ''){echo '0';}else {echo number_format((float)$sale['total_sale'], 0, '.', '');} ?></div>
										<div class="stat-label">Total Sales</div>
									</div>
									<div class="fz-welcome-stat-item">
										<div class="stat-value"><?php echo $mysqli->query("select * from tbl_order where o_status!='Cancelled'")->num_rows; ?></div>
										<div class="stat-label">Total Orders</div>
									</div>
									<div class="fz-welcome-stat-item">
										<div class="stat-value"><?php echo $mysqli->query("select * from rest_details")->num_rows; ?></div>
										<div class="stat-label">Restaurants</div>
									</div>
									<div class="fz-welcome-stat-item">
										<div class="stat-value"><?php echo $mysqli->query("select * from tbl_user")->num_rows; ?></div>
										<div class="stat-label">Users</div>
									</div>
								</div>
							</div>
						</div>
					</div>

					<!-- Quick Action Buttons -->
					<div class="row">
						<div class="col-12 mb-4">
							<div class="fz-action-buttons">
								<a href="add_banner.php" class="fz-action-btn"><i class="fa fa-image"></i> Add Banner</a>
								<a href="add_rest.php" class="fz-action-btn"><i class="fa fa-cutlery"></i> Add Restaurant</a>
								<a href="add_dboy.php" class="fz-action-btn"><i class="fa fa-motorcycle"></i> Add Delivery Boy</a>
								<a href="add_coupon.php" class="fz-action-btn"><i class="fa fa-tag"></i> New Coupon</a>
							</div>
						</div>
					</div>

					<!-- Stat Cards Grid -->
					<div class="row">
						<!-- Row 1 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_banner.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-image"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_banner")->num_rows;?></div>
									<div class="fz-stat-label">Total Banners</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_cat.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-list-alt"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_category")->num_rows;?></div>
									<div class="fz-stat-label">Total Category</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_rest.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-green">
									<div class="fz-stat-icon"><i class="fa fa-cutlery"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from rest_details")->num_rows;?></div>
									<div class="fz-stat-label">Total Restaurant</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_dboy.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-teal">
									<div class="fz-stat-icon"><i class="fa fa-motorcycle"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_rider")->num_rows;?></div>
									<div class="fz-stat-label">Total Delivery Boy</div>
								</div>
							</a>
						</div>

						<!-- Row 2 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_coupon.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-tag"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_coupon")->num_rows;?></div>
									<div class="fz-stat-label">Total Coupons</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_faq.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-question-circle"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_faq")->num_rows;?></div>
									<div class="fz-stat-label">Total Faq's</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="neworder.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-green">
									<div class="fz-stat-icon"><i class="fa fa-first-order"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_order where o_status='Pending'")->num_rows;?></div>
									<div class="fz-stat-label">Total New Order</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="completeorder.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-teal">
									<div class="fz-stat-icon"><i class="fa fa-check"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_order where o_status='Completed'")->num_rows;?></div>
									<div class="fz-stat-label">Total Completed Order</div>
								</div>
							</a>
						</div>

						<!-- Row 3 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="cancellorder.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-red">
									<div class="fz-stat-icon"><i class="fa fa-window-close"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_order where o_status='Cancelled'")->num_rows;?></div>
									<div class="fz-stat-label">Total Cancelled Order</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="paymentlist.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-first-order"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_payment_list where status=1")->num_rows;?></div>
									<div class="fz-stat-label">Total Active Payment Gateway</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<div class="fz-stat-card fz-accent-purple">
								<div class="fz-stat-icon"><?php echo $set['currency'];?></div>
								<div class="fz-stat-number"><?php $sale = $mysqli->query("select sum(o_total) as total_sale from tbl_order where o_status='Completed'")->fetch_assoc(); if($sale['total_sale'] == ''){echo '0';}else {echo number_format((float)$sale['total_sale'], 0, '.', '');} ?></div>
								<div class="fz-stat-label">Total Sales</div>
							</div>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="userlist.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-green">
									<div class="fz-stat-icon"><i class="fa fa-users"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_user")->num_rows;?></div>
									<div class="fz-stat-label">Total Users</div>
								</div>
							</a>
						</div>

						<!-- Row 4 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="earningreport.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-teal">
									<div class="fz-stat-icon"><?php echo $set['currency'];?></div>
									<div class="fz-stat-number"><?php $sales  = $mysqli->query("select sum((o_total-(d_charge+tip)) * vcommission/100) as commission from tbl_order where o_status='completed'")->fetch_assoc(); if($sales['commission'] == ''){echo '0';}else {echo number_format((float)($sales['commission']), 0, '.', '');} ?></div>
									<div class="fz-stat-label">Your Total Earning(Restaurant)</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="dearningreport.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><?php echo $set['currency'];?></div>
									<div class="fz-stat-number"><?php $sales  = $mysqli->query("select sum(((d_charge+tip)) * dcommission/100) as dcommission from tbl_order where o_status='completed'")->fetch_assoc(); if($sales['dcommission'] == ''){echo '0';}else {echo number_format((float)($sales['dcommission']), 0, '.', '');} ?></div>
									<div class="fz-stat-label">Your Total Earning(Delivery Boy)</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_payout.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><?php echo $set['currency'];?></div>
									<div class="fz-stat-number"><?php $sales  = $mysqli->query("select sum(amt) as full_payouts from payout_setting where status='completed'")->fetch_assoc(); if($sales['full_payouts'] == ''){echo '0';}else {echo number_format((float)$sales['full_payouts'], 0, '.', '');} ?></div>
									<div class="fz-stat-label">Total Vendor Payout</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<div class="fz-stat-card fz-accent-red">
								<div class="fz-stat-icon"><?php echo $set['currency'];?></div>
								<div class="fz-stat-number"><?php $sales  = $mysqli->query("select sum(amt) as full_payouts from payout_ride_setting where status='completed'")->fetch_assoc(); if($sales['full_payouts'] == ''){echo '0';}else {echo number_format((float)$sales['full_payouts'], 0, '.', '');} ?></div>
								<div class="fz-stat-label">Total Delivery Boy Payout</div>
							</div>
						</div>

						<!-- Last card -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_page.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-green">
									<div class="fz-stat-icon"><i class="fa fa-file"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_page")->num_rows;?></div>
									<div class="fz-stat-label">Total Pages</div>
								</div>
							</a>
						</div>
					</div>
				<?php } else {?>

					<!-- Vendor Dashboard Stat Cards -->
					<div class="row">
						<!-- Row 1 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<div class="fz-stat-card fz-accent-purple">
								<div class="fz-stat-icon"><i class="fa fa-star"></i></div>
								<div class="fz-stat-number">
									<?php
									$checkrate = $mysqli->query("SELECT *  FROM tbl_order where rest_id=".$sdata['id']." and o_status='Completed' and rest_store !=0")->num_rows;
									if($checkrate !=0)
									{
										$rdata_rest = $mysqli->query("SELECT sum(rest_store)/count(*) as rate_rest FROM tbl_order where rest_id=".$sdata['id']." and o_status='Completed' and rest_store !=0")->fetch_assoc();
										echo number_format((float)$rdata_rest['rate_rest'], 1, '.', '');
									}
									else
									{
										echo $sdata['rate'];
									}
									?>
								</div>
								<div class="fz-stat-label">Your Overall Rating</div>
							</div>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<div class="fz-stat-card fz-accent-purple">
								<div class="fz-stat-icon"><i class="fa fa-home"></i></div>
								<div style="padding: 1rem 0;">
									<?php if($sdata['rstatus']==1) { ?>
										<a href="?shop=0" style="text-decoration: none;"><button class="btn-fz-danger">Make Shop Close</button></a>
									<?php } else { ?>
										<a href="?shop=1" style="text-decoration: none;"><button class="btn-fz-primary">Make Shop Open</button></a>
									<?php } ?>
								</div>
								<div class="fz-stat-label">Shop Status</div>
							</div>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_restcat.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-green">
									<div class="fz-stat-icon"><i class="fa fa-list-alt"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from rest_cat where rid=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total Category</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_item.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-teal">
									<div class="fz-stat-icon"><i class="fa fa-bars"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from menu_item where rid=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total Menu Item</div>
								</div>
							</a>
						</div>

						<!-- Row 2 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_additem.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-plus"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from addon_item where rid=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total Add On Item</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="list_addcat.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-danger">
									<div class="fz-stat-icon"><i class="fa fa-plus"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from addon_cat where rid=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total Add On Category</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="neworder.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-purple">
									<div class="fz-stat-icon"><i class="fa fa-first-order"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_order where o_status='Pending' and rest_id=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total New Order</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="completeorder.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-green">
									<div class="fz-stat-icon"><i class="fa fa-check"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_order where o_status='Completed' and rest_id=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total Completed Order</div>
								</div>
							</a>
						</div>

						<!-- Row 3 -->
						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="cancellorder.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-red">
									<div class="fz-stat-icon"><i class="fa fa-window-close"></i></div>
									<div class="fz-stat-number"><?php echo $mysqli->query("select * from tbl_order where o_status='Cancelled' and rest_id=".$sdata['id']."")->num_rows;?></div>
									<div class="fz-stat-label">Total Cancelled Order</div>
								</div>
							</a>
						</div>

						<div class="col-xl-3 col-lg-6 col-sm-6 mb-4">
							<a href="earningreport.php" class="text-decoration-none">
								<div class="fz-stat-card fz-accent-teal">
									<div class="fz-stat-icon"><?php echo $set['currency'];?></div>
									<div class="fz-stat-number"><?php $sales  = $mysqli->query("select sum((o_total-(d_charge+tip)) - (o_total-(d_charge+tip)) * vcommission/100) as full_total from tbl_order where o_status='completed'  and  rest_id=".$sdata['id']."")->fetch_assoc();
									$payout =   $mysqli->query("select sum(amt) as full_payout from payout_setting where vid=".$sdata['id']."")->fetch_assoc();
									$bs = 0;
									if($sales['full_total'] == ''){echo $bs;}else {echo number_format((float)($sales['full_total']) - $payout['full_payout'], 0, '.', '');} ?></div>
									<div class="fz-stat-label">Total Sales</div>
								</div>
							</a>
						</div>
					</div>
						<?php } ?>

        </div>

    </div>

    <?php include 'include/eatgft.php';?>
    <?php
	if(isset($_GET['shop']))
	{

		$shop = $_GET['shop'];

		if($shop == 1)
		{
			$table="rest_details";
  $field = array('rstatus'=>$shop);
  $where = "where id=".$sdata['id']."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);

if($check == 1)
{
?>


  <script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Store Open Successfully!!", "Store Section!!", {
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
	 window.location.href="dashboard.php"},3000);
  });
  </script>
<?php
}

		}
else
{
	$table="rest_details";
  $field = array('rstatus'=>$shop);
  $where = "where id=".$sdata['id']."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);

if($check == 1)
{
?>


  <script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Store Close Successfully!!", "Store Section!!", {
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
	 window.location.href="dashboard.php"},3000);
  });
  </script>
<?php
}

}
	}
	?>

</body>

</html>
