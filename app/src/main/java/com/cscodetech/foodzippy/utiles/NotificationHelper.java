package com.cscodetech.foodzippy.utiles;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.cscodetech.foodzippy.R;

public class NotificationHelper {

    private static final String CHANNEL_ID = "eatggy_order_channel";
    private static final String CHANNEL_NAME = "Order Notifications";
    private static final String CHANNEL_DESC = "Notifications for order status updates";
    private static final int ORDER_PLACED_NOTIFICATION_ID = 1001;
    private static final int ORDER_SCHEDULED_NOTIFICATION_ID = 1002;
    private static final int SUBSCRIPTION_PURCHASED_NOTIFICATION_ID = 1003;

    /**
     * Creates the notification channel (required for Android 8.0+).
     * Call this once during app startup or before showing any notification.
     */
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);
            channel.setShowBadge(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Shows a local notification for successful order placement.
     *
     * @param context    Application/Activity context
     * @param orderId    The placed order ID (shown in notification body)
     * @param tapIntent  Optional intent to open when user taps the notification.
     *                   Pass null to do nothing on tap.
     */
    public static void showOrderPlacedNotification(Context context, String orderId, Intent tapIntent) {
        createNotificationChannel(context);

        // Build the tap action
        PendingIntent pendingIntent = null;
        if (tapIntent != null) {
            tapIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            pendingIntent = PendingIntent.getActivity(context, 0, tapIntent, flags);
        }

        String title = "Order Placed Successfully! \uD83C\uDF89";
        String body = (orderId != null && !orderId.isEmpty())
                ? "Your order #" + orderId + " has been placed. We are preparing it for you!"
                : "Your order has been placed successfully. Sit back and relax!";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_check)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 300, 200, 300})
                .setDefaults(NotificationCompat.DEFAULT_SOUND);

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent);
        }

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(ORDER_PLACED_NOTIFICATION_ID, builder.build());
        } catch (SecurityException e) {
            // Notification permission not granted (Android 13+)
            e.printStackTrace();
        }
    }

    /**
     * Shows a local notification for successful scheduled order placement.
     *
     * @param context      Application/Activity context
     * @param orderId      The placed order ID
     * @param scheduleDate The scheduled date string (e.g. "Sun, 12th Nov")
     * @param scheduleTime The scheduled time string (e.g. "06:30 PM")
     * @param tapIntent    Optional intent to open when user taps the notification
     */
    public static void showOrderScheduledNotification(Context context, String orderId, String scheduleDate, String scheduleTime, Intent tapIntent) {
        createNotificationChannel(context);

        PendingIntent pendingIntent = null;
        if (tapIntent != null) {
            tapIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            pendingIntent = PendingIntent.getActivity(context, 0, tapIntent, flags);
        }

        String title = "Your order schedule successful! \uD83D\uDCC5";
        StringBuilder bodyBuilder = new StringBuilder();
        if (orderId != null && !orderId.isEmpty()) {
            bodyBuilder.append("Order #").append(orderId).append(" is scheduled");
        } else {
            bodyBuilder.append("Your order is scheduled");
        }
        if (scheduleDate != null && !scheduleDate.isEmpty()) {
            bodyBuilder.append(" for ").append(scheduleDate);
        }
        if (scheduleTime != null && !scheduleTime.isEmpty()) {
            bodyBuilder.append(" at ").append(scheduleTime);
        }
        bodyBuilder.append(". We'll prepare it on time!");
        String body = bodyBuilder.toString();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_check)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 300, 200, 300})
                .setDefaults(NotificationCompat.DEFAULT_SOUND);

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent);
        }

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(ORDER_SCHEDULED_NOTIFICATION_ID, builder.build());
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    /**
     * Shows a local notification when subscription plan purchase is successful.
     *
     * @param context   Application/Activity context
     * @param planTitle Subscription plan title
     * @param tapIntent Optional intent to open when user taps the notification
     */
    public static void showSubscriptionPurchasedNotification(Context context, String planTitle, Intent tapIntent) {
        createNotificationChannel(context);

        PendingIntent pendingIntent = null;
        if (tapIntent != null) {
            tapIntent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            pendingIntent = PendingIntent.getActivity(context, 0, tapIntent, flags);
        }

        String title = "Subscription Activated!";
        String body = (planTitle != null && !planTitle.trim().isEmpty())
                ? "Your " + planTitle.trim() + " plan is now active."
                : "Your subscription plan is now active.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_check)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 300, 200, 300})
                .setDefaults(NotificationCompat.DEFAULT_SOUND);

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent);
        }

        try {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
            notificationManager.notify(SUBSCRIPTION_PURCHASED_NOTIFICATION_ID, builder.build());
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }
}
