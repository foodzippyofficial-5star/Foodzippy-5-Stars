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
							<div class="col-xl-12 col-lg-12">
                        <div class="card">
                            <div class="card-header">


                    <h4 class="card-title">Notification</h4>

                            </div>
                            <div class="card-body">
                                <div class="basic-form">

				<form method="post" enctype="multipart/form-data">



                                        <div class="form-group">
                                            <label>Notification Title</label>
                                            <input type="text" class="form-control" name="ntitle" placeholder="Enter Notification Title" required="">
                                        </div>

										<div class="form-group">
                                            <label>Notification Message</label>
                                            <input type="text" class="form-control" name="nmessage" placeholder="Enter Notification Message"  required="">
                                        </div>

										<div class="form-group">
                                            <label>Notification Image Url(Optional)</label>
                                            <input type="url" class="form-control" name="nurl" placeholder="Enter Notification Url">
                                        </div>

										<div class="form-group">
                                            <label>Send User Type?</label>
                                            <select class="form-control" name="type" id="user_type" required="">
											<option value="">Select A Type</option>
											<option value="Customer">Customer</option>
											<option value="Restaurant">Restaurant</option>
											<option value="Deliveryboy">Delivery Boy</option>
											</select>
                                        </div>

										<!-- Customer Filter — shown only when Customer is selected -->
										<div class="form-group" id="customer_filter_wrap" style="display:none;">
											<label>Notification Filter</label>
											<select class="form-control" name="customer_filter" id="customer_filter">
												<option value="all">All Customers</option>
												<option value="student">Student Users</option>
												<option value="corporate">Corporate Users</option>
												<option value="area">Area Wise</option>
											</select>
										</div>

										<!-- City dropdown — shown only when Area Wise is selected -->
										<div class="form-group" id="city_filter_wrap" style="display:none;">
											<label>Select City</label>
											<select class="form-control" name="city" id="city_filter">
												<option value="">-- Select City --</option>
												<option value="Jaipur">Jaipur</option>
												<option value="Delhi">Delhi</option>
												<option value="Agra">Agra</option>
												<option value="Noida">Noida</option>
												<option value="Gurgaon">Gurgaon</option>
												<option value="Mumbai">Mumbai</option>
												<option value="Pune">Pune</option>
												<option value="Bangalore">Bangalore</option>
												<option value="Hyderabad">Hyderabad</option>
												<option value="Chennai">Chennai</option>
												<option value="Kolkata">Kolkata</option>
												<option value="Ahmedabad">Ahmedabad</option>
												<option value="Surat">Surat</option>
												<option value="Lucknow">Lucknow</option>
												<option value="Kanpur">Kanpur</option>
											</select>
										</div>




                                    <div class=" text-left">
                                        <button name="icat" class="btn btn-primary">Send Notification</button>
                                    </div>
                                </form>

                                </div>
                            </div>
                        </div>
					</div>


						</div>

            </div>

        </div>



	</div>

    <?php include 'include/eatgft.php';?>

	<script type="text/javascript">
	$(document).ready(function() {

		$('#user_type').on('change', function() {
			var val = $(this).val();
			if(val === 'Customer') {
				$('#customer_filter_wrap').show();
			} else {
				$('#customer_filter_wrap').hide();
				$('#city_filter_wrap').hide();
				$('#customer_filter').val('all');
			}
		});

		$('#customer_filter').on('change', function() {
			if($(this).val() === 'area') {
				$('#city_filter_wrap').show();
			} else {
				$('#city_filter_wrap').hide();
				$('#city_filter').val('');
			}
		});

	});
	</script>

	  <?php
		if(isset($_POST['icat']))
		{
			require_once __DIR__ . '/vendor/autoload.php';
			require_once __DIR__ . '/include/firebase.php';

			/** @var array $set */
			$set = $set ?? [];

			$ntitle   = trim($_POST['ntitle']);
			$nmessage = trim($_POST['nmessage']);
			$nurl     = trim($_POST['nurl']);
			$type     = $_POST['type'];

			$sent_count  = 0;
			$fail_count  = 0;
			$skip_count  = 0;
			$fcm_error   = '';

			if($type == 'Customer') {
				$customer_filter = isset($_POST['customer_filter']) ? $_POST['customer_filter'] : 'all';
				$city            = isset($_POST['city'])            ? trim($mysqli->real_escape_string($_POST['city'])) : '';

				// Build user query based on selected filter
				if($customer_filter == 'student') {
					$users_q = $mysqli->query("
						SELECT DISTINCT u.fcm_token
						FROM tbl_user u
						INNER JOIN wallet_report wr ON wr.uid = u.id
						WHERE wr.message LIKE '%Student Cashback%'
						  AND u.fcm_token IS NOT NULL AND u.fcm_token != ''
					");
				} elseif($customer_filter == 'corporate') {
					$users_q = $mysqli->query("
						SELECT DISTINCT u.fcm_token
						FROM tbl_user u
						INNER JOIN wallet_report wr ON wr.uid = u.id
						WHERE wr.message LIKE '%Corporate Cashback%'
						  AND u.fcm_token IS NOT NULL AND u.fcm_token != ''
					");
				} elseif($customer_filter == 'area' && !empty($city)) {
					$users_q = $mysqli->query("
						SELECT DISTINCT u.fcm_token
						FROM tbl_user u
						INNER JOIN tbl_address a ON a.uid = u.id
						WHERE a.address LIKE '%$city%'
						  AND u.fcm_token IS NOT NULL AND u.fcm_token != ''
					");
				} else {
					// All Customers
					$users_q = $mysqli->query("
						SELECT fcm_token FROM tbl_user
						WHERE fcm_token IS NOT NULL AND fcm_token != ''
					");
				}

				// --- FCM Send ---
				$projectId   = 'foodzippy-java-2025';
				$fcm_api_url = "https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send";

				try {
					$accessToken = getAccessToken();
					if(empty($accessToken)) throw new Exception('Empty access token returned');
				} catch(Exception $e) {
					$accessToken = null;
					$fcm_error   = 'Firebase auth error: ' . $e->getMessage();
				}

				if($accessToken) {
					if($users_q && $users_q->num_rows > 0) {
						while($u = $users_q->fetch_assoc()) {
							$token = trim($u['fcm_token']);
							if(empty($token)) { $skip_count++; continue; }

							$notification_block = [
								"title" => $ntitle,
								"body"  => $nmessage
							];
							if(!empty($nurl)) {
								$notification_block['image'] = $nurl;
							}

							$payload = json_encode([
								"message" => [
									"token"        => $token,
									"notification" => $notification_block,
									"android" => [
										"priority" => "HIGH"
									],
									"apns" => [
										"headers" => ["apns-priority" => "10"]
									]
								]
							]);

							$ch = curl_init();
							curl_setopt($ch, CURLOPT_URL, $fcm_api_url);
							curl_setopt($ch, CURLOPT_POST, true);
							curl_setopt($ch, CURLOPT_HTTPHEADER, [
								"Authorization: Bearer " . $accessToken,
								"Content-Type: application/json"
							]);
							curl_setopt($ch, CURLOPT_RETURNTRANSFER, true);
							curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, false);
							curl_setopt($ch, CURLOPT_POSTFIELDS, $payload);
							$resp = curl_exec($ch);
							curl_close($ch);

							$resp_data = json_decode($resp, true);
							if(isset($resp_data['name'])) {
								$sent_count++;
							} else {
								$fail_count++;
								if(empty($fcm_error) && isset($resp_data['error']['message'])) {
									$fcm_error = $resp_data['error']['message'];
								}
							}
						}
					} else {
						$fcm_error = 'No customers with FCM token found for the selected filter.';
					}
				}

			} else {
				// --- OneSignal: Restaurant / Delivery Boy ---
				if($type == 'Restaurant') {
					$key  = $set['s_key'];
					$hash = $set['s_hash'];
				} else {
					$key  = $set['r_key'];
					$hash = $set['r_hash'];
				}

				$fields = [
					'app_id'            => $key,
					'included_segments' => ["Active Users"],
					'contents'          => ["en" => $nmessage],
					'headings'          => ["en" => $ntitle]
				];
				if(!empty($nurl)) {
					$fields['big_picture'] = $nurl;
				}

				$ch = curl_init();
				curl_setopt($ch, CURLOPT_URL, "https://onesignal.com/api/v1/notifications");
				curl_setopt($ch, CURLOPT_HTTPHEADER, [
					'Content-Type: application/json; charset=utf-8',
					'Authorization: Basic ' . $hash
				]);
				curl_setopt($ch, CURLOPT_RETURNTRANSFER, TRUE);
				curl_setopt($ch, CURLOPT_HEADER, FALSE);
				curl_setopt($ch, CURLOPT_POST, TRUE);
				curl_setopt($ch, CURLOPT_POSTFIELDS, json_encode($fields));
				curl_setopt($ch, CURLOPT_SSL_VERIFYPEER, FALSE);
				curl_exec($ch);
				curl_close($ch);
				$sent_count = 1;
			}

			$success = ($sent_count > 0);
			$toast_msg = $success
				? "Push Notification Sent Successfully! (Sent: {$sent_count})"
				: ("Failed to send. " . ($fcm_error ?: "No recipients found"));
			$toast_type = $success ? "success" : "error";
?>
 <script type="text/javascript">
  $(document).ready(function() {
    toastr.<?php echo $toast_type; ?>("<?php echo addslashes($toast_msg); ?>", "Notification", {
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
				 setTimeout(function(){
	 window.location.href="push_notification.php";
	 },3000);
  });
  </script>
<?php
		}
		?>

</body>

</html>
