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
    
    <?php 
    // Get restaurant ID
    $rest_id = $sdata["id"];
    ?>
    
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
                            <h4 class="card-title">🎁 Home Offers - Pending Requests</h4>
                            <!-- <p class="text-muted">Admin has sent you these offer requests. Accept to show them in your restaurant promotions.</p> -->
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="example" class="display">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Offer Image</th>
                                            <th>Title</th>
                                            <th>Discount</th>
                                            <th>Offer Type</th>
                                            <th>Target</th>
                                            <th>Created Date</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM `tbl_home_offer` WHERE status = 1 ORDER BY display_order ASC, id DESC");
                                        $i = 0;
                                        $pending_count = 0;
                                        
                                        while($row = $stmt->fetch_assoc())
                                        {
                                            // Parse rest_ids to check if this restaurant has accepted
                                            $accepted_rest_ids = !empty($row['rest_ids']) ? array_map('trim', explode(',', $row['rest_ids'])) : array();
                                            $rejected_rest_ids = !empty($row['pending_rest_ids']) ? array_map('trim', explode(',', $row['pending_rest_ids'])) : array();
                                            
                                            // Show as pending only when not accepted and not rejected by this restaurant
                                            if(!in_array((string)$rest_id, $accepted_rest_ids, true) && !in_array((string)$rest_id, $rejected_rest_ids, true))
                                            {
                                                $i = $i + 1;
                                                $pending_count++;
                                        ?>
                                        <tr id="offer_row_<?php echo $row['id']; ?>">
                                            <td><?php echo $i; ?></td>
                                            
                                            <td class="align-middle">
                                                <img src="<?php echo $row['offer_img']; ?>" width="150" height="60" style="border-radius: 5px; object-fit: cover;"/>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <strong><?php echo $row['title']; ?></strong><br>
                                                <small class="text-muted"><?php echo $row['subtitle']; ?></small>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php if($row['discount_text']) { ?>
                                                    <div class="badge badge-success badge-lg"><?php echo $row['discount_text']; ?></div>
                                                <?php } else { ?>
                                                    <span class="text-muted">-</span>
                                                <?php } ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                if($row['offer_type'] == 'Restaurant')
                                                {
                                                    echo '<div class="badge badge-primary">Restaurant</div>';
                                                }
                                                else if($row['offer_type'] == 'Category')
                                                {
                                                    echo '<div class="badge badge-info">Category</div>';
                                                }
                                                else if($row['offer_type'] == 'External')
                                                {
                                                    echo '<div class="badge badge-warning">External Link</div>';
                                                }
                                                else
                                                {
                                                    echo '<div class="badge badge-secondary">None</div>';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                if($row['offer_type'] == 'Restaurant' && $row['type_id'] != 0)
                                                {
                                                    $karar = $mysqli->query("select title from rest_details where id=".$row['type_id']."");
                                                    if($karar && $karar->num_rows > 0)
                                                    {
                                                        $rest = $karar->fetch_assoc();
                                                        echo $rest['title'];
                                                    }
                                                    else
                                                    {
                                                        echo '<span class="text-danger">Deleted</span>';
                                                    }
                                                }
                                                else if($row['offer_type'] == 'Category' && $row['type_id'] != 0)
                                                {
                                                    $karar = $mysqli->query("select cat_name from tbl_category where id=".$row['type_id']."");
                                                    if($karar && $karar->num_rows > 0)
                                                    {
                                                        $cat = $karar->fetch_assoc();
                                                        echo $cat['cat_name'];
                                                    }
                                                    else
                                                    {
                                                        echo '<span class="text-danger">Deleted</span>';
                                                    }
                                                }
                                                else if($row['offer_type'] == 'External')
                                                {
                                                    echo '<small>'.substr($row['external_link'], 0, 25).'...</small>';
                                                }
                                                else
                                                {
                                                    echo '-';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php echo date("M d, Y", strtotime($row['created_at'])); ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <button class="btn btn-success shadow btn-sm mr-1" onclick="performAction(<?php echo $row['id']; ?>, 'accept')" data-toggle="tooltip" title="Accept this offer">
                                                    <i class="fa fa-check"></i> Accept
                                                </button>
                                                <button class="btn btn-danger shadow btn-sm" onclick="performAction(<?php echo $row['id']; ?>, 'reject')" data-toggle="tooltip" title="Reject this offer">
                                                    <i class="fa fa-times"></i> Reject
                                                </button>
                                            </td>
                                        </tr>
                                        <?php 
                                            }
                                        } 
                                        
                                        if($pending_count == 0) {
                                        ?>
                                        <tr id="no_pending_row">
                                            <td colspan="8" class="text-center">
                                                <div class="alert alert-info">
                                                    <i class="fa fa-info-circle"></i> No pending offer requests at this time.
                                                </div>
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

            <!-- Accepted Offers Section -->
            <div class="row mt-4">
                <div class="col-12">
                    <div class="card border-success">
                        <div class="card-header bg-success text-white">
                            <h4 class="card-title text-white mb-0">✅ Accepted Home Offers</h4>
                            <p class="text-white-50 mb-0">These offers are currently active for your restaurant</p>
                        </div>
                        <div class="card-body">
                            <div class="table-responsive">
                                <table id="example2" class="display">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Offer Image</th>
                                            <th>Title</th>
                                            <th>Discount</th>
                                            <th>Offer Type</th>
                                            <th>Accepted On</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt2 = $mysqli->query("SELECT * FROM `tbl_home_offer` WHERE status = 1 ORDER BY display_order ASC, id DESC");
                                        $j = 0;
                                        $accepted_count = 0;
                                        
                                        while($row = $stmt2->fetch_assoc())
                                        {
                                            // Parse rest_ids to check if this restaurant has accepted
                                            $accepted_rest_ids = !empty($row['rest_ids']) ? array_map('trim', explode(',', $row['rest_ids'])) : array();
                                            
                                            // Only show if accepted by this restaurant
                                            if(in_array((string)$rest_id, $accepted_rest_ids, true))
                                            {
                                                $j = $j + 1;
                                                $accepted_count++;
                                        ?>
                                        <tr id="accepted_offer_row_<?php echo $row['id']; ?>">
                                            <td><?php echo $j; ?></td>
                                            
                                            <td class="align-middle">
                                                <img src="<?php echo $row['offer_img']; ?>" width="150" height="60" style="border-radius: 5px; object-fit: cover;"/>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <strong><?php echo $row['title']; ?></strong><br>
                                                <small class="text-muted"><?php echo $row['subtitle']; ?></small>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php if($row['discount_text']) { ?>
                                                    <div class="badge badge-success badge-lg"><?php echo $row['discount_text']; ?></div>
                                                <?php } else { ?>
                                                    <span class="text-muted">-</span>
                                                <?php } ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                if($row['offer_type'] == 'Restaurant')
                                                {
                                                    echo '<div class="badge badge-primary">Restaurant</div>';
                                                }
                                                else if($row['offer_type'] == 'Category')
                                                {
                                                    echo '<div class="badge badge-info">Category</div>';
                                                }
                                                else if($row['offer_type'] == 'External')
                                                {
                                                    echo '<div class="badge badge-warning">External Link</div>';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php echo date("M d, Y", strtotime($row['created_at'])); ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <button class="btn btn-warning shadow btn-sm" onclick="performAction(<?php echo $row['id']; ?>, 'reject')" data-toggle="tooltip" title="Remove this offer">
                                                    <i class="fa fa-times"></i> Remove
                                                </button>
                                            </td>
                                        </tr>
                                        <?php 
                                            }
                                        }
                                        
                                        if($accepted_count == 0) {
                                        ?>
                                        <tr id="no_accepted_row">
                                            <td colspan="7" class="text-center">
                                                <div class="alert alert-warning">
                                                    <i class="fa fa-exclamation-circle"></i> No accepted offers yet. Accept offers from pending requests above.
                                                </div>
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
    <!--**********************************
        Content body end
    ***********************************-->

    <?php include 'include/eatgft.php';?>
    
    <script>
    const REST_ID = <?php echo $rest_id; ?>;
    
    function performAction(offerId, action) {
        const actionText = action === 'accept' ? 'Accept' : 'Reject';
        const confirmMsg = action === 'accept' 
            ? 'Are you sure you want to accept this offer? It will be shown in your restaurant promotions.' 
            : 'Are you sure you want to reject/remove this offer?';
        
        if(!confirm(confirmMsg)) {
            return;
        }
        
        // Show loading message
        toastr.info('Processing...', 'Please wait', {
            timeOut: 0,
            extendedTimeOut: 0,
            closeButton: false,
            tapToDismiss: false
        });
        
        console.log('Sending request:', {
            rest_id: REST_ID,
            offer_id: offerId,
            action: action
        });
        
        // Use XMLHttpRequest for better compatibility
        var xhr = new XMLHttpRequest();
        xhr.open('POST', 'sapi/home_offer_action.php', true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        
        xhr.onreadystatechange = function() {
            if (xhr.readyState === 4) {
                console.log('Response status:', xhr.status);
                console.log('Response text:', xhr.responseText);
                
                toastr.clear(); // Clear loading message
                
                if (xhr.status === 200) {
                    try {
                        var data = JSON.parse(xhr.responseText);
                        console.log('Parsed data:', data);
                        
                        if(data.ResponseCode === "200") {
                            toastr.success(data.ResponseMsg, 'Success!', {
                                timeOut: 2000,
                                closeButton: true,
                                progressBar: true,
                                onHidden: function() {
                                    window.location.reload();
                                }
                            });
                        } else {
                            toastr.error(data.ResponseMsg || 'Unknown error occurred', 'Error!', {
                                timeOut: 5000,
                                closeButton: true,
                                progressBar: true
                            });
                        }
                    } catch(e) {
                        console.error('JSON Parse Error:', e);
                        toastr.error('Invalid response from server: ' + xhr.responseText, 'Error!', {
                            timeOut: 5000,
                            closeButton: true
                        });
                    }
                } else {
                    toastr.error('Server error: ' + xhr.status, 'Error!', {
                        timeOut: 5000,
                        closeButton: true
                    });
                }
            }
        };
        
        xhr.onerror = function() {
            toastr.clear();
            console.error('Network Error');
            toastr.error('Network error occurred. Please check your connection.', 'Error!', {
                timeOut: 5000,
                closeButton: true
            });
        };
        
        var requestData = JSON.stringify({
            rest_id: REST_ID,
            offer_id: offerId,
            action: action
        });
        
        console.log('Sending data:', requestData);
        xhr.send(requestData);
    }
    
    $(document).ready(function() {
        // Tables are automatically initialized by jumka.js for id="example"
        // Initialize tooltips
        $('[data-toggle="tooltip"]').tooltip();
        
        console.log('Page loaded. REST_ID:', REST_ID);
    });
    </script>

</body>
</html>
