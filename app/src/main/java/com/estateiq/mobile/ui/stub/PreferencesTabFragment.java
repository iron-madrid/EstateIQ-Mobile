package com.estateiq.mobile.ui.stub;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.FragmentPreferencesTabBinding;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.model.User;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PreferencesTabFragment extends Fragment {

    private FragmentPreferencesTabBinding binding;
    private boolean isUpdatingSwitch = false;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentPreferencesTabBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.setAlpha(0f);
        view.animate().alpha(1f).setDuration(300).start();

        initBrowseModeState();
        setupBuyerPreferences();
        setupBrowseModeToggle();
        setupNotificationToggles();
        setupAboutLinks();
        setupServerConfigRow();
        setupVersionFooter();
        setupDebugDiagnostics();
    }

    private void setupBuyerPreferences() {
        if (binding == null) return;
        SessionManager sm = SessionManager.getInstance(requireContext());

        // 1. Initialize City Chip
        String savedCity = sm.getPreferredCity();
        if ("Gurugram".equalsIgnoreCase(savedCity)) {
            binding.chipCityGurugram.setChecked(true);
        } else if ("Delhi NCR".equalsIgnoreCase(savedCity) || "Delhi".equalsIgnoreCase(savedCity)) {
            binding.chipCityDelhi.setChecked(true);
        } else if ("Noida".equalsIgnoreCase(savedCity)) {
            binding.chipCityNoida.setChecked(true);
        } else if ("Chandigarh".equalsIgnoreCase(savedCity) || "Mohali".equalsIgnoreCase(savedCity)) {
            binding.chipCityChandigarh.setChecked(true);
        } else if ("Bengaluru".equalsIgnoreCase(savedCity)) {
            binding.chipCityBengaluru.setChecked(true);
        } else if ("Mumbai".equalsIgnoreCase(savedCity)) {
            binding.chipCityMumbai.setChecked(true);
        } else {
            binding.chipCityAll.setChecked(true);
        }

        // 2. Initialize Budget Slider (stored in Rupees, slider in Lakhs, e.g. 250 = ₹2.5 Cr)
        long savedBudget = sm.getMaxBudget();
        float sliderLakhs = Math.max(25f, Math.min(1000f, savedBudget / 100000.0f));
        binding.sliderPrefBudget.setValue(sliderLakhs);
        updateBudgetDisplay(sliderLakhs);

        binding.sliderPrefBudget.addOnChangeListener((slider, value, fromUser) -> {
            updateBudgetDisplay(value);
        });

        // 3. Initialize BHK Chip
        int savedBhk = sm.getMinBhk();
        if (savedBhk <= 1) {
            binding.chipBhk1.setChecked(true);
        } else if (savedBhk == 2) {
            binding.chipBhk2.setChecked(true);
        } else if (savedBhk == 3) {
            binding.chipBhk3.setChecked(true);
        } else {
            binding.chipBhk4.setChecked(true);
        }

        // 4. Initialize Lifestyle Priority Chip
        String savedPriority = sm.getLifestylePriority();
        if ("Schools & Family".equalsIgnoreCase(savedPriority)) {
            binding.chipPrioritySchools.setChecked(true);
        } else if ("Commute & Metro".equalsIgnoreCase(savedPriority)) {
            binding.chipPriorityCommute.setChecked(true);
        } else if ("Quiet & Green Spaces".equalsIgnoreCase(savedPriority)) {
            binding.chipPriorityGreens.setChecked(true);
        } else {
            binding.chipPriorityLuxury.setChecked(true);
        }

        // 5. Save Button Click
        binding.btnSavePreferences.setOnClickListener(v -> {
            // Determine City
            String selectedCity = "All Cities";
            int cityId = binding.chipGroupPrefCity.getCheckedChipId();
            if (cityId == R.id.chipCityGurugram) selectedCity = "Gurugram";
            else if (cityId == R.id.chipCityDelhi) selectedCity = "Delhi NCR";
            else if (cityId == R.id.chipCityNoida) selectedCity = "Noida";
            else if (cityId == R.id.chipCityChandigarh) selectedCity = "Chandigarh";
            else if (cityId == R.id.chipCityBengaluru) selectedCity = "Bengaluru";
            else if (cityId == R.id.chipCityMumbai) selectedCity = "Mumbai";

            // Determine Budget
            long budgetVal = (long) (binding.sliderPrefBudget.getValue() * 100000.0);

            // Determine BHK
            int bhkVal = 3;
            int bhkId = binding.chipGroupPrefBhk.getCheckedChipId();
            if (bhkId == R.id.chipBhk1) bhkVal = 1;
            else if (bhkId == R.id.chipBhk2) bhkVal = 2;
            else if (bhkId == R.id.chipBhk3) bhkVal = 3;
            else if (bhkId == R.id.chipBhk4) bhkVal = 4;

            // Determine Priority
            String priorityVal = "Luxury Amenities";
            int prioId = binding.chipGroupPrefPriority.getCheckedChipId();
            if (prioId == R.id.chipPrioritySchools) priorityVal = "Schools & Family";
            else if (prioId == R.id.chipPriorityCommute) priorityVal = "Commute & Metro";
            else if (prioId == R.id.chipPriorityGreens) priorityVal = "Quiet & Green Spaces";
            else if (prioId == R.id.chipPriorityLuxury) priorityVal = "Luxury Amenities";

            sm.saveBuyerPreferences(selectedCity, budgetVal, bhkVal, priorityVal);

            Toast.makeText(
                    requireContext(),
                    "Preferences saved! AI Lifestyle Match will reflect your criteria.",
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private void updateBudgetDisplay(float valueInLakhs) {
        if (binding == null) return;
        if (valueInLakhs >= 100f) {
            float cr = valueInLakhs / 100.0f;
            binding.tvPrefBudgetDisplay.setText(String.format(java.util.Locale.getDefault(), "₹%.1f Cr", cr));
        } else {
            binding.tvPrefBudgetDisplay.setText(String.format(java.util.Locale.getDefault(), "₹%d Lakh", (int) valueInLakhs));
        }
    }

    private void setupVersionFooter() {
        if (binding == null) return;
        binding.tvVersion.setText(getString(R.string.app_version_display, com.estateiq.mobile.BuildConfig.VERSION_NAME));
    }

    private void setupDebugDiagnostics() {
        if (binding == null) return;
        if (com.estateiq.mobile.BuildConfig.DEBUG) {
            binding.dividerDebugDiagnostics.setVisibility(View.VISIBLE);
            binding.rowDebugDiagnostics.setVisibility(View.VISIBLE);
            binding.rowDebugDiagnostics.setOnClickListener(v -> showDebugDiagnosticsDialog());
        } else {
            binding.dividerDebugDiagnostics.setVisibility(View.GONE);
            binding.rowDebugDiagnostics.setVisibility(View.GONE);
        }
    }

    private void showDebugDiagnosticsDialog() {
        SessionManager sm = SessionManager.getInstance(requireContext());
        User u = sm.getUser();
        String userDesc = (u != null)
                ? (u.getName() != null ? u.getName() : "User") + " (" + sm.getUserRole() + ") • " + u.getEmail()
                : "Guest (Not logged in)";

        String report = "• Build Type: " + (com.estateiq.mobile.BuildConfig.DEBUG ? "DEBUG" : "RELEASE") + "\n"
                + "• Version: " + com.estateiq.mobile.BuildConfig.VERSION_NAME + " (Code: " + com.estateiq.mobile.BuildConfig.VERSION_CODE + ")\n"
                + "• Active API: " + ApiClient.getBaseUrl() + "\n"
                + "• Default API: " + com.estateiq.mobile.BuildConfig.API_URL + "\n"
                + "• Active User: " + userDesc + "\n"
                + "• Verification: " + (sm.isEmailVerified() ? "Verified ✓" : "Unverified ⚠") + "\n"
                + "• Network: " + (com.estateiq.mobile.util.EstateIQNotificationManager.NetworkMonitor.getInstance(requireContext()).isOnline() ? "Online" : "Offline");

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("EstateIQ Diagnostics")
                .setMessage(report)
                .setPositiveButton("OK", null)
                .show();
    }

    private void initBrowseModeState() {
        SessionManager sessionManager = SessionManager.getInstance(requireContext());
        User user = sessionManager.getUser();
        boolean initialBrowseMode = user != null && user.isBrowseMode();

        isUpdatingSwitch = true;
        binding.switchBrowseMode.setChecked(initialBrowseMode);
        isUpdatingSwitch = false;
    }

    private void setupBrowseModeToggle() {
        binding.switchBrowseMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isUpdatingSwitch) return;

            SessionManager sessionManager = SessionManager.getInstance(requireContext());
            if (!sessionManager.isLoggedIn()) {
                Toast.makeText(requireContext(), R.string.network_error_retry, Toast.LENGTH_SHORT).show();
                isUpdatingSwitch = true;
                binding.switchBrowseMode.setChecked(!isChecked);
                isUpdatingSwitch = false;
                return;
            }

            // Persist via PATCH /api/auth/me { browseMode: isChecked }
            String token = sessionManager.getAccessToken();
            String bearer = "Bearer " + (token != null ? token : "");

            Map<String, Object> updates = new HashMap<>();
            updates.put("browseMode", isChecked);

            ApiClient.getApiService().updateMe(bearer, updates).enqueue(new Callback<User>() {
                @Override
                public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        User updatedUser = response.body();
                        sessionManager.saveUser(updatedUser);
                    } else {
                        revertSwitch(isChecked);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                    revertSwitch(isChecked);
                    Toast.makeText(getContext(), R.string.network_error, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void revertSwitch(boolean failedState) {
        if (!isAdded()) return;
        isUpdatingSwitch = true;
        binding.switchBrowseMode.setChecked(!failedState);
        isUpdatingSwitch = false;
    }

    private void setupNotificationToggles() {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("estateiq_prefs", Context.MODE_PRIVATE);

        binding.switchPriceDrop.setChecked(prefs.getBoolean("notif_price_drop", true));
        binding.switchNewListing.setChecked(prefs.getBoolean("notif_new_listing", true));
        binding.switchVisitReminder.setChecked(prefs.getBoolean("notif_visit_reminder", true));

        binding.switchPriceDrop.setOnCheckedChangeListener((v, isChecked) -> {
            prefs.edit().putBoolean("notif_price_drop", isChecked).apply();
            if (isChecked && isAdded()) {
                com.estateiq.mobile.util.EstateIQNotificationManager.sendPriceDropAlert(
                        requireContext(),
                        "The Penthouse at DLF Camellias",
                        "₹4.20 Cr"
                );
            }
        });

        binding.switchNewListing.setOnCheckedChangeListener((v, isChecked) -> {
            prefs.edit().putBoolean("notif_new_listing", isChecked).apply();
            if (isChecked && isAdded()) {
                com.estateiq.mobile.util.EstateIQNotificationManager.sendNewListingAlert(
                        requireContext(),
                        "Modern Boulevard Villa",
                        "Sector 8, Chandigarh"
                );
            }
        });

        binding.switchVisitReminder.setOnCheckedChangeListener((v, isChecked) -> {
            prefs.edit().putBoolean("notif_visit_reminder", isChecked).apply();
            if (isChecked && isAdded()) {
                Toast.makeText(requireContext(), "Visit reminders enabled", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupAboutLinks() {
        binding.rowPrivacyPolicy.setOnClickListener(v -> openWebUrl("https://estateiq.in/privacy"));
        binding.rowTermsOfService.setOnClickListener(v -> openWebUrl("https://estateiq.in/terms"));
        binding.rowContactSupport.setOnClickListener(v -> sendSupportEmail());
    }

    private void setupServerConfigRow() {
        if (binding == null) return;
        binding.tvCurrentServerUrl.setText(ApiClient.getBaseUrl());
        binding.rowServerConfig.setOnClickListener(v -> showServerConfigDialog());
    }

    private void showServerConfigDialog() {
        android.widget.EditText input = new android.widget.EditText(requireContext());
        input.setText(ApiClient.getBaseUrl());
        input.setSingleLine(true);
        input.setSelectAllOnFocus(true);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Backend Server URL")
                .setMessage("Enter EstateIQ backend API URL (e.g., http://192.168.1.15:5000/api/)")
                .setView(input)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newUrl = input.getText() != null ? input.getText().toString().trim() : "";
                    if (!newUrl.isEmpty()) {
                        ApiClient.setBaseUrl(newUrl);
                        if (binding != null) {
                            binding.tvCurrentServerUrl.setText(ApiClient.getBaseUrl());
                        }
                        Toast.makeText(requireContext(), "Server URL updated to:\n" + ApiClient.getBaseUrl(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNeutralButton("Reset Default", (dialog, which) -> {
                    ApiClient.setBaseUrl(null);
                    if (binding != null) {
                        binding.tvCurrentServerUrl.setText(ApiClient.getBaseUrl());
                    }
                    Toast.makeText(requireContext(), "Reset to default:\n" + ApiClient.getBaseUrl(), Toast.LENGTH_LONG).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openWebUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not open browser", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendSupportEmail() {
        try {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:support@estateiq.in"));
            intent.putExtra(Intent.EXTRA_SUBJECT, "EstateIQ Mobile Support Request");
            startActivity(Intent.createChooser(intent, getString(R.string.contact_support)));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "No email application found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
