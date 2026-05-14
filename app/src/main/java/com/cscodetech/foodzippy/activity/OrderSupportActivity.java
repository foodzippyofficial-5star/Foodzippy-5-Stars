package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderSupportActivity extends AppCompatActivity {

    private String orderId = "";
    private String restaurantName = "";
    private String deliveryStatus = "";
    private String selectedIssueType = "";

    private TextView txtOrderId;
    private TextView txtRestaurantName;
    private TextView txtOrderStatus;
    private EditText editProblemDescription;
    private TextView txtCharCount;
    private LinearLayout issueTypeContainer;
    private TextView btnSubmitIssue;
    private ImageView imgBack;

    private SessionManager sessionManager;
    private User user;
    private CustPrograssbar custPrograssbar;

    private static final String[] ISSUE_TYPES = {
        "Missing Items",
        "Wrong Items",
        "Damaged/Spoiled Food",
        "Incorrect Quantity",
        "Late Delivery",
        "Quality Issue",
        "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_support);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");

        initViews();
        getIntentData();
        setupIssueTypeSelection();
        setupCharacterCountListener();
        setupClickListeners();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        txtOrderId = findViewById(R.id.txt_order_id);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtOrderStatus = findViewById(R.id.txt_order_status);
        editProblemDescription = findViewById(R.id.edit_problem_description);
        txtCharCount = findViewById(R.id.txt_char_count);
        issueTypeContainer = findViewById(R.id.issue_type_container);
        btnSubmitIssue = findViewById(R.id.btn_submit_issue);
    }

    private void getIntentData() {
        orderId = getIntent().getStringExtra("orderId");
        restaurantName = getIntent().getStringExtra("restaurantName");
        deliveryStatus = getIntent().getStringExtra("deliveryStatus");

        txtOrderId.setText(orderId != null ? orderId : "N/A");
        txtRestaurantName.setText(restaurantName != null ? restaurantName : "N/A");
        txtOrderStatus.setText(deliveryStatus != null ? deliveryStatus : "N/A");
    }

    private void setupIssueTypeSelection() {
        for (String issueType : ISSUE_TYPES) {
            RadioButton radioButton = new RadioButton(this);
            radioButton.setText(issueType);
            radioButton.setTextColor(getResources().getColor(R.color.black));
            radioButton.setTextSize(14);
            radioButton.setPadding(0, 12, 0, 12);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 4, 0, 4);
            radioButton.setLayoutParams(params);

            final String issue = issueType;
            radioButton.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedIssueType = issue;
                }
            });

            issueTypeContainer.addView(radioButton);
        }
    }

    private void setupCharacterCountListener() {
        editProblemDescription.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int length = s.length();
                txtCharCount.setText(length + "/500");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());
        btnSubmitIssue.setOnClickListener(v -> submitIssue());
    }

    private void submitIssue() {
        String problemDescription = editProblemDescription.getText().toString().trim();

        if (selectedIssueType.isEmpty()) {
            Toast.makeText(this, "Please select issue type", Toast.LENGTH_SHORT).show();
            return;
        }

        if (problemDescription.isEmpty()) {
            Toast.makeText(this, "Please describe your problem", Toast.LENGTH_SHORT).show();
            return;
        }

        if (problemDescription.length() < 10) {
            Toast.makeText(this, "Please provide at least 10 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        submitSupportTicket(problemDescription);
    }

    private void submitSupportTicket(String problemDescription) {
        custPrograssbar.prograssCreate(this, "Submitting issue...");

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            jsonObject.put("order_id", orderId);
            jsonObject.put("issue_type", selectedIssueType);
            jsonObject.put("description", problemDescription);
            jsonObject.put("restaurant_name", restaurantName);
            jsonObject.put("order_status", deliveryStatus);

            RequestBody body = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            Call<JsonObject> call = APIClient.getInterface().submitOrderSupport(body);

            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    custPrograssbar.closePrograssBar();

                    if (response.isSuccessful() && response.body() != null) {
                        boolean isSuccess = response.body().has("status") &&
                                ("success".equalsIgnoreCase(response.body().get("status").getAsString())
                                        || "1".equals(response.body().get("status").getAsString()));

                        if (isSuccess) {
                            Toast.makeText(OrderSupportActivity.this,
                                    "Issue submitted successfully. Our team will contact you soon.",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(OrderSupportActivity.this,
                                    "Failed to submit issue. Please try again.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(OrderSupportActivity.this,
                                "Error submitting issue",
                                Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    custPrograssbar.closePrograssBar();
                    Toast.makeText(OrderSupportActivity.this,
                            "Network error: " + t.getMessage(),
                            Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
