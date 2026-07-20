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
                        <div class="fz-page-header">
                            <div>
								<?php
				if(isset($_GET['id']))
				{
					?>
					<h4>Edit Customer</h4>
					<p>Update the customer details</p>
					<?php
				}
				else
				{
				?>
                    <h4>Add Customer</h4>
                    <p>Create a new customer account</p>
				<?php } ?>
                            </div>
                            <a href="list_customer.php" class="btn-fz-outline">← Back</a>
                        </div>
                        <div class="fz-card">
                            <div class="fz-card-body">
                                <div class="basic-form">
								<?php 
				if(isset($_GET['id']))
				{
					$data = $mysqli->query("select * from tbl_customer where id=".$_GET['id']."")->fetch_assoc();
					$count = $mysqli->query("select * from tbl_customer where id=".$_GET['id']." and rest_id=".$sdata['id']."")->num_rows;
					 if($count !=0)
					 {
					?>
                                   <form action="" method="post">
                                
                                
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Name</strong></label>
                                        <input type="text" class="form-control " name="name" value="<?php echo $data['name'];?>" required="">
                                    </div>
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Phone Number</strong></label>
                                        <input type="text" class="form-control mobile" name="number"  value="<?php echo $data['mobile'];?>" required="">
                                    </div>
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Email</strong></label>
                                        <input type="email" class="fz-form-control" name="email" value="<?php echo $data['email'];?>" required="">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Address</strong></label>
                                        <textarea type="text" class="fz-form-control" name="address" required=""><?php echo $data['address'];?></textarea>
                                    </div>

                                    
                                    
                                    
                                    
                               
                           
                            <div class="">
                                
                                <button type="submit" name="update_customer" class="btn btn-sm  btn-primary">Save</button>
                            </div>
                        </form>
				<?php }else 
				 {
					 ?>
					 <div class="card-body text-center">
						 <h6>
						 Check Own Customer Or Add New Customer Of Below Click Button.
						 </h6>
						 <a href="add_customer.php" class="btn-fz-primary">Add Customer</a>
						 
						 </div>
					 <?php 
				} } else { ?>
				<form action="" method="post">
                                
                                
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Name</strong></label>
                                        <input type="text" class="form-control " name="name" required="">
                                    </div>
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Phone Number</strong></label>
                                        <input type="text" class="form-control mobile" name="number"  required="">
                                    </div>
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Email</strong></label>
                                        <input type="email" class="fz-form-control" name="email" required="">
                                    </div>
                                    
                                    <div class="form-group">
                                        <label class="fz-form-label"><strong>Address</strong></label>
                                        <textarea type="text" class="fz-form-control" name="address" required=""></textarea>
                                    </div>

                                    
                                    
                                    
                                    
                               
                           
                            <div >
                               
                                <button type="submit" name="add_customer" class="btn btn-sm  btn-primary">Save</button>
                            </div>
                        </form>
				<?php } ?>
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
	 window.location.href="list_customer.php"},3000);
  });
  </script>
  
<?php 
}
	}
	?>
	
	<?php 
	if(isset($_POST['update_customer']))
	{
		$name = $mysqli->real_escape_string($_POST['name']);
		$mobile = $_POST['number'];
		$email = $mysqli->real_escape_string($_POST['email']);
		$address = $mysqli->real_escape_string($_POST['address']);
		$rest_id = $sdata["id"];
		$record_id = $_GET['id'];
	  
	  $table="tbl_customer";
  $field = array('name'=>$name,'mobile'=>$mobile,'email'=>$email,'address'=>$address);
  $where = "where id=".$record_id." and rest_id=".$rest_id."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Update Customer Successfully!!", "Customer Section", {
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
	 window.location.href="list_customer.php"},3000);
  });
  </script>
  
<?php 
}
	}
	?>
	
</body>

</html>