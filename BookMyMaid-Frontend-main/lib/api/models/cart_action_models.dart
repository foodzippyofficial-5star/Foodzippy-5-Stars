import 'dart:convert';

// ─── Update Cart Item Response ──────────────────────────────────────────────

CartActionResponse cartActionResponseFromJson(String str) =>
    CartActionResponse.fromJson(json.decode(str));

class CartActionResponse {
  bool? success;
  String? message;
  CartActionData? data;

  CartActionResponse({this.success, this.message, this.data});

  factory CartActionResponse.fromJson(Map<String, dynamic> json) =>
      CartActionResponse(
        success: json["success"],
        message: json["message"],
        data: json["data"] == null
            ? null
            : CartActionData.fromJson(json["data"]),
      );
}

class CartActionData {
  int? id;
  int? serviceId;
  String? serviceName;
  int? quantity;
  String? duration;
  double? unitPrice;
  double? totalPrice;

  CartActionData({
    this.id,
    this.serviceId,
    this.serviceName,
    this.quantity,
    this.duration,
    this.unitPrice,
    this.totalPrice,
  });

  factory CartActionData.fromJson(Map<String, dynamic> json) =>
      CartActionData(
        id: json["id"],
        serviceId: json["service_id"],
        serviceName: json["service_name"],
        quantity: json["quantity"],
        duration: json["duration"],
        unitPrice: json["unit_price"]?.toDouble(),
        totalPrice: json["total_price"]?.toDouble(),
      );
}

// ─── Clear Cart Response ────────────────────────────────────────────────────

ClearCartResponse clearCartResponseFromJson(String str) =>
    ClearCartResponse.fromJson(json.decode(str));

class ClearCartResponse {
  bool? success;
  String? message;

  ClearCartResponse({this.success, this.message});

  factory ClearCartResponse.fromJson(Map<String, dynamic> json) =>
      ClearCartResponse(
        success: json["success"],
        message: json["message"],
      );
}
