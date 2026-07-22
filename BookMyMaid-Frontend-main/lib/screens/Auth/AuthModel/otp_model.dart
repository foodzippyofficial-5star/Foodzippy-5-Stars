// To parse this JSON data, do
//
//     final otpModel = otpModelFromJson(jsonString);

import 'dart:convert';

OtpModel otpModelFromJson(String str) => OtpModel.fromJson(json.decode(str));

String otpModelToJson(OtpModel data) => json.encode(data.toJson());

class OtpModel {
    bool? success;
    String? message;
    Data? data;

    OtpModel({
        this.success,
        this.message,
        this.data,
    });

    factory OtpModel.fromJson(Map<String, dynamic> json) => OtpModel(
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
    bool? isNewUser;
    bool? needsName;
    User? user;
    String? token;
    String? tokenType;
    String? status;

    Data({
        this.isNewUser,
        this.needsName,
        this.user,
        this.token,
        this.tokenType,
        this.status,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        isNewUser: json["is_new_user"],
        needsName: json["needs_name"],
        user: json["user"] == null ? null : User.fromJson(json["user"]),
        token: json["token"],
        tokenType: json["token_type"],
        status: json["status"],
    );

    Map<String, dynamic> toJson() => {
        "is_new_user": isNewUser,
        "needs_name": needsName,
        "user": user?.toJson(),
        "token": token,
        "token_type": tokenType,
        "status": status,
    };
}

class User {
    int? id;
    String? name;
    String? phone;

    User({
        this.id,
        this.name,
        this.phone,
    });

    factory User.fromJson(Map<String, dynamic> json) => User(
        id: json["id"],
        name: json["name"],
        phone: json["phone"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "name": name,
        "phone": phone,
    };
}
