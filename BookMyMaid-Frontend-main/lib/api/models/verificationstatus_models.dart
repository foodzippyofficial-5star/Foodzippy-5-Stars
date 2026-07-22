// To parse this JSON data, do
//
//     final verificationStatus = verificationStatusFromJson(jsonString);

import 'dart:convert';

VerificationStatus verificationStatusFromJson(String str) => VerificationStatus.fromJson(json.decode(str));

String verificationStatusToJson(VerificationStatus data) => json.encode(data.toJson());

class VerificationStatus {
    bool? success;
    Data? data;

    VerificationStatus({
        this.success,
        this.data,
    });

    factory VerificationStatus.fromJson(Map<String, dynamic> json) => VerificationStatus(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    String? overallStatus;
    bool? isVerified;
    bool? profileSubmitted;
    dynamic profileSubmittedAt;
    bool? isReadyToAcceptBookings;
    Header? header;
    List<Checklist>? checklist;
    Banner? banner;

    Data({
        this.overallStatus,
        this.isVerified,
        this.profileSubmitted,
        this.profileSubmittedAt,
        this.isReadyToAcceptBookings,
        this.header,
        this.checklist,
        this.banner,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        overallStatus: json["overall_status"],
        isVerified: json["is_verified"],
        profileSubmitted: json["profile_submitted"],
        profileSubmittedAt: json["profile_submitted_at"],
        isReadyToAcceptBookings: json["is_ready_to_accept_bookings"],
        header: json["header"] == null ? null : Header.fromJson(json["header"]),
        checklist: json["checklist"] == null ? [] : List<Checklist>.from(json["checklist"]!.map((x) => Checklist.fromJson(x))),
        banner: json["banner"] == null ? null : Banner.fromJson(json["banner"]),
    );

    Map<String, dynamic> toJson() => {
        "overall_status": overallStatus,
        "is_verified": isVerified,
        "profile_submitted": profileSubmitted,
        "profile_submitted_at": profileSubmittedAt,
        "is_ready_to_accept_bookings": isReadyToAcceptBookings,
        "header": header?.toJson(),
        "checklist": checklist == null ? [] : List<dynamic>.from(checklist!.map((x) => x.toJson())),
        "banner": banner?.toJson(),
    };
}

class Banner {
    String? type;
    String? title;
    String? message;

    Banner({
        this.type,
        this.title,
        this.message,
    });

    factory Banner.fromJson(Map<String, dynamic> json) => Banner(
        type: json["type"],
        title: json["title"],
        message: json["message"],
    );

    Map<String, dynamic> toJson() => {
        "type": type,
        "title": title,
        "message": message,
    };
}

class Checklist {
    String? key;
    String? label;
    String? status;
    bool? uploaded;
    dynamic docType;

    Checklist({
        this.key,
        this.label,
        this.status,
        this.uploaded,
        this.docType,
    });

    factory Checklist.fromJson(Map<String, dynamic> json) => Checklist(
        key: json["key"],
        label: json["label"],
        status: json["status"],
        uploaded: json["uploaded"],
        docType: json["doc_type"],
    );

    Map<String, dynamic> toJson() => {
        "key": key,
        "label": label,
        "status": status,
        "uploaded": uploaded,
        "doc_type": docType,
    };
}

class Header {
    String? title;
    String? subtitle;
    String? estimatedCompletion;
    String? description;

    Header({
        this.title,
        this.subtitle,
        this.estimatedCompletion,
        this.description,
    });

    factory Header.fromJson(Map<String, dynamic> json) => Header(
        title: json["title"],
        subtitle: json["subtitle"],
        estimatedCompletion: json["estimated_completion"],
        description: json["description"],
    );

    Map<String, dynamic> toJson() => {
        "title": title,
        "subtitle": subtitle,
        "estimated_completion": estimatedCompletion,
        "description": description,
    };
}
