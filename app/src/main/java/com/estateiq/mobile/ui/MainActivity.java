package com.estateiq.mobile.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ActivityMainBinding;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.ui.auth.LoginActivity;
import com.estateiq.mobile.ui.home.HomeFragment;
import com.estateiq.mobile.ui.stub.FavoritesFragment;
import com.estateiq.mobile.ui.stub.ProfileFragment;
import com.estateiq.mobile.ui.stub.SearchFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        SessionManager.init(getApplicationContext());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }

        setupBottomNavigation();
        observeSessionExpiration();
        observeNetworkStatus();
    }

    private void observeNetworkStatus() {
        com.estateiq.mobile.util.EstateIQNotificationManager.NetworkMonitor.getInstance(this).observe(this, isOnline -> {
            if (binding == null || binding.offlineBanner == null) return;
            View banner = binding.offlineBanner;
            if (Boolean.FALSE.equals(isOnline)) {
                if (banner.getVisibility() != View.VISIBLE) {
                    banner.setVisibility(View.VISIBLE);
                    banner.post(() -> {
                        banner.setTranslationY(-banner.getHeight());
                        banner.animate().translationY(0f).setDuration(300).start();
                    });
                }
            } else {
                if (banner.getVisibility() == View.VISIBLE) {
                    banner.animate()
                            .translationY(-banner.getHeight())
                            .setDuration(300)
                            .withEndAction(() -> banner.setVisibility(View.GONE))
                            .start();
                }
            }
        });
    }

    private void observeSessionExpiration() {
        ApiClient.sessionExpired.observe(this, expired -> {
            if (Boolean.TRUE.equals(expired)) {
                ApiClient.sessionExpired.setValue(false);
                Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show();

                SessionManager.getInstance(this).clearSession();

                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        });
    }

    private void setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            Fragment selectedFragment = null;

            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.nav_search) {
                selectedFragment = new SearchFragment();
            } else if (itemId == R.id.nav_favorites) {
                Fragment current = getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
                if (current instanceof FavoritesFragment) {
                    refreshFavoritesTab();
                    return true;
                }
                selectedFragment = new FavoritesFragment();
            } else if (itemId == R.id.nav_profile) {
                selectedFragment = new ProfileFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                if (selectedFragment instanceof FavoritesFragment) {
                    refreshFavoritesTab();
                }
                return true;
            }
            return false;
        });
    }

    public void refreshFavoritesTab() {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (currentFragment instanceof FavoritesFragment) {
            ((FavoritesFragment) currentFragment).reload();
        }
    }

    public void refreshFavorites() {
        refreshFavoritesTab();
    }

    public void switchToFavoritesTab() {
        if (binding != null && binding.bottomNavigationView != null) {
            binding.bottomNavigationView.setSelectedItemId(R.id.nav_favorites);
        }
    }

    public void switchToHomeTab() {
        if (binding != null && binding.bottomNavigationView != null) {
            binding.bottomNavigationView.setSelectedItemId(R.id.nav_home);
        }
    }

    public void switchToFeedTab() {
        switchToHomeTab();
    }

    public void switchToProfileTab() {
        if (binding != null && binding.bottomNavigationView != null) {
            binding.bottomNavigationView.setSelectedItemId(R.id.nav_profile);
        }
    }

    private void loadFragment(@NonNull Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .commit();
    }
}
