package com.example.cinenow;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/**
 * Fires the system notifications required by the assignment:
 * one when the API content loads successfully, one when the fetch fails.
 * minSdk is 26, so a NotificationChannel is always required (and created here).
 */
public final class NotificationHelper {

    private static final String CHANNEL_ID = "cinenow_updates";
    private static final int NOTIFICATION_ID = 1001;

    private NotificationHelper() {
        // Static utility class — not instantiable.
    }

    public static void showSuccess(Context context, int movieCount) {
        show(context,
                context.getString(R.string.notif_success_title),
                context.getString(R.string.notif_success_text, movieCount));
    }

    public static void showTvSuccess(Context context, int showCount) {
        show(context,
                context.getString(R.string.notif_success_title),
                context.getString(R.string.notif_success_text_tv, showCount));
    }

    public static void showError(Context context) {
        show(context,
                context.getString(R.string.notif_error_title),
                context.getString(R.string.notif_error_text));
    }

    private static void show(Context context, String title, String text) {
        ensureChannel(context);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_movie)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setColor(context.getColor(R.color.pink))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (manager.areNotificationsEnabled()) {
            try {
                manager.notify(NOTIFICATION_ID, builder.build());
            } catch (SecurityException ignored) {
                // POST_NOTIFICATIONS was revoked — nothing more we can do.
            }
        }
    }

    private static void ensureChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.notif_channel_desc));

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }
}
