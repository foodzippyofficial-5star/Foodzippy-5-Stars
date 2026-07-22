// To parse this JSON data, do
//
//     final singleAddress = singleAddressFromJson(jsonString);

import 'dart:convert';

SingleAddress singleAddressFromJson(String str) => SingleAddress.fromJson(json.decode(str));

String singleAddressToJson(SingleAddress data) => json.encode(data.toJson());

class SingleAddress {
    bool? success;
    Data? data;

    SingleAddress({
        this.success,
        this.data,
    });

    factory SingleAddress.fromJson(Map<String, dynamic> json) => SingleAddress(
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
    int? userId;
    String? label;
    dynamic area;
    dynamic locality;
    String? city;
    String? state;
    dynamic postalCode;
    double? latitude;
    double? longitude;
    dynamic address;
    dynamic apartment;
    dynamic floor;
    dynamic buildingName;
    bool? isDefault;
    DateTime? createdAt;
    DateTime? updatedAt;

    Data({
        this.id,
        this.userId,
        this.label,
        this.area,
        this.locality,
        this.city,
        this.state,
        this.postalCode,
        this.latitude,
        this.longitude,
        this.address,
        this.apartment,
        this.floor,
        this.buildingName,
        this.isDefault,
        this.createdAt,
        this.updatedAt,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        id: json["id"],
        userId: json["user_id"],
        label: json["label"],
        area: json["area"],
        locality: json["locality"],
        city: json["city"],
        state: json["state"],
        postalCode: json["postal_code"],
        latitude: json["latitude"]?.toDouble(),
        longitude: json["longitude"]?.toDouble(),
        address: json["address"],
        apartment: json["apartment"],
        floor: json["floor"],
        buildingName: json["building_name"],
        isDefault: json["is_default"],
        createdAt: json["created_at"] == null ? null : DateTime.parse(json["created_at"]),
        updatedAt: json["updated_at"] == null ? null : DateTime.parse(json["updated_at"]),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "user_id": userId,
        "label": label,
        "area": area,
        "locality": locality,
        "city": city,
        "state": state,
        "postal_code": postalCode,
        "latitude": latitude,
        "longitude": longitude,
        "address": address,
        "apartment": apartment,
        "floor": floor,
        "building_name": buildingName,
        "is_default": isDefault,
        "created_at": createdAt?.toIso8601String(),
        "updated_at": updatedAt?.toIso8601String(),
    };
}
