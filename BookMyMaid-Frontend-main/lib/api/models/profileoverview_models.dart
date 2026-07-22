// To parse this JSON data, do
//
//     final profileOverview = profileOverviewFromJson(jsonString);

import 'dart:convert';

ProfileOverview profileOverviewFromJson(String str) => ProfileOverview.fromJson(json.decode(str));

String profileOverviewToJson(ProfileOverview data) => json.encode(data.toJson());

class ProfileOverview {
    bool? success;
    Data? data;

    ProfileOverview({
        this.success,
        this.data,
    });

    factory ProfileOverview.fromJson(Map<String, dynamic> json) => ProfileOverview(
        success: json["success"] == true || json["success"] == 1 || json["success"].toString() == 'true',
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    Profile? profile;
    QuickStats? quickStats;
    List<AccountSetting>? accountSettings;

    Data({
        this.profile,
        this.quickStats,
        this.accountSettings,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        profile: json["profile"] == null ? null : Profile.fromJson(json["profile"]),
        quickStats: json["quick_stats"] == null ? null : QuickStats.fromJson(json["quick_stats"]),
        accountSettings: json["account_settings"] == null ? [] : List<AccountSetting>.from(json["account_settings"]!.map((x) => AccountSetting.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "profile": profile?.toJson(),
        "quick_stats": quickStats?.toJson(),
        "account_settings": accountSettings == null ? [] : List<dynamic>.from(accountSettings!.map((x) => x.toJson())),
    };
}

class AccountSetting {
    String? key;
    String? title;
    String? actionApi;
    String? method;

    AccountSetting({
        this.key,
        this.title,
        this.actionApi,
        this.method,
    });

    factory AccountSetting.fromJson(Map<String, dynamic> json) => AccountSetting(
        key: json["key"],
        title: json["title"],
        actionApi: json["action_api"],
        method: json["method"],
    );

    Map<String, dynamic> toJson() => {
        "key": key,
        "title": title,
        "action_api": actionApi,
        "method": method,
    };
}

class Profile {
    int? id;
    String? name;
    String? phone;
    dynamic photoUrl;
    double? rating;
    int? reviewsCount;

    Profile({
        this.id,
        this.name,
        this.phone,
        this.photoUrl,
        this.rating,
        this.reviewsCount,
    });

    factory Profile.fromJson(Map<String, dynamic> json) => Profile(
        id: json["id"],
        name: json["name"],
        phone: json["phone"],
        photoUrl: json["photo_url"],
        rating: json["rating"]?.toDouble(),
        reviewsCount: json["reviews_count"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "name": name,
        "phone": phone,
        "photo_url": photoUrl,
        "rating": rating,
        "reviews_count": reviewsCount,
    };
}

class QuickStats {
    int? jobsDone;
    String? experience;
    double? earnings;
    String? currency;

    QuickStats({
        this.jobsDone,
        this.experience,
        this.earnings,
        this.currency,
    });

    factory QuickStats.fromJson(Map<String, dynamic> json) => QuickStats(
        jobsDone: json["jobs_done"] is int
            ? json["jobs_done"] as int
            : (json["jobs_done"] as num?)?.toInt(),
        experience: json["experience"]?.toString(),
        earnings: json["earnings"] is num
            ? (json["earnings"] as num).toDouble()
            : double.tryParse(json["earnings"]?.toString() ?? ''),
        currency: json["currency"]?.toString(),
    );

    Map<String, dynamic> toJson() => {
        "jobs_done": jobsDone,
        "experience": experience,
        "earnings": earnings,
        "currency": currency,
    };
}
