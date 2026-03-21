package com.cscodetech.foodzippy.model.subscription;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class ActiveSubscription implements Serializable {
    
    @SerializedName("order_id")
    private String orderId;
    
    @SerializedName("subscription_id")
    private String subscriptionId;
    
    @SerializedName("plan_title")
    private String planTitle;
    
    @SerializedName("plan_description")
    private String planDescription;
    
    @SerializedName("plan_days")
    private String planDays;
    
    @SerializedName("restaurant")
    private Restaurant restaurant;
    
    @SerializedName("start_date")
    private String startDate;
    
    @SerializedName("start_date_formatted")
    private String startDateFormatted;
    
    @SerializedName("end_date")
    private String endDate;
    
    @SerializedName("end_date_formatted")
    private String endDateFormatted;
    
    @SerializedName("days_remaining")
    private int daysRemaining;
    
    @SerializedName("amount")
    private String amount;
    
    @SerializedName("per_day_price")
    private String perDayPrice;
    
    @SerializedName("payment_method")
    private String paymentMethod;
    
    @SerializedName("transaction_no")
    private String transactionNo;
    
    @SerializedName("status")
    private String status;
    
    @SerializedName("created_at")
    private String createdAt;
    
    @SerializedName("statistics")
    private Statistics statistics;
    
    @SerializedName("today_meals")
    private List<DailyMeal> todayMeals;
    
    @SerializedName("has_today_meals")
    private boolean hasTodayMeals;
    
    @SerializedName("total_today_meals")
    private int totalTodayMeals;
    
    @SerializedName("today_delivery")
    private DailyMeal todayDelivery;
    
    @SerializedName("next_delivery")
    private DailyMeal nextDelivery;
    
    @SerializedName("total_pending_holidays")
    private int totalPendingHolidays;
    
    @SerializedName("daily_schedule")
    private List<DailyMeal> dailySchedule;

    // Getters and Setters
    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getSubscriptionId() {
        return subscriptionId;
    }

    public void setSubscriptionId(String subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public String getPlanTitle() {
        return planTitle;
    }

    public void setPlanTitle(String planTitle) {
        this.planTitle = planTitle;
    }

    public String getPlanDescription() {
        return planDescription;
    }

    public void setPlanDescription(String planDescription) {
        this.planDescription = planDescription;
    }

    public String getPlanDays() {
        return planDays;
    }

    public void setPlanDays(String planDays) {
        this.planDays = planDays;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public void setRestaurant(Restaurant restaurant) {
        this.restaurant = restaurant;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getStartDateFormatted() {
        return startDateFormatted;
    }

    public void setStartDateFormatted(String startDateFormatted) {
        this.startDateFormatted = startDateFormatted;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public String getEndDateFormatted() {
        return endDateFormatted;
    }

    public void setEndDateFormatted(String endDateFormatted) {
        this.endDateFormatted = endDateFormatted;
    }

    public int getDaysRemaining() {
        return daysRemaining;
    }

    public void setDaysRemaining(int daysRemaining) {
        this.daysRemaining = daysRemaining;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public String getPerDayPrice() {
        return perDayPrice;
    }

    public void setPerDayPrice(String perDayPrice) {
        this.perDayPrice = perDayPrice;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getTransactionNo() {
        return transactionNo;
    }

    public void setTransactionNo(String transactionNo) {
        this.transactionNo = transactionNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public Statistics getStatistics() {
        return statistics;
    }

    public void setStatistics(Statistics statistics) {
        this.statistics = statistics;
    }
    
    public List<DailyMeal> getTodayMeals() {
        return todayMeals;
    }

    public void setTodayMeals(List<DailyMeal> todayMeals) {
        this.todayMeals = todayMeals;
    }
    
    public boolean isHasTodayMeals() {
        return hasTodayMeals;
    }

    public void setHasTodayMeals(boolean hasTodayMeals) {
        this.hasTodayMeals = hasTodayMeals;
    }
    
    public int getTotalTodayMeals() {
        return totalTodayMeals;
    }

    public void setTotalTodayMeals(int totalTodayMeals) {
        this.totalTodayMeals = totalTodayMeals;
    }

    public DailyMeal getTodayDelivery() {
        return todayDelivery;
    }

    public void setTodayDelivery(DailyMeal todayDelivery) {
        this.todayDelivery = todayDelivery;
    }

    public DailyMeal getNextDelivery() {
        return nextDelivery;
    }

    public void setNextDelivery(DailyMeal nextDelivery) {
        this.nextDelivery = nextDelivery;
    }

    public int getTotalPendingHolidays() {
        return totalPendingHolidays;
    }

    public void setTotalPendingHolidays(int totalPendingHolidays) {
        this.totalPendingHolidays = totalPendingHolidays;
    }

    public List<DailyMeal> getDailySchedule() {
        return dailySchedule;
    }

    public void setDailySchedule(List<DailyMeal> dailySchedule) {
        this.dailySchedule = dailySchedule;
    }

    // Inner class for Restaurant
    public static class Restaurant implements Serializable {
        @SerializedName("id")
        private String id;
        
        @SerializedName("name")
        private String name;
        
        @SerializedName("image")
        private String image;
        
        @SerializedName("address")
        private String address;
        
        @SerializedName("mobile")
        private String mobile;
        
        @SerializedName("latitude")
        private String latitude;
        
        @SerializedName("longitude")
        private String longitude;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getImage() {
            return image;
        }

        public void setImage(String image) {
            this.image = image;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getMobile() {
            return mobile;
        }

        public void setMobile(String mobile) {
            this.mobile = mobile;
        }

        public String getLatitude() {
            return latitude;
        }

        public void setLatitude(String latitude) {
            this.latitude = latitude;
        }

        public String getLongitude() {
            return longitude;
        }

        public void setLongitude(String longitude) {
            this.longitude = longitude;
        }
    }

    // Inner class for Statistics
    public static class Statistics implements Serializable {
        @SerializedName("total_deliveries")
        private int totalDeliveries;
        
        @SerializedName("completed_deliveries")
        private int completedDeliveries;
        
        @SerializedName("upcoming_deliveries")
        private int upcomingDeliveries;
        
        @SerializedName("holiday_deliveries")
        private int holidayDeliveries;
        
        @SerializedName("total_holidays")
        private int totalHolidays;
        
        @SerializedName("progress_percentage")
        private int progressPercentage;

        public int getTotalDeliveries() {
            return totalDeliveries;
        }

        public void setTotalDeliveries(int totalDeliveries) {
            this.totalDeliveries = totalDeliveries;
        }

        public int getCompletedDeliveries() {
            return completedDeliveries;
        }

        public void setCompletedDeliveries(int completedDeliveries) {
            this.completedDeliveries = completedDeliveries;
        }

        public int getUpcomingDeliveries() {
            return upcomingDeliveries;
        }

        public void setUpcomingDeliveries(int upcomingDeliveries) {
            this.upcomingDeliveries = upcomingDeliveries;
        }

        public int getHolidayDeliveries() {
            return holidayDeliveries;
        }

        public void setHolidayDeliveries(int holidayDeliveries) {
            this.holidayDeliveries = holidayDeliveries;
        }

        public int getTotalHolidays() {
            return totalHolidays;
        }

        public void setTotalHolidays(int totalHolidays) {
            this.totalHolidays = totalHolidays;
        }

        public int getProgressPercentage() {
            return progressPercentage;
        }

        public void setProgressPercentage(int progressPercentage) {
            this.progressPercentage = progressPercentage;
        }
    }
}
