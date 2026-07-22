class ApiConstants {
  // Base URL for all API calls
  //192.168.1.48
  //pronto.truebasket.in
  static const String baseUrl = 'https://pronto.truebasket.in';

  /// Resolves a storage path returned by the API into a full public URL.
  ///
  /// • Relative paths like `/storage/services/img.jpg` → prefixed with [baseUrl].
  /// • Absolute URLs from the old domain (`api.prontobe.com`) are rewritten to
  ///   use the live [baseUrl] so images load correctly.
  static String resolveStorageUrl(String path) {
    var clean = path.replaceAll(r'\/', '/');
    // Rewrite stale domain references to the live server.
    if (clean.startsWith('http://api.prontobe.com')) {
      clean = clean.replaceFirst('http://api.prontobe.com', baseUrl);
    } else if (clean.startsWith('https://api.prontobe.com')) {
      clean = clean.replaceFirst('https://api.prontobe.com', baseUrl);
    } else if (clean.startsWith('http://184.168.98.37')) {
      clean = clean.replaceFirst('http://184.168.98.37', baseUrl);
    }
    if (clean.startsWith('http')) return clean;
    return '$baseUrl${clean.startsWith('/') ? '' : '/'}$clean';
  }

  // ─── Auth Endpoints ─────────────────────────────────────────────────────────
  /// POST /api/auth/login  →  Send OTP to phone
  static const String sendOtp = '$baseUrl/api/auth/login';

    /// POST /api/auth/send-otp  →  Send OTP with name + phone
    static const String sendOtpWithName = '$baseUrl/api/auth/send-otp';

    /// POST /api/auth/resend-otp  →  Resend OTP to phone
    static const String resendOtp = '$baseUrl/api/auth/resend-otp';

  /// POST /api/auth/login  →  Login user with phone + password
  static const String userLogin = '$baseUrl/api/auth/login';

  /// POST /auth/signup  →  Register a new user account
  static const String userSignup = '$baseUrl/auth/signup';

  /// POST /api/partner/auth/signup  →  Register a new partner account
  static const String partnerSignup = '$baseUrl/api/partner/auth/signup';

  /// POST /api/auth/forgot-password/send-otp  →  Send forgot-password OTP to email
  static const String forgotPasswordSendOtp =
      '$baseUrl/api/auth/forgot-password/send-otp';

  /// POST /api/auth/forgot-password/verify-otp  →  Verify forgot-password OTP
  static const String forgotPasswordVerifyOtp =
      '$baseUrl/api/auth/forgot-password/verify-otp';

  /// POST /api/auth/forgot-password/reset-password  →  Reset password using email + otp
  static const String forgotPasswordResetPassword =
      '$baseUrl/api/auth/forgot-password/reset-password';

  /// POST /api/partner/auth/forgot-password/send-otp  →  Send forgot-password OTP to partner email
  static const String partnerForgotPasswordSendOtp =
      '$baseUrl/api/partner/auth/forgot-password/send-otp';

  /// POST /api/partner/auth/forgot-password/verify-otp  →  Verify forgot-password OTP for partner
  static const String partnerForgotPasswordVerifyOtp =
      '$baseUrl/api/partner/auth/forgot-password/verify-otp';

  /// POST /api/partner/auth/forgot-password/reset-password  →  Reset partner password using email + otp
  static const String partnerForgotPasswordResetPassword =
      '$baseUrl/api/partner/auth/forgot-password/reset-password';

  /// POST /api/partner/auth/login  →  Send OTP to partner phone
  static const String partnerSendOtp = '$baseUrl/api/partner/auth/login';

    /// POST /partner/auth/send-otp  →  Send partner OTP with name + phone
    static const String partnerSendOtpWithName =
            '$baseUrl/api/partner/auth/send-otp';

    /// POST /partner/auth/resend-otp  →  Resend partner OTP to phone
    static const String partnerResendOtp = '$baseUrl/api/partner/auth/resend-otp';

  /// POST /api/auth/verify-otp  →  Verify OTP entered by user
  static const String verifyOtp = '$baseUrl/api/auth/verify-otp';

    /// POST /partner/auth/verify-otp  →  Verify OTP entered by partner
    static const String partnerVerifyOtp = '$baseUrl/api/partner/auth/verify-otp';

  /// GET /api/partner/profile  →  Fetch logged-in partner profile
  static const String partnerProfile = '$baseUrl/api/partner/profile';

  /// GET /api/partner/profile/overview  →  Fetch partner profile overview data
  static const String partnerProfileOverview =
      '$baseUrl/api/partner/profile/overview';

  /// PUT /api/partner/profile  →  Update logged-in partner profile
  static const String updatePartnerProfile = '$baseUrl/api/partner/profile';

  /// GET /api/partner/verification-status  →  Fetch logged-in partner verification status
  static const String partnerVerificationStatus =
      '$baseUrl/api/partner/verification-status';

  /// PUT /api/partner/professional-details/emergency-contact  →  Update partner emergency contact
  static const String partnerEmergencyContact =
      '$baseUrl/api/partner/professional-details/emergency-contact';

  /// GET /api/partner/help-support  →  Fetch partner help & support content
  static const String partnerHelpSupport = '$baseUrl/api/partner/help-support';

  /// GET /api/partner/dashboard  →  Fetch partner main dashboard
  static const String partnerDashboard = '$baseUrl/api/partner/dashboard';

  /// GET /api/partner/support/chat  →  Fetch support chat messages
  static const String partnerSupportChat = '$baseUrl/api/partner/support/chat';

    /// POST /api/chats/create-or-get  →  Create or fetch a chat (User)
    static const String createOrGetChat = '$baseUrl/api/chats/create-or-get';

    /// POST /api/partner/chats/create-or-get  →  Create or fetch a chat (Partner)
    static const String partnerCreateOrGetChat = '$baseUrl/api/partner/chats/create-or-get';

    /// GET /api/chats/{chatId}/messages  →  Get chat messages (User)
    static String chatMessages(int chatId) => '$baseUrl/api/chats/$chatId/messages';

    /// GET /api/partner/chats/{chatId}/messages  →  Get chat messages (Partner)
    static String partnerChatMessages(int chatId) =>
        '$baseUrl/api/partner/chats/$chatId/messages';

  /// GET /api/partner/earnings  →  Fetch partner earnings overview
  static const String partnerEarnings = '$baseUrl/api/partner/earnings';

  /// GET /api/partner/earnings/recent-payments  →  Fetch partner recent payout entries
  static const String partnerRecentPayments =
      '$baseUrl/api/partner/earnings/recent-payments';

  /// GET /api/partner/job-requests  →  Fetch partner job requests list
  static const String partnerJobRequests = '$baseUrl/api/partner/job-requests';

  /// GET /api/partner/upcoming-jobs  →  Fetch partner upcoming jobs list
  static const String partnerUpcomingJobs =
      '$baseUrl/api/partner/upcoming-jobs';

  /// GET /api/partner/bookings/nearby  →  Fetch nearby partner bookings
  static const String partnerNearbyBookings =
      '$baseUrl/api/partner/bookings/nearby';

  /// GET /partner/bookings/my-jobs  →  Fetch partner jobs by tab
  static String partnerMyJobs({required String tab}) =>
      '$baseUrl/api/partner/bookings/my-jobs?tab=$tab';

  /// GET /api/partner/bookings/{id}  →  Fetch partner booking details
  static String partnerBookingDetails(int bookingId) =>
      '$baseUrl/api/partner/bookings/$bookingId';

  /// POST /api/partner/bookings/{id}/accept  →  Accept partner booking
  static String partnerBookingAccept(int bookingId) =>
      '$baseUrl/api/partner/bookings/$bookingId/accept';

  /// POST /api/partner/bookings/{id}/reject  →  Reject partner booking
  static String partnerBookingReject(int bookingId) =>
      '$baseUrl/api/partner/bookings/$bookingId/reject';

  /// PUT /api/partner/location  →  Update partner live location + online status
  static const String partnerLocation = '$baseUrl/api/partner/location';

  /// PUT /api/partner/professional-details  →  Update logged-in partner professional details
  static const String partnerProfessionalDetails =
      '$baseUrl/api/partner/professional-details';

  /// POST /api/partner/professional-details/id-proof  →  Upload partner ID proof
  static const String partnerProfessionalIdProof =
      '$baseUrl/api/partner/professional-details/id-proof';

  /// POST /api/partner/profile/photo  →  Upload partner profile photo
  static const String partnerUploadProfilePhoto =
      '$baseUrl/api/partner/profile/photo';

  // ─── User Endpoints ─────────────────────────────────────────────────────────
  /// GET /api/user/profile  →  Fetch logged-in user profile
  static const String userProfile = '$baseUrl/api/user/profile';

  /// GET /api/user/members  →  Fetch user members list
  static const String userMembers = '$baseUrl/api/user/members';

  /// POST /api/user/members  →  Create a new user member
  static const String createUserMember = '$baseUrl/api/user/members';

  /// GET /api/user/members/{id}  →  Fetch single user member
  static String getSingleUserMember(int id) => '$userMembers/$id';

  /// GET /api/user/members/{id}/addresses  →  Fetch addresses for a user member
  static String getUserMemberAddresses(int id) => '$userMembers/$id/addresses';

  /// POST /api/user/members/{id}/addresses  →  Add address for a user member
  static String addUserMemberAddress(int id) => '$userMembers/$id/addresses';

  /// PUT /api/user/members/{id}/addresses/{addressId}  →  Update member address
  static String updateUserMemberAddress(int id, int addressId) =>
      '$userMembers/$id/addresses/$addressId';

  /// DELETE /api/user/members/{id}/addresses/{addressId}  →  Delete member address
  static String deleteUserMemberAddress(int id, int addressId) =>
      '$userMembers/$id/addresses/$addressId';

  /// PUT /api/user/members/{id}  →  Update an existing user member
  static String updateUserMember(int id) => '$userMembers/$id';

  /// DELETE /api/user/members/{id}  →  Delete an existing user member
  static String deleteUserMember(int id) => '$userMembers/$id';

  /// PUT /api/user/profile/photo  →  Upload profile photo
  static const String uploadProfilePhoto = '$baseUrl/api/user/profile/photo';

  /// POST /api/user/addresses  →  Save a new address
  static const String saveAddress = '$baseUrl/api/user/addresses';

  /// PUT /api/user/addresses/{id}  →  Update an existing address
  static String updateAddress(int id) => '$saveAddress/$id';

  /// DELETE /api/user/addresses/{id}  →  Delete an existing address
  static String deleteAddress(int id) => '$saveAddress/$id';

  /// GET /api/services  →  Fetch all services
  static const String getServices = '$baseUrl/api/services';

    /// GET /api/partner/services  →  Fetch partner-facing services
    static const String partnerServices = '$baseUrl/api/partner/services';

  /// GET /api/services/{id}  →  Fetch service details by ID
  static String getServiceById(int id) => '$getServices/$id';

  /// GET /api/services/{id}/durations  →  Fetch service duration-wise pricing
  static String getServiceDurations(int id) => '$getServices/$id/durations';

  /// POST /api/cart/add  →  Add service to cart
  static const String addToCart = '$baseUrl/api/cart/add';

  /// GET /api/cart  →  View cart items and summary
  static const String getCart = '$baseUrl/api/cart';

  /// PUT /api/cart/{id}  →  Update a cart item quantity/duration
  static String updateCartItem(int id) => '$baseUrl/api/cart/$id';

  /// DELETE /api/cart/{id}  →  Remove a single item from cart
  static String removeCartItem(int id) => '$baseUrl/api/cart/$id';

  /// POST /api/cart/clear  →  Clear entire cart
  static const String clearCart = '$baseUrl/api/cart/clear';

  /// POST /api/cart/apply-coupon  →  Apply coupon code to cart
  static const String applyCoupon = '$baseUrl/api/cart/apply-coupon';

  /// POST /api/cart/remove-coupon  →  Remove applied coupon from cart
  static const String removeCoupon = '$baseUrl/api/cart/remove-coupon';

  // ─── Coupon Endpoints ─────────────────────────────────────────────────────────
  /// GET /api/coupons  →  List all available coupons
  static const String listCoupons = '$baseUrl/api/coupons';

  /// POST /api/coupons/validate  →  Validate a coupon code
  static const String validateCoupon = '$baseUrl/api/coupons/validate';

  // ─── Booking Endpoints ────────────────────────────────────────────────────────
  /// POST /api/bookings  →  Create a new booking
  static const String createBooking = '$baseUrl/api/bookings';

  /// POST /api/bookings/instant  →  Create an instant booking
  static const String createInstantBooking = '$baseUrl/api/bookings/instant';

  /// POST /api/bookings/scheduled  →  Create a scheduled booking
  static const String createScheduledBooking =
      '$baseUrl/api/bookings/scheduled';

  /// POST /api/bookings/recurring  →  Create a recurring booking
  static const String createRecurringBooking =
      '$baseUrl/api/bookings/recurring';
  
  /// GET /api/bookings  →  List user bookings
  static const String listBookings = '$baseUrl/api/bookings';

  /// GET /api/bookings/{id}  →  Get booking details
  static String getBookingDetails(int id) => '$baseUrl/api/bookings/$id';

  /// POST /api/bookings/{id}/cancel  →  Cancel a booking
  static String cancelBooking(int id) => '$baseUrl/api/bookings/$id/cancel';

  /// POST /api/bookings/{id}/rate  →  Rate a completed booking
  static String rateBooking(int id) => '$baseUrl/api/bookings/$id/rate';

  /// GET /api/bookings/available-slots  →  Get available time slots for a date and service
  static String getAvailableTimeSlots({
    required String date,
    required int serviceId,
  }) =>
      '$baseUrl/api/bookings/available-slots?date=$date&service_id=$serviceId';

  /// GET /api/bookings/available-dates  →  Get available dates for a month and service
  static String getAvailableDates({
    required String month,
    required int serviceId,
  }) =>
      '$baseUrl/api/bookings/available-dates?month=$month&service_id=$serviceId';

  // ─── Auth (Additional) ────────────────────────────────────────────────────────
  /// POST /api/auth/set-name  →  Set name for new user after OTP verification
  static const String setName = '$baseUrl/api/auth/set-name';

  /// POST /api/partner/auth/set-name  →  Set name for new partner after OTP verification
  static const String partnerSetName = '$baseUrl/api/partner/auth/set-name';

  /// POST /api/auth/logout  →  Logout (invalidate token)
  static const String logout = '$baseUrl/api/auth/logout';

  /// POST /api/partner/auth/logout  →  Logout partner (invalidate token)
  static const String partnerLogout = '$baseUrl/api/partner/auth/logout';

  // ─── Profile Completion ───────────────────────────────────────────────────────
  /// GET /api/user/profile/completion-status  →  Check if profile is complete
  static const String profileCompletionStatus =
      '$baseUrl/api/user/profile/completion-status';

  /// GET /api/user/addresses/{id}  →  Get single address
  static String getSingleAddress(int id) => '$saveAddress/$id';

  // ─── Booking Flow ─────────────────────────────────────────────────────────────
  /// POST /api/bookings/{id}/find-partner  →  Start partner search
  static String findPartner(int id) => '$baseUrl/api/bookings/$id/find-partner';

  /// GET /api/bookings/{id}/status  →  Poll booking status
  static String bookingStatus(int id) => '$baseUrl/api/bookings/$id/status';

  /// GET /api/bookings/{id}/track  →  Track partner location
  static String trackPartner(int id) => '$baseUrl/api/bookings/$id/track';

  /// POST /api/bookings/{id}/cancel  →  Cancel booking with reason
  static String cancelBookingWithReason(int id) =>
      '$baseUrl/api/bookings/$id/cancel';

  /// POST /api/bookings/{id}/tip  →  Add tip to booking
  static String addTip(int id) => '$baseUrl/api/bookings/$id/tip';

  /// GET /api/bookings/{id}/rate-info  →  Get rate info for booking
  static String rateInfo(int id) => '$baseUrl/api/bookings/$id/rate-info';

  /// GET /api/bookings/{id}/book-again  →  Re-book a past booking
  static String bookAgain(int id) => '$baseUrl/api/bookings/$id/book-again';

  /// PUT /api/bookings/recurring/{id}  →  Update recurring booking
  static String updateRecurringBooking(int id) =>
      '$baseUrl/api/bookings/recurring/$id';

  // ─── Payments ─────────────────────────────────────────────────────────────────
  /// POST /api/bookings/{id}/payment/create-order  →  Create Razorpay order
  static String createPaymentOrder(int id) =>
      '$baseUrl/api/bookings/$id/payment/create-order';

  /// POST /api/bookings/{id}/payment/verify  →  Verify Razorpay payment
  static String verifyPayment(int id) =>
      '$baseUrl/api/bookings/$id/payment/verify';

  /// POST /api/bookings/{id}/payment/cash  →  Record cash payment
  static String cashPayment(int id) => '$baseUrl/api/bookings/$id/payment/cash';

  // ─── Partner Booking Flow ─────────────────────────────────────────────────────
  /// POST /partner/bookings/{id}/verify-pin  →  Verify start PIN
  static String partnerVerifyPin(int id) =>
      '$baseUrl/api/partner/bookings/$id/verify-pin';

  /// POST /partner/bookings/{id}/complete  →  Mark service complete
  static String partnerCompleteService(int id) =>
      '$baseUrl/api/partner/bookings/$id/complete';

  /// GET /partner/bookings/{id}/invoice  →  Download invoice
  static String partnerInvoice(int id) =>
      '$baseUrl/api/partner/bookings/$id/invoice';

  /// POST /partner/professional-details/other-proof  →  Upload other proof document
  static const String partnerOtherProof =
      '$baseUrl/api/partner/professional-details/other-proof';

  /// POST /partner/submit-profile  →  Submit partner profile for review
  static const String partnerSubmitProfile =
      '$baseUrl/api/partner/submit-profile';

  /// POST /partner/auth/resend-otp  →  Resend partner OTP
 // static const String partnerResendOtp = '$baseUrl/api/partner/auth/resend-otp';

  /// GET /partner/earnings-today  →  Get today's earnings
  static const String partnerEarningsToday =
      '$baseUrl/api/partner/earnings-today';

  // ─── Location ─────────────────────────────────────────────────────────────────
  /// GET /api/location/search  →  Search locations
  static String locationSearch(String query) =>
      '$baseUrl/api/location/search?q=${Uri.encodeComponent(query)}';

  /// GET /api/location/by-coordinates  →  Reverse geocode
  static String locationByCoordinates(double lat, double lng) =>
      '$baseUrl/api/location/by-coordinates?latitude=$lat&longitude=$lng';

  /// POST /api/location/check-service-area  →  Check if location is serviceable
  static const String checkServiceArea =
      '$baseUrl/api/location/check-service-area';

  /// GET /api/location/service-areas  →  List all service areas
  static const String serviceAreas = '$baseUrl/api/location/service-areas';

  // ─── Google Places ───────────────────────────────────────────────────────────
  static const String googlePlacesApiKey =
      'AIzaSyAuEcDmVwMdCinL7kLMAUTTIK_bqjp46Sc';

  static String placesAutocomplete(String input) =>
      'https://maps.googleapis.com/maps/api/place/autocomplete/json'
      '?input=${Uri.encodeComponent(input)}'
      '&key=$googlePlacesApiKey'
      '&components=country:in'
      '&language=en';
}
