import 'dart:convert';

GetHome getHomeFromJson(String str) => GetHome.fromJson(json.decode(str));

class GetHome {
  bool? success;
  HomeData? data;

  GetHome({this.success, this.data});

  factory GetHome.fromJson(Map<String, dynamic> json) => GetHome(
        success: json["success"],
        data: json["data"] == null ? null : HomeData.fromJson(json["data"]),
      );
}

class HomeData {
  List<HomeFaq> faqs;

  HomeData({required this.faqs});

  factory HomeData.fromJson(Map<String, dynamic> json) => HomeData(
        faqs: json["faqs"] == null
            ? []
            : List<HomeFaq>.from(
                (json["faqs"] as List).map((x) => HomeFaq.fromJson(x)),
              ),
      );
}

class HomeFaq {
  int? id;
  String question;
  String answer;

  HomeFaq({this.id, required this.question, required this.answer});

  factory HomeFaq.fromJson(Map<String, dynamic> json) => HomeFaq(
        id: json["id"],
        question: json["question"] ?? '',
        answer: json["answer"] ?? '',
      );
}
