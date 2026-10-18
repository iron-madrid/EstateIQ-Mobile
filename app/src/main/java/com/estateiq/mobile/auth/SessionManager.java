package com.estateiq.mobile.auth;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import com.estateiq.mobile.network.model.User;
import com.google.gson.Gson;
import java.io.IOException;
import java.security.GeneralSecurityException;

public class SessionManager {

    private static final String PREF_NAME = "estateiq_secure_session";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_USER = "user_json";
    private static final String KEY_EMAIL_VERIFIED = "email_verified";
    private static final String KEY_USER_ROLE = "user_role";
    private static final String KEY_CUSTOM_SERVER_URL = "custom_server_url";

    private static SessionManager instance;
    private final SharedPreferences preferences;
    private final Gson gson;

    private SessionManager(@NonNull Context context) {
        this.gson = new Gson();
        SharedPreferences prefs = null;
        try {
            MasterKey masterKey = new MasterKey.Builder(context.getApplicationContext())
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            prefs = EncryptedSharedPreferences.create(
                    context.getApplicationContext(),
                    PREF_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            // Fallback to standard private preferences if Keystore or encryption initialization fails
            prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }
        this.preferences = prefs;
    }

    public static synchronized SessionManager getInstance(@NonNull Context context) {
        if (instance == null) {
            instance = new SessionManager(context.getApplicationContext());
        }
        return instance;
    }

    public static synchronized SessionManager getInstance() {
        return instance;
    }

    public static synchronized void init(@NonNull Context context) {
        if (instance == null) {
            instance = new SessionManager(context.getApplicationContext());
        }
    }

    public synchronized void saveSession(@NonNull String accessToken, @NonNull String refreshToken, @Nullable User user) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString(KEY_ACCESS_TOKEN, accessToken);
        editor.putString(KEY_REFRESH_TOKEN, refreshToken);
        if (user != null) {
            editor.putString(KEY_USER, gson.toJson(user));
            editor.putBoolean(KEY_EMAIL_VERIFIED, user.isEmailVerified());
            if (user.getRole() != null) {
                editor.putString(KEY_USER_ROLE, user.getRole());
            }
        }
        editor.apply();
    }

    public synchronized void saveSession(@NonNull User user) {
        saveUser(user);
    }

    public synchronized void saveAccessToken(@NonNull String accessToken) {
        preferences.edit().putString(KEY_ACCESS_TOKEN, accessToken).apply();
    }

    public synchronized void saveUser(@Nullable User user) {
        if (user != null && preferences != null) {
            SharedPreferences.Editor editor = preferences.edit()
                    .putString(KEY_USER, gson.toJson(user))
                    .putBoolean(KEY_EMAIL_VERIFIED, user.isEmailVerified());
            if (user.getRole() != null) {
                editor.putString(KEY_USER_ROLE, user.getRole());
            }
            editor.apply();
        }
    }

    public synchronized void setUserRole(@NonNull String role) {
        if (preferences != null) {
            preferences.edit().putString(KEY_USER_ROLE, role).apply();
        }
        User user = getUser();
        if (user != null) {
            user.setRole(role);
            saveUser(user);
        }
    }

    @NonNull
    public synchronized String getUserRole() {
        if (preferences != null && preferences.contains(KEY_USER_ROLE)) {
            String role = preferences.getString(KEY_USER_ROLE, null);
            if (role != null && !role.trim().isEmpty()) {
                return role;
            }
        }
        User user = getUser();
        if (user != null && user.getRole() != null && !user.getRole().trim().isEmpty()) {
            return user.getRole();
        }
        return "USER";
    }

    @NonNull
    public synchronized String getRole() {
        return getUserRole();
    }

    public synchronized boolean isEmailVerified() {
        return preferences != null && preferences.getBoolean(KEY_EMAIL_VERIFIED, false);
    }

    @Nullable
    public synchronized String getAccessToken() {
        return preferences != null ? preferences.getString(KEY_ACCESS_TOKEN, null) : null;
    }

    @Nullable
    public synchronized String getRefreshToken() {
        return preferences != null ? preferences.getString(KEY_REFRESH_TOKEN, null) : null;
    }

    @Nullable
    public synchronized User getUser() {
        if (preferences == null) {
            return null;
        }
        String userJson = preferences.getString(KEY_USER, null);
        if (userJson == null) {
            return null;
        }
        try {
            User user = gson.fromJson(userJson, User.class);
            if (user != null) {
                user.setEmailVerified(preferences.getBoolean(KEY_EMAIL_VERIFIED, user.isEmailVerified()));
                if (preferences.contains(KEY_USER_ROLE)) {
                    String role = preferences.getString(KEY_USER_ROLE, user.getRole());
                    user.setRole(role);
                }
            }
            return user;
        } catch (Exception e) {
            return null;
        }
    }

    public synchronized boolean isLoggedIn() {
        String token = getAccessToken();
        return token != null && !token.trim().isEmpty();
    }

    // Buyer Lifestyle Preferences
    private static final String KEY_PREF_CITY = "buyer_pref_city";
    private static final String KEY_PREF_MAX_BUDGET = "buyer_pref_max_budget";
    private static final String KEY_PREF_MIN_BHK = "buyer_pref_min_bhk";
    private static final String KEY_PREF_LIFESTYLE_PRIORITY = "buyer_pref_lifestyle_priority";

    public synchronized void saveBuyerPreferences(String city, long maxBudget, int minBhk, String lifestylePriority) {
        if (preferences != null) {
            preferences.edit()
                    .putString(KEY_PREF_CITY, city)
                    .putLong(KEY_PREF_MAX_BUDGET, maxBudget)
                    .putInt(KEY_PREF_MIN_BHK, minBhk)
                    .putString(KEY_PREF_LIFESTYLE_PRIORITY, lifestylePriority)
                    .apply();
        }
    }

    @NonNull
    public synchronized String getPreferredCity() {
        return preferences != null ? preferences.getString(KEY_PREF_CITY, "All Cities") : "All Cities";
    }

    public synchronized long getMaxBudget() {
        // Default 2.5 Cr (25,000,000)
        return preferences != null ? preferences.getLong(KEY_PREF_MAX_BUDGET, 25000000L) : 25000000L;
    }

    public synchronized int getMinBhk() {
        // Default 3 BHK
        return preferences != null ? preferences.getInt(KEY_PREF_MIN_BHK, 3) : 3;
    }

    @NonNull
    public synchronized String getLifestylePriority() {
        return preferences != null ? preferences.getString(KEY_PREF_LIFESTYLE_PRIORITY, "Luxury Amenities") : "Luxury Amenities";
    }

    public synchronized boolean hasCustomPreferences() {
        return preferences != null && preferences.contains(KEY_PREF_CITY);
    }

    public synchronized void setCustomServerUrl(@Nullable String url) {
        if (preferences != null) {
            if (url == null || url.trim().isEmpty()) {
                preferences.edit().remove(KEY_CUSTOM_SERVER_URL).apply();
            } else {
                preferences.edit().putString(KEY_CUSTOM_SERVER_URL, url.trim()).apply();
            }
        }
    }

    @Nullable
    public synchronized String getCustomServerUrl() {
        if (preferences == null) {
            return null;
        }
        return preferences.getString(KEY_CUSTOM_SERVER_URL, null);
    }

    public synchronized void clearSession() {
        if (preferences != null) {
            String serverUrl = getCustomServerUrl();
            preferences.edit().clear().apply();
            if (serverUrl != null) {
                setCustomServerUrl(serverUrl);
            }
        }
    }
}
