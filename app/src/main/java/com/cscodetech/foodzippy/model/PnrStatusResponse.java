package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PnrStatusResponse {

    @SerializedName("status")
    private boolean status;

    @SerializedName("message")
    private String message;

    @SerializedName("data")
    private PnrData data;

    public boolean isStatus() { return status; }
    public String getMessage() { return message; }
    public PnrData getData() { return data; }

    public static class PnrData {
        @SerializedName("Pnr") private String pnr;
        @SerializedName("TrainNo") private String trainNo;
        @SerializedName("TrainName") private String trainName;
        @SerializedName("Doj") private String doj;
        @SerializedName("From") private String from;
        @SerializedName("To") private String to;
        @SerializedName("SourceName") private String sourceName;
        @SerializedName("DestinationName") private String destinationName;
        @SerializedName("BoardingStationName") private String boardingStationName;
        @SerializedName("ReservationUptoName") private String reservationUptoName;
        @SerializedName("Class") private String travelClass;
        @SerializedName("DepartureTime") private String departureTime;
        @SerializedName("ArrivalTime") private String arrivalTime;
        @SerializedName("Duration") private String duration;
        @SerializedName("PassengerCount") private int passengerCount;
        @SerializedName("PassengerStatus") private List<Passenger> passengerStatus;
        @SerializedName("ChartPrepared") private boolean chartPrepared;
        @SerializedName("HasPantry") private boolean hasPantry;
        @SerializedName("BoardingPoint") private String boardingPoint;

        public String getPnr() { return pnr; }
        public String getTrainNo() { return trainNo; }
        public String getTrainName() { return trainName; }
        public String getDoj() { return doj; }
        public String getFrom() { return from; }
        public String getTo() { return to; }
        public String getSourceName() { return sourceName; }
        public String getDestinationName() { return destinationName; }
        public String getBoardingStationName() { return boardingStationName; }
        public String getReservationUptoName() { return reservationUptoName; }
        public String getTravelClass() { return travelClass; }
        public String getDepartureTime() { return departureTime; }
        public String getArrivalTime() { return arrivalTime; }
        public String getDuration() { return duration; }
        public int getPassengerCount() { return passengerCount; }
        public List<Passenger> getPassengerStatus() { return passengerStatus; }
        public boolean isChartPrepared() { return chartPrepared; }
        public boolean isHasPantry() { return hasPantry; }
        public String getBoardingPoint() { return boardingPoint; }
    }

    public static class Passenger {
        @SerializedName("Number") private int number;
        @SerializedName("BookingStatus") private String bookingStatus;
        @SerializedName("CurrentStatus") private String currentStatus;
        @SerializedName("Coach") private String coach;
        @SerializedName("Berth") private int berth;
        @SerializedName("BookingBerthCode") private String bookingBerthCode;
        @SerializedName("BookingCoachId") private String bookingCoachId;
        @SerializedName("BookingBerthNo") private String bookingBerthNo;

        public int getNumber() { return number; }
        public String getBookingStatus() { return bookingStatus; }
        public String getCurrentStatus() { return currentStatus; }
        public String getCoach() { return coach; }
        public int getBerth() { return berth; }
        public String getBookingBerthCode() { return bookingBerthCode; }
        public String getBookingCoachId() { return bookingCoachId; }
        public String getBookingBerthNo() { return bookingBerthNo; }

        public String getBerthTypeFull() {
            if (bookingBerthCode == null) return "";
            switch (bookingBerthCode.toUpperCase()) {
                case "LB": return "Lower Berth";
                case "MB": return "Middle Berth";
                case "UB": return "Upper Berth";
                case "SL": return "Side Lower";
                case "SU": return "Side Upper";
                default: return bookingBerthCode;
            }
        }
    }
}
