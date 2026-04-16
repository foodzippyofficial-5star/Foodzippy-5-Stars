package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import com.facebook.shimmer.ShimmerFrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.TimeSlotAdapter;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookTableActivity extends AppCompatActivity implements TimeSlotAdapter.OnTimeSlotClickListener {

    private static final String TAG = "BookTableActivity";

    private TextView txtRestaurantName;
    private LinearLayout layoutGuests, layoutDates;
    private TextView tabLunch, tabDinner;
    private RecyclerView recyclerTimeSlots;
    private ShimmerFrameLayout shimmerLoading;
    private TextView txtNoSlots;
    private TextView btnProceed;

    private int selectedGuests = 2;
    private int maxGuests = 12;
    private String selectedDate = "";
    private String selectedDateDisplay = "";
    private boolean isLunchSelected = true;

    private String restaurantId = "";
    private String restaurantName = "";

    // Settings from API
    private String lunchStartTime = "12:00:00";
    private String lunchEndTime = "15:30:00";
    private double lunchPerGuestAmount = 0;

    private String dinnerStartTime = "19:00:00";
    private String dinnerEndTime = "23:00:00";
    private double dinnerPerGuestAmount = 0;

    private int advanceBookingDays = 30;
    private String offerText = "20% off"; // Default offer text

    private List<TextView> guestButtons = new ArrayList<>();
    private List<View> dateCards = new ArrayList<>();
    private TimeSlotAdapter timeSlotAdapter;
    private List<TimeSlotAdapter.TimeSlot> timeSlotList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_table);

        getIntentData();
        initViews();
        setupClickListeners();
        
        // Fetch dine-in settings from API
        fetchDineSettings();
    }

    private void getIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            restaurantName = intent.getStringExtra("restaurant_name");
            if (restaurantName == null) restaurantName = "Restaurant";

            restaurantId = intent.getStringExtra("rest_id");
            if (restaurantId == null) restaurantId = "";
        }
    }

    private void initViews() {
        ImageView imgBack = findViewById(R.id.img_back);
        imgBack.setOnClickListener(v -> finish());

        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtRestaurantName.setText(restaurantName);

        layoutGuests = findViewById(R.id.layout_guests);
        layoutDates = findViewById(R.id.layout_dates);

        tabLunch = findViewById(R.id.tab_lunch);
        tabDinner = findViewById(R.id.tab_dinner);

        recyclerTimeSlots = findViewById(R.id.recycler_time_slots);
        shimmerLoading = findViewById(R.id.shimmer_loading);
        txtNoSlots = findViewById(R.id.txt_no_slots);
        btnProceed = findViewById(R.id.btn_proceed);

        // Setup RecyclerView with GridLayoutManager (4 columns)
        GridLayoutManager layoutManager = new GridLayoutManager(this, 4);
        recyclerTimeSlots.setLayoutManager(layoutManager);
        timeSlotAdapter = new TimeSlotAdapter(this, timeSlotList, this);
        recyclerTimeSlots.setAdapter(timeSlotAdapter);

        // Initially disable proceed button
        updateProceedButtonState(false);
    }

    private void setupClickListeners() {
        // Tab click listeners
        tabLunch.setOnClickListener(v -> {
            if (!isLunchSelected) {
                isLunchSelected = true;
                updateTabSelection();
                generateTimeSlots();
            }
        });

        tabDinner.setOnClickListener(v -> {
            if (isLunchSelected) {
                isLunchSelected = false;
                updateTabSelection();
                generateTimeSlots();
            }
        });

        // Proceed button click
        btnProceed.setOnClickListener(v -> {
            if (validateSelection()) {
                proceedToNextScreen();
            }
        });
    }

    private void fetchDineSettings() {
        // show shimmer
        if (shimmerLoading != null) {
            shimmerLoading.setVisibility(View.VISIBLE);
            shimmerLoading.startShimmer();
        }
        recyclerTimeSlots.setVisibility(View.GONE);
        txtNoSlots.setVisibility(View.GONE);

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("rest_id", restaurantId);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            UserService userService = APIClient.getInterface();
            Call<JsonObject> call = userService.getDineSettings(requestBody);

            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (shimmerLoading != null) {
                        shimmerLoading.stopShimmer();
                        shimmerLoading.setVisibility(View.GONE);
                    }

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject responseBody = response.body();
                            Log.d(TAG, "API Response: " + responseBody.toString());

                            if (responseBody.has("ResponseCode") && 
                                responseBody.get("ResponseCode").getAsString().equals("200")) {

                                JsonObject settingsData = responseBody.getAsJsonObject("SettingsData");
                                parseSettingsData(settingsData);

                                // Setup UI after getting settings
                                setupGuestSelection();
                                setupDateSelection();
                                updateTabSelection();
                                generateTimeSlots();

                            } else {
                                showError("Failed to load settings");
                                setupDefaultUI();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing response: " + e.getMessage());
                            showError("Error parsing settings");
                            setupDefaultUI();
                        }
                    } else {
                        showError("Failed to load settings");
                        setupDefaultUI();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    if (shimmerLoading != null) {
                        shimmerLoading.stopShimmer();
                        shimmerLoading.setVisibility(View.GONE);
                    }
                    Log.e(TAG, "API call failed: " + t.getMessage());
                    showError("Network error. Using default settings.");
                    setupDefaultUI();
                }
            });

        } catch (Exception e) {
            if (shimmerLoading != null) {
                shimmerLoading.stopShimmer();
                shimmerLoading.setVisibility(View.GONE);
            }
            Log.e(TAG, "Error creating request: " + e.getMessage());
            setupDefaultUI();
        }
    }

    private void parseSettingsData(JsonObject settingsData) {
        try {
            // Parse booking settings
            if (settingsData.has("booking_settings")) {
                JsonObject bookingSettings = settingsData.getAsJsonObject("booking_settings");
                if (bookingSettings.has("max_guests_per_booking")) {
                    maxGuests = bookingSettings.get("max_guests_per_booking").getAsInt();
                }
                if (bookingSettings.has("advance_booking_days")) {
                    advanceBookingDays = bookingSettings.get("advance_booking_days").getAsInt();
                }
            }

            // Parse time_slots
            if (settingsData.has("time_slots")) {
                JsonObject timeSlots = settingsData.getAsJsonObject("time_slots");

                // Lunch settings
                if (timeSlots.has("lunch")) {
                    JsonObject lunch = timeSlots.getAsJsonObject("lunch");
                    if (lunch.has("start_time")) {
                        lunchStartTime = lunch.get("start_time").getAsString();
                    }
                    if (lunch.has("end_time")) {
                        lunchEndTime = lunch.get("end_time").getAsString();
                    }
                    if (lunch.has("per_guest_amount")) {
                        lunchPerGuestAmount = lunch.get("per_guest_amount").getAsDouble();
                    }
                }

                // Dinner settings
                if (timeSlots.has("dinner")) {
                    JsonObject dinner = timeSlots.getAsJsonObject("dinner");
                    if (dinner.has("start_time")) {
                        dinnerStartTime = dinner.get("start_time").getAsString();
                    }
                    if (dinner.has("end_time")) {
                        dinnerEndTime = dinner.get("end_time").getAsString();
                    }
                    if (dinner.has("per_guest_amount")) {
                        dinnerPerGuestAmount = dinner.get("per_guest_amount").getAsDouble();
                    }
                }
            }

            // Also check lunch_settings and dinner_settings for backward compatibility
            if (settingsData.has("lunch_settings")) {
                JsonObject lunchSettings = settingsData.getAsJsonObject("lunch_settings");
                if (lunchSettings.has("per_guest_amount")) {
                    lunchPerGuestAmount = lunchSettings.get("per_guest_amount").getAsDouble();
                }
            }

            if (settingsData.has("dinner_settings")) {
                JsonObject dinnerSettings = settingsData.getAsJsonObject("dinner_settings");
                if (dinnerSettings.has("per_guest_amount")) {
                    dinnerPerGuestAmount = dinnerSettings.get("per_guest_amount").getAsDouble();
                }
            }

            Log.d(TAG, "Parsed settings - Max guests: " + maxGuests + 
                    ", Lunch: " + lunchStartTime + "-" + lunchEndTime + " (₹" + lunchPerGuestAmount + ")" +
                    ", Dinner: " + dinnerStartTime + "-" + dinnerEndTime + " (₹" + dinnerPerGuestAmount + ")");

        } catch (Exception e) {
            Log.e(TAG, "Error parsing settings data: " + e.getMessage());
        }
    }

    private void setupDefaultUI() {
        // Setup UI with default values
        setupGuestSelection();
        setupDateSelection();
        updateTabSelection();
        generateTimeSlots();
    }

    private void setupGuestSelection() {
        layoutGuests.removeAllViews();
        guestButtons.clear();

        int guestCount = Math.min(maxGuests, 6); // Show max 6 buttons, rest can be scrolled

        for (int i = 1; i <= maxGuests; i++) {
            TextView guestBtn = createGuestButton(i);
            layoutGuests.addView(guestBtn);
            guestButtons.add(guestBtn);
        }

        updateGuestSelection();
    }

    private TextView createGuestButton(int guestNumber) {
        TextView textView = new TextView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                (int) (60 * getResources().getDisplayMetrics().density),
                (int) (50 * getResources().getDisplayMetrics().density)
        );
        params.setMargins(0, 0, (int) (8 * getResources().getDisplayMetrics().density), 0);
        textView.setLayoutParams(params);
        textView.setText(String.valueOf(guestNumber));
        textView.setTextSize(16);
        textView.setGravity(Gravity.CENTER);

        final int guest = guestNumber;
        textView.setOnClickListener(v -> {
            selectedGuests = guest;
            updateGuestSelection();
        });

        return textView;
    }

    private void updateGuestSelection() {
        for (int i = 0; i < guestButtons.size(); i++) {
            TextView btn = guestButtons.get(i);
            if (i + 1 == selectedGuests) {
                btn.setBackgroundResource(R.drawable.guest_selected_bg);
                btn.setTextColor(Color.parseColor("#E23744"));
            } else {
                btn.setBackgroundResource(R.drawable.guest_unselected_bg);
                btn.setTextColor(Color.parseColor("#666666"));
            }
        }
    }

    private void setupDateSelection() {
        layoutDates.removeAllViews();
        dateCards.clear();

        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat dayOfWeekFormat = new SimpleDateFormat("EEE", Locale.ENGLISH);
        SimpleDateFormat dayFormat = new SimpleDateFormat("dd", Locale.ENGLISH);
        SimpleDateFormat fullDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);

        // Add dates based on advance_booking_days
        int daysToShow = Math.min(advanceBookingDays, 14); // Show max 14 days in scroll

        for (int i = 0; i < daysToShow; i++) {
            String dayText = dayFormat.format(calendar.getTime());
            String dayOfWeek = i == 0 ? "Today" : dayOfWeekFormat.format(calendar.getTime());
            String fullDate = fullDateFormat.format(calendar.getTime());

            View dateCard = createDateCard(dayText, dayOfWeek, fullDate, i == 0);
            layoutDates.addView(dateCard);
            dateCards.add(dateCard);

            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Set first date as selected
        Calendar today = Calendar.getInstance();
        selectedDate = fullDateFormat.format(today.getTime());
        selectedDateDisplay = dayFormat.format(today.getTime()) + " " + 
                new SimpleDateFormat("MMM", Locale.ENGLISH).format(today.getTime());
    }

    private View createDateCard(String day, String dayOfWeek, String fullDate, boolean isSelected) {
        LinearLayout card = new LinearLayout(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                (int) (80 * getResources().getDisplayMetrics().density),
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, (int) (12 * getResources().getDisplayMetrics().density), 0);
        card.setLayoutParams(params);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(
                (int) (8 * getResources().getDisplayMetrics().density),
                (int) (12 * getResources().getDisplayMetrics().density),
                (int) (8 * getResources().getDisplayMetrics().density),
                (int) (8 * getResources().getDisplayMetrics().density)
        );
        card.setTag(fullDate);

        // Day number
        TextView txtDay = new TextView(this);
        txtDay.setText(day);
        txtDay.setTextSize(18);
        txtDay.setGravity(Gravity.CENTER);
        txtDay.setTag("day");

        // Day of week
        TextView txtDayOfWeek = new TextView(this);
        txtDayOfWeek.setText(dayOfWeek);
        txtDayOfWeek.setTextSize(12);
        txtDayOfWeek.setGravity(Gravity.CENTER);
        txtDayOfWeek.setTag("dayOfWeek");

        // Offer badge
        TextView txtOffer = new TextView(this);
        txtOffer.setText(offerText);
        txtOffer.setTextSize(10);
        txtOffer.setTextColor(Color.WHITE);
        txtOffer.setGravity(Gravity.CENTER);
        txtOffer.setPadding(
                (int) (8 * getResources().getDisplayMetrics().density),
                (int) (2 * getResources().getDisplayMetrics().density),
                (int) (8 * getResources().getDisplayMetrics().density),
                (int) (2 * getResources().getDisplayMetrics().density)
        );
        
        GradientDrawable offerBg = new GradientDrawable();
        offerBg.setColor(Color.parseColor("#1B5E20"));
        offerBg.setCornerRadius(10 * getResources().getDisplayMetrics().density);
        txtOffer.setBackground(offerBg);
        txtOffer.setTag("offer");

        LinearLayout.LayoutParams offerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        offerParams.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
        txtOffer.setLayoutParams(offerParams);

        card.addView(txtDay);
        card.addView(txtDayOfWeek);
        card.addView(txtOffer);

        updateDateCardStyle(card, txtDay, txtDayOfWeek, isSelected);

        card.setOnClickListener(v -> {
            // Deselect all
            for (View c : dateCards) {
                LinearLayout cardLayout = (LinearLayout) c;
                TextView dayView = cardLayout.findViewWithTag("day");
                TextView dayOfWeekView = cardLayout.findViewWithTag("dayOfWeek");
                updateDateCardStyle(cardLayout, dayView, dayOfWeekView, false);
            }

            // Select current
            updateDateCardStyle(card, txtDay, txtDayOfWeek, true);
            selectedDate = fullDate;

            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
                SimpleDateFormat outputFormat = new SimpleDateFormat("dd MMM", Locale.ENGLISH);
                Date date = inputFormat.parse(fullDate);
                selectedDateDisplay = outputFormat.format(date);
            } catch (ParseException e) {
                selectedDateDisplay = day;
            }

            // Refresh slots so today's past times are disabled correctly.
            generateTimeSlots();
            updateProceedButtonState(false);
        });

        return card;
    }

    private void updateDateCardStyle(LinearLayout card, TextView txtDay, TextView txtDayOfWeek, boolean isSelected) {
        if (isSelected) {
            card.setBackgroundResource(R.drawable.date_selected_bg);
            txtDay.setTextColor(Color.parseColor("#E23744"));
            txtDayOfWeek.setTextColor(Color.parseColor("#E23744"));
        } else {
            card.setBackgroundResource(R.drawable.date_unselected_bg);
            txtDay.setTextColor(Color.parseColor("#333333"));
            txtDayOfWeek.setTextColor(Color.parseColor("#666666"));
        }
    }

    private void updateTabSelection() {
        if (isLunchSelected) {
            tabLunch.setBackgroundResource(R.drawable.tab_selected_bg);
            tabLunch.setTextColor(Color.WHITE);
            tabDinner.setBackgroundColor(Color.TRANSPARENT);
            tabDinner.setTextColor(Color.parseColor("#666666"));
        } else {
            tabDinner.setBackgroundResource(R.drawable.tab_selected_bg);
            tabDinner.setTextColor(Color.WHITE);
            tabLunch.setBackgroundColor(Color.TRANSPARENT);
            tabLunch.setTextColor(Color.parseColor("#666666"));
        }

        // Clear time slot selection when switching tabs
        if (timeSlotAdapter != null) {
            timeSlotAdapter.clearSelection();
        }
        updateProceedButtonState(false);
    }

    private void generateTimeSlots() {
        timeSlotList.clear();

        String startTime = isLunchSelected ? lunchStartTime : dinnerStartTime;
        String endTime = isLunchSelected ? lunchEndTime : dinnerEndTime;
        double perGuestAmount = isLunchSelected ? lunchPerGuestAmount : dinnerPerGuestAmount;

        try {
            SimpleDateFormat timeFormat24 = new SimpleDateFormat("HH:mm:ss", Locale.ENGLISH);
            SimpleDateFormat timeFormat12 = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);

            Date startDate = timeFormat24.parse(startTime);
            Date endDate = timeFormat24.parse(endTime);

            Calendar slotCalendar = Calendar.getInstance();
            slotCalendar.setTime(startDate);

            Calendar endCalendar = Calendar.getInstance();
            endCalendar.setTime(endDate);

            // Generate slots every 30 minutes
            while (slotCalendar.before(endCalendar) || slotCalendar.equals(endCalendar)) {
                String time24 = timeFormat24.format(slotCalendar.getTime());
                String time12 = timeFormat12.format(slotCalendar.getTime());

                TimeSlotAdapter.TimeSlot slot = new TimeSlotAdapter.TimeSlot(
                        time24,
                        time12,
                        offerText,
                        perGuestAmount
                );

                    // Disable slots that are behind current time when selected date is today.
                    slot.setEnabled(!isTimeSlotInPastForToday(time24));
                timeSlotList.add(slot);

                // Add 30 minutes
                slotCalendar.add(Calendar.MINUTE, 30);
            }

            if (timeSlotList.isEmpty()) {
                recyclerTimeSlots.setVisibility(View.GONE);
                txtNoSlots.setVisibility(View.VISIBLE);
            } else {
                recyclerTimeSlots.setVisibility(View.VISIBLE);
                txtNoSlots.setVisibility(View.GONE);
                timeSlotAdapter.updateTimeSlots(timeSlotList);
            }

        } catch (ParseException e) {
            Log.e(TAG, "Error parsing time: " + e.getMessage());
            recyclerTimeSlots.setVisibility(View.GONE);
            txtNoSlots.setVisibility(View.VISIBLE);
        }
    }

    private boolean isTimeSlotInPastForToday(String slotTime24) {
        if (!isTodaySelectedDate()) {
            return false;
        }

        try {
            SimpleDateFormat timeFormat24 = new SimpleDateFormat("HH:mm:ss", Locale.ENGLISH);
            Date slotTime = timeFormat24.parse(slotTime24);
            if (slotTime == null) {
                return false;
            }

            Calendar now = Calendar.getInstance();
            Calendar slotCalendar = Calendar.getInstance();
            slotCalendar.set(Calendar.YEAR, now.get(Calendar.YEAR));
            slotCalendar.set(Calendar.MONTH, now.get(Calendar.MONTH));
            slotCalendar.set(Calendar.DAY_OF_MONTH, now.get(Calendar.DAY_OF_MONTH));

            Calendar parsedTime = Calendar.getInstance();
            parsedTime.setTime(slotTime);
            slotCalendar.set(Calendar.HOUR_OF_DAY, parsedTime.get(Calendar.HOUR_OF_DAY));
            slotCalendar.set(Calendar.MINUTE, parsedTime.get(Calendar.MINUTE));
            slotCalendar.set(Calendar.SECOND, parsedTime.get(Calendar.SECOND));
            slotCalendar.set(Calendar.MILLISECOND, 0);

            return slotCalendar.before(now);
        } catch (Exception e) {
            Log.e(TAG, "Unable to compare slot time: " + slotTime24 + " error=" + e.getMessage());
            return false;
        }
    }

    private boolean isTodaySelectedDate() {
        if (selectedDate == null || selectedDate.trim().isEmpty()) {
            return false;
        }
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        return today.equals(selectedDate);
    }

    @Override
    public void onTimeSlotClick(TimeSlotAdapter.TimeSlot timeSlot, int position) {
        updateProceedButtonState(true);
        Log.d(TAG, "Selected time slot: " + timeSlot.getDisplayTime() + 
                " (₹" + timeSlot.getPerGuestAmount() + " per guest)");
    }

    private void updateProceedButtonState(boolean enabled) {
        if (enabled) {
            btnProceed.setBackgroundResource(R.drawable.rounded_button_primary);
            btnProceed.setEnabled(true);
        } else {
            btnProceed.setBackgroundResource(R.drawable.rounded_button_gray);
            btnProceed.setEnabled(false);
        }
    }

    private boolean validateSelection() {
        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
            return false;
        }

        TimeSlotAdapter.TimeSlot selectedSlot = timeSlotAdapter.getSelectedTimeSlot();
        if (selectedSlot == null) {
            Toast.makeText(this, "Please select a time slot", Toast.LENGTH_SHORT).show();
            return false;
        }

        return true;
    }

    private void proceedToNextScreen() {
        TimeSlotAdapter.TimeSlot selectedSlot = timeSlotAdapter.getSelectedTimeSlot();
        if (selectedSlot == null) return;

        double perGuestAmount = selectedSlot.getPerGuestAmount();
        double totalAmount = perGuestAmount * selectedGuests;

        // Navigate to Bill Details screen
        Intent intent = new Intent(BookTableActivity.this, BillDetailsActivity.class);
        intent.putExtra("restaurant_name", restaurantName);
        intent.putExtra("rest_id", restaurantId);
        intent.putExtra("number_of_guests", selectedGuests);
        intent.putExtra("selected_date", selectedDate);
        intent.putExtra("selected_date_display", selectedDateDisplay);
        intent.putExtra("selected_time", selectedSlot.getDisplayTime());
        intent.putExtra("meal_type", isLunchSelected ? "Lunch" : "Dinner");
        intent.putExtra("per_guest_amount", perGuestAmount);
        intent.putExtra("total_amount", totalAmount);
        startActivity(intent);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
