package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;

public class ChatActivity extends AppCompatActivity {

    private LinearLayout chatContainer;
    private ScrollView chatScroll;
    private EditText inputMessage;
    private ImageView btnSend;
    private ImageView imgBack;
    private LinearLayout inputSection;
    private int questionCount = 0;
    private static final int QUESTIONS_BEFORE_SOMETHING_ELSE = 3;

    private static final String[] CHATBOT_QUESTIONS = {
        "What are the delivery charges?",
        "Can I track my order?",
        "Do you offer vegetarian options?",
        "What is the minimum order value?",
        "How long is the delivery time?",
        "Can I cancel my order?",
        "Do you have daily offers?"
    };

    private static final String[] CHATBOT_ANSWERS = {
        "Delivery charges depend on your location and restaurant. Typically, it ranges from ₹20 to ₹100. Check during checkout for exact charges.",
        "Yes! You can track your order in real-time. Go to 'Your Orders' and tap on the order to see live location tracking.",
        "We have thousands of vegetarian restaurants and dishes. You can filter by 'Veg' in the restaurant list.",
        "The minimum order value varies by restaurant, usually between ₹100-₹200. You'll see this during checkout.",
        "Most restaurants deliver within 30-45 minutes. You can see the estimated time before placing your order.",
        "You can cancel your order within 1 minute of placing it. After that, contact the restaurant directly.",
        "Yes! Check out the 'Offers' section to see daily deals and discounts from your favorite restaurants."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        initViews();
        setupClickListeners();
        displayInitialQuestions();
    }

    private void initViews() {
        chatContainer = findViewById(R.id.chat_container);
        chatScroll = findViewById(R.id.chat_scroll);
        inputMessage = findViewById(R.id.input_message);
        btnSend = findViewById(R.id.btn_send);
        imgBack = findViewById(R.id.img_back);
        inputSection = findViewById(R.id.input_section);
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void displayInitialQuestions() {
        chatContainer.post(this::displayQuestionButtons);
    }

    private void displayQuestionButtons() {
        LinearLayout buttonContainer = new LinearLayout(this);
        LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        containerParams.topMargin = 8;
        containerParams.bottomMargin = 12;
        buttonContainer.setLayoutParams(containerParams);
        buttonContainer.setOrientation(LinearLayout.VERTICAL);
        buttonContainer.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        buttonContainer.setPadding(8, 6, 8, 6);

        for (int i = 0; i < CHATBOT_QUESTIONS.length; i++) {
            TextView questionBtn = createQuestionButton(CHATBOT_QUESTIONS[i], i);
            buttonContainer.addView(questionBtn);
        }

        chatContainer.addView(buttonContainer);
        scrollToBottom();
    }

    private TextView createQuestionButton(String question, int index) {
        TextView btnQuestion = new TextView(this);
        btnQuestion.setText(question);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 10;
        params.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        btnQuestion.setLayoutParams(params);
        btnQuestion.setBackgroundResource(R.drawable.chat_question_btn_bg);
        btnQuestion.setTextColor(getResources().getColor(R.color.chat_ai_button_text));
        btnQuestion.setTextSize(13);
        btnQuestion.setPadding(20, 12, 20, 12);
        btnQuestion.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.85f));

        btnQuestion.setOnClickListener(v -> {
            onQuestionSelected(question, CHATBOT_ANSWERS[index]);
        });

        return btnQuestion;
    }

    private void onQuestionSelected(String question, String answer) {
        addUserMessage(question);
        questionCount++;

        addBotMessageWithAnimation(answer);

        if (questionCount >= QUESTIONS_BEFORE_SOMETHING_ELSE) {
            displaySomethingElseOption();
        } else {
            displayQuestionButtons();
        }
    }

    private void addUserMessage(String message) {
        LinearLayout messageRow = new LinearLayout(this);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = 8;
        rowParams.bottomMargin = 8;
        messageRow.setLayoutParams(rowParams);
        messageRow.setOrientation(LinearLayout.HORIZONTAL);
        messageRow.setGravity(android.view.Gravity.END);
        messageRow.setPaddingRelative(60, 0, 12, 0);

        TextView msgText = new TextView(this);
        msgText.setText(message);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        msgParams.gravity = android.view.Gravity.CENTER_VERTICAL;
        msgText.setLayoutParams(msgParams);
        msgText.setBackgroundResource(R.drawable.chat_user_message_bg);
        msgText.setTextColor(getResources().getColor(R.color.white));
        msgText.setTextSize(14);
        msgText.setPadding(16, 12, 16, 12);
        msgText.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.7f));

        messageRow.addView(msgText);
        chatContainer.addView(messageRow);
        scrollToBottom();
    }

    private void addBotMessage(String message) {
        LinearLayout messageRow = new LinearLayout(this);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = 8;
        rowParams.bottomMargin = 8;
        messageRow.setLayoutParams(rowParams);
        messageRow.setOrientation(LinearLayout.HORIZONTAL);
        messageRow.setGravity(android.view.Gravity.START);
        messageRow.setPaddingRelative(12, 0, 60, 0);

        TextView msgText = new TextView(this);
        msgText.setText(message);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        msgParams.gravity = android.view.Gravity.CENTER_VERTICAL;
        msgText.setLayoutParams(msgParams);
        msgText.setBackgroundResource(R.drawable.chat_bot_message_bg);
        msgText.setTextColor(getResources().getColor(R.color.black));
        msgText.setTextSize(14);
        msgText.setPadding(16, 12, 16, 12);
        msgText.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.7f));

        messageRow.addView(msgText);
        chatContainer.addView(messageRow);
        scrollToBottom();
    }

    private void addBotMessageWithAnimation(String message) {
        LinearLayout messageRow = new LinearLayout(this);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = 8;
        rowParams.bottomMargin = 8;
        messageRow.setLayoutParams(rowParams);
        messageRow.setOrientation(LinearLayout.HORIZONTAL);
        messageRow.setGravity(android.view.Gravity.START);
        messageRow.setPaddingRelative(12, 0, 60, 0);

        TextView msgText = new TextView(this);
        msgText.setText(message);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        msgParams.gravity = android.view.Gravity.CENTER_VERTICAL;
        msgText.setLayoutParams(msgParams);
        msgText.setBackgroundResource(R.drawable.chat_bot_message_bg);
        msgText.setTextColor(getResources().getColor(R.color.black));
        msgText.setTextSize(14);
        msgText.setPadding(16, 12, 16, 12);
        msgText.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.7f));
        msgText.setAlpha(0f);

        messageRow.addView(msgText);
        chatContainer.addView(messageRow);

        msgText.animate()
                .alpha(1f)
                .setDuration(500)
                .start();

        scrollToBottom();
    }

    private void displaySomethingElseOption() {
        LinearLayout buttonContainer = new LinearLayout(this);
        buttonContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        buttonContainer.setOrientation(LinearLayout.VERTICAL);
        buttonContainer.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        buttonContainer.setPadding(8, 6, 8, 6);

        TextView somethingElseBtn = new TextView(this);
        somethingElseBtn.setText("Something else? 💬");
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = 10;
        params.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        somethingElseBtn.setLayoutParams(params);
        somethingElseBtn.setBackgroundResource(R.drawable.chat_question_btn_bg);
        somethingElseBtn.setTextColor(getResources().getColor(R.color.chat_ai_button_text));
        somethingElseBtn.setTextSize(13);
        somethingElseBtn.setPadding(20, 12, 20, 12);
        somethingElseBtn.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.85f));

        somethingElseBtn.setOnClickListener(v -> {
            addUserMessage("Something else?");
            addBotMessageWithAnimation("Please describe your issue or question, and our support team will help you soon!");
            inputSection.setVisibility(View.VISIBLE);
        });

        buttonContainer.addView(somethingElseBtn);
        chatContainer.addView(buttonContainer);
        scrollToBottom();
    }

    private void sendMessage() {
        String message = inputMessage.getText().toString().trim();
        if (!message.isEmpty()) {
            addUserMessage(message);
            addBotMessageWithAnimation("Thank you for your message! Our support team will get back to you shortly. 🙏");
            inputMessage.setText("");
            inputMessage.requestFocus();
        }
    }

    private void scrollToBottom() {
        chatScroll.post(() -> chatScroll.fullScroll(ScrollView.FOCUS_DOWN));
    }
}
