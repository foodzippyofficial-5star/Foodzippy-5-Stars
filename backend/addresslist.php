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
                        <div class="card">
                            <div class="card-header">
                                <h4 class="card-title">Address List</h4>
                            </div>
                            <div class="card-body">
                                <style>
                                    #example {
                                        border-collapse: collapse;
                                        width: 100%;
                                    }
                                    #example thead {
                                        background-color: #7367F0;
                                        color: white;
                                    }
                                    #example th {
                                        padding: 15px 12px;
                                        text-align: left;
                                        font-weight: 600;
                                        white-space: nowrap;
                                        border: 1px solid #e0e0e0;
                                    }
                                    #example td {
                                        padding: 12px 12px;
                                        border: 1px solid #e0e0e0;
                                        word-wrap: break-word;
                                    }
                                    #example tbody tr {
                                        transition: background-color 0.2s;
                                    }
                                    #example tbody tr:hover {
                                        background-color: #f5f5f5;
                                    }
                                    #example th:nth-child(1) { width: 5%; }
                                    #example th:nth-child(2) { width: 45%; }
                                    #example th:nth-child(3) { width: 15%; }
                                    #example th:nth-child(4) { width: 20%; }
                                    #example th:nth-child(5) { width: 15%; }
                                </style>
                                <div class="table-responsive">
                                    <table id="example">
                                        <thead>
                                            <tr>
                                             <th class="text-center">
                                                    #
                                                </th>
                                                <th>Full Address</th>
                                                <th>House No</th>
                                                
                                                
                                                <th>Landmark</th>
												<th>Type</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
											 $stmt = $mysqli->query("SELECT * FROM `tbl_address` where uid=".$_GET['uid']."");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
                                                <td> <?php echo $row['address']; ?></td>
                                                <td> <?php echo $row['houseno']; ?></td>
												<td> <?php echo $row['landmark']; ?></td>
												<td> <?php echo $row['type']; ?></td>
                                                
                                               
												
												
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