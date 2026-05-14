package com.cscodetech.foodzippy.activity;

import android.app.Dialog;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;

import androidx.appcompat.app.AppCompatActivity;


import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityReferlBinding;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.JsonObject;

import retrofit2.Call;

public class ReferlActivity extends AppCompatActivity implements GetResult.MyListener {

    private ActivityReferlBinding binding;
    User user;
    SessionManager sessionManager;
    CustPrograssbar custPrograssbar;
    private String referralCode = "";
    private String redirectLink = "";
    private String senderCredit = "";
    private String receiverCredit = "";
    private boolean referralEnabled = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReferlBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(ReferlActivity.this);
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");

        getData();

        binding.txtShare.setOnClickListener(this::onClick);
        binding.txtCode.setOnClickListener(this::onClick);
        binding.txtCopy.setOnClickListener(this::onClick);
        binding.imgBack.setOnClickListener(this::onClick);
        binding.btnApplyReferral.setOnClickListener(this::onClick);
        binding.btnGenerateCode.setOnClickListener(this::onClick);
    }

    private void getData() {
        custPrograssbar.prograssCreate(ReferlActivity.this);
        String userId = (user != null && user.getId() != null) ? user.getId() : "0";
        Call<JsonObject> call = APIClient.getInterface().getReferralCode(userId);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                if (result == null) {
                    Toast.makeText(this, "Unable to load referral details", Toast.LENGTH_SHORT).show();
                    return;
                }

                String resultFlag = optString(result, "Result", "false");
                if (!"true".equalsIgnoreCase(resultFlag)) {
                    String responseMsg = optString(result, "ResponseMsg", "Unable to load referral details");
                    Toast.makeText(this, responseMsg, Toast.LENGTH_SHORT).show();
                    return;
                }

                referralCode = optString(result, "referral_code", "");
                senderCredit = optString(result, "scredit", "");
                receiverCredit = optString(result, "rcredit", "");
                redirectLink = optString(result, "redirect_link", "");
                referralEnabled = "1".equals(optString(result, "referral_enabled", "1"));

                updateReferralUi();
            } else if (callNo.equalsIgnoreCase("2")) {
                if (result == null) {
                    Toast.makeText(this, "Unable to apply referral code", Toast.LENGTH_SHORT).show();
                    return;
                }
                String resultFlag = optString(result, "Result", "false");
                if ("true".equalsIgnoreCase(resultFlag)) {
                    String message = optString(result, "message",
                            optString(result, "ResponseMsg", "Referral applied successfully!"));
                    showSuccessPopup(message);
                } else {
                    String errorMsg = optString(result, "ResponseMsg", "Invalid or already used referral code");
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }
            } else if (callNo.equalsIgnoreCase("3")) {
                if (result == null) {
                    Toast.makeText(this, "Unable to generate referral code", Toast.LENGTH_SHORT).show();
                    return;
                }
                String resultFlag = optString(result, "Result", "false");
                if ("true".equalsIgnoreCase(resultFlag)) {
                    referralCode = optString(result, "referral_code", referralCode);
                    if (binding.txtCode != null) {
                        binding.txtCode.setText(TextUtils.isEmpty(referralCode) ? "-" : referralCode);
                    }
                    Toast.makeText(this, optString(result, "ResponseMsg", "Referral code generated!"), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, optString(result, "ResponseMsg", "Failed to generate code"), Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Log.e("Error", "" + e.toString());
        }
    }

    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.txt_share) {
            handleInviteFriendsClick();
        } else if (id == R.id.btn_generate_code) {
            generateCode();
        } else if (id == R.id.txt_copy) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setText(binding.txtCode.getText().toString());
                Toast.makeText(ReferlActivity.this, getResources().getString(R.string.refercodecopy), Toast.LENGTH_LONG).show();
            }
        } else if (id == R.id.btn_apply_referral) {
            String enteredCode = binding.edReferralCode.getText().toString().trim();
            if (enteredCode.isEmpty()) {
                Toast.makeText(ReferlActivity.this, "Please enter a referral code", Toast.LENGTH_SHORT).show();
                return;
            }
            applyReferralCode(enteredCode);
        } else if (id == R.id.img_back) {
            finish();
        }
    }

    private void generateCode() {
        if (user == null || TextUtils.isEmpty(user.getId())) {
            Toast.makeText(this, "Please login to generate referral code", Toast.LENGTH_SHORT).show();
            return;
        }
        custPrograssbar.prograssCreate(this);
        try {
            JSONObject json = new JSONObject();
            json.put("uid", user.getId());
            RequestBody body = RequestBody.create(MediaType.parse("application/json"), json.toString());
            Call<JsonObject> call = APIClient.getInterface().generateReferralCode(body);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "3");
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e("ReferlActivity", "generateCode error: " + e.getMessage());
        }
    }

    private void applyReferralCode(String code) {
        if (user == null || TextUtils.isEmpty(user.getId())) {
            Toast.makeText(this, "Please login to apply referral code", Toast.LENGTH_SHORT).show();
            return;
        }
        custPrograssbar.prograssCreate(this);
        try {
            JSONObject json = new JSONObject();
            json.put("uid", user.getId());
            json.put("referral_code", code);
            RequestBody body = RequestBody.create(MediaType.parse("application/json"), json.toString());
            Call<JsonObject> call = APIClient.getInterface().applyReferral(body);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e("ReferlActivity", "applyReferralCode error: " + e.getMessage());
        }
    }

    private void showSuccessPopup(String message) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_referral_success);
        dialog.setCancelable(false);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int) (getResources().getDisplayMetrics().widthPixels * 0.85),
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        TextView txtMessage = dialog.findViewById(R.id.txt_popup_message);
        TextView btnOk = dialog.findViewById(R.id.btn_popup_ok);
        View root = dialog.findViewById(R.id.dialog_root);

        txtMessage.setText(message);
        root.setScaleX(0f);
        root.setScaleY(0f);
        root.setAlpha(0f);

        dialog.show();

        root.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(420)
                .setInterpolator(new OvershootInterpolator(1.3f))
                .start();

        btnOk.setOnClickListener(v -> {
            root.animate()
                    .scaleX(0.85f)
                    .scaleY(0.85f)
                    .alpha(0f)
                    .setDuration(200)
                    .withEndAction(dialog::dismiss)
                    .start();
            binding.edReferralCode.setText("");
        });
    }

    private void updateReferralUi() {
        String currency = sessionManager.getStringData(SessionManager.currency);
        String senderAmount = safeAmount(senderCredit);
        String receiverAmount = safeAmount(receiverCredit);

        if (binding.txtT2 != null) {
            binding.txtT2.setText("Friends get " + currency + receiverAmount + " on their first complete order");
        }
        if (binding.txtT3 != null) {
            binding.txtT3.setText("You get " + currency + senderAmount + " on your wallet");
        }
        if (binding.txtCode != null) {
            binding.txtCode.setText(TextUtils.isEmpty(referralCode) ? "-" : referralCode);
        }
        if (binding.txtWalletname != null) {
            binding.txtWalletname.setText("Earn " + currency + senderAmount + " For Each");
        }
        if (binding.txtShare != null) {
            binding.txtShare.setAlpha(referralEnabled ? 1f : 0.5f);
            binding.txtShare.setEnabled(referralEnabled);
        }
    }

    private void handleInviteFriendsClick() {
        if (!referralEnabled) {
            Toast.makeText(this, "Referral is currently disabled", Toast.LENGTH_SHORT).show();
            return;
        }
        shareViaWhatsApp();
    }

    private void shareViaWhatsApp() {
        String code = TextUtils.isEmpty(referralCode) ? binding.txtCode.getText().toString() : referralCode;
        String currency = sessionManager.getStringData(SessionManager.currency);
        String receiverAmount = safeAmount(receiverCredit);
        String senderAmount = safeAmount(senderCredit);
        String link = TextUtils.isEmpty(redirectLink)
                ? "https://play.google.com/store/apps/details?id=com.cscodetech.foodzippy"
                : redirectLink;

        String message = "Hey! Use my referral code *" + code + "* and get "
                + currency + receiverAmount + " off on your first order!\n"
                + "I earn " + currency + senderAmount + " in my wallet too.\n"
                + "Join here: " + link;

        try {
            Intent whatsappIntent = new Intent(Intent.ACTION_SEND);
            whatsappIntent.setType("text/plain");
            whatsappIntent.setPackage("com.whatsapp");
            whatsappIntent.putExtra(Intent.EXTRA_TEXT, message);
            startActivity(whatsappIntent);
        } catch (android.content.ActivityNotFoundException e) {
            Intent fallback = new Intent(Intent.ACTION_SEND);
            fallback.setType("text/plain");
            fallback.putExtra(Intent.EXTRA_TEXT, message);
            startActivity(Intent.createChooser(fallback, "Share via"));
        }
    }

    private boolean openRedirectLink(String rawLink) {
        String url = normalizeRedirectLink(rawLink);
        if (TextUtils.isEmpty(url)) {
            return false;
        }

        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.e("ReferlActivity", "Unable to open redirect link: " + e.getMessage());
            return false;
        }
    }

    private String normalizeRedirectLink(String rawLink) {
        if (TextUtils.isEmpty(rawLink)) {
            return "";
        }

        String trimmed = rawLink.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }

        String base = APIClient.baseUrl;
        if (TextUtils.isEmpty(base)) {
            return "";
        }

        if (base.endsWith("/") && trimmed.startsWith("/")) {
            return base + trimmed.substring(1);
        }
        if (!base.endsWith("/") && !trimmed.startsWith("/")) {
            return base + "/" + trimmed;
        }
        return base + trimmed;
    }

    private String safeAmount(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "0";
        }
        return raw.trim();
    }

    private String optString(JsonObject obj, String key, String fallback) {
        if (obj == null || key == null) {
            return fallback;
        }
        try {
            if (obj.has(key) && obj.get(key) != null && !obj.get(key).isJsonNull()) {
                String value = obj.get(key).getAsString();
                return value != null ? value : fallback;
            }
        } catch (Exception e) {
            Log.e("ReferlActivity", "Unable to read " + key + ": " + e.getMessage());
        }
        return fallback;
    }
}
