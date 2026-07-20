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

	/* ✅ POS Page Improvements */

	/* Card spacing and styling */
	.card {
		border: none !important;
		border-radius: 12px !important;
		box-shadow: 0 4px 24px rgba(34, 41, 47, 0.08) !important;
		margin-bottom: 24px !important;
		transition: box-shadow 0.3s ease !important;
	}

	.card:hover {
		box-shadow: 0 6px 32px rgba(34, 41, 47, 0.12) !important;
	}

	.card-body {
		padding: 24px !important;
	}

	/* Category container and items */
	#categories-container {
		gap: 12px !important;
		padding: 8px 0 !important;
	}

	#categories-container .category-item {
		font-size: 14px;
		padding: 10px 22px !important;
		font-weight: 600;
		border-radius: 28px !important;
		border: 2px solid #e8e8e8 !important;
		background-color: #ffffff !important;
		color: #4a4a4a !important;
		transition: all 0.3s ease !important;
		cursor: pointer !important;
	}

	#categories-container .category-item:hover {
		border-color: #ff6f00 !important;
		background-color: #fff8f4 !important;
		transform: translateY(-2px) !important;
	}

	#categories-container .category-item.active {
		background-color: #ff6f00 !important;
		border-color: #ff6f00 !important;
		color: white !important;
		box-shadow: 0 4px 12px rgba(255, 111, 0, 0.3) !important;
	}

	/* Product cards grid */
	.fetchproduct .card-body {
		display: grid !important;
		grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)) !important;
		gap: 18px !important;
		padding: 24px !important;
	}

	.menu-item-card {
		transition: all 0.3s ease !important;
		border-radius: 12px !important;
		overflow: hidden !important;
		border: none !important;
		background: #ffffff !important;
		box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08) !important;
	}

	.menu-item-card:hover {
		transform: translateY(-8px) !important;
		box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15) !important;
	}

	.menu-item-card img {
		height: 180px !important;
		object-fit: cover !important;
	}

	.menu-item-card .card-body {
		padding: 14px !important;
	}

	.badge-warning {
		background-color: #ff6f00 !important;
		color: white !important;
		font-size: 11px !important;
		padding: 4px 10px !important;
		border-radius: 6px !important;
		font-weight: 600 !important;
	}

	/* Add button styling */
	.menu-item-card .btn-primary,
	.menu-item-card .btn {
		display: inline-flex !important;
		align-items: center !important;
		justify-content: center !important;
		gap: 6px !important;
		background-color: #7367F0 !important;
		border: none !important;
		padding: 8px 14px !important;
		font-size: 13px !important;
		font-weight: 600 !important;
		border-radius: 6px !important;
		transition: all 0.3s ease !important;
		width: 100% !important;
		margin-top: 10px !important;
	}

	.menu-item-card .btn-primary:hover,
	.menu-item-card .btn:hover {
		background-color: #5a54d1 !important;
		transform: translateY(-2px) !important;
		box-shadow: 0 4px 12px rgba(115, 103, 240, 0.4) !important;
	}

	/* Cart table styling */
	.table_pos {
		border-radius: 10px !important;
		overflow: hidden !important;
	}

	.table_head {
		background-color: #7367F0 !important;
		color: white !important;
	}

	.table_head th {
		padding: 16px 12px !important;
		font-weight: 700 !important;
		font-size: 13px !important;
		letter-spacing: 0.3px !important;
		border: none !important;
	}

	#POS_ORDER_LIST tr {
		border-bottom: 1px solid #f0f0f0 !important;
		transition: background-color 0.2s ease !important;
	}

	#POS_ORDER_LIST tr:hover {
		background-color: #f8f7fa !important;
	}

	#POS_ORDER_LIST td {
		padding: 16px 12px !important;
		vertical-align: middle !important;
		border: none !important;
	}

	.cart-qty-input {
		text-align: center !important;
		height: 36px !important;
		border-radius: 6px !important;
		border: 1px solid #e8e8e8 !important;
		padding: 0 8px !important;
		font-size: 13px !important;
	}

	/* Checkout button */
	#POS_CheckOut {
		background-color: #28a745 !important;
		border: none !important;
		padding: 10px 18px !important;
		font-weight: 600 !important;
		border-radius: 8px !important;
		transition: all 0.3s ease !important;
		display: inline-flex !important;
		align-items: center !important;
		justify-content: center !important;
		gap: 8px !important;
		width: 100% !important;
	}

	#POS_CheckOut:hover {
		background-color: #218838 !important;
		transform: translateY(-2px) !important;
		box-shadow: 0 4px 12px rgba(40, 167, 69, 0.4) !important;
	}

	/* Payment section styling */
	.pos-payment-summary {
		background: linear-gradient(135deg, #f5f7fa 0%, #ffffff 100%) !important;
		padding: 18px !important;
		border-radius: 10px !important;
		border: 1px solid #e8e8e8 !important;
	}

	/* Payment type select */
	.selecttype {
		height: 40px !important;
		border-radius: 8px !important;
		border: 1px solid #e8e8e8 !important;
		padding: 8px 12px !important;
		font-size: 14px !important;
	}

	/* Wallet display section */
	#wallet-display-section .alert {
		border-radius: 10px !important;
		border: 1px solid #d4edda !important;
		padding: 16px !important;
		background-color: #f8fdfc !important;
		margin-bottom: 16px !important;
	}

	#customer-wallet-balance {
		padding: 8px 14px !important;
		font-size: 14px !important;
		border-radius: 6px !important;
		background-color: #28a745 !important;
		color: white !important;
	}

	/* Customer selection section */
	.selectcust {
		height: 40px !important;
		border-radius: 8px !important;
		border: 1px solid #e8e8e8 !important;
		padding: 8px 12px !important;
		font-size: 14px !important;
	}

	/* Title styling */
	h3 {
		font-size: 28px !important;
		font-weight: 700 !important;
		color: #1a1a1a !important;
		margin-bottom: 24px !important;
	}

	/* Form controls spacing */
	.form-group {
		margin-bottom: 16px !important;
	}

	.form-group label {
		margin-bottom: 8px !important;
		font-weight: 600 !important;
		font-size: 14px !important;
		color: #4a4a4a !important;
	}

	.form-control {
		border-radius: 8px !important;
		border: 1px solid #e8e8e8 !important;
		padding: 10px 12px !important;
		transition: all 0.3s ease !important;
	}

	.form-control:focus {
		border-color: #7367F0 !important;
		box-shadow: 0 0 0 3px rgba(115, 103, 240, 0.1) !important;
	}
	</style>
	<?php 
	exit('You are not authorized'); 
	}
?>
<body>
    <style>
    /* ── POS Global Styles ─────────────────────────────────── */
    .pos-card {
        border: none !important;
        border-radius: 12px !important;
        box-shadow: 0 2px 16px rgba(0,0,0,0.07) !important;
        margin-bottom: 0 !important;
    }
    .pos-card .card-body { padding: 20px 24px !important; }

    /* Categories */
    #categories-container {
        gap: 12px;
        flex-wrap: wrap;
        align-items: center;
        justify-content: center;
        padding: 25px 0;
    }
    #categories-container .category-item {
        padding: 12px 28px !important;
        font-size: 15px;
        font-weight: 600;
        border-radius: 28px !important;
        border: 2px solid #e8e8e8 !important;
        background: #fff !important;
        color: #4a4a4a !important;
        cursor: pointer !important;
        transition: all 0.25s ease !important;
        white-space: nowrap;
        min-height: 44px;
        display: flex;
        align-items: center;
        justify-content: center;
    }
    #categories-container .category-item:hover {
        border-color: #ff6f00 !important;
        background: #fff8f4 !important;
    }
    #categories-container .category-item.active {
        background: #ff6f00 !important;
        border-color: #ff6f00 !important;
        color: #fff !important;
        box-shadow: 0 4px 12px rgba(255,111,0,0.3) !important;
    }

    /* Product grid - let Bootstrap row/col handle layout */
    .fetchproduct .card-body {
        padding: 20px !important;
    }
    .fetchproduct .card-body .row {
        display: flex !important;
        flex-wrap: wrap !important;
        margin-left: -10px !important;
        margin-right: -10px !important;
    }
    .fetchproduct .card-body .row > [class*="col-"] {
        padding: 10px !important;
    }
    .menu-item-card {
        border: none !important;
        border-radius: 10px !important;
        box-shadow: 0 1px 8px rgba(0,0,0,0.08) !important;
        transition: all 0.3s ease !important;
        overflow: hidden !important;
    }
    .menu-item-card:hover { transform: translateY(-4px) !important; box-shadow: 0 6px 16px rgba(0,0,0,0.12) !important; }
    .menu-item-card .card-img-top { height: 140px !important; object-fit: contain !important; width: 100% !important; display: block !important; background-color: #f8f8f8 !important; }
    .menu-item-card .card-body {
        padding: 10px !important;
        display: block !important;
        text-align: center;
    }
    .menu-item-card h6 {
        font-size: 14px !important;
        font-weight: 600 !important;
        margin: 6px 0 !important;
        color: #2c3e50 !important;
    }
    .menu-item-card .btn {
        width: 100% !important;
        margin-top: 6px !important;
        background: #28a745 !important;
        border: none !important;
        border-radius: 6px !important;
        font-weight: 600 !important;
        padding: 6px 10px !important;
        font-size: 13px !important;
        color: #fff !important;
    }
    .menu-item-card .btn:hover {
        background: #218838 !important;
    }
    /* Veg/non-veg badge - small, only for veg indicator */
    .menu-item-card .badge:not(.badge-warning) {
        max-width: 20px !important;
        max-height: 20px !important;
    }
    .menu-item-card .badge img {
        max-width: 100% !important;
        height: auto !important;
    }
    /* Customizable badge - positioned over image */
    .menu-item-card .badge.badge-warning {
        position: absolute !important;
        z-index: 10 !important;
        top: 10px !important;
        left: 10px !important;
        background: #ff6f00 !important;
        color: #ffffff !important;
        font-size: 13px !important;
        font-weight: 700 !important;
        padding: 8px 14px !important;
        border-radius: 6px !important;
        display: inline-block !important;
        box-shadow: 0 2px 8px rgba(0,0,0,0.2) !important;
        letter-spacing: 0.3px !important;
        min-width: auto !important;
        white-space: nowrap !important;
        border: none !important;
    }

    /* Cart table */
    .table_head { background: #7367F0 !important; color: #fff !important; }
    .table_head th { padding: 14px 12px !important; font-weight: 700 !important; border: none !important; }
    #POS_ORDER_LIST td { padding: 12px !important; vertical-align: middle !important; border: none !important; }
    #POS_ORDER_LIST tr { border-bottom: 1px solid #f0f0f0 !important; }
    .cart-qty-input { text-align: center !important; height: 36px !important; border-radius: 6px !important; border: 1px solid #e0e0e0 !important; }

    /* Payment summary */
    .pos-payment-summary {
        background: linear-gradient(135deg,#f5f7fa 0%,#fff 100%);
        padding: 16px 18px;
        border-radius: 10px;
        border: 1px solid #e8e8e8;
        margin-top: 16px;
    }
    .pos-charge-row { gap: 8px; flex-wrap: nowrap; align-items: center; margin-bottom: 10px; }
    .pos-charge-label { min-width: 72px; text-align: right; margin: 0; white-space: nowrap; font-size: 13px; }
    .pos-method-select { width: 76px; min-width: 76px; height: 36px; font-size: 13px; }
    .pos-amount-input  { width: 100px; min-width: 100px; height: 36px; font-size: 13px; }

    /* Checkout / Print Bill button */
    #POS_CheckOut:hover { background: #218838 !important; box-shadow: 0 4px 12px rgba(40,167,69,0.4) !important; }

    /* Customer card inputs */
    .selectcust, .selecttype {
        height: 40px !important; border-radius: 8px !important;
        border: 1px solid #e0e0e0 !important; font-size: 14px !important;
    }
    #wallet-display-section .alert {
        border-radius: 10px; padding: 14px; background: #f8fdfc;
        border: 1px solid #c3e6cb; margin-bottom: 12px;
    }
    </style>


    <?php /** @var array $sdata */ include 'include/nav_header.php';?>
        
		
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
        <?php $sdata = $sdata ?? []; ?>
        <div class="content-body" style="padding: 24px;">
            <div class="container-fluid">

                <!-- Title -->
                <div class="row mb-3">
                    <div class="col-12">
                        <h3 style="margin: 0; font-size: 24px; font-weight: 700; color: #1a1a1a;">POS</h3>
                    </div>
                </div>

                <!-- ── SECTION 1: Category Filter Pills (full width) ── -->
                <div class="row" style="margin-bottom: 25px;">
                    <div class="col-12">
                        <div class="card pos-card">
                            <div class="card-body" style="padding: 20px 24px !important;">
                                <div id="categories-container" class="d-flex flex-wrap">
                                    <!-- Loaded via AJAX -->
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- ── SECTION 2: Product Grid (full width) ── -->
                <div class="row" style="margin-bottom: 40px;">
                    <div class="col-12">
                        <div class="fetchproduct">
                            <div class="card pos-card">
                                <div class="card-body text-center">
                                    <p style="margin: 0; color: #9095a8; font-size: 15px;"><b>👇 Select Category To Get Menu Item</b></p>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- ── SECTION 3: Customer + Cart + Payment (below products) ── -->
                <div class="row">

                    <!-- Left: Customer Selection & Payment -->
                    <div class="col-xl-4 col-lg-5 col-12 mb-3">
                        <div class="card pos-card" style="height: 100%;">
                            <div class="card-body">

                                <!-- Customer select -->
                                <div class="form-group mb-3">
                                    <label style="font-weight: 600; font-size: 14px; color: #4a4a4a; margin-bottom: 8px; display: block;">Select Customer</label>
                                    <div class="d-flex" style="gap: 8px;">
                                        <select class="select2-multi-selects selectcust form-control" style="flex: 1;">
                                            <option value="">Select A Customer</option>
                                            <?php
                                            $cust = $mysqli->query("select * from tbl_customer where rest_id=".$sdata["id"]."");
                                            while($row = $cust->fetch_assoc()) { ?>
                                            <option value="<?php echo $row["id"]; ?>"><?php echo $row["name"].'('.$row['mobile'].')'; ?></option>
                                            <?php } ?>
                                        </select>
                                        <button type="button" class="btn btn-primary btn-sm" data-toggle="modal" data-target="#addcustomer"
                                            style="background:#7367F0 !important; border:none !important; border-radius:8px !important; padding:0 16px !important; font-weight:600 !important; height:40px; white-space:nowrap;">
                                            + Add
                                        </button>
                                    </div>
                                </div>

                                <!-- Wallet Balance -->
                                <div id="wallet-display-section" style="display: none;">
                                    <div class="alert" style="border-radius:10px; border:1px solid #c3e6cb; padding:14px; background:#f8fdfc; margin-bottom:14px;">
                                        <div class="d-flex justify-content-between align-items-center">
                                            <span><i class="fa fa-wallet"></i> <strong>Wallet Balance:</strong></span>
                                            <span id="customer-wallet-balance" class="badge badge-success" style="padding:6px 12px; font-size:13px; background:#28a745; color:#fff; border-radius:6px;">
                                                0.00 <?php echo $mysqli->query("SELECT currency FROM tbl_setting")->fetch_assoc()['currency']; ?>
                                            </span>
                                        </div>
                                        <small class="text-muted d-block mt-1">Available for payment</small>
                                    </div>
                                </div>

                                <!-- Payment Type -->
                                <div class="form-group mb-2">
                                    <label style="font-weight:600; font-size:14px; color:#4a4a4a; margin-bottom:8px; display:block;">Payment Type</label>
                                    <select class="form-control selecttype">
                                        <option value="">Select option</option>
                                        <option value="Cash">Cash</option>
                                        <option value="Bank">Bank</option>
                                        <option value="Wallet">Wallet</option>
                                        <option value="Other">Other</option>
                                    </select>
                                    <small id="wallet-insufficient-msg" class="text-danger" style="display:none;">Insufficient wallet balance!</small>
                                </div>


                            </div>
                        </div>
                    </div>

                    <!-- Right: Order Items + Payment Summary -->
                    <div class="col-xl-8 col-lg-7 col-12 mb-3">
                        <div class="card pos-card" style="height: 100%;">
                            <div class="card-body">

                                <label style="font-weight:600; font-size:14px; color:#4a4a4a; margin-bottom:12px; display:block;">Order Items</label>
                                <div class="table-responsive">
                                    <div class="table_pos">
                                        <table class="table text-center" style="margin-bottom:0;">
                                            <thead class="table_head">
                                                <tr>
                                                    <th class="col-4">Title</th>
                                                    <th class="col-2">Rate</th>
                                                    <th class="col-3">Qty</th>
                                                    <th class="col-2">Action</th>
                                                </tr>
                                            </thead>
                                            <tbody id="POS_ORDER_LIST"></tbody>
                                        </table>
                                    </div>
                                </div>

                                <!-- Payment Summary -->
                                <div class="pos-payment-summary">
                                    <div class="d-flex justify-content-between align-items-center mb-2">
                                        <small style="color:#6c757d;">Gross Total :</small>
                                        <strong class="symbol possymbol" id="POS_gross_total">0.00 $</strong>
                                    </div>
                                    <div class="d-flex align-items-center pos-charge-row">
                                        <label class="mb-0 pos-charge-label"><small>Discount :</small></label>
                                        <select class="form-control form-control-sm pos-method-select" id="POS_discount_type">
                                            <option value="flat">Flat</option>
                                            <option value="percentage">%</option>
                                        </select>
                                        <input type="number" class="form-control form-control-sm text-right pos-amount-input" id="POS_discount_value" value="0" min="0" step="0.01">
                                    </div>
                                    <div class="d-flex align-items-center pos-charge-row">
                                        <label class="mb-0 pos-charge-label"><small>Tax :</small></label>
                                        <select class="form-control form-control-sm pos-method-select" id="POS_tax_type">
                                            <option value="flat">Flat</option>
                                            <option value="percentage">%</option>
                                        </select>
                                        <input type="number" class="form-control form-control-sm text-right pos-amount-input" id="POS_tax_value" value="0" min="0" step="0.01">
                                    </div>
                                    <div class="d-flex justify-content-between align-items-center mt-3 pt-2" style="border-top:1px solid #e8e8e8;">
                                        <small style="color:#6c757d;">Net Total :</small>
                                        <strong class="fs-18 symbol possymbol" id="POS_net_total" style="font-size:18px; color:#1a1a1a;">0.00 $</strong>
                                    </div>
                                    <button type="button" id="POS_CheckOut"
                                        style="margin-top:14px; width:100%; padding:9px 16px; background:#28a745; color:#fff;
                                               border:none; border-radius:8px; font-weight:600; font-size:14px; cursor:pointer;
                                               display:flex; align-items:center; justify-content:center; gap:7px;">
                                        <i class="fa fa-print"></i> Print Bill
                                    </button>
                                </div>

                            </div>
                        </div>
                    </div>

                </div><!-- /row section 3 -->

            </div>
        </div>
      


	</div>
  
  <div class="modal fade" id="addcustomer">
                <div class="modal-dialog" role="document">
                    <div class="modal-content">
                        <div class="modal-header">
                            <h5 class="modal-title">Add Customer Detail</h5>
                            <button type="button" class="close" data-dismiss="modal">&times;</button>
                        </div>
                        <div class="modal-body">
                            <!-- Alert for existing customer -->
                            <div id="existing-customer-alert" class="alert alert-info" style="display: none;">
                                <h5>✓ Customer Already Exists!</h5>
                                <p><strong>Name:</strong> <span id="existing-cust-name"></span></p>
                                <p><strong>Mobile:</strong> <span id="existing-cust-mobile"></span></p>
                                <p><strong>Email:</strong> <span id="existing-cust-email"></span></p>
                                <p class="alert alert-success mt-2">
                                    <i class="fa fa-wallet mr-2"></i>
                                    <strong>Wallet Balance:</strong> <span id="existing-cust-wallet"></span>
                                </p>
                                <button type="button" class="btn btn-primary btn-sm" id="use-existing-customer">Use This Customer</button>
                                <button type="button" class="btn btn-secondary btn-sm" id="add-new-anyway">Add Anyway</button>
                            </div>

                            <!-- Form for adding new customer -->
                            <form action="" method="post" id="add-customer-form" name="add_customer_form">
                                <div class="form-group">
                                    <label><strong>Phone Number</strong></label>
                                    <input type="text" class="form-control mobile" name="number" id="customer-mobile" maxlength="10" minlength="10" pattern="[0-9]{10}" inputmode="numeric" required="">
                                    <button type="button" class="btn btn-sm btn-info" style="margin-top:14px;" id="check-customer-btn">Check Customer</button>
                                </div>
                                
                                <div id="new-customer-form" style="display: none;">
                                    <div class="form-group">
                                        <label><strong>Name</strong></label>
                                        <input type="text" class="form-control" name="name" id="customer-name" required="">
                                    </div>
                                    <div class="form-group">
                                        <label><strong>Email</strong></label>
                                        <input type="email" class="form-control" name="email" id="customer-email" required="">
                                    </div>
                                    <div class="form-group">
                                        <label><strong>Address</strong></label>
                                        <textarea type="text" class="form-control" name="address" id="customer-address" required=""></textarea>
                                    </div>
                                </div>
                                <input type="hidden" name="add_customer" value="1">
                            </form>
                            
                            <div class="modal-footer" style="gap:12px;">
                                <button type="button" class="btn-fz-primary" style="min-width:100px;" data-dismiss="modal">Cancel</button>
                                <button type="button" class="btn-fz-primary" style="min-width:100px;" id="save-customer-btn">Save</button>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
			
			
			<div class="modal fade" id="stepform">
                <div class="modal-dialog" role="document">
                    <div class="modal-content">
                        <div class="modal-header">
                            <h5 class="modal-title">Customize as per your taste</h5>
                            <button type="button" class="close" data-dismiss="modal">&times;</button>
                        </div>
                        <div class="modal-body stepdata">
                            


                        </div>

                    </div>
                </div>
            </div>
			
			
			
			
    <?php include 'include/eatgft.php';?>
    
    <!-- POS System JavaScript -->
    <input type="hidden" id="rest_id_data" value="<?php echo $sdata['id']; ?>">
    <script src="js/pos_system.js?v=<?php echo filemtime(__DIR__ . '/js/pos_system.js'); ?>"></script>
    
    <!-- Customer Check Modal Script -->
    <script>
    $(document).ready(function() {
        let existingCustomerId = null;
        const restId = '<?php echo $sdata['id']; ?>';

        function sanitizeMobile(value) {
            return (value || '').replace(/\D/g, '').slice(0, 10);
        }

        function isValidMobile(value) {
            return /^\d{10}$/.test(value);
        }

        $('#customer-mobile').on('input', function() {
            $(this).val(sanitizeMobile($(this).val()));
        });
        
        // Check customer by mobile number
        $('#check-customer-btn').click(function() {
            const mobile = sanitizeMobile($('#customer-mobile').val().trim());
            $('#customer-mobile').val(mobile);
            
            if(!isValidMobile(mobile)) {
                toastr.error('Please enter valid 10-digit mobile number', 'Error');
                return;
            }
            
            $.ajax({
                url: 'sapi/pos_check_customer_mobile.php',
                type: 'POST',
                contentType: 'application/json',
                data: JSON.stringify({
                    rest_id: restId,
                    mobile: mobile
                }),
                success: function(response) {
                    if(response.exists) {
                        // Customer exists - show existing customer info
                        existingCustomerId = response.customer_id;
                        $('#existing-cust-name').text(response.customer_name);
                        $('#existing-cust-mobile').text(response.customer_mobile);
                        $('#existing-cust-email').text(response.customer_email);
                        $('#existing-cust-wallet').text(response.wallet_balance + ' ' + response.currency);
                        
                        $('#existing-customer-alert').show();
                        $('#new-customer-form').hide();
                    } else {
                        // Customer doesn't exist - show form to add new customer
                        existingCustomerId = null;
                        $('#existing-customer-alert').hide();
                        $('#new-customer-form').show();
                        $('#customer-name').val('').focus();
                        $('#customer-email').val('');
                        $('#customer-address').val('');
                        toastr.info('Customer not found. Please fill the form to add new customer.', 'New Customer');
                    }
                },
                error: function() {
                    toastr.error('Error checking customer', 'Error');
                }
            });
        });
        
        // Use existing customer
        $('#use-existing-customer').click(function() {
            if(existingCustomerId) {
                // Set customer in dropdown and close modal
                $('.selectcust').val(existingCustomerId).trigger('change');
                $('#addcustomer').modal('hide');
                toastr.success('Customer selected!', 'Success');
            }
        });
        
        // Add new customer anyway
        $('#add-new-anyway').click(function() {
            existingCustomerId = null;
            $('#existing-customer-alert').hide();
            $('#new-customer-form').show();
            $('#customer-name').val('').focus();
        });
        
        // Handle Save button click
        $('#save-customer-btn').click(function(e) {
            e.preventDefault();
            
            if(existingCustomerId) {
                // Use existing customer
                $('.selectcust').val(existingCustomerId).trigger('change');
                $('#addcustomer').modal('hide');
                toastr.success('Customer selected!', 'Success');
                return;
            }
            
            // Validate form fields
            const name = $('#customer-name').val().trim();
            const mobile = sanitizeMobile($('#customer-mobile').val().trim());
            $('#customer-mobile').val(mobile);
            const email = $('#customer-email').val().trim();
            const address = $('#customer-address').val().trim();
            
            if(!name || !mobile || !email || !address) {
                toastr.error('Please fill all fields!', 'Error');
                return;
            }

            if(!isValidMobile(mobile)) {
                toastr.error('Mobile number must be exactly 10 digits.', 'Error');
                return;
            }
            
            // Submit the form for new customer
            $('#add-customer-form').submit();
        });

        $('#add-customer-form').on('submit', function(e) {
            const mobile = sanitizeMobile($('#customer-mobile').val().trim());
            $('#customer-mobile').val(mobile);

            if(!isValidMobile(mobile)) {
                e.preventDefault();
                toastr.error('Mobile number must be exactly 10 digits.', 'Error');
            }
        });
    });
    </script>
    
    <?php 
	if(isset($_POST['add_customer']))
	{
		$name = $mysqli->real_escape_string($_POST['name']);
		$mobile = preg_replace('/\D/', '', (string)($_POST['number'] ?? ''));
		$email = $mysqli->real_escape_string($_POST['email']);
		$address = $mysqli->real_escape_string($_POST['address']);
		$rest_id = $sdata["id"];
		if(!preg_match('/^\d{10}$/', $mobile))
		{
		?>
<script type="text/javascript">
    $(document).ready(function() {
        toastr.error("Mobile number must be exactly 10 digits.", "Customer Section", {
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
		return;
		}
		$table="tbl_customer";
  $field_values=array("rest_id","name","mobile","email","address");
  $data_values=array("$rest_id","$name","$mobile","$email","$address");
  
$h = new Resteggy();
	  $check = $h->restinsertdata($field_values,$data_values,$table);
if($check == 1)
{
?>
<script type="text/javascript">
  $(document).ready(function() {
    toastr.success("Add Customer Successfully!!", "Customer Section", {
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
	 window.location.href="pos.php"},3000);
  });
  </script>
  
<?php 
}
	}
	?>
	 
	
</body>

</html>