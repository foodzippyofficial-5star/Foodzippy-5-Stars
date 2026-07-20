<?php 

if(isset($_SESSION['uname']))

{

	

}

else 

{

	?>

	<script>

	window.location.href="/";

	</script>

	<?php 

}

?>

<div class="deznav">

            <div class="deznav-scroll">

			<?php if($_SESSION['ltype'] != 'Restaurant') { ?>

				<ul class="metismenu" id="menu">

					<li class="sidebar-section-title">Main Menu</li>

					 <li><a href="dashboard.php" class="ai-icon" aria-expanded="false">


							<span class="nav-text">Dashboard</span>

						</a>

					</li>

					<li><a href="support_chat.php" class="ai-icon" aria-expanded="false">

							<span class="nav-text">Support Chat</span>
						</a>
					</li>

					<li><a href="help_support_list.php" class="ai-icon" aria-expanded="false">

							<span class="nav-text">Help &amp; Support</span>
						</a>
					</li>

				<li><a href="chatbot_faq.php" class="ai-icon" aria-expanded="false">

						<span class="nav-text">Chatbot FAQ</span>
					</a>
				</li>

					<li><a href="support_chat_test_channel.php" class="ai-icon" aria-expanded="false">
							
							<span class="nav-text">WS Test Channel</span>
						</a>
					</li>

					<li class="sidebar-section-title">Content</li>

                    <li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Home Banners</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_home_banner.php"> Banner List</a></li>
							<li><a href="add_home_banner.php"> Add Banner</a></li>
						</ul>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							<span class="nav-text">Ads Banners</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_ads_banner.php"> Banner List</a></li>
							<li><a href="add_ads_banner.php"> Add Banner</a></li>
						</ul>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							<span class="nav-text">Razorpay Offers</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_razorpay_offer.php"> List Offers</a></li>
							<li><a href="add_razorpay_offer.php"> Add Offer</a></li>
						</ul>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							<span class="nav-text">Home Offers</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_home_offer.php"> Offer List</a></li>
							<li><a href="add_home_offer.php"> Add Offer</a></li>
						</ul>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Subscription Banner</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_subscription_banner.php"> Banner List</a></li>
							<li><a href="add_subscription_banner.php"> Add Banner</a></li>
						</ul>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							<span class="nav-text">Cashback Banner</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_cashback_banner.php"> Banner List</a></li>
							<li><a href="add_cashback_banner.php"> Add Banner</a></li>
							<li><a href="list_popup_banner.php"> Pop Up Banner List</a></li>
							<li><a href="add_popup_banner.php"> Add Pop Up Banner</a></li>
						</ul>
					</li>

					<li><a href="referral_management.php" class="ai-icon" aria-expanded="false">
						
						<span class="nav-text">Referral</span>
					</a>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Offer Pop Up</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_offer_popup.php"> List Offers</a></li>
							<li><a href="add_offer_popup.php"> Add Offer</a></li>
						</ul>
					</li>

                    <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
						
						<span class="nav-text">Manage Banner</span>
					</a>
					<ul aria-expanded="false">
						<li><a href="add_banner.php">Add Restaurant Banner</a></li>
						<li><a href="list_banner.php">List Restaurant Banner</a></li>
						<li><a href="add_services_banner.php">Add Services Banner</a></li>
						<li><a href="list_services_banner.php">List Services Banner</a></li>
						<li><a href="add_ios_banner.php">Add iOS Banner</a></li>
						<li><a href="list_ios_banner.php">List iOS Banner</a></li>
					</ul>
					</li>

					<li class="sidebar-section-title">Operations</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Facilities</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="add_facility.php">Add Facility</a></li>
							<li><a href="list_facility.php">List Facilities</a></li>
						</ul>
					</li>



					<!-- ✅ NEW: Membership Management Section -->
					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							<span class="nav-text">Membership Plans</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="list_membership_plans.php">All Plans</a></li>
							<li><a href="add_membership_plan.php">Add New Plan</a></li>
							<li><a href="list_membership_coupons.php">Membership Coupons</a></li>
							<li><a href="list_user_memberships.php">User Memberships</a></li>
						</ul>
					</li>

					<!-- ✅ Cashback Redemption Management -->
					<li><a href="cashback_redeem.php" class="ai-icon" aria-expanded="false">
						<span class="nav-text">Cashback Redeem</span>
					</a>
					</li>

					 <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">



							<span class="nav-text">Main Category</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_cat.php">Add Category</a></li>

                            <li><a href="list_cat.php">List Category</a></li>

                            

                        </ul>

                    </li>

					

					

					 <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Restaurant </span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_rest.php">Add Restaurant</a></li>

                            <li><a href="list_rest.php">List Restaurant</a></li>
                            <li><a href="list_vendor_request.php">Vendor Request</a></li>

                            

                        </ul>

                    </li>

					

					 <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Add Delivery Boy</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_dboy.php">Add Delivery Boy</a></li>

                            <li><a href="list_dboy.php">List Delivery Boy</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Country Code </span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_ccode.php">Add Country Code</a></li>

                            <li><a href="list_ccode.php">List Country Code</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Coupon Code</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_coupon.php">Add Coupon Code</a></li>

                            <li><a href="list_coupon.php">List Coupon Code</a></li>
                            <li><a href="list_auto_coupon.php">Auto Coupon</a></li>
							<li><a href="list_coupon_report.php">Coupon Report</a></li>

                            

                        </ul>

                    </li>

					<!-- ✅ NEW: Corporate Cashback Section -->
					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Corporate Cashback</span>
						</a>
                        <ul aria-expanded="false">
                            <li><a href="add_corporate_cashback_settings.php">Settings</a></li>
                            <li><a href="list_corporate_cashback_settings.php">View Stats</a></li>
                        </ul>
                    </li>

					<!-- ✅ NEW: Student Cashback Section -->
					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Student Cashback</span>
						</a>
                        <ul aria-expanded="false">
                            <li><a href="add_student_cashback_settings.php">Settings</a></li>
                            <li><a href="list_student_cashback_settings.php">View Stats</a></li>
                        </ul>
                    </li>

					<!-- ✅ NEW: SBI Bank Cashback Section -->
					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">SBI Bank Cashback</span>
						</a>
                        <ul aria-expanded="false">
                            <li><a href="add_sbi_cashback_settings.php">Settings</a></li>
                            <li><a href="list_sbi_cashback_settings.php">View Transactions</a></li>
                        </ul>
                    </li>

				<!-- ✅ NEW: User Refund Section -->
				<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
						
						<span class="nav-text">User Refunds</span>
					</a>
                    <ul aria-expanded="false">
                        <li><a href="list_user_refund.php">Refund Requests</a></li>
                        <li><a href="add_user_refund.php">New Refund</a></li>
                    </ul>
                </li>

				<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
						
						<span class="nav-text">Pages</span>
					</a>
                    <ul aria-expanded="false">
                        <li><a href="add_page.php">Add Pages</a></li>
                        <li><a href="list_page.php">List Pages</a></li>
                    </ul>
                </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Faq</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_faq.php">Add Faq</a></li>

                            <li><a href="list_faq.php">List Faq</a></li>

                            

                        </ul>

                    </li>

					

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Address Manager</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="address_manager.php">Manage Address Link</a></li>
						</ul>
					</li>

				<li>
					<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
						
						<span class="nav-text">Register as Restaurant</span>
					</a>
					<ul aria-expanded="false">
						<li><a href="register_restaurant.php">Manage Registration Link</a></li>
					</ul>
				</li>

				<li>
					<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
						
						<span class="nav-text">Subscription Orders</span>
					</a>
					<ul aria-expanded="false">
						<li><a href="list_subscription_orders.php">Subscription Orders</a></li>
						<li><a href="assign_subscription_dboy.php">Assign Delivery Boy</a></li>
						<li><a href="subscription_order_alerts.php">Alerts</a></li>
					</ul>
				</li>

			<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
					
					<span class="nav-text">Order List</span>
				</a>
                        <ul aria-expanded="false">
                            <li><a href="neworder.php">New Order</a></li>
                            <li><a href="cancellorder.php">Cancelled Order</a></li>
							<li><a href="completeorder.php">Completed Order</a></li>
							<li><a href="order_alerts.php">Alerts</a></li>
                        </ul>
                    </li>

				<li>
					<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
						<span class="nav-text">Notification List</span>
					</a>
					<ul aria-expanded="false">
						<li><a href="push_notification.php">Push Notification</a></li>
						<li><a href="notification_campaign_list.php">Notification Campaign</a></li>
					</ul>
				</li>

					

					<li><a href="userlist.php" class="ai-icon" aria-expanded="false">

							

							<span class="nav-text">User List</span>

						</a>

					</li>

					

					<li><a href="list_payout.php" class="ai-icon" aria-expanded="false">

							

							<span class="nav-text">Vendor Payout List</span>

						</a>

					</li>

					

					<!-- ✅ NEW: Delivery Boy Earnings & Payout Section -->
					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Delivery Boy Earnings</span>
						</a>
                        <ul aria-expanded="false">
                            <li><a href="dboy_earning_report.php">Earning Report</a></li>
							<li><a href="dboy_earning_settings.php">Earning Settings</a></li>
                            <li><a href="list_dboy_payout_request.php">Payout Requests</a></li>
                            <li><a href="add_dboy_payout_request.php">Create Payout Request</a></li>
                        </ul>
                    </li>

					<li><a href="paymentlist.php" class="ai-icon" aria-expanded="false">

							

							<span class="nav-text">Payment List</span>

						</a>

					</li>

					

					<li><a href="setting.php" class="ai-icon" aria-expanded="false">

							

							<span class="nav-text">Settings</span>

						</a>

					</li>

					

                    

                    

                </ul>

            

			<?php } else { ?>

			<ul class="metismenu" id="menu">

                   

					 <li><a href="dashboard.php" class="ai-icon" aria-expanded="false">


							<span class="nav-text">Dashboard</span>

						</a>

					</li>

                    

                   <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Home Banner</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="vendor_banner.php">Add Banner</a></li>
							<li><a href="vendor_banner_list.php">List Banner</a></li>
						</ul>
					</li>

                   <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">POS</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="pos.php">POS</a></li>

                            <li><a href="poslist.php">POS Order List</a></li>

                            

                        </ul>

                    </li>

					<!-- ✅ NEW: Subscription Plans Section -->
            <li>
                <a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
                    
                    <span class="nav-text">Subscription Plans</span>
                </a>
                <ul aria-expanded="false">
                    <li><a href="add_subscription_plan.php">Add Subscription Plan</a></li>
                    <li><a href="list_subscription_plans.php">List Subscription Plans</a></li>
                </ul>
            </li>

			<li>
				<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
					
					<span class="nav-text">Dine-In Bookings</span>
				</a>
				<ul aria-expanded="false">
					<li><a href="dine_settings.php">Booking Settings</a></li>
					<li><a href="dine_bookings.php">All Bookings</a></li>
					<li><a href="dine_bookings.php?status=Pending">Pending Bookings</a></li>
					<li><a href="dine_bookings.php?status=Confirmed">Confirmed Bookings</a></li>
				</ul>
			</li>


			<li>
    <a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
        
        <span class="nav-text">Subscription Orders</span>
    </a>
    <ul aria-expanded="false">
        <li><a href="list_subscription_orders.php">Subscription Orders</a></li>
    </ul>
</li>


					

					 <li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Menu Category</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_restcat.php">Add Category</a></li>

                            <li><a href="list_restcat.php">List Category</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Menu Item </span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_item.php">Add Item</a></li>

                            <li><a href="list_item.php">List Item</a></li>

                            

                        </ul>

                    </li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Menu Images</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="add_menu_image.php">Add Menu Image</a></li>
							<li><a href="list_menu_image.php">List Menu Images</a></li>
						</ul>
					</li>

					<li>
						<a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">
							
							<span class="nav-text">Offers</span>
						</a>
						<ul aria-expanded="false">
							<li><a href="add_offer.php">Add Offer</a></li>
							<li><a href="list_offer.php">List Offers</a></li>
						</ul>
					</li>

					<li>
						<a href="rest_home_offers.php" class="ai-icon" aria-expanded="false">
							
							<span class="nav-text">Home Offers</span>
						</a>
					</li>


					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Add On Category </span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_addcat.php">Add Category</a></li>

                            <li><a href="list_addcat.php">List Category</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Add On Item</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_additem.php">Add Item</a></li>

                            <li><a href="list_additem.php">List Item</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Cust.Add On Cat. </span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_cataddcat.php">Add Category</a></li>

                            <li><a href="list_cataddcat.php">List Category</a></li>

                            

                        </ul>

                    </li>

					

		

		

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Cust. Addon Item</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_catadditem.php">Add Item</a></li>

                            <li><a href="list_catadditem.php">List Item</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Customer</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_customer.php">Add Customer</a></li>

                            <li><a href="list_customer.php">List Customer</a></li>

                            

                        </ul>

                    </li>

					

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Order List</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="neworder.php">New Order</a></li>

                            <li><a href="cancellorder.php">Cancelled Order</a></li>

							<li><a href="completeorder.php">Completed Order</a></li>

                            

                        </ul>

                    </li>

					

					

					<li><a href="earningreport.php" class="ai-icon" aria-expanded="false">

							

							<span class="nav-text">Earning Report</span>

						</a>

					</li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Payout Request</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_payout.php">Add Payout Request</a></li>

                            <li><a href="list_payout.php">List Payout</a></li>

                            

                        </ul>

                    </li>

					

					<li><a class="has-arrow ai-icon" href="javascript:void()" aria-expanded="false">

							

							<span class="nav-text">Photo Gallery</span>

						</a>

                        <ul aria-expanded="false">

                            <li><a href="add_gallery.php">Add Gallery</a></li>

                            <li><a href="list_gallery.php">List Gallery</a></li>

                            

                        </ul>

                    </li>

					

					

					

                    

                    

                </ul>

			<?php } ?>

				

			</div>

        </div>