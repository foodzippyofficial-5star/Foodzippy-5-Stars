// Model for GET /api/partner/earnings
// Response shape:
// {
//   "success": true,
//   "data": {
//     "summary": { "total_balance": 0, "this_week": 0, "this_month": 0, "currency": "₹" },
//     "weekly_earnings_overview": [{ "day": "Mon", "date": "...", "amount": 0, "bar_ratio": 0 }, ...],
//     "recent_payments": { "count": 0, "items": [] }
//   }
// }

class PartnerEarningsResponse {
  final bool success;
  final PartnerEarningsData? data;

  PartnerEarningsResponse({required this.success, this.data});

  factory PartnerEarningsResponse.fromJson(Map<String, dynamic> json) {
    return PartnerEarningsResponse(
      success: json['success'] == true,
      data: json['data'] is Map<String, dynamic>
          ? PartnerEarningsData.fromJson(json['data'] as Map<String, dynamic>)
          : null,
    );
  }
}

class PartnerEarningsData {
  final EarningsSummary? summary;
  final List<WeeklyEarningsDay> weeklyEarningsOverview;
  final EarningsRecentPayments? recentPayments;

  const PartnerEarningsData({
    this.summary,
    this.weeklyEarningsOverview = const [],
    this.recentPayments,
  });

  factory PartnerEarningsData.fromJson(Map<String, dynamic> json) {
    return PartnerEarningsData(
      summary: json['summary'] is Map<String, dynamic>
          ? EarningsSummary.fromJson(json['summary'] as Map<String, dynamic>)
          : null,
      weeklyEarningsOverview:
          (json['weekly_earnings_overview'] as List<dynamic>? ?? [])
              .whereType<Map<String, dynamic>>()
              .map(WeeklyEarningsDay.fromJson)
              .toList(),
      recentPayments: json['recent_payments'] is Map<String, dynamic>
          ? EarningsRecentPayments.fromJson(
              json['recent_payments'] as Map<String, dynamic>,
            )
          : null,
    );
  }
}

class EarningsSummary {
  final num totalBalance;
  final num thisWeek;
  final num thisMonth;
  final String currency;

  const EarningsSummary({
    this.totalBalance = 0,
    this.thisWeek = 0,
    this.thisMonth = 0,
    this.currency = '₹',
  });

  factory EarningsSummary.fromJson(Map<String, dynamic> json) {
    return EarningsSummary(
      totalBalance: (json['total_balance'] as num?) ?? 0,
      thisWeek: (json['this_week'] as num?) ?? 0,
      thisMonth: (json['this_month'] as num?) ?? 0,
      currency: (json['currency'] as String?)?.trim().isEmpty == true
          ? '₹'
          : (json['currency'] as String?) ?? '₹',
    );
  }
}

class WeeklyEarningsDay {
  final String day;
  final String date;
  final num amount;
  final double barRatio;

  const WeeklyEarningsDay({
    this.day = '',
    this.date = '',
    this.amount = 0,
    this.barRatio = 0.0,
  });

  factory WeeklyEarningsDay.fromJson(Map<String, dynamic> json) {
    return WeeklyEarningsDay(
      day: (json['day'] as String?) ?? '',
      date: (json['date'] as String?) ?? '',
      amount: (json['amount'] as num?) ?? 0,
      barRatio: ((json['bar_ratio'] as num?) ?? 0).toDouble().clamp(0.0, 1.0),
    );
  }
}

class EarningsRecentPayments {
  final int count;
  final List<EarningsPaymentItem> items;

  const EarningsRecentPayments({this.count = 0, this.items = const []});

  factory EarningsRecentPayments.fromJson(Map<String, dynamic> json) {
    return EarningsRecentPayments(
      count: (json['count'] as int?) ?? 0,
      items: (json['items'] as List<dynamic>? ?? [])
          .whereType<Map<String, dynamic>>()
          .map(EarningsPaymentItem.fromJson)
          .toList(),
    );
  }
}

class EarningsPaymentItem {
  final int? id;
  final num? amount;
  final String? status;
  final String? paymentMethod;
  final String? date;
  final String? service;

  const EarningsPaymentItem({
    this.id,
    this.amount,
    this.status,
    this.paymentMethod,
    this.date,
    this.service,
  });

  factory EarningsPaymentItem.fromJson(Map<String, dynamic> json) {
    return EarningsPaymentItem(
      id: json['id'] as int?,
      amount: json['amount'] as num?,
      status: json['status'] as String?,
      paymentMethod: json['payment_method'] as String?,
      date: json['date'] as String?,
      service: json['service'] as String?,
    );
  }
}
