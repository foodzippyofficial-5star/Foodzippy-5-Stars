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
                        <div class="fz-page-header">
                            <div>
                                <h4>Coupon List</h4>
                                <p>View and manage all coupons</p>
                            </div>
                            <a href="add_coupon.php" class="btn-fz-primary">
                                <i class="fa fa-plus"></i> Add Coupon
                            </a>
                        </div>
                        <div class="fz-card">
                            <div class="fz-card-body">
                                <div class="table-responsive">
                                    <table id="example" class="fz-table w-100">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
                                               <th>Code</th>
                                                
                                                <th>Image</th>
                                                 <th>Expired Date</th>
                                                <th>Min Amount</th>
												<th>Discount</th>
                                                <th>Status</th>
                                                <th>Action</th>

                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php 
											
											 $stmt = $mysqli->query("SELECT * FROM `tbl_coupon`");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
												<td> <?php echo $row['c_title']; ?></td>
                                                
                                                <td class="align-middle">
                                                   <img src="<?php echo $row['c_img']; ?>" width="60" height="60"/>
                                                </td>
                                                
                                               <td> <?php 
											   $date=date_create($row['cdate']);
echo date_format($date,"d-m-Y");
											   ?></td>
											   <td> <?php echo $row['min_amt']; ?></td>
											   <td> <?php echo $row['c_value']; ?></td>
												<?php if($row['status'] == 1) { ?>
                                                <td><div class="badge light badge-success">Publish</div></td>
												<?php } else { ?>
												<td><div class="badge light badge-danger">Unpublish</div></td>
												<?php } ?>
                                                <td><a href="add_coupon.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1"><i class="fa fa-edit"></i></a>
												<a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp mr-1"><i class="fa fa-trash"></i></a>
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
if(isset($_GET['did']))
{
	$id = $_GET['did'];

$table="tbl_coupon";
$where = "where id=".$id."";
$h = new Resteggy();
	$check = $h->RestDeleteData($where,$table);

if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Coupon Delete Successfully!!", "Coupon Section", {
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
	 window.location.href="list_coupon.php"},3000);
  });
  </script>
  
<?php 
}

}
?>
	
</body>

</html>