package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;

public class CombinedSearchAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int TYPE_HEADER          = 0;
    public static final int TYPE_FOOD            = 1;
    public static final int TYPE_RESTAURANT      = 2;
    public static final int TYPE_DISH_SUGGESTION = 3;

    public interface OnItemClickListener {
        void onFoodItemClick(int itemId);
        void onRestaurantClick(String restId);
    }

    public static class SearchResultItem {
        public int type;
        // header
        public String headerText;
        // food item (TYPE_FOOD + TYPE_DISH_SUGGESTION)
        public int    foodItemId;
        public String foodName;
        public String foodImg;
        public String foodPrice;
        public int    foodIsVeg;
        public String foodRestName;
        // restaurant (TYPE_RESTAURANT)
        public RestuarantDataItem restaurant;

        public static SearchResultItem header(String title) {
            SearchResultItem s = new SearchResultItem();
            s.type = TYPE_HEADER;
            s.headerText = title;
            return s;
        }

        public static SearchResultItem food(int id, String name, String img, String price,
                                             int isVeg, String restName) {
            SearchResultItem s = new SearchResultItem();
            s.type        = TYPE_FOOD;
            s.foodItemId  = id;
            s.foodName    = name;
            s.foodImg     = img;
            s.foodPrice   = price;
            s.foodIsVeg   = isVeg;
            s.foodRestName = restName;
            return s;
        }

        public static SearchResultItem dishSuggestion(int id, String name, String img) {
            SearchResultItem s = new SearchResultItem();
            s.type       = TYPE_DISH_SUGGESTION;
            s.foodItemId = id;
            s.foodName   = name;
            s.foodImg    = img;
            return s;
        }

        public static SearchResultItem restaurant(RestuarantDataItem r) {
            SearchResultItem s = new SearchResultItem();
            s.type       = TYPE_RESTAURANT;
            s.restaurant = r;
            return s;
        }
    }

    private final Context context;
    private final List<SearchResultItem> items;
    private final OnItemClickListener listener;
    private final SessionManager sessionManager;

    public CombinedSearchAdapter(Context context, List<SearchResultItem> items,
                                  OnItemClickListener listener) {
        this.context        = context;
        this.items          = items;
        this.listener       = listener;
        this.sessionManager = new SessionManager(context);
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_DISH_SUGGESTION:
                return new DishSuggestionVH(inflater.inflate(R.layout.item_search_dish_suggestion, parent, false));
            case TYPE_RESTAURANT:
                return new RestVH(inflater.inflate(R.layout.item_search_restaurant_compact, parent, false));
            case TYPE_FOOD:
                return new FoodVH(inflater.inflate(R.layout.item_search_food, parent, false));
            default:
                return new HeaderVH(inflater.inflate(R.layout.item_search_section_header, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        SearchResultItem item = items.get(position);

        if (holder instanceof DishSuggestionVH) {
            DishSuggestionVH vh = (DishSuggestionVH) holder;
            vh.txtName.setText(item.foodName);
            Glide.with(context)
                    .load(APIClient.baseUrl + item.foodImg)
                    .centerCrop()
                    .placeholder(R.drawable.restaurent_image)
                    .into(vh.imgFood);
            vh.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onFoodItemClick(item.foodItemId);
            });

        } else if (holder instanceof RestVH) {
            RestVH vh = (RestVH) holder;
            RestuarantDataItem r = item.restaurant;
            vh.txtName.setText(r.getRestTitle());
            vh.txtRating.setText(r.getRestRating() != null ? r.getRestRating() : "");
            vh.txtTime.setText(r.getRestDeliverytime() != null
                    ? r.getRestDeliverytime() + " " + context.getString(R.string.mins) : "");
            String location = r.getRestSdesc() != null && !r.getRestSdesc().trim().isEmpty()
                    ? r.getRestSdesc()
                    : (r.getRestDistance() != null ? r.getRestDistance() : "");
            vh.txtLocation.setText(location);
            Glide.with(context)
                    .load(APIClient.baseUrl + "/" + r.getRestImg())
                    .centerCrop()
                    .placeholder(R.drawable.restaurent_image)
                    .into(vh.imgRest);
            vh.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onRestaurantClick(r.getRestId());
            });

        } else if (holder instanceof FoodVH) {
            FoodVH vh = (FoodVH) holder;
            vh.txtName.setText(item.foodName);
            String sym = sessionManager.getStringData(SessionManager.currency);
            if (sym == null || sym.isEmpty()) sym = "₹";
            vh.txtPrice.setText(sym + item.foodPrice);
            vh.txtRestName.setText(item.foodRestName);
            vh.imgVeg.setImageResource(item.foodIsVeg == 1 ? R.drawable.ic_veg : R.drawable.ic_nonveg);
            Glide.with(context)
                    .load(APIClient.baseUrl + item.foodImg)
                    .centerCrop()
                    .placeholder(R.drawable.restaurent_image)
                    .into(vh.imgFood);
            vh.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onFoodItemClick(item.foodItemId);
            });

        } else if (holder instanceof HeaderVH) {
            ((HeaderVH) holder).txtTitle.setText(item.headerText);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DishSuggestionVH extends RecyclerView.ViewHolder {
        ImageView imgFood;
        TextView txtName;
        DishSuggestionVH(View v) {
            super(v);
            imgFood = v.findViewById(R.id.img_suggest_food);
            txtName = v.findViewById(R.id.txt_suggest_name);
        }
    }

    static class RestVH extends RecyclerView.ViewHolder {
        ImageView imgRest;
        TextView txtName, txtRating, txtTime, txtLocation;
        RestVH(View v) {
            super(v);
            imgRest     = v.findViewById(R.id.img_rest_compact);
            txtName     = v.findViewById(R.id.txt_rest_compact_name);
            txtRating   = v.findViewById(R.id.txt_rest_compact_rating);
            txtTime     = v.findViewById(R.id.txt_rest_compact_time);
            txtLocation = v.findViewById(R.id.txt_rest_compact_location);
        }
    }

    static class FoodVH extends RecyclerView.ViewHolder {
        ImageView imgFood, imgVeg;
        TextView txtName, txtPrice, txtRestName;
        FoodVH(View v) {
            super(v);
            imgFood     = v.findViewById(R.id.img_food_item);
            imgVeg      = v.findViewById(R.id.img_veg_badge);
            txtName     = v.findViewById(R.id.txt_food_name);
            txtPrice    = v.findViewById(R.id.txt_food_price);
            txtRestName = v.findViewById(R.id.txt_food_rest_name);
        }
    }

    static class HeaderVH extends RecyclerView.ViewHolder {
        TextView txtTitle;
        HeaderVH(View v) {
            super(v);
            txtTitle = v.findViewById(R.id.txt_section_title);
        }
    }
}
