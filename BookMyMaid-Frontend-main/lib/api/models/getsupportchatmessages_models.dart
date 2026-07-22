// To parse this JSON data, do
//
//     final getSupportChatMessages = getSupportChatMessagesFromJson(jsonString);

import 'dart:convert';

GetSupportChatMessages getSupportChatMessagesFromJson(String str) => GetSupportChatMessages.fromJson(json.decode(str));

String getSupportChatMessagesToJson(GetSupportChatMessages data) => json.encode(data.toJson());

class GetSupportChatMessages {
    bool? success;
    Data? data;

    GetSupportChatMessages({
        this.success,
        this.data,
    });

    factory GetSupportChatMessages.fromJson(Map<String, dynamic> json) => GetSupportChatMessages(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    Agent? agent;
    List<Message>? messages;

    Data({
        this.agent,
        this.messages,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        agent: json["agent"] == null ? null : Agent.fromJson(json["agent"]),
        messages: json["messages"] == null ? [] : List<Message>.from(json["messages"]!.map((x) => Message.fromJson(x))),
    );

    Map<String, dynamic> toJson() => {
        "agent": agent?.toJson(),
        "messages": messages == null ? [] : List<dynamic>.from(messages!.map((x) => x.toJson())),
    };
}

class Agent {
    String? name;
    String? status;

    Agent({
        this.name,
        this.status,
    });

    factory Agent.fromJson(Map<String, dynamic> json) => Agent(
        name: json["name"],
        status: json["status"],
    );

    Map<String, dynamic> toJson() => {
        "name": name,
        "status": status,
    };
}

class Message {
    int? id;
    String? senderType;
    String? message;
    bool? isRead;
    DateTime? createdAt;

    Message({
        this.id,
        this.senderType,
        this.message,
        this.isRead,
        this.createdAt,
    });

    factory Message.fromJson(Map<String, dynamic> json) => Message(
        id: json["id"],
        senderType: json["sender_type"],
        message: json["message"],
        isRead: json["is_read"],
        createdAt: json["created_at"] == null ? null : DateTime.parse(json["created_at"]),
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "sender_type": senderType,
        "message": message,
        "is_read": isRead,
        "created_at": createdAt?.toIso8601String(),
    };
}
