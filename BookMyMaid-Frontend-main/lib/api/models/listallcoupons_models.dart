// To parse this JSON data, do
//
//     final listAvailableCoupons = listAvailableCouponsFromJson(jsonString);

import 'dart:convert';

ListAvailableCoupons listAvailableCouponsFromJson(String str) => ListAvailableCoupons.fromJson(json.decode(str));

String listAvailableCouponsToJson(ListAvailableCoupons data) => json.encode(data.toJson());

class ListAvailableCoupons {
    String? status;
    List<Coupon>? coupons;

    ListAvailableCoupons({
        this.status,
        this.coupons,
    });

    factory ListAvailableCoupons.fromJson(Map<String, dynamic> json) => ListAvailableCoupons(
        status: json["status"],
        coupons: json["coupons"] == null ? [] : List<Coupon>.from(json["coupons"]!.map((x) => Coupon.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "status": status,
        "coupons": coupons == null ? [] : List<dynamic>.from(coupons!.map((x) => x.toJson())),
    };
}

class Coupon {
    int? id;
    String? code;
    String? title;
    String? subtitle;
    String? discountType;
    int? discountValue;
    int? maxDiscount;
    List<String>? terms;
    bool? isActive;
    DateTime? expiresAt;

    Coupon({
        this.id,
        this.code,
        this.title,
        this.subtitle,
        this.discountType,
        this.discountValue,
        this.maxDiscount,
        this.terms,
        this.isActive,
        this.expiresAt,
    });

    factory Coupon.fromJson(Map<String, dynamic> json) => Coupon(
        id: json["id"],
        code: json["code"],
        title: json["title"],
        subtitle: json["subtitle"],
        discountType: json["discount_type"],
        discountValue: json["discount_value"],
        maxDiscount: json["max_discount"],
        terms: json["terms"] == null ? [] : List<String>.from(json["terms"]!.map((x) => x)),
        isActive: json["is_active"],
        expiresAt: json["expires_at"] == null ? null : DateTime.parse(json["expires_at"]),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "code": code,
        "title": title,
        "subtitle": subtitle,
        "discount_type": discountType,
        "discount_value": discountValue,
        "max_discount": maxDiscount,
        "terms": terms == null ? [] : List<dynamic>.from(terms!.map((x) => x)),
        "is_active": isActive,
        "expires_at": "${expiresAt!.year.toString().padLeft(4, '0')}-${expiresAt!.month.toString().padLeft(2, '0')}-${expiresAt!.day.toString().padLeft(2, '0')}",
    };
}
