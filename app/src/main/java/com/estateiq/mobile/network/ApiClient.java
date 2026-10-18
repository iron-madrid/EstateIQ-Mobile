package com.estateiq.mobile.network;

import androidx.lifecycle.MutableLiveData;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.network.model.User;
import com.google.gson.Gson;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    public static final String DEFAULT_BASE_URL = com.estateiq.mobile.BuildConfig.API_URL;
    private static String customBaseUrl = null;
    public static final MutableLiveData<Boolean> sessionExpired = new MutableLiveData<>();

    private static final Object REFRESH_LOCK = new Object();
    private static Retrofit retrofit = null;
    private static ApiService apiService = null;

    private ApiClient() {
        // Private constructor for singleton
    }

    public static boolean isEmulator() {
        return android.os.Build.FINGERPRINT != null && 
            (android.os.Build.FINGERPRINT.contains("generic") || 
             android.os.Build.FINGERPRINT.contains("emulator") || 
             android.os.Build.HARDWARE.contains("goldfish") || 
             android.os.Build.HARDWARE.contains("ranchu"));
    }

    public static synchronized String getBaseUrl() {
        if (customBaseUrl != null && !customBaseUrl.trim().isEmpty()) {
            return customBaseUrl;
        }
        SessionManager sm = SessionManager.getInstance();
        if (sm != null && sm.getCustomServerUrl() != null) {
            return sm.getCustomServerUrl();
        }
        // If running inside Android Emulator, route localhost or private LAN fallback through 10.0.2.2 loopback
        if (isEmulator()) {
            return "http://10.0.2.2:5000/api/";
        }
        return DEFAULT_BASE_URL;
    }

    public static String getProxiedImageUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return url;
        }
        if (url.contains("/api/proxy-image")) {
            return url;
        }
        // On emulator, route external URLs through backend proxy to avoid emulator DNS resolution failure
        if (isEmulator() && url.startsWith("http")) {
            try {
                return getBaseUrl() + "proxy-image?url=" + java.net.URLEncoder.encode(url, "UTF-8");
            } catch (Exception ignored) {
                return url;
            }
        }
        return url;
    }

    public static synchronized void setBaseUrl(String newUrl) {
        if (newUrl == null || newUrl.trim().isEmpty()) {
            customBaseUrl = null;
            SessionManager sm = SessionManager.getInstance();
            if (sm != null) sm.setCustomServerUrl(null);
        } else {
            String sanitized = newUrl.trim();
            if (!sanitized.endsWith("/")) {
                sanitized += "/";
            }
            if (!sanitized.endsWith("/api/")) {
                sanitized += "api/";
            }
            customBaseUrl = sanitized;
            SessionManager sm = SessionManager.getInstance();
            if (sm != null) sm.setCustomServerUrl(sanitized);
        }
        retrofit = null;
        apiService = null;
    }

    public static synchronized Retrofit getRetrofitInstance() {
        if (retrofit == null) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .addInterceptor(new HeaderInterceptor())
                    .addInterceptor(new AuthenticatorInterceptor())
                    .addInterceptor(loggingInterceptor)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(getBaseUrl())
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static synchronized ApiService getApiService() {
        if (apiService == null) {
            apiService = getRetrofitInstance().create(ApiService.class);
        }
        return apiService;
    }

    /**
     * Header interceptor: injects X-Client: mobile and Authorization header.
     */
    private static class HeaderInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            Request original = chain.request();
            Request.Builder requestBuilder = original.newBuilder()
                    .header("X-Client", "mobile");

            SessionManager sessionManager = SessionManager.getInstance();
            String path = original.url().encodedPath();

            // Only add token if not already present
            if (original.header("Authorization") == null && sessionManager != null) {
                if (path.contains("auth/refresh")) {
                    String refreshToken = sessionManager.getRefreshToken();
                    if (refreshToken != null && !refreshToken.isEmpty()) {
                        requestBuilder.header("Authorization", "Bearer " + refreshToken);
                    }
                } else {
                    String accessToken = sessionManager.getAccessToken();
                    if (accessToken != null && !accessToken.isEmpty()) {
                        requestBuilder.header("Authorization", "Bearer " + accessToken);
                    }
                }
            }

            return chain.proceed(requestBuilder.build());
        }
    }

    /**
     * Interceptor to detect 401 Unauthorized responses and synchronously refresh the token.
     */
    private static class AuthenticatorInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            Response response = chain.proceed(request);

            if (response.code() == 401) {
                String path = request.url().encodedPath();
                // Do not attempt token refresh on login, register, or refresh endpoints
                if (path.contains("auth/login") || path.contains("auth/register") || path.contains("auth/refresh")) {
                    return response;
                }

                synchronized (REFRESH_LOCK) {
                    SessionManager sessionManager = SessionManager.getInstance();
                    if (sessionManager == null) {
                        return response;
                    }

                    String currentToken = sessionManager.getAccessToken();
                    String requestAuthHeader = request.header("Authorization");
                    String currentAuthHeader = currentToken != null ? "Bearer " + currentToken : null;

                    // If token was already refreshed by another concurrent thread, retry immediately
                    if (currentAuthHeader != null && !currentAuthHeader.equals(requestAuthHeader)) {
                        response.close();
                        Request newRequest = request.newBuilder()
                                .header("Authorization", currentAuthHeader)
                                .build();
                        return chain.proceed(newRequest);
                    }

                    String refreshToken = sessionManager.getRefreshToken();
                    if (refreshToken == null || refreshToken.trim().isEmpty()) {
                        sessionManager.clearSession();
                        sessionExpired.postValue(true);
                        return response;
                    }

                    // Synchronously invoke refresh endpoint
                    Request refreshRequest = new Request.Builder()
                            .url(getBaseUrl() + "auth/refresh")
                            .post(RequestBody.create(new byte[0], null))
                            .header("X-Client", "mobile")
                            .header("Authorization", "Bearer " + refreshToken)
                            .build();

                    Response refreshResponse = null;
                    try {
                        refreshResponse = chain.proceed(refreshRequest);
                        if (refreshResponse.isSuccessful() && refreshResponse.body() != null) {
                            String responseBody = refreshResponse.body().string();
                            User.AuthResponse authResponse = new Gson().fromJson(responseBody, User.AuthResponse.class);

                            if (authResponse != null && authResponse.getAccessToken() != null) {
                                String newAccessToken = authResponse.getAccessToken();
                                String newRefreshToken = authResponse.getRefreshToken() != null
                                        ? authResponse.getRefreshToken()
                                        : refreshToken;
                                sessionManager.saveSession(newAccessToken, newRefreshToken, authResponse.getUser());

                                refreshResponse.close();
                                response.close();

                                Request retryRequest = request.newBuilder()
                                        .header("Authorization", "Bearer " + newAccessToken)
                                        .build();
                                return chain.proceed(retryRequest);
                            }
                        }
                    } catch (Exception ignored) {
                    } finally {
                        if (refreshResponse != null) {
                            refreshResponse.close();
                        }
                    }

                    // If refresh failed, invalidate session and notify listeners
                    sessionManager.clearSession();
                    sessionExpired.postValue(true);
                }
            }

            return response;
        }
    }
}
