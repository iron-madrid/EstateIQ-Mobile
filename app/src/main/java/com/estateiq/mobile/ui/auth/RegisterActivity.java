package com.estateiq.mobile.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.estateiq.mobile.R;
import com.estateiq.mobile.ScheduleVisitActivity;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ActivityRegisterBinding;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.ui.MainActivity;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private String selectedRole = "USER";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupRoleToggle();
        setupListeners();
    }

    private void setupRoleToggle() {
        updateRoleButtons();

        binding.btnRoleBuyer.setOnClickListener(v -> {
            selectedRole = "USER";
            updateRoleButtons();
        });

        binding.btnRoleSeller.setOnClickListener(v -> {
            selectedRole = "AGENT";
            updateRoleButtons();
        });
    }

    private void updateRoleButtons() {
        boolean isBuyer = "USER".equalsIgnoreCase(selectedRole);

        // Buyer button (Buy / Rent)
        if (isBuyer) {
            binding.btnRoleBuyer.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.olive));
            binding.btnRoleBuyer.setTextColor(ContextCompat.getColor(this, R.color.ivory));
            binding.btnRoleBuyer.setStrokeColor(ContextCompat.getColorStateList(this, R.color.olive));
        } else {
            binding.btnRoleBuyer.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.transparent));
            binding.btnRoleBuyer.setTextColor(ContextCompat.getColor(this, R.color.stone));
            binding.btnRoleBuyer.setStrokeColor(ContextCompat.getColorStateList(this, R.color.stone));
        }

        // Seller button (List / Sell)
        if (!isBuyer) {
            binding.btnRoleSeller.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.olive));
            binding.btnRoleSeller.setTextColor(ContextCompat.getColor(this, R.color.ivory));
            binding.btnRoleSeller.setStrokeColor(ContextCompat.getColorStateList(this, R.color.olive));
        } else {
            binding.btnRoleSeller.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.transparent));
            binding.btnRoleSeller.setTextColor(ContextCompat.getColor(this, R.color.stone));
            binding.btnRoleSeller.setStrokeColor(ContextCompat.getColorStateList(this, R.color.stone));
        }
    }

    private void setupListeners() {
        binding.btnSignUp.setOnClickListener(v -> attemptRegister());

        binding.tvSignInPrompt.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = binding.etName.getText() != null ? binding.etName.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim().toLowerCase(java.util.Locale.ROOT) : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString().trim() : "";

        boolean isValid = true;

        if (name.isEmpty()) {
            binding.tilName.setError(getString(R.string.name_required));
            isValid = false;
        } else {
            binding.tilName.setError(null);
        }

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

        if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError(getString(R.string.passwords_dont_match));
            isValid = false;
        } else {
            binding.tilConfirmPassword.setError(null);
        }

        if (!isValid) {
            return;
        }

        setLoading(true);

        ApiClient.getApiService().register(new User.RegisterRequest(name, email, password, selectedRole)).enqueue(new Callback<User.AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<User.AuthResponse> call, @NonNull Response<User.AuthResponse> response) {
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    User.AuthResponse auth = response.body();
                    SessionManager.getInstance(RegisterActivity.this).saveSession(
                            auth.getAccessToken(),
                            auth.getRefreshToken(),
                            auth.getUser()
                    );

                    Toast.makeText(RegisterActivity.this,
                            "Account created. Verify your email to unlock all features.",
                            Toast.LENGTH_LONG).show();

                    handlePostRegisterNavigation();
                } else {
                    binding.tvRegisterError.setText(R.string.registration_failed);
                    binding.tvRegisterError.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<User.AuthResponse> call, @NonNull Throwable t) {
                setLoading(false);
                binding.tvRegisterError.setText(R.string.network_error_retry);
                binding.tvRegisterError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handlePostRegisterNavigation() {
        String redirectTo = getIntent().getStringExtra(LoginActivity.EXTRA_REDIRECT_TO);

        if (LoginActivity.REDIRECT_BOOKING.equals(redirectTo)) {
            Intent bookingIntent = new Intent(RegisterActivity.this, ScheduleVisitActivity.class);
            bookingIntent.putExtras(getIntent());
            startActivity(bookingIntent);
            finish();
        } else {
            Intent mainIntent = new Intent(RegisterActivity.this, MainActivity.class);
            mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(mainIntent);
            finish();
        }
    }

    private void setLoading(boolean isLoading) {
        binding.progressBarRegister.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnSignUp.setEnabled(!isLoading);
        binding.btnSignUp.setText(isLoading ? "" : getString(R.string.sign_up));
        binding.tvRegisterError.setVisibility(View.GONE);
    }
}
