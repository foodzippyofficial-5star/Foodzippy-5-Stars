// To parse this JSON data, do
//
//     final getBookingDetails = getBookingDetailsFromJson(jsonString);

import 'dart:convert';

GetBookingDetails getBookingDetailsFromJson(String str) => GetBookingDetails.fromJson(json.decode(str));

String getBookingDetailsToJson(GetBookingDetails data) => json.encode(data.toJson());

class GetBookingDetails {
    bool? success;
    Data? data;

    GetBookingDetails({
        this.success,
        this.data,
    });

    factory GetBookingDetails.fromJson(Map<String, dynamic> json) => GetBookingDetails(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    int? bookingId;
    String? status;
    String? bookingType;
    double? total;
    Customer? customer;
    WorkLocation? workLocation;
    String? serviceType;
    List<Service>? services;
    DateTime? scheduledDate;
    DateTime? startDate;
    DateTime? endDate;
    List<String>? selectedDays;
    String? date;
    String? timeSlot;
    dynamic partnerAssignedAt;
    dynamic serviceStartedAt;
    dynamic serviceCompletedAt;
    dynamic startPin;

    Data({
        this.bookingId,
        this.status,
        this.bookingType,
        this.total,
        this.customer,
        this.workLocation,
        this.serviceType,
        this.services,
        this.scheduledDate,
        this.startDate,
        this.endDate,
        this.selectedDays,
        this.date,
        this.timeSlot,
        this.partnerAssignedAt,
        this.serviceStartedAt,
        this.serviceCompletedAt,
        this.startPin,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        bookingId: json["booking_id"],
        status: json["status"],
        bookingType: json["booking_type"],
        total: json["total"]?.toDouble(),
        customer: _parseCustomer(json),
        workLocation: json["work_location"] == null ? null : WorkLocation.fromJson(json["work_location"]),
        serviceType: json["service_type"],
        services: json["services"] == null ? [] : List<Service>.from(json["services"]!.map((x) => Service.fromJson(x))),
        scheduledDate: _parseDateValue(json["scheduled_date"] ?? json["date"]),
        startDate: _parseDateValue(json["start_date"] ?? json["startDate"]),
        endDate: _parseDateValue(json["end_date"] ?? json["endDate"]),
        selectedDays: json["selected_days"] == null ? [] : List<String>.from(json["selected_days"]!.map((x) => x)),
        date: _asString(json["date"] ?? json["scheduled_date"] ?? json["start_date"]),
        timeSlot: _asString(
            json["time_slot"] ??
            json["scheduled_time"] ??
            json["slot"] ??
            json["time"] ??
            json["preferred_time_slot"]),
        partnerAssignedAt: json["partner_assigned_at"],
        serviceStartedAt: json["service_started_at"],
        serviceCompletedAt: json["service_completed_at"],
        startPin: json["start_pin"],
    );

    Map<String, dynamic> toJson() => {
        "booking_id": bookingId,
        "status": status,
        "booking_type": bookingType,
        "total": total,
        "customer": customer?.toJson(),
        "work_location": workLocation?.toJson(),
        "service_type": serviceType,
        "services": services == null ? [] : List<dynamic>.from(services!.map((x) => x.toJson())),
        "scheduled_date": "${scheduledDate!.year.toString().padLeft(4, '0')}-${scheduledDate!.month.toString().padLeft(2, '0')}-${scheduledDate!.day.toString().padLeft(2, '0')}",
        "start_date": "${startDate!.year.toString().padLeft(4, '0')}-${startDate!.month.toString().padLeft(2, '0')}-${startDate!.day.toString().padLeft(2, '0')}",
        "end_date": "${endDate!.year.toString().padLeft(4, '0')}-${endDate!.month.toString().padLeft(2, '0')}-${endDate!.day.toString().padLeft(2, '0')}",
        "selected_days": selectedDays == null ? [] : List<dynamic>.from(selectedDays!.map((x) => x)),
        "date": date,
        "time_slot": timeSlot,
        "partner_assigned_at": partnerAssignedAt,
        "service_started_at": serviceStartedAt,
        "service_completed_at": serviceCompletedAt,
        "start_pin": startPin,
    };
}

Customer? _parseCustomer(Map<String, dynamic> json) {
    // Prefer nested customer object
    if (json["customer"] is Map<String, dynamic>) {
        final c = Customer.fromJson(json["customer"] as Map<String, dynamic>);
        // If nested object is missing the id, fill from flat field
        if (c.id == null && json["id"] != null) {
            c.id = json["id"] is int
                ? json["id"] as int
                : int.tryParse(json["id"].toString());
        }
        if (c.name == null && json["customer_name"] != null) {
            c.name = json["customer_name"]?.toString();
        }
        if (c.phone == null || c.phone!.trim().isEmpty) {
            c.phone = _asString(
                json["customer_phone"] ??
                json["phone_number"] ??
                json["mobile_number"] ??
                json["mobile"] ??
                json["contact_number"] ??
                json["customer_contact"] ??
                json["contact_phone"],
            );
        }
        return c;
    }
    // Fallback: flat fields customer_id / customer_name
    final flatId = json["id"];
    final flatName = json["customer_name"];
    final flatPhone = _asString(
        json["customer_phone"] ??
        json["phone_number"] ??
        json["mobile_number"] ??
        json["mobile"] ??
        json["contact_number"] ??
        json["customer_contact"] ??
        json["contact_phone"] ??
        json["phone"],
    );
    if (flatId != null || flatName != null) {
        return Customer(
            id: flatId is int ? flatId : int.tryParse(flatId?.toString() ?? ''),
            name: flatName?.toString(),
            phone: flatPhone,
        );
    }
    return null;
}

DateTime? _parseDateValue(dynamic value) {
    if (value == null) return null;
    if (value is DateTime) return value;
    final text = value.toString().trim();
    if (text.isEmpty) return null;
    return DateTime.tryParse(text);
}

String? _asString(dynamic value) {
    if (value == null) return null;
    final text = value.toString().trim();
    return text.isEmpty ? null : text;
}

class Customer {
    int? id;
    String? name;
    String? phone;
    dynamic photoUrl;

    Customer({
        this.id,
        this.name,
        this.phone,
        this.photoUrl,
    });

    factory Customer.fromJson(Map<String, dynamic> json) => Customer(
        id: json["id"] is int
            ? json["id"] as int
            : int.tryParse(json["id"]?.toString() ?? '') ??
              (json["customer_id"] is int
                  ? json["customer_id"] as int
                  : int.tryParse(json["customer_id"]?.toString() ?? '')),
        name: json["name"]?.toString() ?? json["customer_name"]?.toString(),
        phone: _asString(
            json["phone"] ??
            json["customer_phone"] ??
            json["phone_number"] ??
            json["mobile_number"] ??
            json["mobile"] ??
            json["contact_number"] ??
            json["customer_contact"] ??
            json["contact_phone"],
        ),
        photoUrl: json["photo_url"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "name": name,
        "phone": phone,
        "photo_url": photoUrl,
    };
}

class Service {
    String? name;
    int? quantity;
    dynamic price;

    Service({
        this.name,
        this.quantity,
        this.price,
    });

    factory Service.fromJson(Map<String, dynamic> json) => Service(
        name: json["name"],
        quantity: json["quantity"],
        price: json["price"],
    );

    Map<String, dynamic> toJson() => {
        "name": name,
        "quantity": quantity,
        "price": price,
    };
}

class WorkLocation {
    String? fullAddress;
    double? latitude;
    double? longitude;

    WorkLocation({
        this.fullAddress,
        this.latitude,
        this.longitude,
    });

    factory WorkLocation.fromJson(Map<String, dynamic> json) => WorkLocation(
        fullAddress: json["full_address"],
        latitude: json["latitude"]?.toDouble(),
        longitude: json["longitude"]?.toDouble(),
    );

    Map<String, dynamic> toJson() => {
        "full_address": fullAddress,
        "latitude": latitude,
        "longitude": longitude,
    };
}
