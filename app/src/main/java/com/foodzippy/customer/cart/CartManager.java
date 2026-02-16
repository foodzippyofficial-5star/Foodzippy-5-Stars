package com.foodzippy.customer.cart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Singleton class to manage cart state across the entire application.
 * Handles item quantities, total price calculation, and notifies observers of changes.
 */
public class CartManager {
    
    private static CartManager instance;
    private final Map<String, CartItem> cartItems; // Key: menuItemId, Value: CartItem
    private final List<CartChangeListener> listeners;
    
    private CartManager() {
        cartItems = new HashMap<>();
        listeners = new ArrayList<>();
    }
    
    public static synchronized CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }
    
    /**
     * Add an item to cart or increase quantity if already exists
     */
    public void addItem(String menuItemId, String name, String price, String imageUrl) {
        CartItem item = cartItems.get(menuItemId);
        if (item != null) {
            item.setQuantity(item.getQuantity() + 1);
        } else {
            item = new CartItem(menuItemId, name, price, imageUrl, 1);
            cartItems.put(menuItemId, item);
        }
        notifyListeners();
    }
    
    /**
     * Remove one quantity from cart. If quantity reaches 0, remove item completely.
     */
    public void removeItem(String menuItemId) {
        CartItem item = cartItems.get(menuItemId);
        if (item != null) {
            item.setQuantity(item.getQuantity() - 1);
            if (item.getQuantity() <= 0) {
                cartItems.remove(menuItemId);
            }
            notifyListeners();
        }
    }
    
    /**
     * Update quantity directly to a specific value
     */
    public void updateQuantity(String menuItemId, int quantity) {
        CartItem item = cartItems.get(menuItemId);
        if (item != null) {
            if (quantity <= 0) {
                cartItems.remove(menuItemId);
            } else {
                item.setQuantity(quantity);
            }
            notifyListeners();
        }
    }
    
    /**
     * Get quantity for a specific item
     */
    public int getQuantity(String menuItemId) {
        CartItem item = cartItems.get(menuItemId);
        return item != null ? item.getQuantity() : 0;
    }
    
    /**
     * Get all cart items
     */
    public Map<String, CartItem> getCartItems() {
        return new HashMap<>(cartItems);
    }
    
    /**
     * Get total number of items in cart
     */
    public int getTotalItemCount() {
        int count = 0;
        for (CartItem item : cartItems.values()) {
            count += item.getQuantity();
        }
        return count;
    }
    
    /**
     * Get total price of all items in cart
     */
    public double getTotalPrice() {
        double total = 0.0;
        for (CartItem item : cartItems.values()) {
            try {
                double price = Double.parseDouble(item.getPrice());
                total += price * item.getQuantity();
            } catch (NumberFormatException e) {
                // Skip items with invalid price
            }
        }
        return total;
    }
    
    /**
     * Check if cart is empty
     */
    public boolean isEmpty() {
        return cartItems.isEmpty();
    }
    
    /**
     * Clear entire cart
     */
    public void clearCart() {
        cartItems.clear();
        notifyListeners();
    }
    
    /**
     * Register a listener for cart changes
     */
    public void addCartChangeListener(CartChangeListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }
    
    /**
     * Unregister a listener
     */
    public void removeCartChangeListener(CartChangeListener listener) {
        listeners.remove(listener);
    }
    
    /**
     * Notify all listeners of cart changes
     */
    private void notifyListeners() {
        for (CartChangeListener listener : listeners) {
            listener.onCartChanged();
        }
    }
    
    /**
     * Interface for cart change notifications
     */
    public interface CartChangeListener {
        void onCartChanged();
    }
    
    /**
     * Model class for cart items
     */
    public static class CartItem {
        private String menuItemId;
        private String name;
        private String price;
        private String imageUrl;
        private int quantity;
        
        public CartItem(String menuItemId, String name, String price, String imageUrl, int quantity) {
            this.menuItemId = menuItemId;
            this.name = name;
            this.price = price;
            this.imageUrl = imageUrl;
            this.quantity = quantity;
        }
        
        public String getMenuItemId() {
            return menuItemId;
        }
        
        public void setMenuItemId(String menuItemId) {
            this.menuItemId = menuItemId;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public String getPrice() {
            return price;
        }
        
        public void setPrice(String price) {
            this.price = price;
        }
        
        public String getImageUrl() {
            return imageUrl;
        }
        
        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }
        
        public int getQuantity() {
            return quantity;
        }
        
        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }
    }
}
