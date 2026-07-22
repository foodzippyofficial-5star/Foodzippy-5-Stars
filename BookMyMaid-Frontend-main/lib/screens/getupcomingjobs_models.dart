// To parse this JSON data, do
//
//     final getUpcomingJobs = getUpcomingJobsFromJson(jsonString);

import 'dart:convert';

GetUpcomingJobs getUpcomingJobsFromJson(String str) =>
    GetUpcomingJobs.fromJson(json.decode(str));

String getUpcomingJobsToJson(GetUpcomingJobs data) =>
    json.encode(data.toJson());

class GetUpcomingJobs {
  bool? success;
  List<Datum>? data;

  GetUpcomingJobs({this.success, this.data});

  factory GetUpcomingJobs.fromJson(Map<String, dynamic> json) {
    final rawData = json['data'];
    final rawList = _extractRawList(rawData);

    return GetUpcomingJobs(
      success: json['success'] == true,
      data: rawList
          .whereType<Map<String, dynamic>>()
          .map(Datum.fromJson)
          .toList(),
    );
  }

  Map<String, dynamic> toJson() => {
    'success': success,
    'data': data == null
        ? []
        : List<dynamic>.from(data!.map((x) => x.toJson())),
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
  String? customerContact;
  String? timeSlot;

  Datum({
    this.id,
    this.customerName,
    this.service,
    this.location,
    this.scheduledDate,
    this.duration,
    this.amount,
    this.customerContact,
    this.timeSlot,
  });

  factory Datum.fromJson(Map<String, dynamic> json) {
    final serviceList = (json['services'] is List)
        ? (json['services'] as List)
              .map((item) {
                if (item is Map<String, dynamic>) {
                  return (item['name'] ?? item['service_name'] ?? '')
                      .toString()
                      .trim();
                }
                return '';
              })
              .where((name) => name.isNotEmpty)
              .toList()
        : <String>[];

    final directService = (json['service'] ?? json['service_label'] ?? '')
        .toString()
        .trim();

    return Datum(
      id: _toInt(json['id'] ?? json['booking_id']),
      customerName: (json['customer_name'] ?? json['customer'] ?? '')
          .toString()
          .trim(),
      service: directService.isNotEmpty
          ? directService
          : (serviceList.isNotEmpty ? serviceList.join(', ') : null),
      location:
          (json['location'] ?? json['address'] ?? json['full_address'] ?? '')
              .toString()
              .trim(),
      scheduledDate: (json['scheduled_date'] ?? json['start_date'])?.toString(),
      duration: json['duration']?.toString(),
      amount: _toInt(json['amount'] ?? json['total']),
      customerContact: (json['customer_contact'] ?? json['customer_phone'])
          ?.toString(),
      timeSlot: json['time_slot']?.toString(),
    );
  }

  Map<String, dynamic> toJson() => {
    'id': id,
    'customer_name': customerName,
    'service': service,
    'location': location,
    'scheduled_date': scheduledDate,
    'duration': duration,
    'amount': amount,
    'customer_contact': customerContact,
    'time_slot': timeSlot,
  };
}

List<dynamic> _extractRawList(dynamic rawData) {
  if (rawData is List) return rawData;

  if (rawData is Map<String, dynamic>) {
    final candidates = [
      rawData['jobs'],
      rawData['items'],
      rawData['upcoming_jobs'],
      rawData['data'],
    ];

    for (final candidate in candidates) {
      if (candidate is List) {
        return candidate;
      }
    }
  }

  return <dynamic>[];
}

int? _toInt(dynamic value) {
  if (value is int) return value;
  if (value is num) return value.toInt();
  if (value is String) return int.tryParse(value.trim());
  return null;
}
