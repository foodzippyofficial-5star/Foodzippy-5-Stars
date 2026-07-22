// To parse this JSON data, do
//
//     final getMyJobs = getMyJobsFromJson(jsonString);

import 'dart:convert';

GetMyJobs getMyJobsFromJson(String str) => GetMyJobs.fromJson(json.decode(str));

String getMyJobsToJson(GetMyJobs data) => json.encode(data.toJson());

class GetMyJobs {
    bool? success;
    String? tab;
    int? count;
    List<Datum>? data;

    GetMyJobs({
        this.success,
        this.tab,
        this.count,
        this.data,
    });

    factory GetMyJobs.fromJson(Map<String, dynamic> json) {
        final rawList = json["data"];
        return GetMyJobs(
            success: json["success"] == true,
            tab: (json["tab"] ?? json["status"])?.toString(),
            count: _toInt(json["count"]),
            data: rawList is List
                ? rawList
                    .whereType<Map<String, dynamic>>()
                    .map(Datum.fromJson)
                    .toList()
                : <Datum>[],
        );
    }

    Map<String, dynamic> toJson() => {
        "success": success,
        "tab": tab,
        "count": count,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
    };
}

class Datum {
    int? bookingId;
    String? bookingType;
    String? status;
    String? statusBadge;
    String? customerName;
    String? customerPhone;
    dynamic customerPhoto;
    String? location;
    String? address;
    String? serviceLabel;
    List<String>? serviceTags;
    List<Map<String, dynamic>>? services;
    double? total;
    String? duration;
    dynamic scheduledDate;
    dynamic timeSlot;

    Datum({
        this.bookingId,
        this.bookingType,
        this.status,
        this.statusBadge,
        this.customerName,
        this.customerPhone,
        this.customerPhoto,
        this.location,
        this.address,
        this.serviceLabel,
        this.serviceTags,
        this.services,
        this.total,
        this.duration,
        this.scheduledDate,
        this.timeSlot,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        bookingId: _toInt(json["booking_id"] ?? json["id"]),
        bookingType: json["booking_type"]?.toString(),
        status: json["status"]?.toString(),
        statusBadge: json["status_badge"]?.toString(),
        customerName: json["customer_name"]?.toString(),
        customerPhone: json["customer_phone"]?.toString(),
        customerPhoto: json["customer_photo"],
        location: json["location"]?.toString(),
        address: (json["address"] ?? json["full_address"] ?? json["location"])?.toString(),
        serviceLabel: (json["service_label"] ?? json["service"])?.toString(),
        serviceTags: json["service_tags"] is List
            ? (json["service_tags"] as List)
                .map((x) => x.toString())
                .toList()
            : <String>[],
        services: json["services"] is List
            ? (json["services"] as List)
                .whereType<Map<String, dynamic>>()
                .toList()
            : <Map<String, dynamic>>[],
        total: _toDouble(
            json["total"] ??
            json["amount"] ??
            json["total_amount"] ??
            json["grand_total"]),
        duration: (json["duration"] ?? json["time_slot"])?.toString(),
        scheduledDate: json["scheduled_date"] ?? json["start_date"] ?? json["date"],
        timeSlot: json["time_slot"] ?? json["scheduled_time"] ?? json["slot"],
    );

    Map<String, dynamic> toJson() => {
        "booking_id": bookingId,
        "booking_type": bookingType,
        "status": status,
        "status_badge": statusBadge,
        "customer_name": customerName,
        "customer_phone": customerPhone,
        "customer_photo": customerPhoto,
        "location": location,
        "address": address,
        "service_label": serviceLabel,
        "service_tags": serviceTags == null ? [] : List<dynamic>.from(serviceTags!.map((x) => x)),
        "services": services == null ? [] : List<dynamic>.from(services!.map((x) => x)),
        "total": total,
        "duration": duration,
        "scheduled_date": scheduledDate,
        "time_slot": timeSlot,
    };
}

int? _toInt(dynamic value) {
    if (value is int) return value;
    if (value is num) return value.toInt();
    if (value is String) return int.tryParse(value.trim());
    return null;
}

double? _toDouble(dynamic value) {
    if (value is double) return value;
    if (value is num) return value.toDouble();
    if (value is String) return double.tryParse(value.trim());
    return null;
}
