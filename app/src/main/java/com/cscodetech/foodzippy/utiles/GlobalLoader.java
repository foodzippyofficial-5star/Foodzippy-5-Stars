package com.cscodetech.foodzippy.utiles;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.cscodetech.foodzippy.R;

/**
 * Global GIF Loader utility class for showing loading indicators throughout the app.
 * Uses a custom GIF animation instead of default Android progress indicators.
 * 
 * Usage:
 * 1. Dialog Loader (for API calls):
 *    GlobalLoader.showLoader(context);
 *    GlobalLoader.hideLoader();
 * 
 * 2. View Loader (for layouts):
 *    GlobalLoader.showViewLoader(activity, containerView);
 *    GlobalLoader.hideViewLoader(activity, containerView);
 * 
 * 3. With custom message:
 *    GlobalLoader.showLoader(context, "Loading restaurants...");
 */
public class GlobalLoader {

    private static Dialog loaderDialog;
    private static View currentLoaderView;

    /**
     * Show the global GIF loader dialog
     * @param context Activity context
     */
    public static void showLoader(Context context) {
        showLoader(context, null);
    }

    /**
     * Show the global GIF loader dialog with custom message
     * @param context Activity context
     * @param message Custom loading message (null to hide text)
     */
    public static void showLoader(Context context, String message) {
        try {
            // Dismiss any existing loader first
            hideLoader();

            if (context == null || (context instanceof Activity && ((Activity) context).isFinishing())) {
                return;
            }

            loaderDialog = new Dialog(context);
            loaderDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            loaderDialog.setContentView(R.layout.dialog_gif_loader);
            loaderDialog.setCancelable(false);
            loaderDialog.setCanceledOnTouchOutside(false);

            // Set full white background covering entire screen
            if (loaderDialog.getWindow() != null) {
                loaderDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
                loaderDialog.getWindow().setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT
                );
            }

            // Load GIF using Glide
            ImageView imgLoader = loaderDialog.findViewById(R.id.img_loader_gif);
            if (imgLoader != null) {
                Glide.with(context)
                        .asGif()
                        .load(R.drawable.comp_1)
                        .apply(new RequestOptions()
                                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                                .override(240, 240))
                        .into(imgLoader);
            }

            // Set message if provided
            TextView txtMessage = loaderDialog.findViewById(R.id.txt_loading_message);
            if (txtMessage != null) {
                if (message != null && !message.isEmpty()) {
                    txtMessage.setText(message);
                    txtMessage.setVisibility(View.VISIBLE);
                } else {
                    txtMessage.setVisibility(View.GONE);
                }
            }

            loaderDialog.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Hide the global GIF loader dialog
     */
    public static void hideLoader() {
        try {
            if (loaderDialog != null && loaderDialog.isShowing()) {
                loaderDialog.dismiss();
            }
            loaderDialog = null;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Check if loader is currently showing
     * @return true if loader is visible
     */
    public static boolean isLoading() {
        return loaderDialog != null && loaderDialog.isShowing();
    }

    /**
     * Show loader as an overlay view within a container (for inline loading)
     * @param activity Activity context
     * @param container Parent container to add loader to
     */
    public static void showViewLoader(Activity activity, ViewGroup container) {
        showViewLoader(activity, container, null);
    }

    /**
     * Show loader as an overlay view within a container with custom message
     * @param activity Activity context
     * @param container Parent container to add loader to
     * @param message Custom loading message
     */
    public static void showViewLoader(Activity activity, ViewGroup container, String message) {
        try {
            if (activity == null || activity.isFinishing() || container == null) {
                return;
            }

            // Remove existing loader view if any
            hideViewLoader(activity, container);

            // Inflate the loader layout
            View loaderView = LayoutInflater.from(activity).inflate(R.layout.layout_global_loader, container, false);
            loaderView.setTag("global_loader_view");

            // Load GIF
            ImageView imgLoader = loaderView.findViewById(R.id.img_loader_gif);
            if (imgLoader != null) {
                Glide.with(activity)
                        .asGif()
                        .load(R.drawable.comp_1)
                        .apply(new RequestOptions()
                                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                                .override(280, 280))
                        .into(imgLoader);
            }

            // Set message
            TextView txtMessage = loaderView.findViewById(R.id.txt_loading_message);
            if (txtMessage != null) {
                if (message != null && !message.isEmpty()) {
                    txtMessage.setText(message);
                    txtMessage.setVisibility(View.VISIBLE);
                } else {
                    txtMessage.setVisibility(View.GONE);
                }
            }

            // Make visible and add to container
            loaderView.setVisibility(View.VISIBLE);
            container.addView(loaderView);
            currentLoaderView = loaderView;

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Hide the view loader from a container
     * @param activity Activity context
     * @param container Parent container containing the loader
     */
    public static void hideViewLoader(Activity activity, ViewGroup container) {
        try {
            if (container == null) return;

            // Find and remove loader view by tag
            View loaderView = container.findViewWithTag("global_loader_view");
            if (loaderView != null) {
                container.removeView(loaderView);
            }
            currentLoaderView = null;

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Show loader in a FrameLayout container (common use case)
     * @param activity Activity context
     * @param frameLayoutId Resource ID of FrameLayout container
     */
    public static void showInFrameLayout(Activity activity, int frameLayoutId) {
        try {
            if (activity == null || activity.isFinishing()) return;
            
            FrameLayout container = activity.findViewById(frameLayoutId);
            if (container != null) {
                showViewLoader(activity, container);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Hide loader from a FrameLayout container
     * @param activity Activity context
     * @param frameLayoutId Resource ID of FrameLayout container
     */
    public static void hideInFrameLayout(Activity activity, int frameLayoutId) {
        try {
            if (activity == null) return;
            
            FrameLayout container = activity.findViewById(frameLayoutId);
            if (container != null) {
                hideViewLoader(activity, container);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Load GIF into any ImageView (for custom loader implementations)
     * @param context Context
     * @param imageView Target ImageView
     */
    public static void loadGifIntoView(Context context, ImageView imageView) {
        try {
            if (context == null || imageView == null) return;
            
            Glide.with(context)
                    .asGif()
                    .load(R.drawable.comp_1)
                    .apply(new RequestOptions()
                            .diskCacheStrategy(DiskCacheStrategy.RESOURCE))
                    .into(imageView);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Clean up resources - call in onDestroy
     */
    public static void cleanup() {
        hideLoader();
        currentLoaderView = null;
    }
}
