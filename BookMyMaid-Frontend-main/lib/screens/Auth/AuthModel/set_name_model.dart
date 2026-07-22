// To parse this JSON data, do
//
//     final setNameModel = setNameModelFromJson(jsonString);

import 'dart:convert';

SetNameModel setNameModelFromJson(String str) => SetNameModel.fromJson(json.decode(str));

String setNameModelToJson(SetNameModel data) => json.encode(data.toJson());

class SetNameModel {
    bool? success;
    String? message;
    Data? data;

    SetNameModel({
        this.success,
        this.message,
        this.data,
    });

    factory SetNameModel.fromJson(Map<String, dynamic> json) => SetNameModel(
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
    User? user;
    User? partner; // for partner set-name response
    String? token;
    String? tokenType;
    String? status;
    bool? onboardingComplete;   // partner onboarding
    String? onboardingStep;     // "professional_details" | "id_proof" | "other_proof" | "submit_profile" | null

    Data({
        this.user,
        this.partner,
        this.token,
        this.tokenType,
        this.status,
        this.onboardingComplete,
        this.onboardingStep,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        user: json["user"] == null ? null : User.fromJson(json["user"]),
        partner: json["partner"] == null ? null : User.fromJson(json["partner"]),
        token: json["token"],
        tokenType: json["token_type"],
        status: json["status"],
        onboardingComplete: json["onboarding_complete"] as bool?,
        onboardingStep: json["onboarding_step"] as String?,
    );

    Map<String, dynamic> toJson() => {
        "user": user?.toJson(),
        "partner": partner?.toJson(),
        "token": token,
        "token_type": tokenType,
        "status": status,
        "onboarding_complete": onboardingComplete,
        "onboarding_step": onboardingStep,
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
