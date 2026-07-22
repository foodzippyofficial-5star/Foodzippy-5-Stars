// To parse this JSON data, do
//
//     final getAvailableTimeSlots = getAvailableTimeSlotsFromJson(jsonString);

import 'dart:convert';

GetAvailableTimeSlots getAvailableTimeSlotsFromJson(String str) => GetAvailableTimeSlots.fromJson(json.decode(str));

String getAvailableTimeSlotsToJson(GetAvailableTimeSlots data) => json.encode(data.toJson());

class GetAvailableTimeSlots {
    bool? success;
    Data? data;

    GetAvailableTimeSlots({
        this.success,
        this.data,
    });

    factory GetAvailableTimeSlots.fromJson(Map<String, dynamic> json) => GetAvailableTimeSlots(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    DateTime? date;
    String? day;
    String? duration;
    List<AvailableSlot>? availableSlots;
    int? bookedCount;
    int? availableCount;

    Data({
        this.date,
        this.day,
        this.duration,
        this.availableSlots,
        this.bookedCount,
        this.availableCount,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        date: json["date"] == null ? null : DateTime.parse(json["date"]),
        day: json["day"],
        duration: json["duration"],
        availableSlots: json["available_slots"] == null ? [] : List<AvailableSlot>.from(json["available_slots"]!.map((x) => AvailableSlot.fromJson(x))),
        bookedCount: json["booked_count"],
        availableCount: json["available_count"],
    );

    Map<String, dynamic> toJson() => {
        "date": "${date!.year.toString().padLeft(4, '0')}-${date!.month.toString().padLeft(2, '0')}-${date!.day.toString().padLeft(2, '0')}",
        "day": day,
        "duration": duration,
        "available_slots": availableSlots == null ? [] : List<dynamic>.from(availableSlots!.map((x) => x.toJson())),
        "booked_count": bookedCount,
        "available_count": availableCount,
    };
}

class AvailableSlot {
    String? time;
    bool? available;
    Status? status;

    AvailableSlot({
        this.time,
        this.available,
        this.status,
    });

    factory AvailableSlot.fromJson(Map<String, dynamic> json) => AvailableSlot(
        time: json["time"],
        available: json["available"],
        status: statusValues.map[json["status"]],
    );

    Map<String, dynamic> toJson() => {
        "time": time,
        "available": available,
        "status": statusValues.reverse[status],
    };
}

enum Status {
    AVAILABLE
}

final statusValues = EnumValues({
    "available": Status.AVAILABLE
});

class EnumValues<T> {
    Map<String, T> map;
    late Map<T, String> reverseMap;

    EnumValues(this.map);

    Map<T, String> get reverse {
            reverseMap = map.map((k, v) => MapEntry(v, k));
            return reverseMap;
    }
}
