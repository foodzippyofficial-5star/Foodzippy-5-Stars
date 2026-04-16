package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityOrderBinding;
import com.cscodetech.foodzippy.model.OrderDetail;
import com.cscodetech.foodzippy.model.OrderItemsItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class OrderActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityOrderBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;
    String oid;
    private CountDownTimer scheduleCountDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOrderBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();

        oid = getIntent().getStringExtra("oid");

        binding.imgBack.setOnClickListener(v -> finish());

        getOrdersHistry();
    }

    private void getOrdersHistry() {
        custPrograssbar.prograssCreate(OrderActivity.this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("orderid", oid);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getOrderDetalis(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                OrderDetail orderDetail = gson.fromJson(result.toString(), OrderDetail.class);
                if (orderDetail.getResult().equalsIgnoreCase("true")) {
                    binding.txtRtitle.setText(orderDetail.getOrderInfo().getRestName());
                    binding.txtRlocation.setText(orderDetail.getOrderInfo().getRestAddress());
                    binding.txtCustomer.setText(orderDetail.getOrderInfo().getAddressType());
                    binding.txtCaddress.setText(orderDetail.getOrderInfo().getCustAddress());

                    binding.txtItemtotal.setText(sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getSubtotal());
                    binding.txtDcharge.setText("+" + sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getDeliveryCharge());

                    if (orderDetail.getOrderInfo().getCouAmt() == null || orderDetail.getOrderInfo().getCouAmt().equalsIgnoreCase("0")) {
                        binding.lvlDiscount.setVisibility(View.GONE);
                    } else {
                        binding.txtDiscount.setText("-" + sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getCouAmt());
                    }

                    if (orderDetail.getOrderInfo().getTax() == null || orderDetail.getOrderInfo().getTax().equalsIgnoreCase("0")) {
                        binding.lvlTexandcharge.setVisibility(View.GONE);
                    } else {
                        binding.txtTaxcharge.setText("+" + sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getTax());
                    }

                    if (orderDetail.getOrderInfo().getRestCharge() == null || orderDetail.getOrderInfo().getRestCharge().equalsIgnoreCase("0")) {
                        binding.lvlStorecharge.setVisibility(View.GONE);
                    } else {
                        binding.txtStorecharge.setText("+" + sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getRestCharge());
                    }

                    if (orderDetail.getOrderInfo().getRiderTip() == null || orderDetail.getOrderInfo().getRiderTip().equalsIgnoreCase("0")) {
                        binding.lvlDeliverytips.setVisibility(View.GONE);
                    } else {
                        binding.txtDtips.setText(sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getRiderTip());
                    }

                    if (orderDetail.getOrderInfo().getWallAmt() == null || orderDetail.getOrderInfo().getWallAmt().equalsIgnoreCase("0")) {
                        binding.lvlWallet.setVisibility(View.GONE);
                    } else {
                        binding.txtWallet.setText("-" + sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getWallAmt());
                    }

                    binding.txtTopay.setText(sessionManager.getStringData(currency) + orderDetail.getOrderInfo().getOrderTotal());
                    binding.txtPmethod.setText(orderDetail.getOrderInfo().getPMethodName());
                    binding.txtOrderid.setText(getString(R.string.orderid) + orderDetail.getOrderInfo().getOrderId());

                    String orderTypeRaw = orderDetail.getOrderInfo().getOrderType();
                    if (orderTypeRaw == null || orderTypeRaw.trim().isEmpty()) {
                        binding.lvlOrdertype.setVisibility(View.GONE);
                    } else {
                        binding.lvlOrdertype.setVisibility(View.VISIBLE);
                        binding.txtOrdertype.setText(formatOrderType(orderTypeRaw));
                    }

                    if (orderDetail.getOrderInfo().getOStatus().equalsIgnoreCase("Completed")) {
                        binding.lvlCompletdate.setVisibility(View.VISIBLE);
                        binding.txtDeliveryboy.setText(orderDetail.getOrderInfo().getRiderName());
                        binding.txtCompletdate.setText(orderDetail.getOrderInfo().getOrderCompleteDate());
                    }

                    // Pre-order info
                    if (orderDetail.getOrderInfo().getIsPreorder() == 1) {
                        binding.lvlPreorderInfo.setVisibility(View.VISIBLE);
                        String opensAt = orderDetail.getOrderInfo().getRestOpensAt();
                        if (opensAt != null && !opensAt.isEmpty()) {
                            binding.txtOpensAt.setVisibility(View.VISIBLE);
                            binding.txtOpensAt.setText("Opens at: " + opensAt);
                        }
                    }

                    // Scheduled order info
                    if (orderDetail.getOrderInfo().getIsScheduled() == 1) {
                        binding.lvlScheduledInfo.setVisibility(View.VISIBLE);
                        String displayDate = orderDetail.getOrderInfo().getScheduleDisplayDate();
                        String displayTime = orderDetail.getOrderInfo().getScheduleDisplayTime();
                        if (displayDate != null && !displayDate.isEmpty()) {
                            binding.txtScheduleDatetime.setText(displayDate + "  •  " + displayTime);
                        } else {
                            String rawDate = orderDetail.getOrderInfo().getScheduleDate();
                            String rawTime = orderDetail.getOrderInfo().getScheduleTime();
                            if (rawDate != null && !rawDate.isEmpty()) {
                                binding.txtScheduleDatetime.setText(rawDate + "  •  " + rawTime);
                            }
                        }

                        startScheduleCountdown(
                                orderDetail.getOrderInfo().getScheduleDisplayDate(),
                                orderDetail.getOrderInfo().getScheduleDisplayTime(),
                                orderDetail.getOrderInfo().getScheduleDate(),
                                orderDetail.getOrderInfo().getScheduleTime()
                        );
                    } else {
                        stopScheduleCountdown();
                        binding.txtScheduleCountdown.setVisibility(View.GONE);
                    }

                    setNotiList(binding.lvlItmelist, orderDetail.getOrderInfo().getOrderItems());
                }
            }
        } catch (Exception e) {
            Log.e("Error", "-->" + e.toString());
        }
    }

    private void setNotiList(LinearLayout lnrView, List<OrderItemsItem> list) {
        lnrView.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(OrderActivity.this);

        for (OrderItemsItem item : list) {
            View view = inflater.inflate(R.layout.item_orderitem, null);
            TextView txtTitel = view.findViewById(R.id.txt_title);
            TextView txtPextra = view.findViewById(R.id.txt_pextra);
            TextView txtPrice = view.findViewById(R.id.txt_price);

            switch (item.getIsVeg()) {
                case "0":
                    txtTitel.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_nonveg, 0, 0, 0);
                    break;
                case "1":
                case "2":
                    txtTitel.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_veg, 0, 0, 0);
                    break;
            }

            txtTitel.setText(item.getItemName());
            txtPextra.setText(item.getItemAddon());
            txtPrice.setText(sessionManager.getStringData(currency) + item.getItemTotal());

            lnrView.addView(view);
        }
    }

    private String formatOrderType(String rawType) {
        if (rawType == null) {
            return "";
        }

        String normalized = rawType.trim().toLowerCase(Locale.US);
        switch (normalized) {
            case "delivery":
                return "Delivery";
            case "takeaway":
                return "Takeaway";
            case "drivethru":
            case "drive_thru":
            case "drive-thru":
                return "Drive Thru";
            case "dinein":
            case "dine-in":
            case "dine_in":
                return "Dine In";
            default:
                String cleaned = rawType.trim().replace('-', ' ').replace('_', ' ');
                String[] words = Pattern.compile("\\s+").split(cleaned);
                StringBuilder builder = new StringBuilder();
                for (String word : words) {
                    if (word == null || word.isEmpty()) {
                        continue;
                    }
                    if (builder.length() > 0) {
                        builder.append(' ');
                    }
                    builder.append(word.substring(0, 1).toUpperCase(Locale.US));
                    if (word.length() > 1) {
                        builder.append(word.substring(1).toLowerCase(Locale.US));
                    }
                }
                return builder.toString();
        }
    }

    private void startScheduleCountdown(String displayDate, String displayTime, String rawDate, String rawTime) {
        stopScheduleCountdown();
        long targetTimeMillis = parseScheduleDateTime(displayDate, displayTime, rawDate, rawTime);
        if (targetTimeMillis <= 0) {
            binding.txtScheduleCountdown.setVisibility(View.GONE);
            return;
        }

        long remaining = targetTimeMillis - System.currentTimeMillis();
        if (remaining <= 0) {
            binding.txtScheduleCountdown.setVisibility(View.VISIBLE);
            binding.txtScheduleCountdown.setText("Scheduled time reached");
            return;
        }

        binding.txtScheduleCountdown.setVisibility(View.VISIBLE);
        scheduleCountDownTimer = new CountDownTimer(remaining, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                binding.txtScheduleCountdown.setText("Starts in " + formatRemaining(millisUntilFinished));
            }

            @Override
            public void onFinish() {
                binding.txtScheduleCountdown.setText("Scheduled time reached");
            }
        }.start();
    }

    private void stopScheduleCountdown() {
        if (scheduleCountDownTimer != null) {
            scheduleCountDownTimer.cancel();
            scheduleCountDownTimer = null;
        }
    }

    private String formatRemaining(long millis) {
        long totalSeconds = Math.max(0, millis / 1000L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private long parseScheduleDateTime(String displayDate, String displayTime, String rawDate, String rawTime) {
        List<String> candidates = new ArrayList<>();

        if (!isEmpty(displayDate) && !isEmpty(displayTime)) {
            candidates.add(displayDate.trim() + " " + displayTime.trim());
        }
        if (!isEmpty(rawDate) && !isEmpty(rawTime)) {
            candidates.add(rawDate.trim() + " " + rawTime.trim());
        }
        if (!isEmpty(rawDate)) {
            candidates.add(rawDate.trim());
        }

        String[] patterns = new String[] {
                "EEE, d MMM yyyy hh:mm a",
                "EEE, d MMM yy hh:mm a",
                "d MMM yyyy hh:mm a",
                "d MMM yy hh:mm a",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy-MM-dd hh:mm a",
                "dd-MM-yyyy HH:mm:ss",
                "dd-MM-yyyy HH:mm",
                "dd-MM-yyyy hh:mm a",
                "dd/MM/yyyy HH:mm:ss",
                "dd/MM/yyyy HH:mm",
                "dd/MM/yyyy hh:mm a"
        };

        for (String candidate : candidates) {
            if (isEmpty(candidate)) continue;
            String cleaned = stripOrdinalSuffix(candidate);
            for (String pattern : patterns) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.ENGLISH);
                    sdf.setLenient(true);
                    sdf.setTimeZone(TimeZone.getDefault());
                    Date parsedDate = sdf.parse(cleaned);
                    if (parsedDate != null) {
                        long time = parsedDate.getTime();
                        if (time > 0) {
                            return time;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return -1L;
    }

    private String stripOrdinalSuffix(String input) {
        if (input == null) return "";
        return input.replaceAll("(?i)(\\d+)(st|nd|rd|th)", "$1");
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    @Override
    protected void onDestroy() {
        stopScheduleCountdown();
        super.onDestroy();
    }
}
