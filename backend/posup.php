<?php
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
error_reporting(E_ALL); 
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
						<h3>POS</h3>
						</div>
							<div class="col-xl-7 col-lg-7">
							<div class="row">
							<div class="col-xl-12 col-lg-12 col-sm-12">
                        <div class="card">
                            
                            <div class="card-body">
                               <div class="home-demo">
  
  <div id="owl-demo" class="owl-carousel owl-theme">
  <?php 
  $cat = $mysqli->query("SELECT id,title FROM `rest_cat` where rid=".$sdata['id']." and status=1");
  while($row = $cat->fetch_assoc())
  {
  ?>
    <div class="item badge badge-rounded badge-primary" data-id="<?php echo $row['id'];?>">
      <p><?php echo $row['title'];?></p>
    </div>
    <?php 
  } ?>
    
  </div>
  
</div>
                            </div>
                        </div>
						</div>
						
						
						<div class="col-xl-12 col-lg-12 col-sm-12">
						
						<div class="fetchproduct">
						<div class="card">
                            <div class="card-body">
						<p class="text-center"><b>Select Category To Get Menu Item</b></p>
						</div>
						</div>
						</div>
						
						</div>
                   
                    
                </div>
					</div>
					
					<div class="col-xl-5 col-lg-5">
					 <div class="card">
                            
                            <div class="card-body">
							<div class="row">
							<div class="col-xl-8 col-lg-8 form-group">
							<select class="select2-multi-selects selectcust form-control">
							<option value="">Select A Customer</option>
							<?php 
							$cust = $mysqli->query("select * from tbl_customer where rest_id=".$sdata["id"]."");
							while($row = $cust->fetch_assoc())
							{
								?>
								<option value="<?php echo $row["id"];?>"><?php echo $row["name"].'('.$row['mobile'].')';?></option>
								<?php 
							}
							?>
							</select>
							</div>
							<div class="col-xl-4 col-lg-4">
							<button type="button" class="btn btn-sm btn-primary mb-0 w-100" data-toggle="modal" data-target="#addcustomer">
                                                    <i class="fa fa-plus me-2"></i> Add
                                                </button>
							</div>
							<div class="col-xl-12 col-lg-12">
							<div class="table-responsive">
                                            <div class="table_pos">
							<table class="table  verticle-middle table-responsive text-center">
                                                    <thead class="table_head">
                                                        <tr>
                                                            <th class="col-3">Title</th>
                                                            <th class="col-2">Rate</th>
                                                            <th class="col-3">Qty</th>
                                                            <th class="col-1">Action</th>
                                                        </tr>
                                                    </thead>
                                                    <tbody id="POS_ORDER_LIST">
													</tbody>
													</table>
													</div>
													</div>
													
							</div>
							
                                            <div class="col-5 d-block ">
                                               <label>Payment Type</label>
                                              <select class="form-control selecttype">
											  <option value="">Select option</option>
											  <option value="Cash">Cash</option>
											  <option value="Bank">Bank</option>
                                              <option value="Other">Other</option>
											  </select>
                                                <button type="submit" class="btn  btn-success btn-xs mt-2 w-100 px-1" id="POS_CheckOut">Checkout <i class="fa fa-arrow-right mx-2"></i></button>
                                                

                                            </div>
                                            <div class="col-7 d-block px-4">
                                                
                                                
                                                <div class="d-flex justify-content-end">
                                                    <p class="mb-0 mx-2 "><small>Gross Total : </small></p>
                                                    <p class="fs-16 text-black font-w600 mb-0 symbol possymbol" id="POS_gross_total">  0.00 $</p>
                                                </div>
                                                
                                            </div>
                                            
                                        
							</div>
							</div>
							</div>
						</div>
							
						</div>
					
            </div>
			
        </div>
      


	</div>
  
  <div class="modal fade" id="addcustomer">
                <div class="modal-dialog" role="document">
                    <div class="modal-content">
                        <div class="modal-header">
                            <h5 class="modal-title">Add Coustomer Detail</h5>
                            <button type="button" class="close" data-dismiss="modal">&times;</button>
                        </div>
                        <div class="modal-body">
                            <form action="" method="post">
                                
                                
                                    <div class="form-group">
                                        <label><strong>Name</strong></label>
                                        <input type="text" class="form-control " name="name" required="">
                                    </div>
                                    <div class="form-group">
                                        <label><strong>Phone Number</strong></label>
                                        <input type="text" class="form-control mobile" name="number"  required="">
                                    </div>
                                    <div class="form-group">
                                        <label><strong>Email</strong></label>
                                        <input type="email" class="form-control" name="email" required="">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label><strong>Address</strong></label>
                                        <textarea type="text" class="form-control" name="address" required=""></textarea>
                                    </div>

                                    
                                    
                                    
                                    
                               
                           
                            <div class="modal-footer">
                                <button type="button" class="btn btn-sm btn-secondary" data-bs-dismiss="modal">Cancel</button>
                                <button type="submit" name="add_customer" class="btn btn-sm  btn-primary">Save</button>
                            </div>
                        </form>


                        </div>

                    </div>
                </div>
            </div>
			
			
			<div class="modal fade" id="stepform">
                <div class="modal-dialog" role="document">
                    <div class="modal-content">
                        <div class="modal-header">
                            <h5 class="modal-title">Customize as per your taste</h5>
                            <button type="button" class="close" data-dismiss="modal">&times;</button>
                        </div>
                        <div class="modal-body stepdata">
                            


                        </div>

                    </div>
                </div>
            </div>
			
			
			
			
    <?php include 'include/eatgft.php';?>
    
    <!-- POS System JavaScript -->
    <input type="hidden" id="rest_id_data" value="<?php echo $sdata['id']; ?>">
    <script src="js/pos_system.js"></script>
    
    <?php 
	if(isset($_POST['add_customer']))
	{
		$name = $mysqli->real_escape_string($_POST['name']);
		$mobile = $_POST['number'];
		$email = $mysqli->real_escape_string($_POST['email']);
		$address = $mysqli->real_escape_string($_POST['address']);
		$rest_id = $sdata["id"];
		$table="tbl_customer";
  $field_values=array("rest_id","name","mobile","email","address");
  $data_values=array("$rest_id","$name","$mobile","$email","$address");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Add Customer Successfully!!", "Customer Section", {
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
	 window.location.href="pos.php"},3000);
  });
  </script>
  
<?php 
}
else 
{
	?>
	<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("For Demo purpose all  Insert/Update/Delete are DISABLED !!", "Operation DISABLED!!", {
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
	 window.location.href="pos.php"},3000);
  });
  </script>
	<?php 
}
	}
	?>
	 
	
</body>

</html>