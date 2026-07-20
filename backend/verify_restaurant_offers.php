<?php 
include 'include/main_header.php';
?>
<body>

    <?php include 'include/nav_header.php';?>
    <?php include 'include/header.php';?>
    <?php include 'include/sidebar.php';?>
    
    <div class="content-body">
        <div class="container-fluid">
            
            <div class="row">
                <div class="col-12">
                    <div class="card">
                        <div class="card-header bg-primary text-white">
                            <h4 class="card-title text-white mb-0">🔍 Restaurant & Offers Data Verification</h4>
                        </div>
                        <div class="card-body">
                            
                            <?php if($_SESSION['ltype'] == 'Restaurant') { ?>
                                <!-- Restaurant Owner View -->
                                <div class="alert alert-info">
                                    <h5><i class="fa fa-info-circle"></i> Your Restaurant Information</h5>
                                    <table class="table table-bordered mt-3">
                                        <tr>
                                            <th width="200">Restaurant ID:</th>
                                            <td><strong style="font-size: 18px; color: #FF6B35;"><?php echo $sdata['id']; ?></strong></td>
                                        </tr>
                                        <tr>
                                            <th>Restaurant Name:</th>
                                            <td><?php echo $sdata['title']; ?></td>
                                        </tr>
                                        <tr>
                                            <th>Email:</th>
                                            <td><?php echo $sdata['email']; ?></td>
                                        </tr>
                                        <tr>
                                            <th>Status:</th>
                                            <td><?php echo $sdata['status'] == 1 ? '<span class="badge badge-success">Active</span>' : '<span class="badge badge-danger">Inactive</span>'; ?></td>
                                        </tr>
                                    </table>
                                </div>

                                <h5 class="mt-4">📊 Your Accepted Offers:</h5>
                                <div class="table-responsive">
                                    <table class="table table-striped">
                                        <thead class="thead-dark">
                                            <tr>
                                                <th>Offer ID</th>
                                                <th>Title</th>
                                                <th>Discount</th>
                                                <th>All Restaurants Who Accepted (rest_ids)</th>
                                                <th>You Accepted?</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php
                                            $my_rest_id = $sdata['id'];
                                            $offers = $mysqli->query("SELECT * FROM tbl_home_offer WHERE status = 1 ORDER BY id DESC");
                                            $count = 0;
                                            
                                            while($offer = $offers->fetch_assoc()) {
                                                $rest_ids = !empty($offer['rest_ids']) ? explode(',', $offer['rest_ids']) : array();
                                                $i_accepted = in_array($my_rest_id, $rest_ids);
                                                
                                                if($i_accepted) {
                                                    $count++;
                                                    echo '<tr class="table-success">';
                                                } else {
                                                    echo '<tr>';
                                                }
                                                
                                                echo '<td>' . $offer['id'] . '</td>';
                                                echo '<td>' . $offer['title'] . '</td>';
                                                echo '<td>' . ($offer['discount_text'] ?: '-') . '</td>';
                                                echo '<td><code>' . ($offer['rest_ids'] ?: 'None') . '</code></td>';
                                                echo '<td>' . ($i_accepted ? '<span class="badge badge-success">✅ YES</span>' : '<span class="badge badge-secondary">❌ No</span>') . '</td>';
                                                echo '</tr>';
                                            }
                                            
                                            if($count == 0) {
                                                echo '<tr><td colspan="5" class="text-center">You haven\'t accepted any offers yet.</td></tr>';
                                            }
                                            ?>
                                        </tbody>
                                    </table>
                                </div>

                            <?php } else { ?>
                                <!-- Admin View -->
                                <div class="alert alert-warning">
                                    <h5><i class="fa fa-info-circle"></i> Admin View - All Restaurants</h5>
                                    <p>Here you can see all restaurants and their IDs.</p>
                                </div>

                                <h5>🏪 All Restaurants:</h5>
                                <div class="table-responsive">
                                    <table class="table table-striped">
                                        <thead class="thead-dark">
                                            <tr>
                                                <th>Restaurant ID</th>
                                                <th>Name</th>
                                                <th>Email</th>
                                                <th>Status</th>
                                                <th>Accepted Offers Count</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php
                                            $restaurants = $mysqli->query("SELECT * FROM rest_details ORDER BY id ASC");
                                            while($rest = $restaurants->fetch_assoc()) {
                                                echo '<tr>';
                                                echo '<td><strong>' . $rest['id'] . '</strong></td>';
                                                echo '<td>' . $rest['title'] . '</td>';
                                                echo '<td>' . $rest['email'] . '</td>';
                                                echo '<td>' . ($rest['status'] == 1 ? '<span class="badge badge-success">Active</span>' : '<span class="badge badge-danger">Inactive</span>') . '</td>';
                                                
                                                // Count accepted offers
                                                $count_query = $mysqli->query("SELECT COUNT(*) as total FROM tbl_home_offer WHERE status = 1 AND rest_ids LIKE '%," . $rest['id'] . ",%' OR rest_ids LIKE '" . $rest['id'] . ",%' OR rest_ids LIKE '%," . $rest['id'] . "' OR rest_ids = '" . $rest['id'] . "'");
                                                $count_data = $count_query->fetch_assoc();
                                                echo '<td><span class="badge badge-primary">' . $count_data['total'] . ' offers</span></td>';
                                                
                                                echo '</tr>';
                                            }
                                            ?>
                                        </tbody>
                                    </table>
                                </div>

                                <h5 class="mt-4">🎁 All Offers and Their Acceptance Status:</h5>
                                <div class="table-responsive">
                                    <table class="table table-striped">
                                        <thead class="thead-dark">
                                            <tr>
                                                <th>Offer ID</th>
                                                <th>Title</th>
                                                <th>Discount</th>
                                                <th>rest_ids (Raw Data)</th>
                                                <th>Accepted By (Parsed)</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            <?php
                                            $all_offers = $mysqli->query("SELECT * FROM tbl_home_offer ORDER BY id DESC");
                                            while($offer = $all_offers->fetch_assoc()) {
                                                echo '<tr>';
                                                echo '<td>' . $offer['id'] . '</td>';
                                                echo '<td>' . $offer['title'] . '</td>';
                                                echo '<td>' . ($offer['discount_text'] ?: '-') . '</td>';
                                                echo '<td><code>' . ($offer['rest_ids'] ?: 'NULL') . '</code></td>';
                                                
                                                // Parse and show restaurant names
                                                if(!empty($offer['rest_ids'])) {
                                                    $rest_ids = explode(',', $offer['rest_ids']);
                                                    $names = array();
                                                    foreach($rest_ids as $rid) {
                                                        $rid = trim($rid);
                                                        if($rid != '') {
                                                            $r = $mysqli->query("SELECT title FROM rest_details WHERE id = " . $rid);
                                                            if($r && $r->num_rows > 0) {
                                                                $rdata = $r->fetch_assoc();
                                                                $names[] = $rdata['title'] . ' (ID: ' . $rid . ')';
                                                            } else {
                                                                $names[] = 'Unknown (ID: ' . $rid . ')';
                                                            }
                                                        }
                                                    }
                                                    echo '<td>' . implode('<br>', $names) . '</td>';
                                                } else {
                                                    echo '<td><em class="text-muted">No restaurants yet</em></td>';
                                                }
                                                
                                                echo '</tr>';
                                            }
                                            ?>
                                        </tbody>
                                    </table>
                                </div>
                            <?php } ?>

                            <hr>
                            
                            <div class="alert alert-success">
                                <h5><i class="fa fa-check-circle"></i> How to Verify Restaurant ID is Correct</h5>
                                <ol>
                                    <li><strong>For Restaurant Owners:</strong> Your Restaurant ID is shown at the top of this page in orange</li>
                                    <li><strong>In Database:</strong> Check the <code>rest_ids</code> column in <code>tbl_home_offer</code> table</li>
                                    <li><strong>Format:</strong> IDs are stored as comma-separated values like: <code>1,5,12</code></li>
                                    <li><strong>Validation:</strong> If your ID appears in <code>rest_ids</code>, you accepted that offer ✅</li>
                                </ol>
                                
                                <p class="mb-0"><strong>Example:</strong> If <code>rest_ids = "1,5,12"</code>, then restaurants with IDs 1, 5, and 12 accepted this offer.</p>
                            </div>

                            <div class="text-center mt-4">
                                <a href="rest_home_offers.php" class="btn btn-primary"><i class="fa fa-arrow-left"></i> Back to Home Offers</a>
                                <a href="check_home_offers_setup.php" class="btn btn-info" target="_blank"><i class="fa fa-wrench"></i> System Diagnostic</a>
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
