# FoodZippy — Home API Integration Guide
## `eapi/e_home_data.php` — Cursor Pagination & Load More

---

## Table of Contents
1. [Overview](#overview)
2. [Endpoint Details](#endpoint-details)
3. [Request Parameters](#request-parameters)
4. [Response Structure](#response-structure)
5. [How Cursor Pagination Works](#how-cursor-pagination-works)
6. [Step-by-Step Integration Flow](#step-by-step-integration-flow)
7. [Android (Java/Kotlin) Example](#android-example)
8. [Flutter (Dart) Example](#flutter-example)
9. [React Native Example](#react-native-example)
10. [Postman Testing](#postman-testing)
11. [Common Mistakes & Fixes](#common-mistakes--fixes)

---

## Overview

The Home API returns everything needed to render the app home screen in a single call:

| Section | Key in Response | Paginated? |
|---|---|---|
| Slider Banners | `Banner` | No — always full list |
| Food Categories | `Catlist` | No — always full list |
| Home Offers | `HomeOffers` | No — always full list |
| Facility Filters | `FacilityList` | No — always full list |
| Important Restaurant | `ImportantRestaurant` | No — single item |
| Zippy Cafe | `ZippyCafe` | No — single item |
| App Settings | `Main_Data` | No — single object |
| User Wallet | `wallet` | No — single value |
| **Restaurant List** | `restuarant_data` | **YES — cursor paginated** |
| Popular Restaurants | `popular_restuarant` | No — always full list |

> **Only `restuarant_data` is paginated.** All other sections are returned in full on every call.
> On load-more calls, you only need to use `restuarant_data` and `pagination` from the response — ignore everything else.

---

## Endpoint Details

```
URL    : POST /eapi/e_home_data.php
Method : POST
Content-Type: application/json
```

---

## Request Parameters

### Required (must send on every call)

| Parameter | Type | Description |
|---|---|---|
| `uid` | int | Logged-in user ID. Send `0` for guest users. |
| `lats` | float | User's current latitude |
| `longs` | float | User's current longitude |

### Optional Filters

| Parameter | Type | Description |
|---|---|---|
| `service_type` | string | Filter by service. Values: `Food Delivery`, `Dine In`, `Takeaway` |
| `delivery_type` | string | Filter by delivery mode. Values: `food`, `flash`, `high-protein` |
| `catid` | int | Filter by category ID (from `Catlist`) |
| `facility_id` | int | Filter by facility ID (from `FacilityList`) |

### Pagination Parameters

| Parameter | Type | Description |
|---|---|---|
| `limit` | int | How many restaurants to load per page. Default: `10`. Max: `50`. |
| `cursor` | string | Cursor token from previous response. **Do NOT send on first call.** |

---

## Response Structure

### Success Response (`ResponseCode: 200`)

```json
{
    "ResponseCode": "200",
    "Result": "true",
    "ResponseMsg": "Home Data Get Successfully!",
    "HomeData": {
        "Banner": [...],
        "Catlist": [...],
        "HomeOffers": [...],
        "FacilityList": [...],
        "ImportantRestaurant": { ... } ,
        "ZippyCafe": { ... },
        "Main_Data": { ... },
        "wallet": 150.00,

        "restuarant_data": [
            {
                "rest_id": 14,
                "rest_title": "Haldiram's",
                "rest_img": "images/rest/haldirams.jpg",
                "rest_logo": "images/rest/logo.jpg",
                "rest_rating": "4.20",
                "rest_deliverytime": "30",
                "rest_costfortwo": "300",
                "rest_is_veg": "0",
                "rest_full_address": "Sector 18, Noida",
                "rest_charge": "0",
                "rest_is_open": "1",
                "is_currently_open": 1,
                "is_preorder": 0,
                "open_time": "09:00",
                "close_time": "23:00",
                "is_sponsored": true,
                "list_amount": 500.00,
                "rest_distance": "2.45 Kms",
                "delivery_radius_km": "10.00",
                "rest_dcharge": "30",
                "rest_morder": "100",
                "cou_title": "SAVE20",
                "cou_subtitle": "20% off on orders above ₹200",
                "IS_FAVOURITE": 0,
                "rest_services": ["Food Delivery", "Dine In"],
                "delivery_types": ["food", "flash"],
                "rest_catid": ["1", "3"],
                "rest_facilities": [
                    { "id": "1", "title": "AC Seating", "img": "images/fac/ac.png" }
                ]
            }
        ],

        "popular_restuarant": [...],

        "pagination": {
            "per_page": 10,
            "current_offset": 0,
            "total_restaurants": 57,
            "has_more": true,
            "next_cursor": "eyJvIjoxMH0"
        }
    }
}
```

### Error Response (`ResponseCode: 401`)

```json
{
    "ResponseCode": "401",
    "Result": "false",
    "ResponseMsg": "Sorry Not Deliver On This Location!!!"
}
```

### Pagination Block Explained

```json
"pagination": {
    "per_page": 10,           // how many restaurants in this response
    "current_offset": 0,      // starting position (0 = first page)
    "total_restaurants": 57,  // total available in user's area
    "has_more": true,         // TRUE = more pages exist, show loader
    "next_cursor": "eyJvIjoxMH0"  // send this as `cursor` in next request
                                   // NULL when has_more is false
}
```

---

## How Cursor Pagination Works

```
FIRST CALL (no cursor)
─────────────────────────────────────────────────────
Request : { uid, lats, longs, limit: 10 }
Response: restaurants [1..10] + next_cursor = "eyJvIjoxMH0"


SECOND CALL (send cursor from step 1)
─────────────────────────────────────────────────────
Request : { uid, lats, longs, limit: 10, cursor: "eyJvIjoxMH0" }
Response: restaurants [11..20] + next_cursor = "eyJvIjoyMH0"


THIRD CALL (send cursor from step 2)
─────────────────────────────────────────────────────
Request : { uid, lats, longs, limit: 10, cursor: "eyJvIjoyMH0" }
Response: restaurants [21..30] + next_cursor = "eyJvIjozMH0"


LAST PAGE
─────────────────────────────────────────────────────
Response: restaurants [51..57] + has_more: false + next_cursor: null
→ Stop making more requests. All restaurants loaded.
```

### Variable `limit` Example (limit can change freely)

```
Page 1: limit=10 → restaurants 1–10   → cursor = position 10
Page 2: limit=20 → restaurants 11–30  → cursor = position 30
Page 3: limit=30 → restaurants 31–60  → cursor = position 60
```

---

## Step-by-Step Integration Flow

```
App Opens
    │
    ▼
[1] Reset cursor to null
    Reset restaurant list to empty []
    Set isLoading = true
    │
    ▼
[2] Call API with uid + lats + longs + limit (no cursor)
    │
    ▼
[3] On success:
    - Render Banner, Catlist, HomeOffers, FacilityList, Main_Data, wallet (FIRST CALL ONLY)
    - APPEND restuarant_data to restaurant list
    - Save next_cursor from pagination block
    - If has_more == false → hide load-more loader
    - Set isLoading = false
    │
    ▼
[4] User scrolls to bottom
    │
    ├── if has_more == true AND isLoading == false
    │       Set isLoading = true
    │       Call API with uid + lats + longs + limit + cursor
    │       → Go to step 3
    │
    └── if has_more == false
            Do nothing — all restaurants loaded
```

---

## Android Example

### Java

```java
public class HomeFragment extends Fragment {

    private List<Restaurant> restaurantList = new ArrayList<>();
    private String nextCursor = null;
    private boolean hasMore = true;
    private boolean isLoading = false;
    private int limit = 10;

    // Call this on screen open
    private void loadFirstPage() {
        restaurantList.clear();
        nextCursor = null;
        hasMore = true;
        fetchRestaurants();
    }

    // Call this on scroll to bottom
    private void loadNextPage() {
        if (!hasMore || isLoading) return;
        fetchRestaurants();
    }

    private void fetchRestaurants() {
        isLoading = true;
        showLoader(true);

        JSONObject body = new JSONObject();
        try {
            body.put("uid", SessionManager.getUserId());      // 0 for guest
            body.put("lats", LocationManager.getLatitude());
            body.put("longs", LocationManager.getLongitude());
            body.put("limit", limit);

            // Only add cursor if it's not the first page
            if (nextCursor != null) {
                body.put("cursor", nextCursor);
            }
        } catch (JSONException e) { e.printStackTrace(); }

        ApiClient.post("eapi/e_home_data.php", body, new ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                try {
                    if (response.getString("ResponseCode").equals("200")) {
                        JSONObject homeData = response.getJSONObject("HomeData");
                        JSONArray restaurants = homeData.getJSONArray("restuarant_data");
                        JSONObject pagination = homeData.getJSONObject("pagination");

                        // APPEND new restaurants to existing list
                        for (int i = 0; i < restaurants.length(); i++) {
                            restaurantList.add(parseRestaurant(restaurants.getJSONObject(i)));
                        }
                        adapter.notifyDataSetChanged();

                        // Update cursor state
                        hasMore = pagination.getBoolean("has_more");
                        nextCursor = pagination.isNull("next_cursor")
                                        ? null
                                        : pagination.getString("next_cursor");

                        // Load static sections only on first page
                        if (pagination.getInt("current_offset") == 0) {
                            loadBanners(homeData.getJSONArray("Banner"));
                            loadCategories(homeData.getJSONArray("Catlist"));
                            loadWallet(homeData.getDouble("wallet"));
                        }
                    }
                } catch (JSONException e) { e.printStackTrace(); }

                isLoading = false;
                showLoader(false);
            }

            @Override
            public void onError(String error) {
                isLoading = false;
                showLoader(false);
                showError(error);
            }
        });
    }
}
```

### RecyclerView Scroll Listener (Load More on Scroll)

```java
recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
    @Override
    public void onScrolled(RecyclerView rv, int dx, int dy) {
        LinearLayoutManager lm = (LinearLayoutManager) rv.getLayoutManager();
        int visibleItemCount    = lm.getChildCount();
        int totalItemCount      = lm.getItemCount();
        int firstVisibleItem    = lm.findFirstVisibleItemPosition();

        // Trigger load more when user is 3 items from the bottom
        if (!isLoading && hasMore) {
            if ((visibleItemCount + firstVisibleItem) >= totalItemCount - 3) {
                loadNextPage();
            }
        }
    }
});
```

---

## Flutter Example

### Dart

```dart
class HomeScreen extends StatefulWidget {
  @override
  _HomeScreenState createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  List<Map<String, dynamic>> restaurantList = [];
  String? nextCursor;
  bool hasMore = true;
  bool isLoading = false;
  final int limit = 10;
  final ScrollController _scrollController = ScrollController();

  @override
  void initState() {
    super.initState();
    _loadFirstPage();
    _scrollController.addListener(_onScroll);
  }

  void _onScroll() {
    // Trigger load-more when 200px from bottom
    if (_scrollController.position.pixels >=
        _scrollController.position.maxScrollExtent - 200) {
      _loadNextPage();
    }
  }

  void _loadFirstPage() {
    setState(() {
      restaurantList.clear();
      nextCursor = null;
      hasMore = true;
    });
    _fetchRestaurants();
  }

  void _loadNextPage() {
    if (!hasMore || isLoading) return;
    _fetchRestaurants();
  }

  Future<void> _fetchRestaurants() async {
    setState(() => isLoading = true);

    // Build request body
    Map<String, dynamic> body = {
      "uid": SessionManager.userId,       // use 0 for guest
      "lats": LocationService.latitude,
      "longs": LocationService.longitude,
      "limit": limit,
    };

    // Only add cursor for pages after first
    if (nextCursor != null) {
      body["cursor"] = nextCursor;
    }

    try {
      final response = await ApiService.post("eapi/e_home_data.php", body);

      if (response["ResponseCode"] == "200") {
        final homeData  = response["HomeData"];
        final newItems  = homeData["restuarant_data"] as List;
        final pagination = homeData["pagination"];

        setState(() {
          // APPEND — do not replace the list
          restaurantList.addAll(newItems.cast<Map<String, dynamic>>());

          hasMore    = pagination["has_more"] == true;
          nextCursor = pagination["next_cursor"];

          // Load static sections only on first page
          if (pagination["current_offset"] == 0) {
            _loadBanners(homeData["Banner"]);
            _loadCategories(homeData["Catlist"]);
          }
        });
      } else {
        // Show error message
        _showError(response["ResponseMsg"]);
      }
    } catch (e) {
      _showError("Network error. Please try again.");
    } finally {
      setState(() => isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: ListView.builder(
        controller: _scrollController,
        itemCount: restaurantList.length + (hasMore ? 1 : 0),
        itemBuilder: (context, index) {
          // Show loader at the bottom while fetching next page
          if (index == restaurantList.length) {
            return Center(child: CircularProgressIndicator());
          }
          return RestaurantCard(restaurant: restaurantList[index]);
        },
      ),
    );
  }

  @override
  void dispose() {
    _scrollController.dispose();
    super.dispose();
  }
}
```

---

## React Native Example

### JavaScript

```javascript
import React, { useState, useEffect, useCallback } from 'react';
import { FlatList, ActivityIndicator } from 'react-native';

const HomeScreen = () => {
  const [restaurants, setRestaurants] = useState([]);
  const [nextCursor, setNextCursor]   = useState(null);
  const [hasMore, setHasMore]         = useState(true);
  const [isLoading, setIsLoading]     = useState(false);
  const limit = 10;

  // Called on screen mount
  useEffect(() => { loadFirstPage(); }, []);

  const loadFirstPage = () => {
    setRestaurants([]);
    setNextCursor(null);
    setHasMore(true);
    fetchRestaurants(null);  // null cursor = first page
  };

  const fetchRestaurants = useCallback(async (cursor) => {
    if (isLoading) return;
    setIsLoading(true);

    const body = {
      uid:   user.id,               // 0 for guest
      lats:  location.latitude,
      longs: location.longitude,
      limit: limit,
    };

    // Only include cursor after first page
    if (cursor !== null) {
      body.cursor = cursor;
    }

    try {
      const res = await fetch('https://yourdomain.com/eapi/e_home_data.php', {
        method:  'POST',
        headers: { 'Content-Type': 'application/json' },
        body:    JSON.stringify(body),
      });

      const data = await res.json();

      if (data.ResponseCode === '200') {
        const homeData   = data.HomeData;
        const newItems   = homeData.restuarant_data;
        const pagination = homeData.pagination;

        // APPEND new restaurants — never replace the whole list
        setRestaurants(prev => [...prev, ...newItems]);

        setHasMore(pagination.has_more);
        setNextCursor(pagination.next_cursor);  // null on last page

        // Render banners/categories only on first page
        if (pagination.current_offset === 0) {
          loadBanners(homeData.Banner);
          loadCategories(homeData.Catlist);
        }
      } else {
        showError(data.ResponseMsg);
      }
    } catch (err) {
      showError('Network error. Please try again.');
    } finally {
      setIsLoading(false);
    }
  }, [isLoading]);

  // Called by FlatList when user scrolls near the bottom
  const onEndReached = () => {
    if (hasMore && !isLoading && nextCursor !== null) {
      fetchRestaurants(nextCursor);
    }
  };

  const renderFooter = () => {
    if (!isLoading) return null;
    return <ActivityIndicator size="large" color="#6C63FF" />;
  };

  return (
    <FlatList
      data={restaurants}
      keyExtractor={(item) => item.rest_id.toString()}
      renderItem={({ item }) => <RestaurantCard restaurant={item} />}
      onEndReached={onEndReached}
      onEndReachedThreshold={0.3}    // trigger when 30% from bottom
      ListFooterComponent={renderFooter}
      onRefresh={loadFirstPage}      // pull-to-refresh
      refreshing={isLoading && restaurants.length === 0}
    />
  );
};
```

---

## Postman Testing

### Step 1 — First Page

```
Method : POST
URL    : http://localhost:8080/web.foodzippy.co/eapi/e_home_data.php
Headers: Content-Type: application/json
```

Body (raw → JSON):
```json
{
    "uid": "1",
    "lats": "28.6139",
    "longs": "77.2090",
    "limit": 10
}
```

**Expected response:** `restuarant_data` with 10 restaurants, `has_more: true`, `next_cursor: "eyJvIjoxMH0"`

---

### Step 2 — Second Page (copy cursor from Step 1)

```json
{
    "uid": "1",
    "lats": "28.6139",
    "longs": "77.2090",
    "limit": 10,
    "cursor": "eyJvIjoxMH0"
}
```

**Expected response:** Next 10 restaurants, new cursor.

---

### Step 3 — Test with limit=20

```json
{
    "uid": "1",
    "lats": "28.6139",
    "longs": "77.2090",
    "limit": 20
}
```

**Expected response:** 20 restaurants in `restuarant_data`.

---

### Step 4 — Test last page (when `has_more` becomes `false`)

```json
"pagination": {
    "has_more": false,
    "next_cursor": null
}
```

---

### Step 5 — Test with category filter

```json
{
    "uid": "1",
    "lats": "28.6139",
    "longs": "77.2090",
    "limit": 10,
    "catid": "3"
}
```

---

### Step 6 — Test as guest (uid = 0)

```json
{
    "uid": "0",
    "lats": "28.6139",
    "longs": "77.2090",
    "limit": 10
}
```

> IS_FAVOURITE will be `0` for all restaurants when uid is 0.

---

## Common Mistakes & Fixes

### Mistake 1 — Replacing the list instead of appending

```javascript
// WRONG — replaces entire list every time
setRestaurants(data.HomeData.restuarant_data);

// CORRECT — append to existing list
setRestaurants(prev => [...prev, ...data.HomeData.restuarant_data]);
```

---

### Mistake 2 — Sending cursor on the first call

```javascript
// WRONG — sends cursor even on first load
body.cursor = nextCursor;  // nextCursor is null but still included

// CORRECT — only send cursor when it has a value
if (nextCursor !== null) {
    body.cursor = nextCursor;
}
```

---

### Mistake 3 — Not checking `has_more` before loading next page

```javascript
// WRONG — keeps calling API even after last page
onEndReached = () => fetchRestaurants(nextCursor);

// CORRECT — stop when has_more is false
onEndReached = () => {
    if (hasMore && !isLoading) fetchRestaurants(nextCursor);
};
```

---

### Mistake 4 — Re-rendering banners/categories on every load-more call

```javascript
// WRONG — overwrites banners every time cursor page loads
loadBanners(homeData.Banner);

// CORRECT — only load static sections on first page
if (pagination.current_offset === 0) {
    loadBanners(homeData.Banner);
    loadCategories(homeData.Catlist);
}
```

---

### Mistake 5 — Making two simultaneous API calls

```javascript
// WRONG — user scroll fires multiple times
onEndReached = () => fetchRestaurants(nextCursor);

// CORRECT — guard with isLoading flag
onEndReached = () => {
    if (!isLoading && hasMore) fetchRestaurants(nextCursor);
};
```

---

### Mistake 6 — Not resetting cursor on filter change

When user taps a category filter or changes service type, **start fresh**:

```javascript
const onCategoryTap = (catId) => {
    // Reset everything before applying new filter
    setRestaurants([]);
    setNextCursor(null);
    setHasMore(true);
    fetchRestaurants(null, { catid: catId });  // null cursor = page 1
};
```

---

## Quick Reference Card

```
┌─────────────────────────────────────────────────────────┐
│             HOME API — QUICK REFERENCE                  │
├─────────────────────────────────────────────────────────┤
│  First call  : uid + lats + longs + limit               │
│                NO cursor field                          │
│                                                         │
│  Load more   : uid + lats + longs + limit + cursor      │
│                cursor = next_cursor from last response  │
│                                                         │
│  Stop when   : has_more == false                        │
│                OR next_cursor == null                   │
│                                                         │
│  Append      : Add to list, never replace               │
│                                                         │
│  Static data : Use only from current_offset == 0        │
│  (Banner, Catlist, HomeOffers, Main_Data, wallet)       │
│                                                         │
│  limit range : 1–50 (default 10)                       │
│  limit change: allowed at any time, no side effects     │
└─────────────────────────────────────────────────────────┘
```
