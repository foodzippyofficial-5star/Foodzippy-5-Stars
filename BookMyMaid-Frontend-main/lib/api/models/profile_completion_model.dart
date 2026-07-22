import 'dart:convert';

ProfileCompletionResponse profileCompletionResponseFromJson(String str) =>
    ProfileCompletionResponse.fromJson(json.decode(str));

class ProfileCompletionResponse {
  bool? success;
  ProfileCompletionData? data;

  ProfileCompletionResponse({this.success, this.data});

  factory ProfileCompletionResponse.fromJson(Map<String, dynamic> json) =>
      ProfileCompletionResponse(
        success: json["success"],
        data: json["data"] == null
            ? null
            : ProfileCompletionData.fromJson(json["data"]),
      );
}

class ProfileCompletionData {
  bool? isComplete;
  List<String>? missingFields;

  ProfileCompletionData({this.isComplete, this.missingFields});

  factory ProfileCompletionData.fromJson(Map<String, dynamic> json) =>
      ProfileCompletionData(
        isComplete: json["is_complete"],
        missingFields: json["missing_fields"] == null
            ? []
            : List<String>.from(json["missing_fields"]!.map((x) => x)),
      );
}
