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
                        <div class="card" style="border-radius: 12px; box-shadow: 0 4px 24px rgba(34, 41, 47, 0.1); border: none;">
                            <div class="card-header" style="background: #ffffff; border-bottom: 1px solid #f0f0f0; padding: 20px 24px;">
                                <h4 class="card-title" style="margin: 0; font-size: 18px; font-weight: 700; color: #1a1a1a;">User List</h4>
                            </div>
                            <div class="card-body" style="padding: 24px;">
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
                                        padding: 16px 14px;
                                        text-align: left;
                                        font-weight: 600;
                                        white-space: nowrap;
                                        border: none;
                                        font-size: 13px;
                                        letter-spacing: 0.2px;
                                    }
                                    #example td {
                                        padding: 16px 14px;
                                        border: none;
                                        border-bottom: 1px solid #f0f0f0;
                                        word-wrap: break-word;
                                        vertical-align: middle;
                                    }
                                    #example td:last-child {
                                        white-space: normal !important;
                                        overflow: visible !important;
                                        display: flex !important;
                                        flex-direction: row !important;
                                        flex-wrap: wrap !important;
                                        gap: 8px !important;
                                        align-items: center !important;
                                        padding: 16px 14px !important;
                                        min-width: 300px !important;
                                    }

                                    #example td:last-child > a,
                                    #example td:last-child > .btn {
                                        margin: 0 !important;
                                        display: inline-flex !important;
                                        flex-shrink: 0 !important;
                                    }
                                    #example tbody tr {
                                        transition: background-color 0.2s;
                                    }
                                    #example tbody tr:hover {
                                        background-color: #f5f5f5;
                                    }
                                    #example th:nth-child(1) { width: 5%; }
                                    #example th:nth-child(2) { width: 20%; }
                                    #example th:nth-child(3) { width: 15%; }
                                    #example th:nth-child(4) { width: 15%; }
                                    #example th:nth-child(5) { width: 12%; }
                                    #example th:nth-child(6) { width: 33%; }
                                    .btn-sm {
                                        padding: 8px 16px;
                                        font-size: 13px;
                                        margin-right: 8px;
                                        margin-bottom: 6px;
                                        border: none;
                                        background: transparent;
                                        cursor: pointer;
                                        transition: all 0.3s ease;
                                        position: relative;
                                        color: #007bff;
                                        text-decoration: none;
                                        display: inline-block;
                                        vertical-align: middle;
                                        border-radius: 6px;
                                        font-weight: 500;
                                    }
                                    .btn-sm:hover {
                                        background-color: rgba(0, 123, 255, 0.1);
                                        text-decoration: none;
                                        color: #0056b3;
                                    }
                                    /* Delete button */
                                    .btn-danger.btn-sm {
                                        background-color: #EA5455 !important;
                                        color: #ffffff !important;
                                    }
                                    /* Tooltip styling */
                                    [data-toggle="tooltip"] {
                                        position: relative;
                                    }
                                    .tooltip-text {
                                        visibility: hidden;
                                        width: 120px;
                                        background-color: #333;
                                        color: #fff;
                                        text-align: center;
                                        padding: 5px;
                                        border-radius: 4px;
                                        position: absolute;
                                        z-index: 1;
                                        bottom: 125%;
                                        left: 50%;
                                        margin-left: -60px;
                                        opacity: 0;
                                        transition: opacity 0.3s;
                                        font-size: 11px;
                                        white-space: nowrap;
                                    }
                                    .tooltip-text::after {
                                        content: "";
                                        position: absolute;
                                        top: 100%;
                                        left: 50%;
                                        margin-left: -5px;
                                        border-width: 5px;
                                        border-style: solid;
                                        border-color: #333 transparent transparent transparent;
                                    }
                                    .btn-sm:hover .tooltip-text {
                                        visibility: visible;
                                        opacity: 1;
                                    }
                                </style>
                                <div class="table-responsive">
                                    <table id="example" class="w-100" style="border-collapse: collapse;">
                                        <thead>
                                            <tr>
                                               <th class="text-center">
                                                    #
                                                </th>
                                                <th>Full Name</th>
                                                
                                                
                                                
                                                <th>Mobile</th>
												<th>Status</th>
                                                <th>Action</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
											 $stmt = $mysqli->query("SELECT * FROM `tbl_user` order by id desc");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
                                                <td> <?php echo $row['name']; ?></td>
                                                
												<td> <?php echo $row['mobile']; ?></td>
                                                
                                               
												
												
																								<?php if($row['status'] == 1) { ?>
                                                <td><a href="?id=<?php echo $row['id'];?>&status=0"><div class="badge badge-danger">Make Deactive</div></a></td>
												<?php } else { ?>
												<td><a href="?id=<?php echo $row['id'];?>&status=1"><div class="badge badge-success">Make Active</div></a></td>
												<?php } ?>
												<td>
												<a href="?did=<?php echo $row['id']; ?>" class="btn btn-danger btn-sm">🗑</a>
												<a href="addresslist.php?uid=<?php echo $row['id']; ?>" style="color:#007bff;text-decoration:none;">Manage Address</a>
												<a href="ureport.php?uid=<?php echo $row['id']; ?>" style="color:#007bff;text-decoration:none;">Manage Report</a>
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

$table="tbl_user";
$where = "where id=".$id."";
$h = new Resteggy();
	$check = $h->RestDeleteData($where,$table);

if($check == 1)
{
?>

  
  <script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Customer Delete Successfully!!", "Customer Section!!", {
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
}

?>
<script>
setTimeout(function(){ window.location.href="userlist.php";}, 3000);
</script>
<?php 
}
?>

<?php 
		
		if(isset($_GET['status']))
		{
			
		$id = $_GET['id'];
$status = $_GET['status'];
 $table="tbl_user";
  $field = "status=".$status."";
  $where = "where id=".$id."";
$h = new Resteggy();
	  $check = $h->RestupdateData_single($field,$table,$where);
if($check == 1)
{
?>
   <script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Customer Status Update Successfully!!", "Customer Section!!", {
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
}
?>
<script>
setTimeout(function(){ window.location.href="userlist.php";}, 3000);
</script>
<?php 	  
		}
		?>
	
</body>

</html>