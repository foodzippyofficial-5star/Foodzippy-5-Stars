package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class Pagination {

    @SerializedName("per_page")
    private int perPage;

    @SerializedName("current_offset")
    private int currentOffset;

    @SerializedName("total_restaurants")
    private int totalRestaurants;

    @SerializedName("has_more")
    private boolean hasMore;

    @SerializedName("next_cursor")
    private String nextCursor;

    public int getPerPage() { return perPage; }
    public int getCurrentOffset() { return currentOffset; }
    public int getTotalRestaurants() { return totalRestaurants; }
    public boolean isHasMore() { return hasMore; }
    public String getNextCursor() { return nextCursor; }
}
