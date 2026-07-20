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
                                <h4 class="card-title">POS ORDER LIST</h4>
                            </div>
                            <div class="card-body">
                                <div class="table-responsive">
                                    <table id="example">
                                        <thead>
                                            <tr>
                                                <th>Order No.</th>
                                                <th>Customer Name</th>
                                                <th>Customer Mobile</th>
                                                <th>Payment Type</th>
												<th>Order Total</th>
                                                <th>Action</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
										   $rest_id = $sdata["id"];
											 $stmt = $mysqli->query("SELECT * FROM `tbl_porder` where rest_id=".$rest_id."");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $row['id']; ?>
                                                </td>
                                                <td> <?php echo $row['name']; ?></td>
                                                <td> <?php echo $row['mobile']; ?></td>
                                                
                                               
												
												
                                                <td><div class="badge light badge-success"><?php echo $row['payment_type']; ?></div></td>
												
												<td><div class="badge light badge-success"><?php echo $row['total'].$set['currency']; ?></div></td>
                                                <td><button type="button" class="preview_d btn btn-primary shadow btn-xs sharp" title="Preview Order" data-id="<?php echo intval($row['id']);?>"><i class="fa fa-eye" aria-hidden="true"></i></button>
												<a href="?did=<?php echo $row['id']; ?>" data-toggle="tooltip" title="Delete Order" class="btn btn-danger shadow btn-xs sharp"><i class="fa fa-trash"></i></a>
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
      
<div class="modal fade" id="myModal" tabindex="-1" role="dialog" aria-labelledby="myModalLabel" aria-hidden="true">
  <div class="modal-dialog modal-lg">

    
    <div class="modal-content">
      <div class="modal-header">
        <h4>Order Preivew</h4>
        <button type="button" class="close" data-dismiss="modal" style="position: absolute;
    right: 0;
    top: 0;
    width: 50px;
    height: 50px;
    border-radius: 29px;
    padding: 10px;
    background: #D9534F;
    color: #fff;
    opacity: 1;">&times;</button>
      </div>
      <div class="modal-body p_data">
      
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

$table="tbl_porder";
$where = "where id=".$id."";
$h = new Resteggy();
	$check = $h->RestDeleteData($where,$table);

if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Pos Order Delete Successfully!!", "Pos Section", {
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
	 window.location.href="poslist.php"},3000);
  });
  </script>
  
<?php 
}

}
?>

	
	<script>
$(document).ready(function() {
    $('.preview_d').on('click', function() {
        var orderId = $(this).data('id');
        if (!orderId) {
            toastr.error('Invalid order selected.', 'Pos Section');
            return;
        }

        $('.p_data').html('<div class="text-center p-3">Loading order preview...</div>');
        $('#myModal').modal('show');

        $.ajax({
            url: 'order_product_data.php',
            type: 'POST',
            data: { pid: orderId },
            success: function(response) {
                $('.p_data').html(response);
            },
            error: function() {
                $('.p_data').html('<div class="alert alert-danger mb-0">Failed to load order preview.</div>');
            }
        });
    });
});
</script>
	
</body>

</html>