// To parse this JSON data, do
//
//     final getEarningsOverviewMyEarningsTab = getEarningsOverviewMyEarningsTabFromJson(jsonString);

import 'dart:convert';

GetEarningsOverviewMyEarningsTab getEarningsOverviewMyEarningsTabFromJson(String str) => GetEarningsOverviewMyEarningsTab.fromJson(json.decode(str));

String getEarningsOverviewMyEarningsTabToJson(GetEarningsOverviewMyEarningsTab data) => json.encode(data.toJson());

class GetEarningsOverviewMyEarningsTab {
    bool? success;
    Data? data;

    GetEarningsOverviewMyEarningsTab({
        this.success,
        this.data,
    });

    factory GetEarningsOverviewMyEarningsTab.fromJson(Map<String, dynamic> json) => GetEarningsOverviewMyEarningsTab(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    int? todayEarnings;
    int? thisWeekEarnings;
    int? thisMonthEarnings;
    int? totalEarnings;
    int? pendingEarnings;
    List<Last7Day>? last7Days;

    Data({
        this.todayEarnings,
        this.thisWeekEarnings,
        this.thisMonthEarnings,
        this.totalEarnings,
        this.pendingEarnings,
        this.last7Days,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        todayEarnings: json["today_earnings"],
        thisWeekEarnings: json["this_week_earnings"],
        thisMonthEarnings: json["this_month_earnings"],
        totalEarnings: json["total_earnings"],
        pendingEarnings: json["pending_earnings"],
        last7Days: json["last_7_days"] == null ? [] : List<Last7Day>.from(json["last_7_days"]!.map((x) => Last7Day.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "today_earnings": todayEarnings,
        "this_week_earnings": thisWeekEarnings,
        "this_month_earnings": thisMonthEarnings,
        "total_earnings": totalEarnings,
        "pending_earnings": pendingEarnings,
        "last_7_days": last7Days == null ? [] : List<dynamic>.from(last7Days!.map((x) => x.toJson())),
    };
}

class Last7Day {
    DateTime? date;
    int? earnings;
    int? jobs;

    Last7Day({
        this.date,
        this.earnings,
        this.jobs,
    });

    factory Last7Day.fromJson(Map<String, dynamic> json) => Last7Day(
        date: json["date"] == null ? null : DateTime.parse(json["date"]),
        earnings: json["earnings"],
        jobs: json["jobs"],
    );

    Map<String, dynamic> toJson() => {
        "date": "${date!.year.toString().padLeft(4, '0')}-${date!.month.toString().padLeft(2, '0')}-${date!.day.toString().padLeft(2, '0')}",
        "earnings": earnings,
        "jobs": jobs,
    };
}
