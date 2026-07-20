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
							<div class="col-xl-12 col-lg-12">
                        <div class="fz-page-header">
                            <div>
								<?php
				if(isset($_GET['id']))
				{
					?>
					<h4>Edit Country Code</h4>
					<p>Update the country code details</p>
					<?php
				}
				else
				{
				?>
                    <h4>Add Country Code</h4>
                    <p>Create a new country code</p>
				<?php } ?>
                            </div>
                            <a href="list_ccode.php" class="btn-fz-outline">← Back</a>
                        </div>
                        <div class="fz-card">
                            <div class="fz-card-body">
                                <div class="basic-form">
								<?php 
				if(isset($_GET['id']))
				{
					$data = $mysqli->query("select * from tbl_code where id=".$_GET['id']."")->fetch_assoc();
					?>
                                    <form method="post" enctype="multipart/form-data">
                                       
									   <div class="form-group">
                                            <label class="fz-form-label">Country Code</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Country Code" value="<?php echo $data['ccode'];?>" name="cname" required="">
                                        </div>
										
                                      
										
										<div class="form-group">
                                            <label class="fz-form-label">Country Code Status</label>
                                            <select name="status" class="fz-form-control" required>
											<option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Publish</option>
											<option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>UnPublish</option>
											</select>
                                        </div>
										<div class="col-12">
                                                <button type="submit" name="edit_ccode" class="btn-fz-primary mb-2">Update Country Code</button>
                                            </div>
                                    </form>
				<?php } else { ?>
				<form method="post" enctype="multipart/form-data">
                                       
									   <div class="form-group">
                                            <label class="fz-form-label">Country Code</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Country Code"  name="cname" required="">
                                        </div>
										
                                      
										<div class="form-group">
                                            <label class="fz-form-label">Country Code Status</label>
                                            <select name="status" class="fz-form-control" required>
											<option value="1">Publish</option>
											<option value="0">UnPublish</option>
											</select>
                                        </div>
										<div class="col-12">
                                                <button type="submit" name="add_ccode" class="btn-fz-primary mb-2">Add Country Code</button>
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
		if(isset($_POST['add_ccode']))
		{
			
			$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$okey = $_POST['status'];
				
  $table="tbl_code";
  $field_values=array("ccode","status");
  $data_values=array("$cname","$okey");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Country Code Add Successfully!!", "Country Code Section", {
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
	 window.location.href="add_ccode.php"},3000);
  });
  </script>
  
<?php 
}

		}
		?>
		
		<?php 
		if(isset($_POST['edit_ccode']))
		{
			
			$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$okey = $_POST['status'];
			
	
		
		$table="tbl_code";
  $field = array('ccode'=>$cname,'status'=>$okey);
  $where = "where id=".$_GET['id']."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Country Code Update Successfully!!", "Country Code Section", {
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
	 window.location.href="list_ccode.php"},3000);
  });
  </script>
  
<?php 
}

	
		}
		?>
	
</body>

</html>