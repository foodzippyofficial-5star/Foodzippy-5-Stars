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

$menuDeleteToastType = '';
$menuDeleteToastMsg = '';
if(isset($_POST['delete_item'])) {
    $item_id = intval($_POST['item_id'] ?? 0);
    $restaurant_id = intval($sdata['id'] ?? 0);

    if($item_id <= 0 || $restaurant_id <= 0) {
        $menuDeleteToastType = 'error';
        $menuDeleteToastMsg = 'Invalid menu item selected.';
    } else {
        $select_item = $mysqli->prepare("SELECT item_img FROM menu_item WHERE id = ? AND rid = ? LIMIT 1");
        $select_item->bind_param("ii", $item_id, $restaurant_id);
        $select_item->execute();
        $item_result = $select_item->get_result();

        if(!$item_result || $item_result->num_rows == 0) {
            $menuDeleteToastType = 'error';
            $menuDeleteToastMsg = 'Menu item not found or you are not authorized to delete it.';
        } else {
            $item_data = $item_result->fetch_assoc();
            $item_img_path = trim((string)($item_data['item_img'] ?? ''));

            $delete_item = $mysqli->prepare("DELETE FROM menu_item WHERE id = ? AND rid = ? LIMIT 1");
            $delete_item->bind_param("ii", $item_id, $restaurant_id);

            if($delete_item->execute() && $delete_item->affected_rows > 0) {
                if($item_img_path !== '' && strpos($item_img_path, 'images/mitem/') === 0 && file_exists($item_img_path)) {
                    @unlink($item_img_path);
                }

                $menuDeleteToastType = 'success';
                $menuDeleteToastMsg = 'Menu Item Deleted Successfully!!';
            } else {
                $menuDeleteToastType = 'error';
                $menuDeleteToastMsg = 'Failed to delete menu item. Please try again.';
            }
        }
    }
}
?>
<style>
.menu-item-thumb {
    width: 100px;
    height: 100px;
    object-fit: cover;
    object-position: center;
    border-radius: 10px;
    border: 1px solid #e8e8e8;
    background: #fff;
    image-rendering: auto;
    backface-visibility: hidden;
    -webkit-backface-visibility: hidden;
    transform: translateZ(0);
}

.menu-item-thumb-wrap {
    width: 100px;
    height: 100px;
    display: inline-block;
    overflow: hidden;
    border-radius: 10px;
}

/* Fix: align all cells to top of row */
#example tbody tr td {
    vertical-align: top !important;
    padding-top: 18px !important;
    padding-bottom: 18px !important;
}

/* Image cell needs less top padding */
#example tbody tr td:nth-child(4) {
    padding-top: 10px !important;
}

/* Action cell: keep buttons at top */
#example tbody tr td:last-child {
    padding-top: 14px !important;
    display: table-cell !important;
}

/* Action buttons horizontal layout */
#example tbody tr td:last-child {
    white-space: nowrap;
}

.btn-fz-edit, .btn-fz-danger {
    display: inline-flex !important;
    align-items: center !important;
    justify-content: center !important;
    width: 38px !important;
    height: 38px !important;
    border-radius: 6px !important;
    vertical-align: top !important;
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
                                <h4 class="card-title">Menu Item List</h4>
                            </div>
                            <div class="card-body">
                                <div class="table-responsive">
								
                                    <table id="example" class="fz-table w-100">
                                        <thead>
                                            <tr>
                                                <th>Sr No.</th>
												<th>Menu  Name</th>
												<th>Menu Item Name</th>
                                                <th>Menu Item Image</th>
												<th>Menu Item Price</th>
												<th>IS Veg?</th>
												<th>IS Customize?</th>
												<!-- <th>IS Quantity?</th> -->
												<th>IS Egg?</th>
                                                <th>Important?</th>
                                                <th>Status</th>
                                                <th>Action</th>

                                            </tr>
                                        </thead>
                                        <tbody >
										
                                            <?php 
											$rid = $sdata['id'];
											 $stmt = $mysqli->query("SELECT * FROM `menu_item` where rid=".$rid."");
$i = 0;
while($row = $stmt->fetch_assoc())
{
	$i = $i + 1;
											?>
                                                <tr>
                                                <td>
                                                    <?php echo $i; ?>
                                                </td>
												
												<td class="align-middle">
                                                   <?php $mdata = $mysqli->query("select * from rest_cat where id=".$row['menuid']."")->fetch_assoc(); echo $mdata['title']; ?>
                                                </td>
                                                <td class="align-middle">
                                                   <?php echo $row['title']; ?>
                                                </td>
												
                                                <td class="align-middle">
												<?php if($row['item_img'] == ''){echo 'No_img_selected';}else {?>
												
									
                                                <div class="menu-item-thumb-wrap">
                                                    <img src="<?php echo $row['item_img'];?>" class="menu-item-thumb" loading="lazy" decoding="async" alt="Menu Item Image"/>
                                                </div>
									
									
									
                                                  
                                                <?php } ?>
												</td>
                                                <td class="align-middle">
                                                   <?php echo $row['price']; ?>
                                                </td>
                                              
											  <?php if($row['is_veg'] == 1) { ?>
                                                <td><div class="fz-badge-success">Yes</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-danger">No</div></td>
												<?php } ?>
												
												<?php if($row['is_customize'] == 1) { ?>
                                                <td><div class="fz-badge-success">Yes</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-danger">No</div></td>
												<?php } ?>
												
												<?php if($row['is_egg'] == 1) { ?>
                                                <td><div class="fz-badge-success">Yes</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-danger">No</div></td>
												<?php } ?>

												<?php if(isset($row['is_important']) && $row['is_important'] == 1) { ?>
                                                <td><div class="fz-badge-info">Yes</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-secondary">No</div></td>
												<?php } ?>

												<?php if($row['status'] == 1) { ?>
                                                <td><div class="fz-badge-success">Publish</div></td>
												<?php } else { ?>
												<td><div class="fz-badge-danger">Unpublish</div></td>
												<?php } ?>
												
												
												<td>
                                                    <a href="add_item.php?id=<?php echo $row['id']; ?>" class="btn-fz-edit"><i class="fa fa-edit"></i></a>
                                                    <form method="post" style="display:inline-block; margin:0;" onsubmit="return confirm('Are you sure you want to delete this menu item?');">
                                                        <input type="hidden" name="item_id" value="<?php echo intval($row['id']);?>">
                                                        <button type="submit" name="delete_item" class="btn-fz-danger"><i class="fa fa-trash"></i></button>
                                                    </form>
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
    
	<script>
    $(document).ready(function() {
        <?php if($menuDeleteToastType === 'success') { ?>
        toastr.success(<?php echo json_encode($menuDeleteToastMsg); ?>, "Menu Item Section", {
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
        });
        <?php } elseif($menuDeleteToastType === 'error') { ?>
        toastr.error(<?php echo json_encode($menuDeleteToastMsg); ?>, "Menu Item Section", {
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
        });
        <?php } ?>
    });
	</script>
	
</body>

</html>