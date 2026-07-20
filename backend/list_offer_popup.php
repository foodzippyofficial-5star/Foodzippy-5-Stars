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
	#example.offer-popup-table {
		border-collapse: separate;
		border-spacing: 0;
	}

	#example.offer-popup-table thead th {
		padding: 14px 16px !important;
		white-space: nowrap;
		font-weight: 600;
		letter-spacing: 0.2px;
	}

	#example.offer-popup-table tbody td {
		padding: 12px 16px !important;
		vertical-align: middle;
	}

	#example.offer-popup-table th:nth-child(1) { min-width: 80px; }
	#example.offer-popup-table th:nth-child(2) { min-width: 230px; }
	#example.offer-popup-table th:nth-child(3) { min-width: 220px; }
	#example.offer-popup-table th:nth-child(4) { min-width: 240px; }
	#example.offer-popup-table th:nth-child(5) { min-width: 150px; }
	#example.offer-popup-table th:nth-child(6) { min-width: 220px; }
	#example.offer-popup-table th:nth-child(7) { min-width: 120px; }
	#example.offer-popup-table th:nth-child(8) { min-width: 110px; }

	.offer-popup-image-cell {
		min-width: 230px;
	}

	.offer-popup-img-wrap {
		display: inline-block;
	}

	.offer-popup-img {
		width: 210px;
		height: 84px;
		border-radius: 8px;
		border: 1px solid #e7ebf1;
		background: #f5f7fb;
		object-fit: cover;
		display: block;
	}

	.offer-popup-img-placeholder {
		display: flex;
		align-items: center;
		justify-content: center;
		color: #7c8696;
		font-size: 12px;
		text-align: center;
		padding: 8px;
	}

	.offer-popup-title {
		max-width: 220px;
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
		font-weight: 600;
	}

	.offer-popup-text {
		max-width: 240px;
		color: #5a6373;
		line-height: 1.35;
		display: -webkit-box;
		line-clamp: 2;
		-webkit-line-clamp: 2;
		-webkit-box-orient: vertical;
		overflow: hidden;
	}

	.offer-popup-link {
		display: inline-block;
		max-width: 220px;
		white-space: nowrap;
		overflow: hidden;
		text-overflow: ellipsis;
	}

	#example.offer-popup-table tbody tr td .btn.btn-xs {
		margin-right: 2px;
	}
</style>
<body>
    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
	
    <div class="content-body">
        <div class="container-fluid">
            <div class="fz-page-header">
                <div><h4>Offer Pop Up List</h4><p>Manage your offers</p></div>
                <a href="add_offer_popup.php" class="btn-fz-primary">+ Add New Offer</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <div class="table-responsive">
                        <table id="example" class="fz-table w-100 offer-popup-table">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Banner Image</th>
											<th>Banner Title</th>
											<th>Offer Text</th>
											<th>Banner Type</th>
											<th>Link/Restaurant</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
										$stmt = $mysqli->query("SELECT op.*, rd.title as restaurant_title FROM `tbl_offer_popup` op LEFT JOIN rest_details rd ON rd.id = op.restaurant_id ORDER BY op.id DESC");
										$i = 0;
										while($row = $stmt->fetch_assoc())
										{
											$i = $i + 1;
										?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            
											<td class="align-middle offer-popup-image-cell">
											   <?php $banner_img = trim((string)($row['banner_img'] ?? '')); ?>
											   <div class="offer-popup-img-wrap">
													<?php if($banner_img !== '') { ?>
														<img
															src="<?php echo htmlspecialchars($banner_img, ENT_QUOTES, 'UTF-8'); ?>"
															alt="Offer Banner"
															class="offer-popup-img"
															onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';"
														/>
														<div class="offer-popup-img offer-popup-img-placeholder" style="display:none;">Image not found</div>
													<?php } else { ?>
														<div class="offer-popup-img offer-popup-img-placeholder">No image uploaded</div>
													<?php } ?>
											   </div>
                                            </td>
                                            
                                            <td class="align-middle">
												<div class="offer-popup-title" title="<?php echo htmlspecialchars((string)$row['banner_title'], ENT_QUOTES, 'UTF-8'); ?>">
													<?php echo htmlspecialchars((string)$row['banner_title'], ENT_QUOTES, 'UTF-8'); ?>
												</div>
                                            </td>
											
											<td class="align-middle">
												<div class="offer-popup-text" title="<?php echo htmlspecialchars((string)$row['offer_text'], ENT_QUOTES, 'UTF-8'); ?>">
													<?php echo htmlspecialchars((string)$row['offer_text'], ENT_QUOTES, 'UTF-8'); ?>
												</div>
                                            </td>
											
											<td class="align-middle">
												<?php if($row['banner_type'] == 'restaurant') { ?>
													<div class="fz-badge-info">Restaurant Link</div>
												<?php } else { ?>
													<div class="fz-badge-warning">External Link</div>
												<?php } ?>
                                            </td>
											
											<td class="align-middle">
												<?php 
												if($row['banner_type'] == 'restaurant' && $row['restaurant_id'] != NULL)
												{
													echo htmlspecialchars((string)($row['restaurant_title'] ?? 'Deleted'), ENT_QUOTES, 'UTF-8');
												}
												else if($row['banner_type'] == 'external')
												{
													$external_link = trim((string)$row['external_link']);
													if($external_link !== '') {
														echo '<a class="offer-popup-link" href="'.htmlspecialchars($external_link, ENT_QUOTES, 'UTF-8').'" target="_blank" rel="noopener noreferrer" title="'.htmlspecialchars($external_link, ENT_QUOTES, 'UTF-8').'">'.htmlspecialchars($external_link, ENT_QUOTES, 'UTF-8').'</a>';
													} else {
														echo 'N/A';
													}
												}
												else 
												{
													echo 'N/A';
												}
												?>
                                            </td>
											
											<?php if($row['status'] == 1) { ?>
                                            <td><div class="fz-badge-success">Publish</div></td>
											<?php } else { ?>
											<td><div class="fz-badge-danger">Unpublish</div></td>
											<?php } ?>
											
                                            <td>
												<a href="add_offer_popup.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1"><i class="fa fa-edit"></i></a>
												<a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp"><i class="fa fa-trash"></i></a>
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

	<?php include 'include/eatgft.php';?>
    
	<?php 
	if(isset($_GET['did']))
	{
		$id = $_GET['did'];
		
		$table="tbl_offer_popup";
		$where = "where id=".$id."";
		$h = new Resteggy();
		$check = $h->RestDeleteData($where,$table);
		
		if($check == 1)
		{
		?>
		<script type="text/javascript">
		  $(document).ready(function() {
			toastr.error("Offer Pop Up Delete Successfully!!", "Offer Pop Up Section", {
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
		 window.location.href="list_offer_popup.php"},3000);
		  });
		  </script>
		  
		<?php 
		}
	}
	?>
	
</body>
</html>
