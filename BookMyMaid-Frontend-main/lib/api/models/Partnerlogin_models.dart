// To parse this JSON data, do
//
//     final login = loginFromJson(jsonString);

import 'dart:convert';

Login loginFromJson(String str) => Login.fromJson(json.decode(str));

String loginToJson(Login data) => json.encode(data.toJson());

class Login {
    bool? success;
    String? message;
    Data? data;

    Login({
        this.success,
        this.message,
        this.data,
    });

    factory Login.fromJson(Map<String, dynamic> json) => Login(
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
    String? phone;
    int? expiresIn;

    Data({
        this.phone,
        this.expiresIn,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        phone: json["phone"],
        expiresIn: json["expires_in"],
    );

    Map<String, dynamic> toJson() => {
        "phone": phone,
        "expires_in": expiresIn,
    };
}
