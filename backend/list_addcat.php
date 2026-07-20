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
							<div class="col-12">
                        <div class="card">
                            <div class="card-header">
                                <h4 class="card-title">Add On Category List</h4>
                            </div>
                            <div class="fz-card-body">
                                <div class="table-responsive">
                                    <table id="example" class="fz-table w-100">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
                                                <th>Add On Category Name</th>
                                                <th>Add On type</th>
                                                <th>Add On Main type</th>
                                                 <th>Add On Limit</th>
												 <th>Add On Required?</th>
                                                <th>Add On Status</th>
                                                <th>Action</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
										   $rid = $sdata['id'];
											 $stmt = $mysqli->query("SELECT * FROM `addon_cat` where rid=".$rid."");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
                                                <td> <?php echo $row['title']; ?></td>
                                               
                                                
                                               <?php if($row['atype'] == 1) { ?>
                                                <td><div class="fz-badge-success">Single Selection</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-success">Multiple Selection</div></td>
												<?php } ?>
												
												<?php if($row['mtype'] == 1) { ?>
                                                <td><div class="fz-badge-success">Quantity Addon</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-success">Other Addon</div></td>
												<?php } ?>
												<td> <?php echo $row['limits']; ?></td>
												
												<?php if($row['reqs'] == 1) { ?>
                                                <td><div class="fz-badge-success">Yes</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-danger">No</div></td>
												<?php } ?>
												
												<?php if($row['status'] == 1) { ?>
                                                <td><div class="fz-badge-success">Publish</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-danger">Unpublish</div></td>
												<?php } ?>
												
                                                <td><a href="add_addcat.php?id=<?php echo $row['id']; ?>" class="btn-fz-edit"><i class="fa fa-edit"></i></a>
												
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
    
	
	
</body>

</html>