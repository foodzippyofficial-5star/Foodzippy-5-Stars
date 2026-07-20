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
									<h4>Edit Add On Category</h4>
									<p>Update the add on category details</p>
									<?php
								}
								else
								{
								?>
									<h4>Add Add On Category</h4>
									<p>Create a new add on category</p>
								<?php } ?>
							</div>
							<a href="list_addcat.php" class="btn-fz-outline">← Back</a>
						</div>
						<div class="fz-card">
							<div class="fz-card-body">
                                <div class="basic-form">
								<?php 
				if(isset($_GET['id']))
				{
					$data = $mysqli->query("select * from addon_cat where id=".$_GET['id']."")->fetch_assoc();
					?>
                                    <form method="post" enctype="multipart/form-data">
                                       
									   <br>
											<span style="color:red;">  Notes:-</span><br>
											<span style="color:red;"> * Only Add Limit If You Select Multiple Selection.</span><br>
											<span style="color:red;"> * If you want Unlimited Select Remain 0 Otherwise Set Limit On Check(Multiple Selection).</span><br>
											<br>
											
									   <div class="form-group">
                                            <label class="fz-form-label">Add On Category Name</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Add On Category Name" value="<?php echo $data['title']; ?>" name="cname" required="">
                                        </div>
										
                                      
										
										
										
										<div class="form-group">
                                            <label class="fz-form-label">Add On Category Type</label>
                                            <select name="atype" class="fz-form-control" required>
											<option value="">Select Type</option>
											<option value="1" <?php if($data['atype'] == 1){echo 'selected';}?> >Single Selection</option>
											<option value="0" <?php if($data['atype'] == 0){echo 'selected';}?> >Multiple Selection</option>
											</select>
                                        </div>
										
										<div class="form-group">
                                            <label class="fz-form-label">Add On Main Type</label>
                                            <select name="mtype" class="fz-form-control" required>
											<option value="">Select Main Type</option>
											<option value="2" <?php if($data['mtype'] == 2){echo 'selected';}?> >Customize Addon</option>
											
											</select>
                                        </div>
										
										
										  <div class="form-group">
                                            <label class="fz-form-label">Add On Limit</label>
											
											<input type="text" class="fz-form-control numberonly" placeholder="Enter Add On Limit" value="<?php echo htmlspecialchars((string)($data['limits'] ?? '0'), ENT_QUOTES, 'UTF-8'); ?>" name="limits" required="">
                                        </div>
										
										<div class="form-group">
                                            <label class="fz-form-label">Add On Required?</label>
                                            <select name="reqs" class="fz-form-control" required>
											<option value="">Select Option</option>
											<option value="1" <?php if($data['reqs'] == 1){echo 'selected';}?>>Yes</option>
											<option value="0" <?php if($data['reqs'] == 0){echo 'selected';}?>>No</option>
											</select>
                                        </div>
										
										<div class="form-group">
                                            <label>Add On Category Status</label>
                                            <select name="status" class="form-control" required>
											<option value="">Select Status</option>
											<option value="1" <?php if($data['status'] == 1){echo 'selected';}?>>Publish</option>
											<option value="0" <?php if($data['status'] == 0){echo 'selected';}?>>UnPublish</option>
											</select>
                                        </div>
										
										<div class="col-12">
												<button type="submit" name="edit_cat" class="btn-fz-primary mb-2">Update Add On Category</button>
                                            </div>
                                    </form>
				<?php } else { ?>
				<form method="post" enctype="multipart/form-data">
                                       
									   <br>
											<span style="color:red;">  Notes:-</span><br>
											<span style="color:red;"> * Only Add Limit If You Select Multiple Selection.</span><br>
											<span style="color:red;"> * If you want Unlimited Select Remain 0 Otherwise Set Limit On Check(Multiple Selection).</span><br>
											<br>
											
									   <div class="form-group">
                                            <label class="fz-form-label">Add On Category Name</label>
                                            <input type="text" class="fz-form-control" placeholder="Enter Add On Category Name"  name="cname" required="">
                                        </div>
										
                                      
										
										
										
										<div class="form-group">
                                            <label class="fz-form-label">Add On Category Type</label>
                                            <select name="atype" class="fz-form-control" required>
											<option value="">Select Type</option>
											<option value="1">Single Selection</option>
											<option value="0">Multiple Selection</option>
											</select>
                                        </div>
										
										<div class="form-group">
                                            <label class="fz-form-label">Add On Main Type</label>
                                            <select name="mtype" class="fz-form-control" required>
											<option value="">Select Main Type</option>
											<option value="2">Customize Addon</option>
											
											</select>
                                        </div>
										
										
										  <div class="form-group">
                                            <label class="fz-form-label">Add On Limit</label>
											
                                            <input type="text" class="fz-form-control numberonly" value="0" placeholder="Enter Add On Limit"  name="limits" required="">
                                        </div>
										
										<div class="form-group">
                                            <label class="fz-form-label">Add On Required?</label>
                                            <select name="reqs" class="fz-form-control" required>
											<option value="">Select Option</option>
											<option value="1">Yes</option>
											<option value="0">No</option>
											</select>
                                        </div>
										
										<div class="form-group">
                                            <label>Add On Category Status</label>
                                            <select name="status" class="form-control" required>
											<option value="">Select Status</option>
											<option value="1">Publish</option>
											<option value="0">UnPublish</option>
											</select>
                                        </div>
										
										<div class="col-12">
                                                <button type="submit" name="add_cat" class="btn-fz-primary mb-2">Add Add On Category</button>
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
		if(isset($_POST['add_cat']))
		{
			
			$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$status = $_POST['status'];
			$atype = $_POST['atype'];
			$mtype = $_POST['mtype'];
			$limits = $_POST['limits'];
			$reqs = $_POST['reqs'];
         $rid = $sdata['id'];

			if($mtype != '2') {
			?>
<script type="text/javascript">
	$(document).ready(function() {
		toastr.error("Only Customize Addon is allowed in Add On Main Type.", "Add on Category Section", {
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
	});
	</script>
			<?php
			return;
			}
			
		
				


  $table="addon_cat";
  $field_values=array("title","status","atype","mtype","limits","reqs","rid");
  $data_values=array("$cname","$status","$atype","$mtype","$limits","$reqs","$rid");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Add on Category Add Successfully!!", "Add on Category Section", {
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
	 window.location.href="add_addcat.php"},3000);
  });
  </script>
  
<?php 
}

		}
		?>
		
		<?php 
		if(isset($_POST['edit_cat']))
		{
			
			$cname = mysqli_real_escape_string($mysqli,$_POST['cname']);
			$status = $_POST['status'];
			$atype = $_POST['atype'];
			$mtype = $_POST['mtype'];
			$limits = $_POST['limits'];
			$reqs = $_POST['reqs'];

			if($mtype != '2') {
			?>
<script type="text/javascript">
	$(document).ready(function() {
		toastr.error("Only Customize Addon is allowed in Add On Main Type.", "Add on Category Section", {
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
	});
	</script>
			<?php
			return;
			}
			
		$table="addon_cat";
  $field = array('title'=>$cname,'status'=>$status,'atype'=>$atype,'mtype'=>$mtype,'limits'=>$limits,'reqs'=>$reqs);
  $where = "where id=".$_GET['id']."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Add on Category Update Successfully!!", "Add on Category Section", {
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
	 window.location.href="list_addcat.php"},3000);
  });
  </script>
  
<?php 
}

	
		}
		?>
	
</body>

</html>