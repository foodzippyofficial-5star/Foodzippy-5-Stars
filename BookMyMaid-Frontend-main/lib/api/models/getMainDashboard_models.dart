// To parse this JSON data, do
//
//     final getMainDashboard = getMainDashboardFromJson(jsonString);

import 'dart:convert';

GetMainDashboard getMainDashboardFromJson(String str) => GetMainDashboard.fromJson(json.decode(str));

String getMainDashboardToJson(GetMainDashboard data) => json.encode(data.toJson());

class GetMainDashboard {
    bool? success;
    Data? data;

    GetMainDashboard({
        this.success,
        this.data,
    });

    factory GetMainDashboard.fromJson(Map<String, dynamic> json) => GetMainDashboard(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    String? greeting;
    Profile? profile;
    Stats? stats;
    VerificationStatus? verificationStatus;
    NewJobRequests? newJobRequests;
    NewJobRequests? upcomingJobs;

    Data({
        this.greeting,
        this.profile,
        this.stats,
        this.verificationStatus,
        this.newJobRequests,
        this.upcomingJobs,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        greeting: json["greeting"],
        profile: json["profile"] == null ? null : Profile.fromJson(json["profile"]),
        stats: json["stats"] == null ? null : Stats.fromJson(json["stats"]),
        verificationStatus: json["verification_status"] == null ? null : VerificationStatus.fromJson(json["verification_status"]),
        newJobRequests: json["new_job_requests"] == null ? null : NewJobRequests.fromJson(json["new_job_requests"]),
        upcomingJobs: json["upcoming_jobs"] == null ? null : NewJobRequests.fromJson(json["upcoming_jobs"]),
    );

    Map<String, dynamic> toJson() => {
        "greeting": greeting,
        "profile": profile?.toJson(),
        "stats": stats?.toJson(),
        "verification_status": verificationStatus?.toJson(),
        "new_job_requests": newJobRequests?.toJson(),
        "upcoming_jobs": upcomingJobs?.toJson(),
    };
}

class NewJobRequests {
    int? count;
    List<dynamic>? items;

    NewJobRequests({
        this.count,
        this.items,
    });

    factory NewJobRequests.fromJson(Map<String, dynamic> json) => NewJobRequests(
        count: json["count"],
        items: json["items"] == null ? [] : List<dynamic>.from(json["items"]!.map((x) => x)),
    );

    Map<String, dynamic> toJson() => {
        "count": count,
        "items": items == null ? [] : List<dynamic>.from(items!.map((x) => x)),
    };
}

class Profile {
    String? name;
    String? photoUrl;
    bool? isVerified;

    Profile({
        this.name,
        this.photoUrl,
        this.isVerified,
    });

    factory Profile.fromJson(Map<String, dynamic> json) => Profile(
        name: json["name"],
        photoUrl: json["photo_url"],
        isVerified: json["is_verified"],
    );

    Map<String, dynamic> toJson() => {
        "name": name,
        "photo_url": photoUrl,
        "is_verified": isVerified,
    };
}

class Stats {
    double? rating;
    int? reviewsCount;
    int? totalJobs;
    int? earningsToday;
    int? responseRate;
    int? acceptanceRate;

    Stats({
        this.rating,
        this.reviewsCount,
        this.totalJobs,
        this.earningsToday,
        this.responseRate,
        this.acceptanceRate,
    });

    factory Stats.fromJson(Map<String, dynamic> json) => Stats(
        rating: json["rating"]?.toDouble(),
        reviewsCount: json["reviews_count"],
        totalJobs: json["total_jobs"],
        earningsToday: json["earnings_today"],
        responseRate: json["response_rate"],
        acceptanceRate: json["acceptance_rate"],
    );

    Map<String, dynamic> toJson() => {
        "rating": rating,
        "reviews_count": reviewsCount,
        "total_jobs": totalJobs,
        "earnings_today": earningsToday,
        "response_rate": responseRate,
        "acceptance_rate": acceptanceRate,
    };
}

class VerificationStatus {
    bool? isVerified;
    bool? isProfessionalComplete;
    bool? isIdVerified;
    bool? profileSubmitted;
    String? status;
    Banner? banner;

    VerificationStatus({
        this.isVerified,
        this.isProfessionalComplete,
        this.isIdVerified,
        this.profileSubmitted,
        this.status,
        this.banner,
    });

    factory VerificationStatus.fromJson(Map<String, dynamic> json) => VerificationStatus(
        isVerified: json["is_verified"],
        isProfessionalComplete: json["is_professional_complete"],
        isIdVerified: json["is_id_verified"],
        profileSubmitted: json["profile_submitted"],
        status: json["status"],
        banner: json["banner"] == null ? null : Banner.fromJson(json["banner"]),
    );

    Map<String, dynamic> toJson() => {
        "is_verified": isVerified,
        "is_professional_complete": isProfessionalComplete,
        "is_id_verified": isIdVerified,
        "profile_submitted": profileSubmitted,
        "status": status,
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
