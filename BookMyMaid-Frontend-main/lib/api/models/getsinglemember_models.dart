// To parse this JSON data, do
//
//     final getSingleMember = getSingleMemberFromJson(jsonString);

import 'dart:convert';

GetSingleMember getSingleMemberFromJson(String str) => GetSingleMember.fromJson(json.decode(str));

String getSingleMemberToJson(GetSingleMember data) => json.encode(data.toJson());

class GetSingleMember {
    bool? success;
    Data? data;

    GetSingleMember({
        this.success,
        this.data,
    });

    factory GetSingleMember.fromJson(Map<String, dynamic> json) => GetSingleMember(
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
    String? phone;
    String? relationship;
    dynamic photo;
    DateTime? createdAt;

    Data({
        this.id,
        this.name,
        this.phone,
        this.relationship,
        this.photo,
        this.createdAt,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        id: json["id"],
        name: json["name"],
        phone: json["phone"],
        relationship: json["relationship"],
        photo: json["photo"],
        createdAt: json["created_at"] == null ? null : DateTime.parse(json["created_at"]),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "name": name,
        "phone": phone,
        "relationship": relationship,
        "photo": photo.toIso8601String(),
    };
}
