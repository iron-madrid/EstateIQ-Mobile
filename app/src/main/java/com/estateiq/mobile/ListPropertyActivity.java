package com.estateiq.mobile;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.estateiq.mobile.databinding.ActivityListPropertyBinding;
import com.estateiq.mobile.listproperty.ListBasicsFragment;
import com.estateiq.mobile.listproperty.ListDetailsFragment;
import com.estateiq.mobile.listproperty.ListImagesFragment;
import com.estateiq.mobile.listproperty.ListPropertyViewModel;
import com.estateiq.mobile.listproperty.ListReviewFragment;

public class ListPropertyActivity extends AppCompatActivity {

    private ActivityListPropertyBinding binding;
    private ListPropertyViewModel viewModel;
    private int currentStepIndex = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityListPropertyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(ListPropertyViewModel.class);

        setupToolbar();
        setupBackPress();

        if (savedInstanceState == null) {
            goToStep(1);
        } else {
            Integer step = viewModel.getCurrentStep().getValue();
            goToStep(step != null ? step : 1);
        }
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.toolbar.setNavigationOnClickListener(v -> showDiscardDialog());
    }

    private void setupBackPress() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentStepIndex > 1) {
                    goToStep(currentStepIndex - 1);
                } else {
                    showDiscardDialog();
                }
            }
        });
    }

    public void goToStep(int step) {
        if (step < 1 || step > 4) return;
        currentStepIndex = step;
        viewModel.setCurrentStep(step);

        updateProgressUi(step);

        Fragment fragment = createFragmentForStep(step);
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.stepContainer, fragment)
                .commit();
    }

    private Fragment createFragmentForStep(int step) {
        switch (step) {
            case 1:
                return new ListBasicsFragment();
            case 2:
                return new ListDetailsFragment();
            case 3:
                return new ListImagesFragment();
            case 4:
                return new ListReviewFragment();
            default:
                return new ListBasicsFragment();
        }
    }

    private void updateProgressUi(int step) {
        String title;
        switch (step) {
            case 1:
                title = getString(R.string.list_step_basics);
                break;
            case 2:
                title = getString(R.string.list_step_details);
                break;
            case 3:
                title = getString(R.string.list_step_images);
                break;
            case 4:
                title = getString(R.string.list_step_review);
                break;
            default:
                title = "";
                break;
        }

        binding.tvStepProgress.setText(getString(R.string.list_step_format, step, 4) + " • " + title);

        updateDot(binding.dotStep1, step == 1);
        updateDot(binding.dotStep2, step == 2);
        updateDot(binding.dotStep3, step == 3);
        updateDot(binding.dotStep4, step == 4);
    }

    private void updateDot(View dot, boolean isActive) {
        ViewGroup.LayoutParams params = dot.getLayoutParams();
        if (params != null) {
            float density = getResources().getDisplayMetrics().density;
            params.width = (int) ((isActive ? 24 : 8) * density);
            dot.setLayoutParams(params);
        }
        dot.setBackgroundResource(isActive ? R.drawable.bg_step_dot_active : R.drawable.bg_step_dot_inactive);
    }

    public void showDiscardDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.discard_changes)
                .setMessage(R.string.discard_message)
                .setPositiveButton(R.string.discard_confirm, (dialog, which) -> finish())
                .setNegativeButton(R.string.discard_cancel, null)
                .show();
    }
}
