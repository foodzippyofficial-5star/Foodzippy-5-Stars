// To parse this JSON data, do
//
//     final getRecentPayments = getRecentPaymentsFromJson(jsonString);

import 'dart:convert';

GetRecentPayments getRecentPaymentsFromJson(String str) => GetRecentPayments.fromJson(json.decode(str));

String getRecentPaymentsToJson(GetRecentPayments data) => json.encode(data.toJson());

class GetRecentPayments {
    bool? success;
    List<Datum>? data;

    GetRecentPayments({
        this.success,
        this.data,
    });

    factory GetRecentPayments.fromJson(Map<String, dynamic> json) => GetRecentPayments(
        success: json["success"],
        data: json["data"] == null ? [] : List<Datum>.from(json["data"]!.map((x) => Datum.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
    };
}

class Datum {
    int? id;
    int? amount;
    DateTime? date;
    String? status;
    String? paymentMethod;

    Datum({
        this.id,
        this.amount,
        this.date,
        this.status,
        this.paymentMethod,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        id: json["id"],
        amount: json["amount"],
        date: json["date"] == null ? null : DateTime.parse(json["date"]),
        status: json["status"],
        paymentMethod: json["payment_method"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "amount": amount,
        "date": date?.toIso8601String(),
        "status": status,
        "payment_method": paymentMethod,
    };
}
