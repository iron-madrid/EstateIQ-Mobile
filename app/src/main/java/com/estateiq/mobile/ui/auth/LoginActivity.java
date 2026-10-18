package com.estateiq.mobile.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.ScheduleVisitActivity;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ActivityLoginBinding;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.ui.MainActivity;
import androidx.appcompat.app.AlertDialog;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Button;
import android.view.ViewGroup;
import android.text.InputType;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_REDIRECT_TO = "redirect_to";
    public static final String REDIRECT_BOOKING = "booking";

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupListeners();
    }

    private void setupListeners() {
        binding.btnSignIn.setOnClickListener(v -> attemptLogin());

        binding.tvSignUpPrompt.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            // Propagate redirect extras if present
            if (getIntent().hasExtra(EXTRA_REDIRECT_TO)) {
                intent.putExtras(getIntent());
            }
            startActivity(intent);
        });

        binding.tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());

        binding.btnContinueGuest.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
        });
    }

    private void attemptLogin() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim().toLowerCase(java.util.Locale.ROOT) : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        // Validation
        boolean isValid = true;

        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.email_required));
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(getString(R.string.invalid_email));
            isValid = false;
        } else {
            binding.tilEmail.setError(null);
        }

        if (password.isEmpty()) {
            binding.tilPassword.setError(getString(R.string.password_required));
            isValid = false;
        } else if (password.length() < 6) {
            binding.tilPassword.setError(getString(R.string.password_too_short));
            isValid = false;
        } else {
            binding.tilPassword.setError(null);
        }

        if (!isValid) {
            return;
        }

        setLoading(true);

        ApiClient.getApiService().login(new User.LoginRequest(email, password)).enqueue(new Callback<User.AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<User.AuthResponse> call, @NonNull Response<User.AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    User.AuthResponse auth = response.body();
                    SessionManager.getInstance(LoginActivity.this).saveSession(
                            auth.getAccessToken(),
                            auth.getRefreshToken(),
                            auth.getUser()
                    );

                    String welcomeName = auth.getUser() != null ? auth.getUser().getFirstName() : "back";
                    Toast.makeText(LoginActivity.this, getString(R.string.welcome_back_format, welcomeName), Toast.LENGTH_SHORT).show();

                    handlePostLoginNavigation();
                } else {
                    binding.tvLoginError.setText(R.string.invalid_credentials);
                    binding.tvLoginError.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<User.AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                binding.tvLoginError.setText(R.string.network_error_retry);
                binding.tvLoginError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handlePostLoginNavigation() {
        String redirectTo = getIntent().getStringExtra(EXTRA_REDIRECT_TO);

        if (REDIRECT_BOOKING.equals(redirectTo) || "booking".equals(redirectTo)) {
            Intent bookingIntent = new Intent(LoginActivity.this, ScheduleVisitActivity.class);
            if (getIntent().getExtras() != null) {
                bookingIntent.putExtras(getIntent().getExtras());
            }
            bookingIntent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_ID, getIntent().getStringExtra("property_id"));
            bookingIntent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_NAME, getIntent().getStringExtra("property_name"));
            startActivity(bookingIntent);
            finish();
        } else {
            Intent mainIntent = new Intent(LoginActivity.this, MainActivity.class);
            mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(mainIntent);
            finish();
        }
    }

    private void setLoading(boolean isLoading) {
        binding.progressBarLogin.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnSignIn.setEnabled(!isLoading);
        binding.btnSignIn.setText(isLoading ? "" : getString(R.string.sign_in));
        binding.tvLoginError.setVisibility(View.GONE);
    }

    private void showForgotPasswordDialog() {
        String prefilledEmail = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        final EditText input = new EditText(this);
        input.setHint("Enter your registered email");
        input.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS | InputType.TYPE_CLASS_TEXT);
        if (!prefilledEmail.isEmpty()) {
            input.setText(prefilledEmail);
            input.setSelection(prefilledEmail.length());
        }

        FrameLayout container = new FrameLayout(this);
        int marginHorizontal = (int) (24 * getResources().getDisplayMetrics().density);
        int marginVertical = (int) (8 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.leftMargin = marginHorizontal;
        params.rightMargin = marginHorizontal;
        params.topMargin = marginVertical;
        params.bottomMargin = marginVertical;
        input.setLayoutParams(params);
        container.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Reset Password")
                .setMessage("Enter your email address and we'll send you instructions to reset your password.")
                .setView(container)
                .setPositiveButton("Send Link", null)
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .create();

        dialog.setOnShowListener(d -> {
            Button button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            button.setOnClickListener(view -> {
                String email = input.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
                if (email.isEmpty()) {
                    input.setError("Email is required");
                    return;
                }
                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    input.setError("Please enter a valid email address");
                    return;
                }

                button.setEnabled(false);
                button.setText("Sending...");
                input.setEnabled(false);

                Map<String, String> body = new HashMap<>();
                body.put("email", email);

                ApiClient.getApiService().forgotPassword(body).enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                        if (isFinishing()) return;
                        dialog.dismiss();
                        if (response.isSuccessful()) {
                            new AlertDialog.Builder(LoginActivity.this)
                                    .setTitle("Reset Email Sent")
                                    .setMessage("If an account exists with " + email + ", a password reset link has been dispatched. Please check your inbox and spam folder.")
                                    .setPositiveButton("OK", null)
                                    .show();
                        } else {
                            Toast.makeText(LoginActivity.this, "Unable to send reset email. Please try again.", Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                        if (isFinishing()) return;
                        button.setEnabled(true);
                        button.setText("Send Link");
                        input.setEnabled(true);
                        Toast.makeText(LoginActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        dialog.show();
    }
}
