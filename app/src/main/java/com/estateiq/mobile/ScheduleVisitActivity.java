package com.estateiq.mobile;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ActivityScheduleVisitBinding;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.network.model.Visit;
import com.estateiq.mobile.ui.auth.LoginActivity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ScheduleVisitActivity extends AppCompatActivity {

    public static final String EXTRA_PROPERTY_ID = "property_id";
    public static final String EXTRA_PROPERTY_NAME = "property_name";
    public static final String EXTRA_PROPERTY_IMAGE = "property_image";
    public static final String EXTRA_PROPERTY_LOCATION = "property_location";

    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+91[\\s-]?)?[6-9]\\d{9}$");

    private ActivityScheduleVisitBinding binding;
    private String propertyId;
    private String propertyName;

    private final Calendar selectedCalendar = Calendar.getInstance();
    private boolean dateSelected = false;
    private boolean timeSelected = false;

    private String backendDateString = "";
    private String backendTimeSlotString = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityScheduleVisitBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        propertyId = getIntent().getStringExtra(EXTRA_PROPERTY_ID);
        propertyName = getIntent().getStringExtra(EXTRA_PROPERTY_NAME);

        setupToolbar();
        setupPropertyHeader();
        prefillUserData();
        setupDateTimePickers();
        setupSubmitButton();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(R.string.schedule_visit);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupPropertyHeader() {
        if (propertyName != null && !propertyName.trim().isEmpty()) {
            binding.tvPropertyHeader.setText(propertyName);
        } else {
            binding.tvPropertyHeader.setText(R.string.app_name);
        }

        String location = getIntent().getStringExtra(EXTRA_PROPERTY_LOCATION);
        if (location != null && !location.trim().isEmpty()) {
            binding.tvPropertyLocation.setText(location);
            binding.tvPropertyLocation.setVisibility(View.VISIBLE);
        }

        String imageUrl = getIntent().getStringExtra(EXTRA_PROPERTY_IMAGE);
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder_property)
                    .error(R.drawable.placeholder_property)
                    .centerCrop()
                    .into(binding.ivPropertyThumb);
        }
    }

    private void prefillUserData() {
        SessionManager sessionManager = SessionManager.getInstance(this);
        if (sessionManager != null && sessionManager.isLoggedIn()) {
            User user = sessionManager.getUser();
            if (user != null) {
                if (user.getName() != null && !user.getName().trim().isEmpty()) {
                    binding.etVisitorName.setText(user.getName());
                }
                if (user.getPhone() != null && !user.getPhone().trim().isEmpty()) {
                    binding.etPhone.setText(user.getPhone());
                }
                if (user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
                    binding.etEmail.setText(user.getEmail());
                }
            }
        }
    }

    private void setupDateTimePickers() {
        Calendar today = Calendar.getInstance();

        binding.btnPickDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    ScheduleVisitActivity.this,
                    (view, year, month, dayOfMonth) -> {
                        selectedCalendar.set(Calendar.YEAR, year);
                        selectedCalendar.set(Calendar.MONTH, month);
                        selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        dateSelected = true;

                        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                        backendDateString = isoFormat.format(selectedCalendar.getTime());

                        updateCombinedDisplay();
                    },
                    selectedCalendar.get(Calendar.YEAR),
                    selectedCalendar.get(Calendar.MONTH),
                    selectedCalendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.getDatePicker().setMinDate(today.getTimeInMillis() - 1000);
            datePickerDialog.show();
        });

        binding.btnPickTime.setOnClickListener(v -> {
            TimePickerDialog timePickerDialog = new TimePickerDialog(
                    ScheduleVisitActivity.this,
                    (view, hourOfDay, minute) -> {
                        selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                        selectedCalendar.set(Calendar.MINUTE, minute);
                        timeSelected = true;

                        SimpleDateFormat slotFormat = new SimpleDateFormat("h:mm a", Locale.US);
                        backendTimeSlotString = slotFormat.format(selectedCalendar.getTime());

                        updateCombinedDisplay();
                    },
                    selectedCalendar.get(Calendar.HOUR_OF_DAY),
                    selectedCalendar.get(Calendar.MINUTE),
                    false
            );
            timePickerDialog.show();
        });
    }

    private void updateCombinedDisplay() {
        if (dateSelected && timeSelected) {
            SimpleDateFormat displayFormat = new SimpleDateFormat("EEEE, d MMMM 'at' h:mm a", Locale.getDefault());
            binding.selectedDateTime.setText(displayFormat.format(selectedCalendar.getTime()));
            binding.selectedDateTime.setTextColor(getColor(R.color.charcoal));
        } else if (dateSelected) {
            SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault());
            binding.selectedDateTime.setText(dateFormat.format(selectedCalendar.getTime()) + " (Please pick a time)");
            binding.selectedDateTime.setTextColor(getColor(R.color.stone));
        } else if (timeSelected) {
            SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
            binding.selectedDateTime.setText(timeFormat.format(selectedCalendar.getTime()) + " (Please pick a date)");
            binding.selectedDateTime.setTextColor(getColor(R.color.stone));
        }
    }

    private void setupSubmitButton() {
        binding.btnConfirmBooking.setOnClickListener(v -> submitBooking());
    }

    private void submitBooking() {
        String visitorName = binding.etVisitorName.getText() != null
                ? binding.etVisitorName.getText().toString().trim()
                : "";
        String phone = binding.etPhone.getText() != null
                ? binding.etPhone.getText().toString().trim()
                : "";
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim()
                : "";

        boolean hasError = false;

        if (visitorName.length() < 2) {
            binding.tilVisitorName.setError("Name must be at least 2 characters");
            hasError = true;
        } else {
            binding.tilVisitorName.setError(null);
        }

        if (!PHONE_PATTERN.matcher(phone).matches()) {
            binding.tilPhone.setError(getString(R.string.invalid_phone_format));
            hasError = true;
        } else {
            binding.tilPhone.setError(null);
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(getString(R.string.invalid_email));
            hasError = true;
        } else {
            binding.tilEmail.setError(null);
        }

        if (!dateSelected || !timeSelected || backendDateString.isEmpty() || backendTimeSlotString.isEmpty()) {
            Toast.makeText(this, "Please pick both a date and time slot", Toast.LENGTH_SHORT).show();
            hasError = true;
        }

        if (hasError) {
            return;
        }

        String tourType = binding.rbVideo.isChecked() ? "video" : "in-person";

        setLoading(true);

        Visit.Request request = new Visit.Request(
                propertyId != null ? propertyId : "",
                tourType,
                backendDateString,
                backendTimeSlotString,
                visitorName,
                phone,
                email
        );

        SessionManager sessionManager = SessionManager.getInstance(this);
        String accessToken = sessionManager != null ? sessionManager.getAccessToken() : null;
        String bearer = accessToken != null ? "Bearer " + accessToken : "";

        ApiClient.getApiService().bookVisit(bearer, request).enqueue(new Callback<Visit.Response>() {
            @Override
            public void onResponse(@NonNull Call<Visit.Response> call, @NonNull Response<Visit.Response> response) {
                setLoading(false);
                if (response.isSuccessful()) {
                    Toast.makeText(ScheduleVisitActivity.this, R.string.visit_booked_success, Toast.LENGTH_SHORT).show();
                    com.estateiq.mobile.util.EstateIQNotificationManager.sendVisitConfirmation(
                            ScheduleVisitActivity.this,
                            propertyName != null ? propertyName : "Property",
                            backendDateString,
                            backendTimeSlotString
                    );
                    new Handler(Looper.getMainLooper()).postDelayed(() -> finish(), 1500);
                } else if (response.code() == 403) {
                    String errorBody = "";
                    try {
                        if (response.errorBody() != null) {
                            errorBody = response.errorBody().string();
                        }
                    } catch (Exception ignored) {
                    }
                    if (errorBody.contains("EMAIL_NOT_VERIFIED")) {
                        new AlertDialog.Builder(ScheduleVisitActivity.this)
                                .setTitle("Verify your email")
                                .setMessage("Please verify your email before booking a visit.")
                                .setPositiveButton("Resend Email", (d, w) -> resendVerification())
                                .setNegativeButton("Cancel", (d, w) -> finish())
                                .show();
                        return;
                    }
                    Toast.makeText(ScheduleVisitActivity.this, "Action forbidden. Please verify your account.", Toast.LENGTH_LONG).show();
                } else if (response.code() == 401) {
                    if (sessionManager != null) {
                        sessionManager.clearSession();
                    }
                    Toast.makeText(ScheduleVisitActivity.this, R.string.session_expired, Toast.LENGTH_LONG).show();
                    Intent loginIntent = new Intent(ScheduleVisitActivity.this, LoginActivity.class);
                    loginIntent.putExtra(LoginActivity.EXTRA_REDIRECT_TO, LoginActivity.REDIRECT_BOOKING);
                    loginIntent.putExtra(EXTRA_PROPERTY_ID, propertyId);
                    loginIntent.putExtra(EXTRA_PROPERTY_NAME, propertyName);
                    startActivity(loginIntent);
                    finish();
                } else {
                    String errorMsg = getString(R.string.error_generic);
                    if (response.errorBody() != null) {
                        try {
                            String errStr = response.errorBody().string();
                            JSONObject json = new JSONObject(errStr);
                            if (json.has("error")) {
                                errorMsg = json.getString("error");
                            } else if (json.has("message")) {
                                errorMsg = json.getString("message");
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    Toast.makeText(ScheduleVisitActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Visit.Response> call, @NonNull Throwable t) {
                setLoading(false);
                Toast.makeText(ScheduleVisitActivity.this, R.string.network_error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean isLoading) {
        binding.progressBarBooking.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnConfirmBooking.setEnabled(!isLoading);
        binding.btnPickDate.setEnabled(!isLoading);
        binding.btnPickTime.setEnabled(!isLoading);
        binding.etVisitorName.setEnabled(!isLoading);
        binding.etPhone.setEnabled(!isLoading);
    }

    private void resendVerification() {
        SessionManager sessionManager = SessionManager.getInstance(this);
        String token = sessionManager != null ? sessionManager.getAccessToken() : null;
        String bearer = "Bearer " + (token != null ? token : "");
        ApiClient.getApiService().resendVerification(bearer).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> r) {
                if (r.isSuccessful()) {
                    Toast.makeText(ScheduleVisitActivity.this,
                            "Verification email sent. Check your inbox.",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(ScheduleVisitActivity.this,
                            "Could not send. Try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {
                Toast.makeText(ScheduleVisitActivity.this,
                        "Network error. Try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
