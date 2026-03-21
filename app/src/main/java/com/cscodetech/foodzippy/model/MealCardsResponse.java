package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class MealCardsResponse {
    
    @SerializedName("result")
    private String result;
    
    @SerializedName("message")
    private String message;
    
    @SerializedName("meal_cards")
    private List<MealCard> mealCards;

    public MealCardsResponse() {
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<MealCard> getMealCards() {
        return mealCards;
    }

    public void setMealCards(List<MealCard> mealCards) {
        this.mealCards = mealCards;
    }
}
