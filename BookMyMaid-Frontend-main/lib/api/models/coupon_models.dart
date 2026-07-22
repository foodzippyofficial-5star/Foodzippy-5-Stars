import 'dart:convert';

// ─── List Coupons Response ──────────────────────────────────────────────────

ListCouponsResponse listCouponsResponseFromJson(String str) =>
    ListCouponsResponse.fromJson(json.decode(str));

class ListCouponsResponse {
  bool? success;
  List<CouponData>? data;

  ListCouponsResponse({this.success, this.data});

  factory ListCouponsResponse.fromJson(Map<String, dynamic> json) =>
      ListCouponsResponse(
        success: json["success"],
        data: json["data"] == null
            ? []
            : List<CouponData>.from(
                json["data"]!.map((x) => CouponData.fromJson(x))),
      );
}

// ─── Validate Coupon Response ───────────────────────────────────────────────

ValidateCouponResponse validateCouponResponseFromJson(String str) =>
    ValidateCouponResponse.fromJson(json.decode(str));

class ValidateCouponResponse {
  bool? success;
  String? message;
  CouponData? data;

  ValidateCouponResponse({this.success, this.message, this.data});

  factory ValidateCouponResponse.fromJson(Map<String, dynamic> json) =>
      ValidateCouponResponse(
        success: json["success"],
        message: json["message"],
        data: json["data"] == null ? null : CouponData.fromJson(json["data"]),
      );
}

// ─── Apply/Remove Coupon Response ───────────────────────────────────────────

ApplyCouponResponse applyCouponResponseFromJson(String str) =>
    ApplyCouponResponse.fromJson(json.decode(str));

class ApplyCouponResponse {
  bool? success;
  String? message;
  ApplyCouponData? data;

  ApplyCouponResponse({this.success, this.message, this.data});

  factory ApplyCouponResponse.fromJson(Map<String, dynamic> json) =>
      ApplyCouponResponse(
        success: json["success"],
        message: json["message"],
        data: json["data"] == null
            ? null
            : ApplyCouponData.fromJson(json["data"]),
      );
}

class ApplyCouponData {
  double? discount;
  double? subtotal;
  double? gst;
  double? total;

  ApplyCouponData({this.discount, this.subtotal, this.gst, this.total});

  factory ApplyCouponData.fromJson(Map<String, dynamic> json) =>
      ApplyCouponData(
        discount: json["discount"]?.toDouble(),
        subtotal: json["subtotal"]?.toDouble(),
        gst: json["gst"]?.toDouble(),
        total: json["total"]?.toDouble(),
      );
}

// ─── Shared Coupon Data ─────────────────────────────────────────────────────

class CouponData {
  int? id;
  String? code;
  String? description;
  String? discountType;
  double? discountValue;
  double? minOrderAmount;
  double? maxDiscount;
  DateTime? expiresAt;
  bool? isActive;

  CouponData({
    this.id,
    this.code,
    this.description,
    this.discountType,
    this.discountValue,
    this.minOrderAmount,
    this.maxDiscount,
    this.expiresAt,
    this.isActive,
  });

  factory CouponData.fromJson(Map<String, dynamic> json) => CouponData(
        id: json["id"],
        code: json["code"],
        description: json["description"],
        discountType: json["discount_type"],
        discountValue: json["discount_value"]?.toDouble(),
        minOrderAmount: json["min_order_amount"]?.toDouble(),
        maxDiscount: json["max_discount"]?.toDouble(),
        expiresAt: json["expires_at"] == null
            ? null
            : DateTime.parse(json["expires_at"]),
        isActive: json["is_active"],
      );
}
