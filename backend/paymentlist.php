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

<style>
    #example.payment-table {
        border-collapse: separate;
        border-spacing: 0;
    }

    #example.payment-table thead th {
        padding: 14px 16px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
    }

    #example.payment-table tbody td {
        padding: 12px 16px !important;
        vertical-align: middle;
    }

    #example.payment-table th:nth-child(1) { min-width: 80px; }
    #example.payment-table th:nth-child(2) { min-width: 220px; }
    #example.payment-table th:nth-child(3) { min-width: 330px; }
    #example.payment-table th:nth-child(4) { min-width: 150px; }
    #example.payment-table th:nth-child(5) { min-width: 130px; }
    #example.payment-table th:nth-child(6) { min-width: 140px; }
    #example.payment-table th:nth-child(7) { min-width: 100px; }

    .payment-title {
        font-weight: 600;
        color: #2f3a4c;
        max-width: 220px;
        word-break: break-word;
    }

    .payment-subtitle {
        color: #5b6779;
        line-height: 1.4;
        max-width: 330px;
        word-break: break-word;
    }

    .payment-image-wrap {
        width: 70px;
        height: 70px;
        border-radius: 10px;
        border: 1px solid #e7ebf1;
        background: #f5f7fb;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        overflow: hidden;
    }

    .payment-image {
        width: 56px;
        height: 56px;
        object-fit: contain;
    }

    .payment-actions .btn.btn-xs {
        margin-right: 4px;
    }
</style>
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
                                <h4 class="card-title">Payment Gateway List</h4>
                                <a href="addpayment.php" class="btn btn-primary">
                                    <i class="la la-plus"></i> Add Payment Gateway
                                </a>
                            </div>
                            <div class="card-body">
                                <div class="table-responsive">
                                    <table id="example" class="payment-table">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
                                               <th>Payment Gateway Name</th>
												<th>Payment Gateway Subtitle</th>
                                                <th>Payment Gateway Image</th>
                                                
                                                
                                                <th>Payment Gateway Status</th>
												 <th>Show On Wallet?</th>
                                                <th>Action</th>

                                            </tr>
                                        </thead>
                                        <tbody>
                                             <?php 
                                             $stmt = $mysqli->query("SELECT * FROM `tbl_payment_list` ORDER BY id DESC");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
                                                <td class="payment-title"><?php echo htmlspecialchars($row['title']); ?></td>
												<td class="payment-subtitle"><?php echo htmlspecialchars($row['subtitle']); ?></td>
                                                <td class="align-middle">
                                                    <span class="payment-image-wrap">
                                                        <img src="<?php echo htmlspecialchars($row['img']); ?>" width="56" height="56" class="payment-image" onerror="this.onerror=null; this.src='images/default.png';"/>
                                                    </span>
                                                </td>
                                                
                                               
												<?php if($row['status'] == 1) { ?>
                                                <td><div class="badge light badge-success">Publish</div></td>
												<?php } else { ?>
												<td><div class="badge light badge-danger">Unpublish</div></td>
												<?php } ?>
												
												<?php if($row['p_show'] == 1) { ?>
                                                <td><div class="badge light badge-success">Yes</div></td>
												<?php } else { ?>
												<td><div class="badge light badge-danger">No</div></td>
												<?php } ?>
												
                                                <td class="payment-actions"><a href="addpayment.php?paymentid=<?php echo intval($row['id']); ?>" class="btn btn-primary shadow btn-xs sharp mr-1" title="Edit"><i class="fa fa-edit"></i></a>
												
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