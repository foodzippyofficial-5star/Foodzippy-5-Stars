package com.cscodetech.eatggy.activity;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.cscodetech.eatggy.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookTableActivity extends AppCompatActivity {

    private TextView txtRestaurantName;
    private LinearLayout layoutDates;
    private TextView txtStartTime, txtEndTime, txtDuration;
    private CardView cardStartTime, cardEndTime;
    private TextView btnProceed;
    
    private int selectedGuests = 2;
    private String selectedDate = "";
    private int startHour = 17, startMinute = 30; // Default 5:30 PM
    private int endHour = 19, endMinute = 30;     // Default 7:30 PM
    
    private List<TextView> guestButtons = new ArrayList<>();
    private List<CardView> dateCards = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_table);

        initViews();
        setupGuestSelection();
        setupDateSelection();
        setupTimeSelection();
        setupListeners();
        
        // Get restaurant name from intent
        String restaurantName = getIntent().getStringExtra("restaurant_name");
        if (restaurantName != null) {
            txtRestaurantName.setText(restaurantName);
        }
        
        // Initialize time display
        updateTimeDisplay();
    }

    private void initViews() {
        ImageView imgBack = findViewById(R.id.img_back);
        imgBack.setOnClickListener(v -> finish());
        
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        layoutDates = findViewById(R.id.layout_dates);
        btnProceed = findViewById(R.id.btn_proceed);
        
        // Time selection views
        cardStartTime = findViewById(R.id.card_start_time);
        cardEndTime = findViewById(R.id.card_end_time);
        txtStartTime = findViewById(R.id.txt_start_time);
        txtEndTime = findViewById(R.id.txt_end_time);
        txtDuration = findViewById(R.id.txt_duration);
        
        // Guest buttons
        guestButtons.add(findViewById(R.id.txt_guest_1));
        guestButtons.add(findViewById(R.id.txt_guest_2));
        guestButtons.add(findViewById(R.id.txt_guest_3));
        guestButtons.add(findViewById(R.id.txt_guest_4));
        guestButtons.add(findViewById(R.id.txt_guest_5));
    }

    private void setupGuestSelection() {
        for (int i = 0; i < guestButtons.size(); i++) {
            final int guestCount = i + 1;
            TextView guestBtn = guestButtons.get(i);
            
            guestBtn.setOnClickListener(v -> {
                selectedGuests = guestCount;
                updateGuestSelection();
            });
        }
    }

    private void updateGuestSelection() {
        for (int i = 0; i < guestButtons.size(); i++) {
            TextView btn = guestButtons.get(i);
            if (i + 1 == selectedGuests) {
                btn.setBackgroundColor(Color.parseColor("#FFE5E9"));
                btn.setTextColor(Color.parseColor("#E23744"));
            } else {
                btn.setBackgroundResource(R.drawable.rounded_courner);
                btn.setTextColor(Color.parseColor("#666666"));
            }
            // Add border to all guest buttons
            btn.setBackground(createBorderBackground(
                i + 1 == selectedGuests ? Color.parseColor("#FFE5E9") : Color.WHITE,
                i + 1 == selectedGuests ? Color.parseColor("#E23744") : Color.parseColor("#DDDDDD"),
                2
            ));
        }
    }

    private void setupDateSelection() {
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.ENGLISH);
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM", Locale.ENGLISH);
        
        // Add next 7 days
        for (int i = 0; i < 7; i++) {
            String dayText = i == 0 ? "Today" : dayFormat.format(calendar.getTime());
            String dateText = dateFormat.format(calendar.getTime());
            
            CardView dateCard = createDateCard(dayText, dateText, i == 0);
            layoutDates.addView(dateCard);
            dateCards.add(dateCard);
            
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
        
        // Set first date as selected
        if (!dateCards.isEmpty()) {
            SimpleDateFormat fullDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
            selectedDate = fullDateFormat.format(Calendar.getInstance().getTime());
        }
    }

    private CardView createDateCard(String day, String date, boolean isSelected) {
        CardView card = new CardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                (int) (120 * getResources().getDisplayMetrics().density),
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, (int) (12 * getResources().getDisplayMetrics().density), 0);
        card.setLayoutParams(params);
        card.setRadius(12 * getResources().getDisplayMetrics().density);
        card.setCardElevation(2 * getResources().getDisplayMetrics().density);
        card.setCardBackgroundColor(isSelected ? Color.parseColor("#FFE5E9") : Color.WHITE);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            card.setCardBackgroundColor(Color.TRANSPARENT);
            card.setBackground(createBorderBackground(
                isSelected ? Color.parseColor("#FFE5E9") : Color.WHITE,
                isSelected ? Color.parseColor("#E23744") : Color.parseColor("#DDDDDD"),
                2
            ));
        }
        
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(
                (int) (16 * getResources().getDisplayMetrics().density),
                (int) (12 * getResources().getDisplayMetrics().density),
                (int) (16 * getResources().getDisplayMetrics().density),
                (int) (12 * getResources().getDisplayMetrics().density)
        );
        layout.setGravity(Gravity.CENTER);
        
        TextView txtDay = new TextView(this);
        txtDay.setText(day);
        txtDay.setTextSize(14);
        txtDay.setTextColor(isSelected ? Color.parseColor("#E23744") : Color.parseColor("#666666"));
        txtDay.setGravity(Gravity.CENTER);
        
        TextView txtDate = new TextView(this);
        txtDate.setText(date);
        txtDate.setTextSize(12);
        txtDate.setTextColor(isSelected ? Color.parseColor("#E23744") : Color.parseColor("#888888"));
        txtDate.setGravity(Gravity.CENTER);
        txtDate.setPadding(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
        
        layout.addView(txtDay);
        layout.addView(txtDate);
        card.addView(layout);
        
        card.setOnClickListener(v -> {
            // Update selection
            for (CardView c : dateCards) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                    c.setBackground(createBorderBackground(
                        Color.WHITE,
                        Color.parseColor("#DDDDDD"),
                        2
                    ));
                } else {
                    c.setCardBackgroundColor(Color.WHITE);
                }
                LinearLayout l = (LinearLayout) c.getChildAt(0);
                ((TextView) l.getChildAt(0)).setTextColor(Color.parseColor("#666666"));
                ((TextView) l.getChildAt(1)).setTextColor(Color.parseColor("#888888"));
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                card.setBackground(createBorderBackground(
                    Color.parseColor("#FFE5E9"),
                    Color.parseColor("#E23744"),
                    2
                ));
            } else {
                card.setCardBackgroundColor(Color.parseColor("#FFE5E9"));
            }
            LinearLayout l = (LinearLayout) card.getChildAt(0);
            ((TextView) l.getChildAt(0)).setTextColor(Color.parseColor("#E23744"));
            ((TextView) l.getChildAt(1)).setTextColor(Color.parseColor("#E23744"));
            
            selectedDate = date;
        });
        
        return card;
    }

    private void setupTimeSelection() {
        cardStartTime.setOnClickListener(v -> showStartTimePicker());
        cardEndTime.setOnClickListener(v -> showEndTimePicker());
    }

    private void showStartTimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    startHour = hourOfDay;
                    startMinute = minute;
                    
                    // Auto-adjust end time to be 2 hours after start time
                    Calendar endCal = Calendar.getInstance();
                    endCal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    endCal.set(Calendar.MINUTE, minute);
                    endCal.add(Calendar.HOUR_OF_DAY, 2); // Add 2 hours
                    
                    endHour = endCal.get(Calendar.HOUR_OF_DAY);
                    endMinute = endCal.get(Calendar.MINUTE);
                    
                    updateTimeDisplay();
                },
                startHour,
                startMinute,
                false // 12-hour format
        );
        timePickerDialog.setTitle("Select Start Time");
        timePickerDialog.show();
    }

    private void showEndTimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    // Validate that end time is after start time
                    int startTotalMinutes = startHour * 60 + startMinute;
                    int endTotalMinutes = hourOfDay * 60 + minute;
                    
                    if (endTotalMinutes <= startTotalMinutes) {
                        Toast.makeText(this, "End time must be after start time", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    endHour = hourOfDay;
                    endMinute = minute;
                    updateTimeDisplay();
                },
                endHour,
                endMinute,
                false // 12-hour format
        );
        timePickerDialog.setTitle("Select End Time");
        timePickerDialog.show();
    }

    private void updateTimeDisplay() {
        // Format start time
        String startTimeStr = formatTime(startHour, startMinute);
        txtStartTime.setText(startTimeStr);
        
        // Format end time
        String endTimeStr = formatTime(endHour, endMinute);
        txtEndTime.setText(endTimeStr);
        
        // Calculate and display duration
        int durationMinutes = (endHour * 60 + endMinute) - (startHour * 60 + startMinute);
        int hours = durationMinutes / 60;
        int minutes = durationMinutes % 60;
        
        String durationStr;
        if (minutes == 0) {
            durationStr = hours == 1 ? "Duration: 1 hour" : "Duration: " + hours + " hours";
        } else {
            durationStr = "Duration: " + hours + "h " + minutes + "m";
        }
        txtDuration.setText(durationStr);
    }

    private String formatTime(int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);
        return timeFormat.format(calendar.getTime());
    }

    private void setupTimeSlots() {
        // Removed - time slots are now handled by time pickers
    }

    private CardView createTimeSlotCard(String time, String offer) {
        // Removed - time slots are now handled by time pickers
        return null;
    }

    private android.graphics.drawable.GradientDrawable createBorderBackground(int fillColor, int strokeColor, int strokeWidth) {
        android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
        drawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        drawable.setColor(fillColor);
        drawable.setStroke((int) (strokeWidth * getResources().getDisplayMetrics().density), strokeColor);
        drawable.setCornerRadius(8 * getResources().getDisplayMetrics().density);
        return drawable;
    }

    private void setupListeners() {
        btnProceed.setOnClickListener(v -> {
            if (selectedDate.isEmpty()) {
                Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Navigate to Bill Details screen
            Intent intent = new Intent(BookTableActivity.this, BillDetailsActivity.class);
            intent.putExtra("restaurant_name", txtRestaurantName.getText().toString());
            intent.putExtra("number_of_guests", selectedGuests);
            intent.putExtra("selected_date", selectedDate);
            intent.putExtra("start_time", formatTime(startHour, startMinute));
            intent.putExtra("end_time", formatTime(endHour, endMinute));
            startActivity(intent);
        });
    }
}
