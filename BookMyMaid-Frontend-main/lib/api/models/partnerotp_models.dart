// To parse this JSON data, do
//
//     final otp = otpFromJson(jsonString);

import 'dart:convert';

Otp otpFromJson(String str) => Otp.fromJson(json.decode(str));

String otpToJson(Otp data) => json.encode(data.toJson());

class Otp {
    String? phone;
    String? otp;

    Otp({
        this.phone,
        this.otp,
    });

    factory Otp.fromJson(Map<String, dynamic> json) => Otp(
        phone: json["phone"],
        otp: json["otp"],
    );

    Map<String, dynamic> toJson() => {
        "phone": phone,
        "otp": otp,
    };
}
