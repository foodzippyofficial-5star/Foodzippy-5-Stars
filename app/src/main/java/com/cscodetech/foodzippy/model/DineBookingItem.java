package com.cscodetech.foodzippy.model;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Locale;

public class DineBookingItem {

    private String bookingId;
    private String bookingNumber;
    private String bookingStatus;
    private String bookingStatusColor;
    private String restaurantId;
    private String restaurantName;
    private String restaurantImage;
    private String visitingDate;
    private String bookingTime;
    private String mealType;
    private int numberOfGuests;
    private String formattedTotal;
    private String timeRemainingText;
    private boolean isUpcoming;

    public static DineBookingItem fromJson(JsonObject source) {
        DineBookingItem item = new DineBookingItem();

        JsonObject restaurant = optObject(source, "restaurant");
        JsonObject bookingDetails = optObject(source, "booking_details");
        JsonObject amountDetails = optObject(source, "amount_details");
        JsonObject timingInfo = optObject(source, "timing_info");

        item.bookingId = optString(source, "booking_id");
        item.bookingNumber = optString(source, "booking_number");
        item.bookingStatus = optString(source, "booking_status");
        item.bookingStatusColor = optString(source, "booking_status_color");

        item.restaurantId = optString(restaurant, "rest_id");
        item.restaurantName = optString(restaurant, "rest_title");
        item.restaurantImage = optString(restaurant, "rest_img");

        item.visitingDate = optString(bookingDetails, "visiting_date");
        item.bookingTime = optString(bookingDetails, "booking_time");
        item.mealType = optString(bookingDetails, "meal_type");
        item.numberOfGuests = optInt(bookingDetails, "number_of_guests");

        item.formattedTotal = optString(amountDetails, "formatted_total");
        if (item.formattedTotal.isEmpty()) {
            double totalAmount = optDouble(amountDetails, "total_amount");
            if (totalAmount > 0) {
                item.formattedTotal = String.format(Locale.ENGLISH, "Rs. %.2f", totalAmount);
            }
        }

        item.timeRemainingText = optString(timingInfo, "time_remaining_text");
        item.isUpcoming = optBoolean(timingInfo, "is_upcoming");

        if (item.bookingStatus.isEmpty()) {
            item.bookingStatus = item.isUpcoming ? "Upcoming" : "Completed";
        }

        return item;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getBookingNumber() {
        return bookingNumber;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public String getBookingStatusColor() {
        return bookingStatusColor;
    }

    public String getRestaurantId() {
        return restaurantId;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public String getRestaurantImage() {
        return restaurantImage;
    }

    public String getVisitingDate() {
        return visitingDate;
    }

    public String getBookingTime() {
        return bookingTime;
    }

    public String getMealType() {
        return mealType;
    }

    public int getNumberOfGuests() {
        return numberOfGuests;
    }

    public String getFormattedTotal() {
        return formattedTotal;
    }

    public String getTimeRemainingText() {
        return timeRemainingText;
    }

    public boolean isUpcoming() {
        return isUpcoming;
    }

    private static JsonObject optObject(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key)) {
            return new JsonObject();
        }
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull() || !element.isJsonObject()) {
            return new JsonObject();
        }
        return element.getAsJsonObject();
    }

    private static String optString(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key)) {
            return "";
        }

        try {
            JsonElement element = object.get(key);
            if (element == null || element.isJsonNull()) {
                return "";
            }
            return element.getAsString().trim();
        } catch (Exception ignored) {
            return "";
        }
    }

    private static int optInt(JsonObject object, String key) {
        String value = optString(object, key);
        if (value.isEmpty()) {
            return 0;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            try {
                return (int) Double.parseDouble(value);
            } catch (NumberFormatException ignoredAgain) {
                return 0;
            }
        }
    }

    private static double optDouble(JsonObject object, String key) {
        String value = optString(object, key);
        if (value.isEmpty()) {
            return 0;
        }

        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean optBoolean(JsonObject object, String key) {
        String value = optString(object, key).toLowerCase(Locale.ENGLISH);
        return "true".equals(value) || "1".equals(value) || "yes".equals(value);
    }
}
