package com.estateiq.mobile.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import androidx.lifecycle.LiveData;
import com.estateiq.mobile.R;
import com.estateiq.mobile.ui.MainActivity;

public class EstateIQNotificationManager {

    public static final String CHANNEL_VISITS = "estateiq_visits";
    public static final String CHANNEL_ALERTS = "estateiq_alerts";

    private static boolean channelsInitialized = false;

    public static synchronized void initChannels(@NonNull Context context) {
        if (channelsInitialized || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        // Channel 1: Visits & Tours
        NotificationChannel visitsChannel = new NotificationChannel(
                CHANNEL_VISITS,
                "EstateIQ Visits & Tours",
                NotificationManager.IMPORTANCE_HIGH
        );
        visitsChannel.setDescription("Confirmation and reminders for scheduled property visits");
        visitsChannel.enableVibration(true);
        visitsChannel.setShowBadge(true);
        manager.createNotificationChannel(visitsChannel);

        // Channel 2: Price Drops & New Listings
        NotificationChannel alertsChannel = new NotificationChannel(
                CHANNEL_ALERTS,
                "EstateIQ Intelligence Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        alertsChannel.setDescription("Real-time price drop notifications and newly matched properties");
        alertsChannel.setShowBadge(true);
        manager.createNotificationChannel(alertsChannel);

        channelsInitialized = true;
    }

    public static void sendVisitConfirmation(
            @NonNull Context context,
            @NonNull String propertyName,
            @NonNull String dateStr,
            @NonNull String timeSlot) {

        initChannels(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                101,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_VISITS)
                .setSmallIcon(R.drawable.ic_shield_check)
                .setContentTitle("Visit Scheduled: " + propertyName)
                .setContentText("Tour confirmed for " + dateStr + " (" + timeSlot + ")")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Your visit for " + propertyName + " is scheduled on " + dateStr + " at " + timeSlot + ". Our verified agent will meet you at the site."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        try {
            NotificationManagerCompat.from(context).notify((int) System.currentTimeMillis(), builder.build());
        } catch (SecurityException ignored) {
            // Permission not granted on Android 13+
        }
    }

    public static void sendPriceDropAlert(
            @NonNull Context context,
            @NonNull String propertyName,
            @NonNull String priceLabel) {

        initChannels(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                102,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_shield_check)
                .setContentTitle("Price Drop Alert: " + propertyName)
                .setContentText("Now available at " + priceLabel)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(propertyName + " has received a new price adjustment. Tap to review updated Price Intelligence."))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        try {
            NotificationManagerCompat.from(context).notify((int) System.currentTimeMillis(), builder.build());
        } catch (SecurityException ignored) {
        }
    }

    public static void sendNewListingAlert(
            @NonNull Context context,
            @NonNull String propertyName,
            @NonNull String location) {

        initChannels(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                103,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_shield_check)
                .setContentTitle("New EstateIQ Match: " + propertyName)
                .setContentText("Curated luxury listing in " + location)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("A new verified listing matching your lifestyle preferences has just been published in " + location + "."))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        try {
            NotificationManagerCompat.from(context).notify((int) System.currentTimeMillis(), builder.build());
        } catch (SecurityException ignored) {
        }
    }

    public static class NetworkMonitor extends LiveData<Boolean> {
        private static NetworkMonitor instance;
        private final ConnectivityManager connectivityManager;
        private final ConnectivityManager.NetworkCallback networkCallback;

        public static synchronized NetworkMonitor getInstance(Context context) {
            if (instance == null) {
                instance = new NetworkMonitor(context.getApplicationContext());
            }
            return instance;
        }

        private NetworkMonitor(Context context) {
            connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            networkCallback = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    postValue(true);
                }

                @Override
                public void onLost(Network network) {
                    postValue(false);
                }
            };
        }

        public boolean isConnected() {
            if (connectivityManager == null) return false;
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities actNw = connectivityManager.getNetworkCapabilities(network);
            return actNw != null && (actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    || actNw.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        }

        public boolean isOnline() {
            return isConnected();
        }

        @Override
        protected void onActive() {
            super.onActive();
            postValue(isConnected());
            try {
                NetworkRequest request = new NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build();
                connectivityManager.registerNetworkCallback(request, networkCallback);
            } catch (Exception ignored) {
            }
        }

        @Override
        protected void onInactive() {
            super.onInactive();
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception ignored) {
            }
        }
    }
}
