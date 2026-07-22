// To parse this JSON data, do
//
//     final getJobRequests = getJobRequestsFromJson(jsonString);

import 'dart:convert';

GetJobRequests getJobRequestsFromJson(String str) => GetJobRequests.fromJson(json.decode(str));

String getJobRequestsToJson(GetJobRequests data) => json.encode(data.toJson());

class GetJobRequests {
    bool? success;
    List<Datum>? data;

    GetJobRequests({
        this.success,
        this.data,
    });

    factory GetJobRequests.fromJson(Map<String, dynamic> json) => GetJobRequests(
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
    String? customerName;
    String? service;
    String? location;
    String? scheduledDate;
    String? duration;
    int? amount;
    double? customerRating;
    double? distanceKm;

    Datum({
        this.id,
        this.customerName,
        this.service,
        this.location,
        this.scheduledDate,
        this.duration,
        this.amount,
        this.customerRating,
        this.distanceKm,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        id: json["id"],
        customerName: json["customer_name"],
        service: json["service"],
        location: json["location"],
        scheduledDate: json["scheduled_date"],
        duration: json["duration"],
        amount: json["amount"],
        customerRating: json["customer_rating"]?.toDouble(),
        distanceKm: json["distance_km"]?.toDouble(),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "customer_name": customerName,
        "service": service,
        "location": location,
        "scheduled_date": scheduledDate,
        "duration": duration,
        "amount": amount,
        "customer_rating": customerRating,
        "distance_km": distanceKm,
    };
}
