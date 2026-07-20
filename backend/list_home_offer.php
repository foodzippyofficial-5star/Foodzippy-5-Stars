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
    #example.home-offer-table {
        border-collapse: separate;
        border-spacing: 0;
    }

    #example.home-offer-table thead th {
        padding: 14px 16px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
    }

    #example.home-offer-table tbody td {
        padding: 12px 16px !important;
        vertical-align: middle;
    }

    #example.home-offer-table th:nth-child(1) { min-width: 80px; }
    #example.home-offer-table th:nth-child(2) { min-width: 240px; }
    #example.home-offer-table th:nth-child(3) { min-width: 220px; }
    #example.home-offer-table th:nth-child(4) { min-width: 130px; }
    #example.home-offer-table th:nth-child(5) { min-width: 130px; }
    #example.home-offer-table th:nth-child(6) { min-width: 170px; }
    #example.home-offer-table th:nth-child(7) { min-width: 220px; }
    #example.home-offer-table th:nth-child(8) { min-width: 130px; }
    #example.home-offer-table th:nth-child(9) { min-width: 120px; }
    #example.home-offer-table th:nth-child(10) { min-width: 120px; }

    .home-offer-image-cell {
        min-width: 240px;
    }

    .home-offer-img-wrap {
        display: inline-block;
    }

    .home-offer-img {
        width: 220px;
        height: 88px;
        border-radius: 8px;
        border: 1px solid #e7ebf1;
        background: #f5f7fb;
        object-fit: cover;
        display: block;
    }

    .home-offer-img-placeholder {
        display: flex;
        align-items: center;
        justify-content: center;
        color: #7c8696;
        font-size: 12px;
        text-align: center;
        padding: 8px;
    }

    .home-offer-title strong {
        display: block;
        margin-bottom: 3px;
        line-height: 1.2;
    }

    .home-offer-title small {
        display: block;
        line-height: 1.2;
    }

    .home-offer-target {
        display: inline-block;
        max-width: 220px;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
    }

    #example.home-offer-table tbody tr td .btn.btn-xs {
        margin-right: 2px;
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
        <div class="container-fluid">
            <div class="fz-page-header">
                <div><h4>Home Offer List</h4><p>Manage your offers</p></div>
                <a href="add_home_offer.php" class="btn-fz-primary">+ Add</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <div class="table-responsive">
                        <table id="example" class="fz-table w-100 home-offer-table">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Offer Image</th>
                                            <th>Title</th>
                                            <th>Discount</th>
                                            <th>Offer Type</th>
                                            <th>Target</th>
                                            <th>Accepted By</th>
                                            <th>Display Order</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM `tbl_home_offer` ORDER BY display_order ASC, id DESC");
                                        $i = 0;
                                        while($row = $stmt->fetch_assoc())
                                        {
                                            $i = $i + 1;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            
                                            <td class="align-middle home-offer-image-cell">
                                                <?php $offer_img = trim((string)($row['offer_img'] ?? '')); ?>
                                                <div class="home-offer-img-wrap">
                                                    <?php if($offer_img !== '') { ?>
                                                        <img
                                                            src="<?php echo htmlspecialchars($offer_img, ENT_QUOTES, 'UTF-8'); ?>"
                                                            alt="Home Offer"
                                                            class="home-offer-img"
                                                            onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';"
                                                        />
                                                        <div class="home-offer-img home-offer-img-placeholder" style="display:none;">Image not found</div>
                                                    <?php } else { ?>
                                                        <div class="home-offer-img home-offer-img-placeholder">No image uploaded</div>
                                                    <?php } ?>
                                                </div>
                                            </td>
                                            
                                            <td class="align-middle home-offer-title">
                                                <strong><?php echo $row['title']; ?></strong><br>
                                                <small class="text-muted"><?php echo $row['subtitle']; ?></small>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php if($row['discount_text']) { ?>
                                                    <div class="fz-badge-success"><?php echo $row['discount_text']; ?></div>
                                                <?php } else { ?>
                                                    <span class="text-muted">-</span>
                                                <?php } ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                if($row['offer_type'] == 'Restaurant')
                                                {
                                                    echo '<div class="fz-badge-purple">Restaurant</div>';
                                                }
                                                else if($row['offer_type'] == 'Category')
                                                {
                                                    echo '<div class="fz-badge-info">Category</div>';
                                                }
                                                else if($row['offer_type'] == 'External')
                                                {
                                                    echo '<div class="fz-badge-warning">External Link</div>';
                                                }
                                                else
                                                {
                                                    echo '<div class="fz-badge-secondary">None</div>';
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
                                                    echo '<small class="home-offer-target">'.substr($row['external_link'], 0, 45).'...</small>';
                                                }
                                                else
                                                {
                                                    echo '-';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                // Show restaurants that accepted this offer
                                                if(!empty($row['rest_ids']))
                                                {
                                                    $rest_ids = explode(',', $row['rest_ids']);
                                                    $rest_names = array();
                                                    
                                                    foreach($rest_ids as $rid)
                                                    {
                                                        $rid = trim($rid);
                                                        if($rid != '')
                                                        {
                                                            $rest_query = $mysqli->query("SELECT title FROM rest_details WHERE id = ".$rid);
                                                            if($rest_query && $rest_query->num_rows > 0)
                                                            {
                                                                $rest_data = $rest_query->fetch_assoc();
                                                                $rest_names[] = $rest_data['title'];
                                                            }
                                                        }
                                                    }
                                                    
                                                    if(!empty($rest_names))
                                                    {
                                                        echo '<div class="fz-badge-success mb-1">'.count($rest_names).' Restaurant(s)</div><br>';
                                                        echo '<small>'.implode(', ', $rest_names).'</small>';
                                                    }
                                                    else
                                                    {
                                                        echo '<span class="text-muted">None</span>';
                                                    }
                                                }
                                                else
                                                {
                                                    echo '<span class="text-muted">None</span>';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <div class="badge badge-dark"><?php echo $row['display_order']; ?></div>
                                            </td>
                                            
                                            <?php if($row['status'] == 1) { ?>
                                            <td><div class="badge light badge-success">Active</div></td>
                                            <?php } else { ?>
                                            <td><div class="badge light badge-danger">Inactive</div></td>
                                            <?php } ?>
                                            
                                            <td>
                                                <a href="add_home_offer.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1">
                                                    <i class="fa fa-edit"></i>
                                                </a>
                                                <a href="?did=<?php echo $row['id']; ?>" class="btn-fz-danger shadow btn-xs sharp">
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

    <?php include 'include/eatgft.php';?>
    
    <?php 
    if(isset($_GET['did']))
    {
        $id = $_GET['did'];
        
        $table="tbl_home_offer";
        $where = "where id=".$id."";
        $h = new Resteggy();
        $check = $h->RestDeleteData($where,$table);
        
        if($check == 1)
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.error("Offer Deleted Successfully!!", "Home Offer Section", {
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
                window.location.href="list_home_offer.php";
            },3000);
          });
        </script>
        <?php 
        }
    }
    ?>
    
</body>
</html>
