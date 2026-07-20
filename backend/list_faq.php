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
    #example.faq-table {
        border-collapse: separate;
        border-spacing: 0;
    }

    #example.faq-table thead th {
        padding: 14px 16px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
    }

    #example.faq-table tbody td {
        padding: 12px 16px !important;
        vertical-align: top;
    }

    #example.faq-table th:nth-child(1) { min-width: 80px; }
    #example.faq-table th:nth-child(2) { min-width: 280px; }
    #example.faq-table th:nth-child(3) { min-width: 420px; }
    #example.faq-table th:nth-child(4) { min-width: 120px; }
    #example.faq-table th:nth-child(5) { min-width: 120px; }

    .faq-question {
        font-weight: 600;
        color: #2f3a4c;
        line-height: 1.4;
        max-width: 280px;
        word-break: break-word;
    }

    .faq-answer {
        color: #58657a;
        line-height: 1.45;
        max-width: 420px;
        word-break: break-word;
    }

    .faq-actions .btn.btn-xs {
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
                        <div class="fz-page-header">
                            <div>
                                <h4>FAQ List</h4>
                                <p>View and manage all FAQs</p>
                            </div>
                            <a href="add_faq.php" class="btn-fz-primary">
                                <i class="fa fa-plus"></i> Add FAQ
                            </a>
                        </div>
                        <div class="fz-card">
                            <div class="fz-card-body">
                                <div class="table-responsive">
                                    <table id="example" class="fz-table w-100 faq-table">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
                                                <th>Question</th>
                                                <th>Answer</th>
                                                
                                                
                                                <th>Status</th>
                                                <th>Action</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                           <?php 
										 $stmt = $mysqli->query("SELECT * FROM `tbl_faq` ORDER BY id DESC");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td class="align-middle">
                                                    <?php echo $i; ?>
                                                </td>
                                                <td>
                                                    <div class="faq-question"><?php echo htmlspecialchars($row['question']); ?></div>
                                                </td>
                                                
                                                <td>
                                                    <div class="faq-answer"><?php echo htmlspecialchars($row['answer']); ?></div>
                                                </td>
                                               
												
												<?php if($row['status'] == 1) { ?>
                                                <td><div class="badge light badge-success">Publish</div></td>
												<?php } else { ?>
												<td><div class="badge light badge-danger">Unpublish</div></td>
												<?php } ?>
												
                                                <td class="faq-actions">
                                                    <a href="add_faq.php?id=<?php echo intval($row['id']); ?>" class="btn-fz-primary shadow btn-xs sharp mr-1" title="Edit">
                                                        <i class="fa fa-edit"></i>
                                                    </a>
                                                    <a href="?did=<?php echo intval($row['id']); ?>" class="btn-fz-danger shadow btn-xs sharp mr-1" title="Delete" onclick="return confirm('Are you sure you want to delete this FAQ?')">
                                                        <i class="fa fa-trash"></i>
                                                    </a>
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
    $id = intval($_GET['did']);
    if($id <= 0) {
        $id = 0;
    }

$table="tbl_faq";
$where = "where id=".$id."";
$h = new Resteggy();
	$check = $h->RestDeleteData($where,$table);

if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.error("Faq Delete Successfully!!", "Faq Section", {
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
	 window.location.href="list_faq.php"},3000);
  });
  </script>
  
<?php 
}

}
?>

</body>

</html>