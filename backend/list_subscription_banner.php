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
    #example.subscription-banner-table {
        border-collapse: separate;
        border-spacing: 0;
    }

    #example.subscription-banner-table thead th {
        padding: 14px 16px !important;
        white-space: nowrap;
        font-weight: 600;
        letter-spacing: 0.2px;
    }

    #example.subscription-banner-table tbody td {
        padding: 12px 16px !important;
        vertical-align: middle;
    }

    #example.subscription-banner-table th:nth-child(1) { min-width: 80px; }
    #example.subscription-banner-table th:nth-child(2) { min-width: 240px; }
    #example.subscription-banner-table th:nth-child(3) { min-width: 220px; }
    #example.subscription-banner-table th:nth-child(4) { min-width: 140px; }
    #example.subscription-banner-table th:nth-child(5) { min-width: 180px; }
    #example.subscription-banner-table th:nth-child(6) { min-width: 190px; }
    #example.subscription-banner-table th:nth-child(7) { min-width: 120px; }
    #example.subscription-banner-table th:nth-child(8) { min-width: 120px; }

    .subscription-banner-image-cell {
        min-width: 240px;
    }

    .subscription-banner-img-wrap {
        display: inline-block;
    }

    .subscription-banner-img {
        width: 220px;
        height: 88px;
        border-radius: 8px;
        border: 1px solid #e7ebf1;
        background: #f5f7fb;
        object-fit: cover;
        display: block;
    }

    .subscription-banner-img-placeholder {
        display: flex;
        align-items: center;
        justify-content: center;
        color: #7c8696;
        font-size: 12px;
        text-align: center;
        padding: 8px;
    }

    .subscription-banner-title strong {
        display: block;
        margin-bottom: 3px;
        line-height: 1.2;
    }

    .subscription-banner-title small {
        display: block;
        line-height: 1.2;
    }

    .subscription-banner-target {
        display: inline-block;
        max-width: 220px;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
    }

    .subscription-banner-color {
        display: inline-flex;
        align-items: center;
        gap: 8px;
    }

    .subscription-banner-color-swatch {
        width: 30px;
        height: 30px;
        border: 1px solid #ddd;
        border-radius: 4px;
        flex: 0 0 30px;
    }

    #example.subscription-banner-table tbody tr td .btn.btn-xs {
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
                <div><h4>Subscription Banner List</h4><p>Manage your banners</p></div>
                <a href="add_subscription_banner.php" class="btn-fz-primary">+ Add</a>
            </div>
            <div class="fz-card">
                <div class="fz-card-body">
                    <div class="table-responsive">
                        <table id="example" class="fz-table w-100 subscription-banner-table">
                                    <thead>
                                        <tr>
                                            <th>Sr No.</th>
                                            <th>Banner Image</th>
                                            <th>Title</th>
                                            <th>Banner Type</th>
                                            <th>Target</th>
                                            <th>Background Color</th>
                                            <th>Status</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <?php 
                                        $stmt = $mysqli->query("SELECT * FROM `tbl_subscription_banner` ORDER BY display_order ASC, id DESC");
                                        $i = 0;
                                        while($row = $stmt->fetch_assoc())
                                        {
                                            $i = $i + 1;
                                        ?>
                                        <tr>
                                            <td><?php echo $i; ?></td>
                                            
                                            <td class="align-middle subscription-banner-image-cell">
                                                <?php $banner_img = trim((string)($row['banner_img'] ?? '')); ?>
                                                <div class="subscription-banner-img-wrap">
                                                    <?php if($banner_img !== '') { ?>
                                                        <img
                                                            src="<?php echo htmlspecialchars($banner_img, ENT_QUOTES, 'UTF-8'); ?>"
                                                            alt="Subscription Banner"
                                                            class="subscription-banner-img"
                                                            onerror="this.style.display='none'; this.nextElementSibling.style.display='flex';"
                                                        />
                                                        <div class="subscription-banner-img subscription-banner-img-placeholder" style="display:none;">Image not found</div>
                                                    <?php } else { ?>
                                                        <div class="subscription-banner-img subscription-banner-img-placeholder">No image uploaded</div>
                                                    <?php } ?>
                                                </div>
                                            </td>
                                            
                                            <td class="align-middle subscription-banner-title">
                                                <strong><?php echo $row['title']; ?></strong><br>
                                                <small class="text-muted"><?php echo $row['subtitle']; ?></small>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                if($row['banner_type'] == 'Restaurant')
                                                {
                                                    echo '<div class="fz-badge-purple">Restaurant</div>';
                                                }
                                                else if($row['banner_type'] == 'External')
                                                {
                                                    echo '<div class="fz-badge-warning">External Link</div>';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <?php 
                                                if($row['banner_type'] == 'Restaurant' && $row['type_id'] != 0)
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
                                                else if($row['banner_type'] == 'External')
                                                {
                                                    echo '<small class="subscription-banner-target">'.substr($row['external_link'], 0, 45).'...</small>';
                                                }
                                                else
                                                {
                                                    echo '-';
                                                }
                                                ?>
                                            </td>
                                            
                                            <td class="align-middle">
                                                <div class="subscription-banner-color">
                                                    <div class="subscription-banner-color-swatch" style="background-color: <?php echo htmlspecialchars($row['bg_color'], ENT_QUOTES, 'UTF-8'); ?>;"></div>
                                                    <code><?php echo $row['bg_color']; ?></code>
                                                </div>
                                            </td>
                                            
                                            <?php if($row['status'] == 1) { ?>
                                            <td><div class="fz-badge-success">Active</div></td>
                                            <?php } else { ?>
                                            <td><div class="fz-badge-danger">Inactive</div></td>
                                            <?php } ?>
                                            
                                            <td>
                                                <a href="add_subscription_banner.php?id=<?php echo $row['id']; ?>" class="btn-fz-primary shadow btn-xs sharp mr-1">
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
        
        $table="tbl_subscription_banner";
        $where = "where id=".$id."";
        $h = new Resteggy();
        $check = $h->RestDeleteData($where,$table);
        
        if($check == 1)
        {
        ?>
        <script type="text/javascript">
          $(document).ready(function() {
            toastr.error("Banner Delete Successfully!!", "Subscription Banner Section", {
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
                window.location.href="list_subscription_banner.php";
            },3000);
          });
        </script>
        <?php 
        }
    }
    ?>
    
</body>
</html>
