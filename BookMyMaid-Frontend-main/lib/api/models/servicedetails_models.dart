// To parse this JSON data, do
//
//     final serviceDetails = serviceDetailsFromJson(jsonString);

import 'dart:convert';

ServiceDetails serviceDetailsFromJson(String str) => ServiceDetails.fromJson(json.decode(str));

String serviceDetailsToJson(ServiceDetails data) => json.encode(data.toJson());

class ServiceDetails {
    bool? success;
    Data? data;

    ServiceDetails({
        this.success,
        this.data,
    });

    factory ServiceDetails.fromJson(Map<String, dynamic> json) => ServiceDetails(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    int? id;
    String? name;
    String? category;
    String? description;
    int? price;
    double? rating;
    int? reviewsCount;
    int? duration;
    dynamic imageUrl;
    bool? isActive;
    List<dynamic>? includes;
    List<dynamic>? doesNotInclude;
    List<dynamic>? howItsDone;
    List<Duration>? durations;
    DateTime? createdAt;
    DateTime? updatedAt;

    Data({
        this.id,
        this.name,
        this.category,
        this.description,
        this.price,
        this.rating,
        this.reviewsCount,
        this.duration,
        this.imageUrl,
        this.isActive,
        this.includes,
        this.doesNotInclude,
        this.howItsDone,
        this.durations,
        this.createdAt,
        this.updatedAt,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        id: json["id"],
        name: json["name"],
        category: json["category"],
        description: json["description"],
        price: json["price"],
        rating: json["rating"]?.toDouble(),
        reviewsCount: json["reviews_count"],
        duration: json["duration"],
        imageUrl: json["image"] ?? json["image_url"],
        isActive: json["is_active"],
        includes: json["includes"] == null ? [] : List<dynamic>.from(json["includes"]!.map((x) => x)),
        doesNotInclude: json["does_not_include"] == null ? [] : List<dynamic>.from(json["does_not_include"]!.map((x) => x)),
        howItsDone: json["how_its_done"] == null ? [] : List<dynamic>.from(json["how_its_done"]!.map((x) => x)),
        durations: json["durations"] == null ? [] : List<Duration>.from(json["durations"]!.map((x) => Duration.fromJson(x))),
        createdAt: json["created_at"] == null ? null : DateTime.parse(json["created_at"]),
        updatedAt: json["updated_at"] == null ? null : DateTime.parse(json["updated_at"]),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "name": name,
        "category": category,
        "description": description,
        "price": price,
        "rating": rating,
        "reviews_count": reviewsCount,
        "duration": duration,
        "image_url": imageUrl,
        "is_active": isActive,
        "includes": includes == null ? [] : List<dynamic>.from(includes!.map((x) => x)),
        "does_not_include": doesNotInclude == null ? [] : List<dynamic>.from(doesNotInclude!.map((x) => x)),
        "how_its_done": howItsDone == null ? [] : List<dynamic>.from(howItsDone!.map((x) => x)),
        "durations": durations == null ? [] : List<dynamic>.from(durations!.map((x) => x.toJson())),
        "created_at": createdAt?.toIso8601String(),
        "updated_at": updatedAt?.toIso8601String(),
    };
}

class Duration {
    String? duration;
    int? durationMinutes;
    double? price;

    Duration({
        this.duration,
        this.durationMinutes,
        this.price,
    });

    factory Duration.fromJson(Map<String, dynamic> json) => Duration(
        duration: json["duration"],
        durationMinutes: json["duration_minutes"],
        price: json["price"]?.toDouble(),
    );

    Map<String, dynamic> toJson() => {
        "duration": duration,
        "duration_minutes": durationMinutes,
        "price": price,
    };
}
