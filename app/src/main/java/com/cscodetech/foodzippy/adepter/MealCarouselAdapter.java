package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.MealCard;

import java.util.List;

public class MealCarouselAdapter extends RecyclerView.Adapter<MealCarouselAdapter.MealCardViewHolder> {

    private Context context;
    private List<MealCard> mealCards;
    private OnCardClickListener onCardClickListener;

    public interface OnCardClickListener {
        void onCardClick(MealCard mealCard, int position);
    }

    public MealCarouselAdapter(Context context, List<MealCard> mealCards) {
        this.context = context;
        this.mealCards = mealCards;
    }

    public void setOnCardClickListener(OnCardClickListener listener) {
        this.onCardClickListener = listener;
    }

    @NonNull
    @Override
    public MealCardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_meal_card, parent, false);
        return new MealCardViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MealCardViewHolder holder, int position) {
        MealCard mealCard = mealCards.get(position);
        
        // Set meal name
        holder.txtMealName.setText(mealCard.getMealName() != null ? mealCard.getMealName() : "Meal");
        
        // Set description
        holder.txtDescription.setText(mealCard.getDescription() != null ? mealCard.getDescription() : "");
        
        // Set background color and create gradient overlay
        try {
            if (mealCard.getBackgroundColor() != null && !mealCard.getBackgroundColor().isEmpty()) {
                int backgroundColor = Color.parseColor(mealCard.getBackgroundColor());
                holder.cardContainer.setBackgroundColor(backgroundColor);
                // Apply gradient overlay: card color (25% opacity) → white
                holder.overlayColor.setBackground(createGradientOverlay(backgroundColor));
            } else {
                // Default color
                int defaultColor = Color.parseColor("#FFC107");
                holder.cardContainer.setBackgroundColor(defaultColor);
                holder.overlayColor.setBackground(createGradientOverlay(defaultColor));
            }
        } catch (Exception e) {
            // Fallback to default color
            int defaultColor = Color.parseColor("#FFC107");
            holder.cardContainer.setBackgroundColor(defaultColor);
            holder.overlayColor.setBackground(createGradientOverlay(defaultColor));
        }
        
        // Load image
        if (mealCard.getImageUrl() != null && !mealCard.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(mealCard.getImageUrl())
                    .placeholder(R.drawable.cup)
                    .error(R.drawable.cup)
                    .into(holder.imgMeal);
        } else {
            holder.imgMeal.setImageResource(R.drawable.cup);
        }
        
        // Set text color based on background brightness
        int textColor = isColorDark(mealCard.getBackgroundColor()) ? 
                Color.WHITE : Color.parseColor("#1F1F1F");
        holder.txtMealName.setTextColor(textColor);
        holder.txtDescription.setTextColor(textColor);
        
        // Click listener
        holder.cardMeal.setOnClickListener(v -> {
            if (onCardClickListener != null) {
                onCardClickListener.onCardClick(mealCard, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mealCards != null ? mealCards.size() : 0;
    }

    /**
     * Creates a gradient overlay from card color (25% opacity) to white (bottom)
     * Top: Card color with 25% opacity
     * Bottom: Pure white
     * Orientation: TOP_BOTTOM
     */
    private GradientDrawable createGradientOverlay(int cardColor) {
        // Create color with 25% opacity (0x40 = 64/255 ≈ 25%)
        int startColor = (0x40000000 | (cardColor & 0xFFFFFF));
        int endColor = Color.WHITE;
        
        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{startColor, endColor}
        );
        return gradient;
    }

    /**
     * Determines if a color is dark to decide text color
     */
    private boolean isColorDark(String colorHex) {
        try {
            if (colorHex == null || colorHex.isEmpty()) {
                return false;
            }
            int color = Color.parseColor(colorHex);
            double darkness = 1 - (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255;
            return darkness >= 0.5;
        } catch (Exception e) {
            return false;
        }
    }

    public static class MealCardViewHolder extends RecyclerView.ViewHolder {
        CardView cardMeal;
        View cardContainer;
        View overlayColor;
        TextView txtMealName;
        TextView txtDescription;
        ImageView imgMeal;

        public MealCardViewHolder(@NonNull View itemView) {
            super(itemView);
            cardMeal = itemView.findViewById(R.id.card_meal);
            cardContainer = itemView.findViewById(R.id.card_container);
            overlayColor = itemView.findViewById(R.id.overlay_color);
            txtMealName = itemView.findViewById(R.id.txt_meal_name);
            txtDescription = itemView.findViewById(R.id.txt_meal_description);
            imgMeal = itemView.findViewById(R.id.img_meal);
        }
    }
}
