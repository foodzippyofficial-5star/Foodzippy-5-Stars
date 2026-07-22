// To parse this JSON data, do
//
//     final listMembers = listMembersFromJson(jsonString);

import 'dart:convert';

ListMembers listMembersFromJson(String str) => ListMembers.fromJson(json.decode(str));

String listMembersToJson(ListMembers data) => json.encode(data.toJson());

class ListMembers {
    bool? success;
    List<Datum>? data;

    ListMembers({
        this.success,
        this.data,
    });

    factory ListMembers.fromJson(Map<String, dynamic> json) => ListMembers(
        success: json["success"],
        data: json["data"] == null ? [] : List<Datum>.from(json["data"]!.map((x) => Datum.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data == null ? [] : List<dynamic>.from(data!.map((x) => x.toJson())),
    };
}

class Datum {
    dynamic id;
    String? type;
    String? name;
    String? phone;
    dynamic photo;
    String? relationship;

    Datum({
        this.id,
        this.type,
        this.name,
        this.phone,
        this.photo,
        this.relationship,
    });

    factory Datum.fromJson(Map<String, dynamic> json) => Datum(
        id: json["id"],
        type: json["type"],
        name: json["name"],
        phone: json["phone"],
        photo: json["photo"],
        relationship: json["relationship"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "type": type,
        "name": name,
        "phone": phone,
        "photo": photo,
        "relationship": relationship,
    };
}
