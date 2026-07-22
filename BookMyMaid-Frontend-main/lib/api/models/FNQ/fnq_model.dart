// To parse this JSON data, do
//
//     final fnqModel = fnqModelFromJson(jsonString);

import 'dart:convert';

FnqModel fnqModelFromJson(String str) => FnqModel.fromJson(json.decode(str));

String fnqModelToJson(FnqModel data) => json.encode(data.toJson());

class FnqModel {
    bool? success;
    Data? data;

    FnqModel({
        this.success,
        this.data,
    });

    factory FnqModel.fromJson(Map<String, dynamic> json) => FnqModel(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    List<Faq>? faqs;

    Data({
        this.faqs,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        faqs: json["faqs"] == null ? [] : List<Faq>.from(json["faqs"]!.map((x) => Faq.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "faqs": faqs == null ? [] : List<dynamic>.from(faqs!.map((x) => x.toJson())),
    };
}

class Faq {
    int? id;
    String? question;
    String? answer;

    Faq({
        this.id,
        this.question,
        this.answer,
    });

    factory Faq.fromJson(Map<String, dynamic> json) => Faq(
        id: json["id"],
        question: json["question"],
        answer: json["answer"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "question": question,
        "answer": answer,
    };
}
