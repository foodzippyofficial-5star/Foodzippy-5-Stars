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
									<h4>Edit Gallery</h4>
									<p>Update the gallery image</p>
									<?php
								}
								else
								{
								?>
									<h4>Add Gallery</h4>
									<p>Upload a new gallery image</p>
								<?php } ?>
							</div>
							<a href="list_gallery.php" class="btn-fz-outline">← Back</a>
						</div>
						<div class="fz-card">
							<div class="fz-card-body">
                                <div class="basic-form">
								<?php 
				if(isset($_GET['id']))
				{
					$data = $mysqli->query("select * from tbl_gallery where id=".$_GET['id']."")->fetch_assoc();
					?>
                                    <form method="post" enctype="multipart/form-data">
                                       
									  
										
                                      <div class="input-group mb-3 form-group">
                                            <div class="input-group-prepend">
                                                <span class="input-group-text">Upload Gallery Image</span>
                                            </div>
                                            <div class="custom-file">
                                                <input type="file" name="cat_img" class="custom-file-input">
                                                <label class="custom-file-label">Choose file</label>
                                            </div>
											<br>
											
                                        </div>
										<div class="form-group">
										<img src="<?php echo $data['gallery_img'];?>" width="100px"/>
										</div>
										<div class="form-group">
                                            <label class="fz-form-label">Gallery Status</label>
                                            <select name="status" class="fz-form-control" required>
											<option value="1" <?php if($data['gallery_status'] == 1){echo 'selected';}?>>Publish</option>
											<option value="0" <?php if($data['gallery_status'] == 0){echo 'selected';}?>>UnPublish</option>
											</select>
                                        </div>
										<div class="col-12">
                                                <button type="submit" name="edit_cat" class="btn-fz-primary mb-2">Update Gallery</button>
                                            </div>
                                    </form>
				<?php } else { ?>
				<form method="post" enctype="multipart/form-data">
                                       
									  
										
                                      <div class="input-group mb-3">
                                            <div class="input-group-prepend">
                                                <span class="input-group-text">Upload Gallery Image</span>
                                            </div>
                                            <div class="custom-file">
                                                <input type="file" name="cat_img" class="custom-file-input" required>
                                                <label class="custom-file-label">Choose file</label>
                                            </div>
                                        </div>
										
										<div class="form-group">
                                            <label class="fz-form-label">Gallery Status</label>
                                            <select name="status" class="fz-form-control" required>
											<option value="1">Publish</option>
											<option value="0">UnPublish</option>
											</select>
                                        </div>
										<div class="col-12">
                                                <button type="submit" name="add_cat" class="btn-fz-primary mb-2">Add Gallery</button>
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
			$okey = $_POST['status'];
			$rid = $sdata['id'];
			$target_dir = "images/gallery/";
			$temp = explode(".", $_FILES["cat_img"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);
			
			
   
			
		
		move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
				


  $table="tbl_gallery";
  $field_values=array("gallery_img","gallery_status","sid");
  $data_values=array("$target_file","$okey","$rid");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Gallery Add Successfully!!", "Gallery Section", {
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
	 window.location.href="add_gallery.php"},3000);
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
			$okey = $_POST['status'];
			$rid = $sdata['id'];
			$target_dir = "images/gallery/";
			$temp = explode(".", $_FILES["cat_img"]["name"]);
$newfilename = round(microtime(true)) . '.' . end($temp);
$target_file = $target_dir . basename($newfilename);
			
	if($_FILES["cat_img"]["name"] != '')
	{		
    
			
			
		move_uploaded_file($_FILES["cat_img"]["tmp_name"], $target_file);
				 
$table="tbl_gallery";
  $field = array('gallery_status'=>$okey,'gallery_img'=>$target_file,'sid'=>$rid);
  $where = "where id=".$_GET['id']."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
	  
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Gallery Update Successfully!!", "Gallery Section", {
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
	 window.location.href="list_gallery.php"},3000);
  });
  </script>
  
<?php 
}

	}
	else 
	{
		
		$table="tbl_gallery";
  $field = array('gallery_status'=>$okey,'sid'=>$rid);
  $where = "where id=".$_GET['id']."";
$h = new Resteggy();
	  $check = $h->RestupdateData($field,$table,$where);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Gallery Update Successfully!!", "Gallery Section", {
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
	 window.location.href="list_gallery.php"},3000);
  });
  </script>
  
<?php 
}


	}
		}
		?>
	
</body>

</html>