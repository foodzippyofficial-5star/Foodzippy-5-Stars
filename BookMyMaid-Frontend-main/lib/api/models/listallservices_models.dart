// To parse this JSON data, do
//
//     final getAllServices = getAllServicesFromJson(jsonString);

import 'dart:convert';

GetAllServices getAllServicesFromJson(String str) => GetAllServices.fromJson(json.decode(str));

String getAllServicesToJson(GetAllServices data) => json.encode(data.toJson());

class GetAllServices {
    bool? success;
    List<Datum>? data;
    Pagination? pagination;

    GetAllServices({
        this.success,
        this.data,
        this.pagination,
    });

    factory GetAllServices.fromJson(Map<String, dynamic> json) => GetAllServices(
        success: json["success"],
        data: json["data"] == null ? [] : List<Datum>.from(json["data"]!.map((x) => Datum.fromJson(x))),
        pagination: json["pagination"] == null ? null : Pagination.fromJson(json["pagination"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
        "pagination": pagination?.toJson(),
    };
}

class Datum {
    int? id;
    String? name;
    String? category;
    String? description;
    int? price;
    double? rating;
    int? reviewsCount;
    int? duration;
    int? durationMin;
    int? durationMax;
    int? durationStep;
    String? durationUnit;
    String? imageUrl;
    bool? isActive;

    Datum({
        this.id,
        this.name,
        this.category,
        this.description,
        this.price,
        this.rating,
        this.reviewsCount,
        this.duration,
        this.durationMin,
        this.durationMax,
        this.durationStep,
        this.durationUnit,
        this.imageUrl,
        this.isActive,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        id: json["id"],
        name: json["name"],
        category: json["category"],
        description: json["description"],
        price: json["price"],
        rating: json["rating"]?.toDouble(),
        reviewsCount: json["reviews_count"],
        duration: json["duration"],
        durationMin: json["duration_min"],
        durationMax: json["duration_max"],
        durationStep: json["duration_step"],
        durationUnit: json["duration_unit"],
        imageUrl: json["image"] ?? json["image_url"],
        isActive: json["is_active"],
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
        "duration_min": durationMin,
        "duration_max": durationMax,
        "duration_step": durationStep,
        "duration_unit": durationUnit,
        "image": imageUrl,
        "image_url": imageUrl,
        "is_active": isActive,
    };
}

class Pagination {
    int? from;
    int? to;
    int? total;
    int? perPage;
    int? currentPage;
    int? lastPage;

    Pagination({
        this.from,
        this.to,
        this.total,
        this.perPage,
        this.currentPage,
        this.lastPage,
    });

    factory Pagination.fromJson(Map<String, dynamic> json) => Pagination(
        from: json["from"],
        to: json["to"],
        total: json["total"],
        perPage: json["per_page"],
        currentPage: json["current_page"],
        lastPage: json["last_page"],
    );

    Map<String, dynamic> toJson() => {
        "from": from,
        "to": to,
        "total": total,
        "per_page": perPage,
        "current_page": currentPage,
        "last_page": lastPage,
    };
}
