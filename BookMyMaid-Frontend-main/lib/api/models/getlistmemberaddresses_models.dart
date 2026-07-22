// To parse this JSON data, do
//
//     final listMemberAddress = listMemberAddressFromJson(jsonString);

import 'dart:convert';

ListMemberAddress listMemberAddressFromJson(String str) => ListMemberAddress.fromJson(json.decode(str));

String listMemberAddressToJson(ListMemberAddress data) => json.encode(data.toJson());

class ListMemberAddress {
    bool? success;
    List<Datum>? data;
    int? count;

    ListMemberAddress({
        this.success,
        this.data,
        this.count,
    });

    factory ListMemberAddress.fromJson(Map<String, dynamic> json) => ListMemberAddress(
        success: json["success"],
        data: json["data"] == null ? [] : List<Datum>.from(json["data"]!.map((x) => Datum.fromJson(x))),
        count: json["count"],
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
        "count": count,
    };
}

class Datum {
    int? id;
    int? userMemberId;
    String? label;
    dynamic address;
    dynamic apartment;
    dynamic floor;
    dynamic buildingName;
    dynamic area;
    dynamic locality;
    String? city;
    String? state;
    dynamic postalCode;
    double? latitude;
    double? longitude;
    bool? isDefault;
    DateTime? createdAt;
    DateTime? updatedAt;

    Datum({
        this.id,
        this.userMemberId,
        this.label,
        this.address,
        this.apartment,
        this.floor,
        this.buildingName,
        this.area,
        this.locality,
        this.city,
        this.state,
        this.postalCode,
        this.latitude,
        this.longitude,
        this.isDefault,
        this.createdAt,
        this.updatedAt,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        id: json["id"],
        userMemberId: json["user_member_id"],
        label: json["label"],
        address: json["address"],
        apartment: json["apartment"],
        floor: json["floor"],
        buildingName: json["building_name"],
        area: json["area"],
        locality: json["locality"],
        city: json["city"],
        state: json["state"],
        postalCode: json["postal_code"],
        latitude: json["latitude"]?.toDouble(),
        longitude: json["longitude"]?.toDouble(),
        isDefault: json["is_default"],
        createdAt: json["created_at"] == null ? null : DateTime.parse(json["created_at"]),
        updatedAt: json["updated_at"] == null ? null : DateTime.parse(json["updated_at"]),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "user_member_id": userMemberId,
        "label": label,
        "address": address,
        "apartment": apartment,
        "floor": floor,
        "building_name": buildingName,
        "area": area,
        "locality": locality,
        "city": city,
        "state": state,
        "postal_code": postalCode,
        "latitude": latitude,
        "longitude": longitude,
        "is_default": isDefault,
        "created_at": createdAt?.toIso8601String(),
        "updated_at": updatedAt?.toIso8601String(),
    };
}
