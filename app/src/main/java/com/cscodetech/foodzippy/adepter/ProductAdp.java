package com.cscodetech.foodzippy.adepter;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.databinding.ItemProductBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.Product;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductAdp extends RecyclerView.Adapter<ProductAdp.MyViewHolder> implements Filterable {
    private Context mContext;
    private List<MenuitemDataItem> categoryList;
    private List<MenuitemDataItem> categoryListFiltered;

    SessionManager sessionManager;
    MyHelper myHelper;
    int isStore;

    public interface RecyclerTouchListener {
        public void onProductItem(String titel, int position);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemProductBinding binding; // ViewBinding instance
        CardView btnAdd;
        View layoutQuantityController;
        TextView btnMinus;
        TextView txtQuantity;
        TextView btnPlus;

        public MyViewHolder(ItemProductBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            
            // Initialize quantity controller views
            btnAdd = binding.btnAdd;
            layoutQuantityController = binding.layoutQuantityController.getRoot();
            if (layoutQuantityController != null) {
                btnMinus = binding.layoutQuantityController.btnMinus;
                txtQuantity = binding.layoutQuantityController.txtQuantity;
                btnPlus = binding.layoutQuantityController.btnPlus;
            }
        }
    }

    public ProductAdp(Context mContext, List<MenuitemDataItem> categoryList, int isStore) {
        this.mContext = mContext;
        this.categoryList = categoryList != null ? categoryList : new ArrayList<>();
        this.categoryListFiltered = this.categoryList;
        sessionManager = new SessionManager(mContext);
        myHelper = new MyHelper(mContext);
        this.isStore = isStore;
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemProductBinding binding = ItemProductBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        MenuitemDataItem dataItem = categoryList.get(position);
        holder.binding.txtTitele.setText(dataItem.getTitle());
        if (dataItem.getItemImg() != null && !dataItem.getItemImg().isEmpty()) {
            holder.binding.lvlImage.setVisibility(View.VISIBLE);
            final float scale = mContext.getResources().getDisplayMetrics().density;
            int pixels = (int) (130 * scale + 0.5f);
            holder.binding.rltImage.getLayoutParams().height = pixels;
            Glide.with(mContext).load(APIClient.baseUrl + "/" + dataItem.getItemImg()).thumbnail(Glide.with(mContext).load(R.drawable.animationbg)).into(holder.binding.imageView);
        } else {
            holder.binding.lvlImage.setVisibility(View.GONE);
            holder.binding.rltImage.getLayoutParams().height = 130;
        }
        bindItemPrice(holder, dataItem);
        holder.binding.txtDesc.setText("" + dataItem.getCdesc());

        if (dataItem.getIsVeg() == 0) {
            holder.binding.txtVegnonveg.setImageDrawable(mContext.getResources().getDrawable(R.drawable.ic_nonveg));
        } else if (dataItem.getIsVeg() == 1) {
            holder.binding.txtVegnonveg.setImageDrawable(mContext.getResources().getDrawable(R.drawable.ic_veg));
        } else if (dataItem.getIsVeg() == 2) {
            holder.binding.txtVegnonveg.setImageDrawable(mContext.getResources().getDrawable(R.drawable.ic_egg));
        }

        if (dataItem.getIsCustomize() == 1) {
            holder.binding.txtCustamize.setVisibility(View.VISIBLE);
        } else {
            holder.binding.txtCustamize.setVisibility(View.GONE);
        }

        // Set restaurant ID if not set
        if (dataItem.getRid() == null) {
            dataItem.setRid(sessionManager.getStringData(SessionManager.restid));
        }

        // Check cart state and show/hide quantity controller
        if (isStore == 1) {
            int quantity = myHelper.getCard(dataItem.getId());
            if (quantity > 0) {
                // Item is in cart - show quantity controller
                holder.btnAdd.setVisibility(View.GONE);
                holder.layoutQuantityController.setVisibility(View.VISIBLE);
                holder.txtQuantity.setText(String.valueOf(quantity));
            } else {
                // Item not in cart - show ADD button
                holder.btnAdd.setVisibility(View.VISIBLE);
                holder.layoutQuantityController.setVisibility(View.GONE);
            }
        } else {
            // Store is closed - hide both
            holder.btnAdd.setVisibility(View.GONE);
            holder.layoutQuantityController.setVisibility(View.GONE);
        }

        // ADD button click - open bottom sheet
        holder.btnAdd.setOnClickListener(v -> {
            if (dataItem.getItemImg() != null && !dataItem.getItemImg().isEmpty() && isStore == 1) {
                Product.bottonProductDetails(mContext, dataItem, () -> {
                    // After bottom sheet is dismissed, refresh this item to show quantity controller
                    updateItemAtPosition(position);
                    // Notify RestaurantsActivity to update cart count
                    if (RestaurantsActivity.getInstance() != null) {
                        RestaurantsActivity.getInstance().update();
                    }
                });
            }
        });

        // Plus button click - increment quantity
        if (holder.btnPlus != null) {
            holder.btnPlus.setOnClickListener(v -> {
                int currentQty = Integer.parseInt(holder.txtQuantity.getText().toString());
                int newQty = currentQty + 1;
                holder.txtQuantity.setText(String.valueOf(newQty));
                
                dataItem.setQty(newQty);
                myHelper.insertData(dataItem);
                
                // Notify RestaurantsActivity to update cart count
                if (RestaurantsActivity.getInstance() != null) {
                    RestaurantsActivity.getInstance().update();
                }
            });
        }

        // Minus button click - decrement quantity
        if (holder.btnMinus != null) {
            holder.btnMinus.setOnClickListener(v -> {
                int currentQty = Integer.parseInt(holder.txtQuantity.getText().toString());
                int newQty = currentQty - 1;
                
                if (newQty <= 0) {
                    // Remove from cart and show ADD button
                    myHelper.deleteRData(dataItem.getId());
                    holder.btnAdd.setVisibility(View.VISIBLE);
                    holder.layoutQuantityController.setVisibility(View.GONE);
                } else {
                    // Update quantity
                    holder.txtQuantity.setText(String.valueOf(newQty));
                    dataItem.setQty(newQty);
                    myHelper.insertData(dataItem);
                }
                
                // Notify RestaurantsActivity to update cart count
                if (RestaurantsActivity.getInstance() != null) {
                    RestaurantsActivity.getInstance().update();
                }
            });
        }

        // Item click - open details if has image
        holder.binding.lvlItmeclik.setOnClickListener(v -> {
            if (dataItem.getItemImg() != null && !dataItem.getItemImg().isEmpty() && isStore == 1) {
                Product.bottonProductDetails(mContext, dataItem, () -> {
                    updateItemAtPosition(position);
                    if (RestaurantsActivity.getInstance() != null) {
                        RestaurantsActivity.getInstance().update();
                    }
                });
            }
        });
    }

    private void updateItemAtPosition(int position) {
        notifyItemChanged(position);
    }

    private void bindItemPrice(MyViewHolder holder, MenuitemDataItem dataItem) {
        if (holder == null || dataItem == null) {
            return;
        }

        String currencySymbol = sessionManager.getStringData(currency);
        double basePrice = dataItem.getPrice();

        // finalPrice from API field; fallback 0 so we can detect absence
        double finalPrice = parseAmountOrDefault(dataItem.getFinalPrice(), 0d);

        // originalPrice: prefer explicit field, fall back to basePrice
        String rawOriginal = dataItem.getOriginalPrice();
        double originalPrice = (rawOriginal != null && !rawOriginal.trim().isEmpty())
                ? parseAmountOrDefault(rawOriginal, basePrice)
                : basePrice;

        // Discount exists when finalPrice is set AND is less than the displayed original
        boolean hasDiscount = finalPrice > 0 && finalPrice < originalPrice;

        if (hasDiscount) {
            // Show original price with strikethrough
            holder.binding.txtPrize.setText(formatPrice(currencySymbol, originalPrice));
            holder.binding.txtPrize.setPaintFlags(
                    holder.binding.txtPrize.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.binding.txtFinalPrice.setVisibility(View.VISIBLE);
            holder.binding.txtFinalPrice.setText(formatPrice(currencySymbol, finalPrice));
        } else {
            holder.binding.txtPrize.setPaintFlags(
                    holder.binding.txtPrize.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.binding.txtPrize.setText(formatPrice(currencySymbol, basePrice));
            holder.binding.txtFinalPrice.setVisibility(View.GONE);
            holder.binding.txtFinalPrice.setText("");
        }
    }

    private double parseAmountOrDefault(String raw, double fallback) {
        if (raw == null) {
            return fallback;
        }

        try {
            String clean = raw.trim().replaceAll("[^0-9.]", "");
            if (clean.isEmpty()) {
                return fallback;
            }
            return Double.parseDouble(clean);
        } catch (Exception e) {
            return fallback;
        }
    }

    private String formatPrice(String currencySymbol, double amount) {
        if (Math.abs(amount - Math.rint(amount)) < 0.001d) {
            return currencySymbol + String.format(Locale.US, "%d", (long) Math.rint(amount));
        }
        return currencySymbol + String.format(Locale.US, "%.2f", amount);
    }

    @Override
    public int getItemCount() {
        return categoryList.size();
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence charSequence) {
                String charString = charSequence.toString();
                if (charString.isEmpty()) {
                    categoryListFiltered = categoryList;
                } else {
                    List<MenuitemDataItem> filteredList = new ArrayList<>();
                    for (MenuitemDataItem row : categoryList) {
                        if (row.getIsVeg() == 1) {
                            filteredList.add(row);
                        }
                    }
                    categoryListFiltered = filteredList;
                }
                FilterResults filterResults = new FilterResults();
                filterResults.values = categoryListFiltered;
                return filterResults;
            }

            @Override
            protected void publishResults(CharSequence charSequence, FilterResults filterResults) {
                categoryListFiltered = (List<MenuitemDataItem>) filterResults.values;
                notifyDataSetChanged();
            }
        };
    }
}