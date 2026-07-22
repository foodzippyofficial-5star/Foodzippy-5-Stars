// To parse this JSON data, do
//
//     final listAddresses = listAddressesFromJson(jsonString);

import 'dart:convert';

ListAddresses listAddressesFromJson(String str) => ListAddresses.fromJson(json.decode(str));

String listAddressesToJson(ListAddresses data) => json.encode(data.toJson());

class ListAddresses {
    bool? success;
    List<Datum>? data;

    ListAddresses({
        this.success,
        this.data,
    });

    factory ListAddresses.fromJson(Map<String, dynamic> json) => ListAddresses(
        success: json["success"],
        data: json["data"] == null ? [] : List<Datum>.from(json["data"]!.map((x) => Datum.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
    };
}

class Datum {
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
    String? receiverName;
    String? receiverPhone;
    DateTime? createdAt;
    DateTime? updatedAt;

    Datum({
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
        this.receiverName,
        this.receiverPhone,
        this.createdAt,
        this.updatedAt,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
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
        receiverName: json["receiver_name"]?.toString(),
        receiverPhone: json["receiver_phone"]?.toString(),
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
        "receiver_name": receiverName,
        "receiver_phone": receiverPhone,
        "created_at": createdAt?.toIso8601String(),
        "updated_at": updatedAt?.toIso8601String(),
    };
}
