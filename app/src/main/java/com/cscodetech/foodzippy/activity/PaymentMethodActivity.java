package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityPaymentMethodBinding;
import com.cscodetech.foodzippy.databinding.ItemPaymentMethodBinding;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.ArrayList;
import java.util.List;

public class PaymentMethodActivity extends AppCompatActivity {

    public static final String EXTRA_PAYMENTS    = "payments";
    public static final String EXTRA_TOTAL       = "total";
    public static final String EXTRA_CURRENCY    = "currency";
    public static final String EXTRA_SELECTED_ID = "selectedId";
    public static final String EXTRA_SELECTED    = "selected";

    // Sub-payment methods shown under Razorpay — all route to Razorpay checkout
    private static final String[] SUB_TITLES    = { "Google Pay", "Samsung Pay", "Netbanking", "Credit / Debit Card" };
    private static final String[] SUB_SUBTITLES = { "Pay via UPI", "Pay securely", "All major banks", "Visa, Mastercard & more" };
    private static final int[]    SUB_ICONS     = { R.drawable.ic_credit_card, R.drawable.ic_credit_card, R.drawable.ic_credit_card, R.drawable.ic_credit_card };
    private static final int[]    SUB_COLORS    = { 0xFF2E7D32, 0xFF1565C0, 0xFFE65100, 0xFF424242 };

    private ActivityPaymentMethodBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPaymentMethodBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.imgBack.setOnClickListener(v -> finish());

        double total    = getIntent().getDoubleExtra(EXTRA_TOTAL, 0);
        String currency = getIntent().getStringExtra(EXTRA_CURRENCY);
        if (currency == null) currency = "";

        binding.txtBillTotal.setText("Bill total: " + currency + formatAmount(total));

        List<PaymentItem> payments = new ArrayList<>();
        try {
            Object raw = getIntent().getSerializableExtra(EXTRA_PAYMENTS);
            if (raw instanceof List) {
                //noinspection unchecked
                payments = (List<PaymentItem>) raw;
            }
        } catch (Exception ignored) {
        }

        renderPayments(payments);
    }

    private void renderPayments(List<PaymentItem> payments) {
        binding.lvlPaymentListOnline.removeAllViews();
        binding.lvlPaymentListCod.removeAllViews();

        if (payments == null || payments.isEmpty()) {
            binding.txtNoPayment.setVisibility(View.VISIBLE);
            return;
        }

        List<PaymentItem> onlineList = new ArrayList<>();
        List<PaymentItem> codList    = new ArrayList<>();
        PaymentItem razorpayItem     = null;

        for (PaymentItem item : payments) {
            String title = item.getmTitle() != null ? item.getmTitle().toLowerCase() : "";
            if (title.contains("stripe")) continue;
            if (title.contains("cash") || title.contains("cod") || title.contains("delivery")) {
                codList.add(item);
            } else {
                onlineList.add(item);
                if (title.contains("razorpay") && razorpayItem == null) {
                    razorpayItem = item;
                }
            }
        }

        // --- Online section ---
        if (!onlineList.isEmpty()) {
            binding.txtLabelOnline.setVisibility(View.VISIBLE);
            binding.lvlPaymentListOnline.setVisibility(View.VISIBLE);

            for (int i = 0; i < onlineList.size(); i++) {
                PaymentItem item  = onlineList.get(i);
                String title      = item.getmTitle() != null ? item.getmTitle().toLowerCase() : "";
                boolean isRazorpay = title.contains("razorpay");

                // Main Razorpay (or other online) row
                ItemPaymentMethodBinding row = ItemPaymentMethodBinding.inflate(
                        getLayoutInflater(), binding.lvlPaymentListOnline, false);
                bindMainRow(row, item);
                binding.lvlPaymentListOnline.addView(row.getRoot());

                // Sub-items only under Razorpay
                if (isRazorpay) {
                    final PaymentItem rzpItem = item;
                    for (int j = 0; j < SUB_TITLES.length; j++) {
                        binding.lvlPaymentListOnline.addView(buildDivider());
                        ItemPaymentMethodBinding sub = ItemPaymentMethodBinding.inflate(
                                getLayoutInflater(), binding.lvlPaymentListOnline, false);
                        bindSubRow(sub, SUB_TITLES[j], SUB_SUBTITLES[j], SUB_ICONS[j], SUB_COLORS[j], rzpItem);
                        binding.lvlPaymentListOnline.addView(sub.getRoot());
                    }
                } else if (i < onlineList.size() - 1) {
                    binding.lvlPaymentListOnline.addView(buildDivider());
                }
            }
        }

        // --- COD section ---
        if (!codList.isEmpty()) {
            binding.txtLabelCod.setVisibility(View.VISIBLE);
            binding.lvlPaymentListCod.setVisibility(View.VISIBLE);
            for (int i = 0; i < codList.size(); i++) {
                ItemPaymentMethodBinding row = ItemPaymentMethodBinding.inflate(
                        getLayoutInflater(), binding.lvlPaymentListCod, false);
                bindMainRow(row, codList.get(i));
                binding.lvlPaymentListCod.addView(row.getRoot());
                if (i < codList.size() - 1) {
                    binding.lvlPaymentListCod.addView(buildDivider());
                }
            }
        }

        if (onlineList.isEmpty() && codList.isEmpty()) {
            binding.txtNoPayment.setVisibility(View.VISIBLE);
        }
    }

    private void bindMainRow(ItemPaymentMethodBinding row, PaymentItem item) {
        row.txtPaymentTitle.setText(item.getmTitle());

        String subtitle = item.getSubtitle();
        if (subtitle != null && !subtitle.trim().isEmpty()) {
            row.txtPaymentSubtitle.setText(subtitle);
            row.txtPaymentSubtitle.setVisibility(View.VISIBLE);
        } else {
            row.txtPaymentSubtitle.setVisibility(View.GONE);
        }

        String img = item.getmImg();
        if (img != null && !img.trim().isEmpty()) {
            String url = img.startsWith("http") ? img : APIClient.baseUrl + "/" + img;
            Glide.with(this)
                    .load(url)
                    .placeholder(R.drawable.ic_cart)
                    .error(R.drawable.ic_cart)
                    .into(row.imgPaymentIcon);
        } else {
            row.imgPaymentIcon.setImageResource(R.drawable.ic_cart);
        }

        row.getRoot().setOnClickListener(v -> returnSelected(item));
    }

    private void bindSubRow(ItemPaymentMethodBinding row, String title, String subtitle,
                            int iconRes, int iconColor, PaymentItem razorpayItem) {
        row.txtPaymentTitle.setText(title);
        row.txtPaymentSubtitle.setText(subtitle);
        row.txtPaymentSubtitle.setVisibility(View.VISIBLE);
        row.imgPaymentIcon.setImageResource(iconRes);
        row.imgPaymentIcon.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
        row.getRoot().setOnClickListener(v -> returnSelected(razorpayItem));
    }

    private void returnSelected(PaymentItem item) {
        Intent data = new Intent();
        data.putExtra(EXTRA_SELECTED, item);
        setResult(RESULT_OK, data);
        finish();
    }

    private View buildDivider() {
        View divider = new View(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1));
        params.setMarginStart(dpToPx(80));
        params.setMarginEnd(dpToPx(16));
        divider.setLayoutParams(params);
        divider.setBackgroundColor(0xFFEDEDED);
        return divider;
    }

    private String formatAmount(double amount) {
        if (amount == Math.floor(amount) && !Double.isInfinite(amount)) {
            return String.valueOf((long) amount);
        }
        return String.valueOf(amount);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
