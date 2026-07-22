// To parse this JSON data, do
//
//     final getAvailableDates = getAvailableDatesFromJson(jsonString);

import 'dart:convert';

GetAvailableDates getAvailableDatesFromJson(String str) => GetAvailableDates.fromJson(json.decode(str));

String getAvailableDatesToJson(GetAvailableDates data) => json.encode(data.toJson());

class GetAvailableDates {
    bool? success;
    Data? data;

    GetAvailableDates({
        this.success,
        this.data,
    });

    factory GetAvailableDates.fromJson(Map<String, dynamic> json) => GetAvailableDates(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    String? period;
    List<AvailableDate>? availableDates;

    Data({
        this.period,
        this.availableDates,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        period: json["period"],
        availableDates: json["available_dates"] == null ? [] : List<AvailableDate>.from(json["available_dates"]!.map((x) => AvailableDate.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "period": period,
        "available_dates": availableDates == null ? [] : List<dynamic>.from(availableDates!.map((x) => x.toJson())),
    };
}

class AvailableDate {
    DateTime? date;
    String? day;
    String? displayDate;
    bool? hasAvailability;

    AvailableDate({
        this.date,
        this.day,
        this.displayDate,
        this.hasAvailability,
    });

    factory AvailableDate.fromJson(Map<String, dynamic> json) => AvailableDate(
        date: json["date"] == null ? null : DateTime.parse(json["date"]),
        day: json["day"],
        displayDate: json["display_date"],
        hasAvailability: json["has_availability"],
    );

    Map<String, dynamic> toJson() => {
        "date": "${date!.year.toString().padLeft(4, '0')}-${date!.month.toString().padLeft(2, '0')}-${date!.day.toString().padLeft(2, '0')}",
        "day": day,
        "display_date": displayDate,
        "has_availability": hasAvailability,
    };
}
