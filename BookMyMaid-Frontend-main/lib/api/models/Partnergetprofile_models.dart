// To parse this JSON data, do
//
//     final getProfile = getProfileFromJson(jsonString);

import 'dart:convert';

GetProfile getProfileFromJson(String str) =>
    GetProfile.fromJson(json.decode(str));

String getProfileToJson(GetProfile data) => json.encode(data.toJson());

class GetProfile {
  bool? success;
  Data? data;

  GetProfile({this.success, this.data});

  factory GetProfile.fromJson(Map<String, dynamic> json) => GetProfile(
    success: json["success"],
    data: json["data"] == null ? null : Data.fromJson(json["data"]),
  );

  Map<String, dynamic> toJson() => {"success": success, "data": data?.toJson()};
}

class Data {
  int? id;
  String? phone;
  dynamic name;
  dynamic gender;
  dynamic age;
  dynamic bio;
  dynamic photoUrl;
  List<int>? services;
  double? rating;
  int? reviewsCount;
  int? totalJobs;
  bool? isVerified;
  DateTime? createdAt;

  Data({
    this.id,
    this.phone,
    this.name,
    this.gender,
    this.age,
    this.bio,
    this.photoUrl,
    this.services,
    this.rating,
    this.reviewsCount,
    this.totalJobs,
    this.isVerified,
    this.createdAt,
  });

  factory Data.fromJson(Map<String, dynamic> json) => Data(
    id: json["id"],
    phone: json["phone"],
    name: json["name"],
    gender: json["gender"],
    age: json["age"],
    bio: json["bio"],
    photoUrl: json["photo_url"],
    services: _serviceIdsFromJson(json["services"]),
    rating: json["rating"]?.toDouble(),
    reviewsCount: json["reviews_count"],
    totalJobs: json["total_jobs"],
    isVerified: json["is_verified"],
    createdAt: json["created_at"] == null
        ? null
        : DateTime.parse(json["created_at"]),
  );

  Map<String, dynamic> toJson() => {
    "id": id,
    "phone": phone,
    "name": name,
    "gender": gender,
    "age": age,
    "bio": bio,
    "photo_url": photoUrl,
    "services": services == null ? [] : List<int>.from(services!),
    "rating": rating,
    "reviews_count": reviewsCount,
    "total_jobs": totalJobs,
    "is_verified": isVerified,
    "created_at": createdAt?.toIso8601String(),
  };

  static List<int> _serviceIdsFromJson(dynamic raw) {
    if (raw is! List) return <int>[];

    final ids = <int>[];
    for (final item in raw) {
      final id = _serviceIdFromJson(item);
      if (id != null && !ids.contains(id)) {
        ids.add(id);
      }
    }
    return ids;
  }

  static int? _serviceIdFromJson(dynamic raw) {
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    if (raw is Map) {
      final fromId = raw['id'] ?? raw['service_id'] ?? raw['value'];
      if (fromId is int) return fromId;
      if (fromId is num) return fromId.toInt();
      if (fromId is String) return int.tryParse(fromId.trim());
    }
    return null;
  }
}
