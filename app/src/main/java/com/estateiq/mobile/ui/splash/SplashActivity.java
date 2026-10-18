package com.estateiq.mobile.ui.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ActivitySplashBinding;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.ui.MainActivity;
import com.estateiq.mobile.ui.auth.LoginActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final long MIN_SPLASH_DURATION_MS = 800L;
    private ActivitySplashBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long splashStartTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        SessionManager.init(getApplicationContext());
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        splashStartTime = System.currentTimeMillis();
        startBrandingAnimations();
        checkSessionAndNavigate();
    }

    private void startBrandingAnimations() {
        if (binding == null) return;
        binding.ivSplashIcon.setAlpha(0f);
        binding.tvSplashLogo.setAlpha(0f);
        binding.tvSplashTagline.setAlpha(0f);

        binding.ivSplashIcon.animate().alpha(1f).setDuration(600).start();
        binding.tvSplashLogo.animate().alpha(1f).setDuration(600).start();
        binding.tvSplashTagline.animate().alpha(1f).setDuration(600).setStartDelay(300).start();
    }

    private void checkSessionAndNavigate() {
        SessionManager sessionManager = SessionManager.getInstance(this);

        if (!sessionManager.isLoggedIn()) {
            navigateWithDelay(LoginActivity.class);
            return;
        }

        // User is logged in: verify session with /auth/me
        ApiClient.getApiService().getMe().enqueue(new Callback<User>() {
            @Override
            public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                if (response.isSuccessful() && response.body() != null) {
                    sessionManager.saveSession(response.body());
                    navigateWithDelay(MainActivity.class);
                } else if (response.code() == 401) {
                    sessionManager.clearSession();
                    navigateWithDelay(LoginActivity.class);
                } else {
                    // Other server errors: allow offline cached user or proceed to main
                    if (sessionManager.getUser() != null) {
                        navigateWithDelay(MainActivity.class);
                    } else {
                        navigateWithDelay(LoginActivity.class);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                // Network unavailable: if cached user exists, allow offline access to app
                if (sessionManager.getUser() != null) {
                    navigateWithDelay(MainActivity.class);
                } else {
                    navigateWithDelay(LoginActivity.class);
                }
            }
        });
    }

    private void navigateWithDelay(Class<?> targetActivity) {
        long elapsed = System.currentTimeMillis() - splashStartTime;
        long remaining = Math.max(0L, MIN_SPLASH_DURATION_MS - elapsed);

        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            startActivity(new Intent(SplashActivity.this, targetActivity));
            overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
            finish();
        }, remaining);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
