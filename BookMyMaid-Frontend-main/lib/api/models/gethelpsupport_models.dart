// To parse this JSON data, do
//
//     final getHelpSupport = getHelpSupportFromJson(jsonString);

import 'dart:convert';

GetHelpSupport getHelpSupportFromJson(String str) => GetHelpSupport.fromJson(json.decode(str));

String getHelpSupportToJson(GetHelpSupport data) => json.encode(data.toJson());

class GetHelpSupport {
    bool? success;
    Data? data;

    GetHelpSupport({
        this.success,
        this.data,
    });

    factory GetHelpSupport.fromJson(Map<String, dynamic> json) => GetHelpSupport(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    List<Contact>? contact;
    List<Faq>? faqs;

    Data({
        this.contact,
        this.faqs,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        contact: json["contact"] == null ? [] : List<Contact>.from(json["contact"]!.map((x) => Contact.fromJson(x))),
        faqs: json["faqs"] == null ? [] : List<Faq>.from(json["faqs"]!.map((x) => Faq.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "contact": contact == null ? [] : List<dynamic>.from(contact!.map((x) => x.toJson())),
        "faqs": faqs == null ? [] : List<dynamic>.from(faqs!.map((x) => x.toJson())),
    };
}

class Contact {
    String? type;
    String? label;
    String? description;
    bool? available;
    String? phone;

    Contact({
        this.type,
        this.label,
        this.description,
        this.available,
        this.phone,
    });

    factory Contact.fromJson(Map<String, dynamic> json) => Contact(
        type: json["type"],
        label: json["label"],
        description: json["description"],
        available: json["available"],
        phone: json["phone"],
    );

    Map<String, dynamic> toJson() => {
        "type": type,
        "label": label,
        "description": description,
        "available": available,
        "phone": phone,
    };
}

class Faq {
    String? question;
    String? answer;

    Faq({
        this.question,
        this.answer,
    });

    factory Faq.fromJson(Map<String, dynamic> json) => Faq(
        question: json["question"],
        answer: json["answer"],
    );

    Map<String, dynamic> toJson() => {
        "question": question,
        "answer": answer,
    };
}
