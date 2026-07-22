// To parse this JSON data, do
//
//     final viewCart = viewCartFromJson(jsonString);

import 'dart:convert';

ViewCart viewCartFromJson(String str) => ViewCart.fromJson(json.decode(str));

String viewCartToJson(ViewCart data) => json.encode(data.toJson());

class ViewCart {
    bool? success;
    Data? data;

    ViewCart({
        this.success,
        this.data,
    });

    factory ViewCart.fromJson(Map<String, dynamic> json) => ViewCart(
        success: json["success"],
        data: json["data"] == null ? null : Data.fromJson(json["data"]),
    );

    Map<String, dynamic> toJson() => {
        "success": success,
        "data": data?.toJson(),
    };
}

class Data {
    List<Item>? items;
    Summary? summary;

    Data({
        this.items,
        this.summary,
    });

    factory Data.fromJson(Map<String, dynamic> json) => Data(
        items: json["items"] == null ? [] : List<Item>.from(json["items"]!.map((x) => Item.fromJson(x))),
        summary: json["summary"] == null ? null : Summary.fromJson(json["summary"]),
    );

    Map<String, dynamic> toJson() => {
        "items": items == null ? [] : List<dynamic>.from(items!.map((x) => x.toJson())),
        "summary": summary?.toJson(),
    };
}

class Item {
    int? id;
    int? serviceId;
    String? serviceName;
    int? quantity;
    dynamic duration;
    int? unitPrice;
    int? totalPrice;

    Item({
        this.id,
        this.serviceId,
        this.serviceName,
        this.quantity,
        this.duration,
        this.unitPrice,
        this.totalPrice,
    });

    factory Item.fromJson(Map<String, dynamic> json) => Item(
        id: json["id"],
        serviceId: json["service_id"],
        serviceName: json["service_name"],
        quantity: json["quantity"],
        duration: json["duration"],
        unitPrice: json["unit_price"],
        totalPrice: json["total_price"],
    );

    Map<String, dynamic> toJson() => {
        "id": id,
        "service_id": serviceId,
        "service_name": serviceName,
        "quantity": quantity,
        "duration": duration,
        "unit_price": unitPrice,
        "total_price": totalPrice,
    };
}

class Summary {
    int? totalItems;
    int? subtotal;
    double? gst;
    double? total;

    Summary({
        this.totalItems,
        this.subtotal,
        this.gst,
        this.total,
    });

    factory Summary.fromJson(Map<String, dynamic> json) => Summary(
        totalItems: json["total_items"],
        subtotal: json["subtotal"],
        gst: json["gst"]?.toDouble(),
        total: json["total"]?.toDouble(),
    );

    Map<String, dynamic> toJson() => {
        "total_items": totalItems,
        "subtotal": subtotal,
        "gst": gst,
        "total": total,
    };
}
