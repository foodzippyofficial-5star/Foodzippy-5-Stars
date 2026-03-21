package com.cscodetech.foodzippy.activity;

import android.os.AsyncTask;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityPaystackBinding;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.List;

import co.paystack.android.PaystackSdk;
import co.paystack.android.Transaction;
import co.paystack.android.model.Card;
import co.paystack.android.model.Charge;

public class PaystackActivity extends AppCompatActivity {

    private ActivityPaystackBinding binding;
    private static final int CARD_NUMBER_TOTAL_DIGITS = 16;
    private static final int CARD_NUMBER_DIVIDER_POSITION = 4;
    private static final char CARD_NUMBER_DIVIDER = '-';

    private static final int CARD_DATE_TOTAL_DIGITS = 4;
    private static final int CARD_DATE_DIVIDER_POSITION = 2;
    private static final char CARD_DATE_DIVIDER = '/';

    private static final int CARD_CVC_TOTAL_SYMBOLS = 3;

    SessionManager sessionManager;
    int amount = 0;
    User user;
    PaymentItem paymentItem;
    CustPrograssbar custPrograssbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPaystackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        amount = getIntent().getIntExtra("amount", 0);
        paymentItem = (PaymentItem) getIntent().getSerializableExtra("detail");

        List<String> keyList = Arrays.asList(paymentItem.getmAttributes().split(","));
        PaystackSdk.setPublicKey(keyList.get(0));
        amount = amount * 100;

        binding.imgBack.setOnClickListener(v -> finish());
        binding.txtSubmit.setOnClickListener(v -> handleSubmit());

        setupTextWatchers();
    }

    private void handleSubmit() {
        String cardDate = binding.cardDateEditText.getText().toString();

        if (cardDate.length() == 5) {
            int month = Integer.parseInt(cardDate.substring(0, 2));
            int year = Integer.parseInt(cardDate.substring(3, 5));
            Card card = new Card(
                    binding.cardNumberEditText.getText().toString(),
                    month,
                    year,
                    binding.cardCVCEditText.getText().toString()
            );

            if (card.isValid()) {
                performCharge(card);
            } else {
                Toast.makeText(this, "Please check your card details and try again", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Please check your card details and try again", Toast.LENGTH_LONG).show();
        }
    }

    public void performCharge(Card card) {
        custPrograssbar.prograssCreate(PaystackActivity.this);
        Charge charge = new Charge();
        charge.setCard(card);
        charge.setEmail(""); // Update with real email if needed
        charge.setAmount(amount);

        PaystackSdk.chargeCard(this, charge, new co.paystack.android.Paystack.TransactionCallback() {
            @Override
            public void onSuccess(Transaction transaction) {
                Log.e("Paystack Success", transaction.getReference());
                new VerifyOnServer().execute(transaction.getReference());
            }

            @Override
            public void beforeValidate(Transaction transaction) {
                Log.e("Paystack Validate", transaction.toString());
                custPrograssbar.closePrograssBar();
            }

            @Override
            public void showLoading(Boolean isProcessing) {}

            @Override
            public void onError(Throwable error, Transaction transaction) {
                custPrograssbar.closePrograssBar();
                Toast.makeText(PaystackActivity.this, error.toString(), Toast.LENGTH_LONG).show();
                Log.e("Paystack Error", error.toString());
            }
        });
    }

    private class VerifyOnServer extends AsyncTask<String, Void, String> {
        private String reference;
        private String error;

        @Override
        protected void onPostExecute(String result) {
            custPrograssbar.closePrograssBar();
            if (result != null) {
                if (result.equalsIgnoreCase("Transaction was successful")) {
                    Utility.tragectionID = reference;
                    Utility.paymentsucsses = 1;
                    finish();
                } else {
                    Toast.makeText(PaystackActivity.this, result, Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(PaystackActivity.this, "Verification failed: " + error, Toast.LENGTH_LONG).show();
            }
        }

        @Override
        protected String doInBackground(String... references) {
            try {
                this.reference = references[0];
                String json = String.format("{\"reference\":\"%s\"}", this.reference);
                String url1 = APIClient.baseUrl + "/eapi/e_verify.php?details=" + URLEncoder.encode(json, "UTF-8");

                URL url = new URL(url1);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                try (InputStream in = new BufferedInputStream(connection.getInputStream());
                     BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    return response.toString();
                } finally {
                    connection.disconnect();
                }
            } catch (IOException e) {
                error = e.toString();
                e.printStackTrace();
                return null;
            }
        }
    }

    private void setupTextWatchers() {
        binding.cardNumberEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                formatCardInput(s, CARD_NUMBER_TOTAL_DIGITS, CARD_NUMBER_DIVIDER_POSITION, CARD_NUMBER_DIVIDER);
            }
        });

        binding.cardDateEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                formatCardInput(s, CARD_DATE_TOTAL_DIGITS, CARD_DATE_DIVIDER_POSITION, CARD_DATE_DIVIDER);
            }
        });

        binding.cardCVCEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() > CARD_CVC_TOTAL_SYMBOLS) {
                    s.delete(CARD_CVC_TOTAL_SYMBOLS, s.length());
                }
            }
        });
    }

    private void formatCardInput(Editable s, int maxDigits, int dividerInterval, char divider) {
        if (!isInputCorrect(s, maxDigits + maxDigits / dividerInterval, dividerInterval + 1, divider)) {
            s.replace(0, s.length(), concatString(getDigitArray(s, maxDigits), dividerInterval, divider));
        }
    }

    private boolean isInputCorrect(Editable s, int maxLength, int dividerModulo, char divider) {
        if (s.length() > maxLength) return false;

        for (int i = 0; i < s.length(); i++) {
            if ((i + 1) % dividerModulo == 0 && i != s.length() - 1) {
                if (s.charAt(i) != divider) return false;
            } else {
                if (!Character.isDigit(s.charAt(i))) return false;
            }
        }
        return true;
    }

    private String concatString(char[] digits, int dividerPosition, char divider) {
        StringBuilder formatted = new StringBuilder();
        for (int i = 0; i < digits.length; i++) {
            if (digits[i] != 0) {
                formatted.append(digits[i]);
                if ((i + 1) % dividerPosition == 0 && i != digits.length - 1) {
                    formatted.append(divider);
                }
            }
        }
        return formatted.toString();
    }

    private char[] getDigitArray(Editable s, int size) {
        char[] digits = new char[size];
        int index = 0;
        for (int i = 0; i < s.length() && index < size; i++) {
            if (Character.isDigit(s.charAt(i))) {
                digits[index++] = s.charAt(i);
            }
        }
        return digits;
    }
}
