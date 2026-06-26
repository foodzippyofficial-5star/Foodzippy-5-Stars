package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class TrainScheduleResponse {

    @SerializedName("status") private boolean status;
    @SerializedName("message") private String message;
    @SerializedName("data") private ScheduleData data;

    public boolean isStatus() { return status; }
    public String getMessage() { return message; }
    public ScheduleData getData() { return data; }

    public static class ScheduleData {
        @SerializedName("trainType") private String trainType;
        @SerializedName("trainNumber") private String trainNumber;
        @SerializedName("trainName") private String trainName;
        @SerializedName("runDays") private RunDays runDays;
        @SerializedName("route") private List<RouteStation> route;

        public String getTrainType() { return trainType; }
        public String getTrainNumber() { return trainNumber; }
        public String getTrainName() { return trainName; }
        public RunDays getRunDays() { return runDays; }
        public List<RouteStation> getRoute() { return route; }
    }

    public static class RunDays {
        @SerializedName("sun") private boolean sun;
        @SerializedName("mon") private boolean mon;
        @SerializedName("tue") private boolean tue;
        @SerializedName("wed") private boolean wed;
        @SerializedName("thu") private boolean thu;
        @SerializedName("fri") private boolean fri;
        @SerializedName("sat") private boolean sat;

        public String toDisplayString() {
            StringBuilder sb = new StringBuilder("Runs on: ");
            if (sun) sb.append("Sun ");
            if (mon) sb.append("Mon ");
            if (tue) sb.append("Tue ");
            if (wed) sb.append("Wed ");
            if (thu) sb.append("Thu ");
            if (fri) sb.append("Fri ");
            if (sat) sb.append("Sat");
            return sb.toString().trim();
        }
    }

    public static class RouteStation {
        @SerializedName("station_name") private String stationName;
        @SerializedName("station_code") private String stationCode;
        @SerializedName("sta_min") private int staMin;
        @SerializedName("std_min") private int stdMin;
        @SerializedName("sta") private int sta;
        @SerializedName("stop") private boolean stop;
        @SerializedName("halt") private int halt;
        @SerializedName("distance_from_source") private String distanceFromSource;
        @SerializedName("platform_number") private int platformNumber;
        @SerializedName("day") private int day;
        @SerializedName("state_name") private String stateName;
        @SerializedName("lat") private String lat;
        @SerializedName("lng") private String lng;

        public String getStationName() { return stationName != null ? stationName.trim() : ""; }
        public String getStationCode() { return stationCode; }
        public int getStaMin() { return staMin; }
        public int getStdMin() { return stdMin; }
        public int getSta() { return sta; }
        public boolean isStop() { return stop; }
        public int getHalt() { return halt; }
        public String getDistanceFromSource() { return distanceFromSource; }
        public int getPlatformNumber() { return platformNumber; }
        public int getDay() { return day; }
        public String getStateName() { return stateName; }
        public String getLat() { return lat; }
        public String getLng() { return lng; }
    }
}
