import 'dart:convert';

BookingModel bookingModelFromJson(String str) =>
    BookingModel.fromJson(json.decode(str) as Map<String, dynamic>);

String bookingModelToJson(BookingModel data) => json.encode(data.toJson());

CreateBookingResponse createBookingResponseFromJson(String str) =>
    CreateBookingResponse.fromJson(json.decode(str) as Map<String, dynamic>);

String createBookingResponseToJson(CreateBookingResponse data) =>
    json.encode(data.toJson());

BookingDetailResponse bookingDetailResponseFromJson(String str) =>
    BookingDetailResponse.fromJson(json.decode(str) as Map<String, dynamic>);

String bookingDetailResponseToJson(BookingDetailResponse data) =>
    json.encode(data.toJson());

CancelBookingResponse cancelBookingResponseFromJson(String str) =>
    CancelBookingResponse.fromJson(json.decode(str) as Map<String, dynamic>);

String cancelBookingResponseToJson(CancelBookingResponse data) =>
    json.encode(data.toJson());

RateBookingResponse rateBookingResponseFromJson(String str) =>
    RateBookingResponse.fromJson(json.decode(str) as Map<String, dynamic>);

String rateBookingResponseToJson(RateBookingResponse data) =>
    json.encode(data.toJson());

class BookingModel {
  bool? success;
  int? count;
  List<Datum>? data;

  BookingModel({this.success, this.count, this.data});

  factory BookingModel.fromJson(Map<String, dynamic> json) {
    final rawData = json['data'];
    return BookingModel(
      success: json['success'] as bool?,
      count: _asInt(json['count']),
      data: rawData is List
          ? rawData
                .whereType<Map<String, dynamic>>()
                .map(Datum.fromJson)
                .toList()
          : <Datum>[],
    );
  }

  Map<String, dynamic> toJson() => {
    'success': success,
    'count': count,
    'data': (data ?? <Datum>[]).map((x) => x.toJson()).toList(),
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
  int? distanceKm;
  int? etaMinutes;
  DateTime? createdAt;
  // New API fields: pre-formatted date/time strings
  String? bookingDate;
  String? bookingTime;
  String? serviceTime;
  String? serviceLabel;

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
    this.bookingDate,
    this.bookingTime,
    this.serviceTime,
    this.serviceLabel,
  });

  factory Datum.fromJson(Map<String, dynamic> json) => Datum(
    // API can return user-facing partner details either in top-level fields
    // (partner_name/partner_photo) or nested under `partner`.
    bookingId: _asInt(json['booking_id'] ?? json['id']),
    bookingType: _asString(json['booking_type']),
    status: _asString(json['status']),
    customerName: _asString(
      json['customer_name'] ??
          json['partner_name'] ??
          _asMap(json['partner'])?['name'] ??
          _asMap(json['partner'])?['partner_name'],
    ),
    customerPhoto:
        json['customer_photo'] ??
        json['partner_photo'] ??
        _asMap(json['partner'])?['photo_url'] ??
        _asMap(json['partner'])?['profile_photo'] ??
        _asMap(json['partner'])?['avatar'],
    address: _asString(json['address'] ?? json['location']),
    scheduledDate: _asDate(json['scheduled_date']),
    startDate: _asDate(json['start_date']),
    endDate: _asDate(json['end_date']),
    selectedDays: _asStringList(json['selected_days']),
    timeSlot: _asString(json['time_slot'] ?? json['scheduled_time']),
    services: (json['services'] is List)
        ? (json['services'] as List)
              .whereType<Map<String, dynamic>>()
              .map(Service.fromJson)
              .toList()
        : <Service>[],
    total: _asDouble(json['total']),
    distanceKm: _asInt(json['distance_km']),
    etaMinutes: _asInt(json['eta_minutes']),
    createdAt: _asDate(json['created_at']),
    bookingDate: _asString(json['booking_date'] ?? json['display_date']),
    bookingTime: _asString(json['booking_time']),
    serviceTime: _asString(json['service_time']),
    serviceLabel: _asString(json['service_label']),
  );

  Map<String, dynamic> toJson() => {
    'booking_id': bookingId,
    'booking_type': bookingType,
    'status': status,
    'customer_name': customerName,
    'customer_photo': customerPhoto,
    'address': address,
    'scheduled_date': scheduledDate?.toIso8601String(),
    'start_date': startDate?.toIso8601String(),
    'end_date': endDate?.toIso8601String(),
    'selected_days': selectedDays ?? <String>[],
    'time_slot': timeSlot,
    'services': (services ?? <Service>[]).map((x) => x.toJson()).toList(),
    'total': total,
    'distance_km': distanceKm,
    'eta_minutes': etaMinutes,
    'created_at': createdAt?.toIso8601String(),
    'booking_date': bookingDate,
    'booking_time': bookingTime,
    'service_time': serviceTime,
    'service_label': serviceLabel,
  };
}

class Service {
  String? name;
  int? quantity;

  Service({this.name, this.quantity});

  factory Service.fromJson(Map<String, dynamic> json) => Service(
    name: _asString(json['name']),
    quantity: _asInt(json['quantity']),
  );

  Map<String, dynamic> toJson() => {
    'name': name,
    'quantity': quantity,
  };
}

class CreateBookingResponse {
  bool? success;
  String? message;
  Map<String, dynamic>? data;

  CreateBookingResponse({this.success, this.message, this.data});

  factory CreateBookingResponse.fromJson(Map<String, dynamic> json) =>
      CreateBookingResponse(
        success: json['success'] as bool?,
        message: _asString(json['message']),
        data: json['data'] is Map<String, dynamic>
            ? json['data'] as Map<String, dynamic>
            : null,
      );

  Map<String, dynamic> toJson() => {
    'success': success,
    'message': message,
    'data': data,
  };
}

class BookingDetailResponse {
  bool? success;
  String? message;
  Map<String, dynamic>? data;

  BookingDetailResponse({this.success, this.message, this.data});

  factory BookingDetailResponse.fromJson(Map<String, dynamic> json) =>
      BookingDetailResponse(
        success: json['success'] as bool?,
        message: _asString(json['message']),
        data: json['data'] is Map<String, dynamic>
            ? json['data'] as Map<String, dynamic>
            : null,
      );

  Map<String, dynamic> toJson() => {
    'success': success,
    'message': message,
    'data': data,
  };
}

class CancelBookingResponse {
  bool? success;
  String? message;

  CancelBookingResponse({this.success, this.message});

  factory CancelBookingResponse.fromJson(Map<String, dynamic> json) =>
      CancelBookingResponse(
        success: json['success'] as bool?,
        message: _asString(json['message']),
      );

  Map<String, dynamic> toJson() => {
    'success': success,
    'message': message,
  };
}

class RateBookingResponse {
  bool? success;
  String? message;

  RateBookingResponse({this.success, this.message});

  factory RateBookingResponse.fromJson(Map<String, dynamic> json) =>
      RateBookingResponse(
        success: json['success'] as bool?,
        message: _asString(json['message']),
      );

  Map<String, dynamic> toJson() => {
    'success': success,
    'message': message,
  };
}

int? _asInt(dynamic value) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  if (value is String) return int.tryParse(value.trim());
  return null;
}

double? _asDouble(dynamic value) {
  if (value is double) return value;
  if (value is num) return value.toDouble();
  if (value is String) return double.tryParse(value.trim());
  return null;
}

String? _asString(dynamic value) {
  if (value == null) return null;
  final text = value.toString().trim();
  return text.isEmpty ? null : text;
}

DateTime? _asDate(dynamic value) {
  final text = _asString(value);
  if (text == null) return null;
  return DateTime.tryParse(text);
}

Map<String, dynamic>? _asMap(dynamic value) {
  if (value is Map<String, dynamic>) return value;
  if (value is Map) {
    return value.map(
      (key, val) => MapEntry(key.toString(), val),
    );
  }
  return null;
}

List<String> _asStringList(dynamic value) {
  if (value is List) {
    return value.map((e) => e.toString()).toList();
  }
  return <String>[];
}
