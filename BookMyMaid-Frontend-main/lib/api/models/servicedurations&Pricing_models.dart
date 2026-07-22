// To parse this JSON data, do
//
//     final serviceDurationsPricing = serviceDurationsPricingFromJson(jsonString);

import 'dart:convert';

ServiceDurationsPricing serviceDurationsPricingFromJson(String str) => ServiceDurationsPricing.fromJson(json.decode(str));

String serviceDurationsPricingToJson(ServiceDurationsPricing data) => json.encode(data.toJson());

class ServiceDurationsPricing {
    bool? success;
    Data? data;

    ServiceDurationsPricing({
        this.success,
        this.data,
    });

    factory ServiceDurationsPricing.fromJson(Map<String, dynamic> json) => ServiceDurationsPricing(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    int? serviceId;
    String? serviceName;
    int? basePrice;
    List<Duration>? durations;

    Data({
        this.serviceId,
        this.serviceName,
        this.basePrice,
        this.durations,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        serviceId: json["service_id"],
        serviceName: json["service_name"],
        basePrice: json["base_price"],
        durations: json["durations"] == null ? [] : List<Duration>.from(json["durations"]!.map((x) => Duration.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "service_id": serviceId,
        "service_name": serviceName,
        "base_price": basePrice,
        "durations": durations == null ? [] : List<dynamic>.from(durations!.map((x) => x.toJson())),
    };
}

class Duration {
    String? duration;
    int? durationMinutes;
    double? price;
    double? priceDiscount;

    Duration({
        this.duration,
        this.durationMinutes,
        this.price,
        this.priceDiscount,
    });

    factory Duration.fromJson(Map<String, dynamic> json) => Duration(
        duration: json["duration"],
        durationMinutes: json["duration_minutes"],
        price: json["price"]?.toDouble(),
        priceDiscount: json["price_discount"]?.toDouble(),
    );

    Map<String, dynamic> toJson() => {
        "duration": duration,
        "duration_minutes": durationMinutes,
        "price": price,
        "price_discount": priceDiscount,
    };
}
