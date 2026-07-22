// To parse this JSON data, do
//
//     final welcome = welcomeFromJson(jsonString);

import 'dart:convert';

Welcome welcomeFromJson(String str) => Welcome.fromJson(json.decode(str));

String welcomeToJson(Welcome data) => json.encode(data.toJson());

class Welcome {
    bool? success;
    String? message;
    Data? data;

    Welcome({
        this.success,
        this.message,
        this.data,
    });

    factory Welcome.fromJson(Map<String, dynamic> json) => Welcome(
        success: json["success"],
        message: json["message"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "message": message,
        "data": data?.toJson(),
    };
}

class Data {
    String? photoUrl;
    String? photoPath;

    Data({
        this.photoUrl,
        this.photoPath,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        photoUrl: json["photo_url"],
        photoPath: json["photo_path"],
    );

    Map<String, dynamic> toJson() => {
        "photo_url": photoUrl,
        "photo_path": photoPath,
    };
}
