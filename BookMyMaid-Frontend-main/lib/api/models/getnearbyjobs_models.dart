// To parse this JSON data, do
//
//     final welcome = welcomeFromJson(jsonString);

import 'dart:convert';

Welcome welcomeFromJson(String str) => Welcome.fromJson(json.decode(str));

String welcomeToJson(Welcome data) => json.encode(data.toJson());

// Backward-compatible aliases for existing API/service layer references.
typedef GetNearbyJobs = Welcome;

GetNearbyJobs getNearbyJobsFromJson(String str) => welcomeFromJson(str);

String getNearbyJobsToJson(GetNearbyJobs data) => welcomeToJson(data);

class Welcome {
    bool? success;
    int? count;
    List<Datum>? data;

    Welcome({
        this.success,
        this.count,
        this.data,
    });

    factory Welcome.fromJson(Map<String, dynamic> json) => Welcome(
        success: json["success"],
        count: json["count"],
        data: json["data"] == null ? [] : List<Datum>.from(json["data"]!.map((x) => Datum.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "count": count,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
    };
}

class Datum {
    int? bookingId;
    String? bookingType;
    String? status;
    String? customerName;
    dynamic customerPhoto;
    String? address;
    DateTime? scheduledDate;
    DateTime? startDate;
    DateTime? endDate;
    List<String>? selectedDays;
    String? timeSlot;
    List<Service>? services;
    double? total;
    dynamic distanceKm;
    dynamic etaMinutes;
    DateTime? createdAt;

    Datum({
        this.bookingId,
        this.bookingType,
        this.status,
        this.customerName,
        this.customerPhoto,
        this.address,
        this.scheduledDate,
        this.startDate,
        this.endDate,
        this.selectedDays,
        this.timeSlot,
        this.services,
        this.total,
        this.distanceKm,
        this.etaMinutes,
        this.createdAt,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        bookingId: json["booking_id"],
        bookingType: json["booking_type"],
        status: json["status"],
        customerName: json["customer_name"],
        customerPhoto: json["customer_photo"],
        address: json["address"],
        scheduledDate: _tryParseDate(json["scheduled_date"]),
        startDate: _tryParseDate(json["start_date"]),
        endDate: _tryParseDate(json["end_date"]),
        selectedDays: _parseSelectedDays(json["selected_days"]),
        timeSlot: json["time_slot"],
        services: json["services"] == null ? [] : List<Service>.from(json["services"]!.map((x) => Service.fromJson(x))),
        total: (json["total"] is num) ? (json["total"] as num).toDouble() : double.tryParse((json["total"] ?? '').toString()),
        distanceKm: json["distance_km"],
        etaMinutes: json["eta_minutes"],
        createdAt: _tryParseDate(json["created_at"]),
    );

    Map<String, dynamic> toJson() => {
        "booking_id": bookingId,
        "booking_type": bookingType,
        "status": status,
        "customer_name": customerName,
        "customer_photo": customerPhoto,
        "address": address,
        "scheduled_date": scheduledDate?.toIso8601String(),
        "start_date": startDate?.toIso8601String(),
        "end_date": endDate?.toIso8601String(),
        "selected_days": selectedDays == null ? [] : List<dynamic>.from(selectedDays!.map((x) => x)),
        "time_slot": timeSlot,
        "services": services == null ? [] : List<dynamic>.from(services!.map((x) => x.toJson())),
        "total": total,
        "distance_km": distanceKm,
        "eta_minutes": etaMinutes,
        "created_at": createdAt?.toIso8601String(),
    };
}

DateTime? _tryParseDate(dynamic raw) {
    if (raw == null) return null;
    return DateTime.tryParse(raw.toString());
}

List<String> _parseSelectedDays(dynamic raw) {
    if (raw is List) {
        return raw.map((e) => e.toString()).toList();
    }
    return <String>[];
}

class Service {
    String? name;
    int? quantity;

    Service({
        this.name,
        this.quantity,
    });

    factory Service.fromJson(Map<String, dynamic> json) => Service(
        name: json["name"],
        quantity: json["quantity"],
    );

    Map<String, dynamic> toJson() => {
        "name": name,
        "quantity": quantity,
    };
}
