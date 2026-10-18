package com.estateiq.mobile.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.estateiq.mobile.ChatActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.FragmentHomeBinding;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.ApiService;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.ui.adapter.PropertyAdapter;
import com.estateiq.mobile.ui.detail.PropertyDetailActivity;
import com.estateiq.mobile.viewmodel.PropertyListViewModel;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment implements PropertyAdapter.OnPropertyClickListener {

    private FragmentHomeBinding binding;
    private PropertyListViewModel viewModel;
    private PropertyAdapter adapter;

    private boolean isFirstLoad = true;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.setAlpha(0f);
        view.animate().alpha(1f).setDuration(300).start();

        setupGreeting();
        setupVerifyBanner();
        setupRecyclerView();
        setupSwipeRefresh();
        setupRetryButton();
        setupFab();
        setupViewModel();
    }

    private void setupFab() {
        binding.fabAskAI.setOnClickListener(v -> {
            startActivity(new Intent(getContext(), ChatActivity.class));
        });
    }

    private void setupVerifyBanner() {
        if (SessionManager.getInstance(requireContext()).isEmailVerified()) {
            binding.verifyBanner.setVisibility(View.GONE);
        } else {
            binding.verifyBanner.setVisibility(View.VISIBLE);
            binding.verifyBanner.setOnResendClickListener(() -> {
                String token = SessionManager.getInstance(requireContext()).getAccessToken();
                String bearer = "Bearer " + (token != null ? token : "");
                ApiClient.getApiService().resendVerification(bearer).enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> r) {
                        if (r.isSuccessful()) {
                            Toast.makeText(getContext(),
                                    "Verification email sent. Check your inbox.",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(getContext(),
                                    "Could not send. Try again.", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {
                        Toast.makeText(getContext(),
                                "Network error. Try again.", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
    }

    private void setupGreeting() {
        SessionManager sessionManager = SessionManager.getInstance(requireContext());
        if (sessionManager.isLoggedIn()) {
            User user = sessionManager.getUser();
            String name = user != null ? user.getFirstName() : "there";
            binding.tvHomeGreeting.setText(getString(R.string.greeting_user_format, name));
        } else {
            binding.tvHomeGreeting.setText(R.string.home_title);
        }
    }

    private void setupRecyclerView() {
        adapter = new PropertyAdapter(this);
        binding.recyclerViewProperties.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewProperties.setAdapter(adapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener(() -> {
            setupGreeting();
            if (viewModel != null) {
                viewModel.fetchProperties();
            }
        });
    }

    private void setupRetryButton() {
        binding.btnRetry.setOnClickListener(v -> {
            if (viewModel != null) {
                viewModel.fetchProperties();
            }
        });
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(PropertyListViewModel.class);

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            if (Boolean.TRUE.equals(isLoading)) {
                if (isFirstLoad) {
                    binding.skeletonContainer.setVisibility(View.VISIBLE);
                    binding.recyclerViewProperties.setVisibility(View.GONE);
                    binding.progressBar.setVisibility(View.GONE);
                } else if (!binding.swipeRefreshLayout.isRefreshing()) {
                    binding.progressBar.setVisibility(View.VISIBLE);
                }
                binding.layoutError.setVisibility(View.GONE);
                binding.tvEmptyState.setVisibility(View.GONE);
            } else {
                binding.skeletonContainer.setVisibility(View.GONE);
                binding.progressBar.setVisibility(View.GONE);
                binding.swipeRefreshLayout.setRefreshing(false);
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMessage -> {
            if (errorMessage != null && !errorMessage.trim().isEmpty()) {
                isFirstLoad = false;
                binding.skeletonContainer.setVisibility(View.GONE);
                List<Property> current = viewModel.getProperties().getValue();
                if (current != null && !current.isEmpty()) {
                    // Cached properties are actively displayed; do not blank out the feed!
                    binding.layoutError.setVisibility(View.GONE);
                    binding.recyclerViewProperties.setVisibility(View.VISIBLE);
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Offline Mode: Showing cached properties", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    binding.tvErrorMessage.setText(errorMessage);
                    binding.layoutError.setVisibility(View.VISIBLE);
                    binding.recyclerViewProperties.setVisibility(View.GONE);
                    binding.tvEmptyState.setVisibility(View.GONE);
                }
            } else {
                binding.layoutError.setVisibility(View.GONE);
            }
        });

        viewModel.getProperties().observe(getViewLifecycleOwner(), this::handlePropertiesList);
    }

    private void handlePropertiesList(List<Property> properties) {
        isFirstLoad = false;
        binding.skeletonContainer.setVisibility(View.GONE);
        if (properties == null || properties.isEmpty()) {
            adapter.submitList(null);
            binding.recyclerViewProperties.setVisibility(View.GONE);
            if (binding.layoutError.getVisibility() != View.VISIBLE) {
                binding.tvEmptyState.setVisibility(View.VISIBLE);
            }
        } else {
            binding.tvEmptyState.setVisibility(View.GONE);
            binding.layoutError.setVisibility(View.GONE);
            binding.recyclerViewProperties.setVisibility(View.VISIBLE);
            adapter.submitList(properties);

            // Pre-cache top property images for instant, buttery scrolling
            if (getContext() != null) {
                int preloadLimit = Math.min(properties.size(), 6);
                for (int i = 0; i < preloadLimit; i++) {
                    String imgUrl = properties.get(i).getImage();
                    if (imgUrl != null && !imgUrl.trim().isEmpty()) {
                        com.bumptech.glide.Glide.with(this)
                                .load(imgUrl)
                                .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                                .preload();
                    }
                }
            }
        }
    }

    @Override
    public void onPropertyClick(@NonNull Property property) {
        Intent intent = new Intent(requireContext(), PropertyDetailActivity.class);
        intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, property.getId());
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        setupGreeting();
        setupVerifyBanner();
        syncUserVerification();
        if (viewModel != null) {
            viewModel.fetchProperties();
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void syncUserVerification() {
        SessionManager sessionManager = SessionManager.getInstance(requireContext());
        if (sessionManager.isLoggedIn() && !sessionManager.isEmailVerified()) {
            ApiClient.getApiService().getMe().enqueue(new Callback<User>() {
                @Override
                public void onResponse(@NonNull Call<User> call, @NonNull Response<User> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        User user = response.body();
                        if (user.isEmailVerified()) {
                            sessionManager.saveSession(
                                    sessionManager.getAccessToken(),
                                    sessionManager.getRefreshToken(),
                                    user
                            );
                            if (binding != null && binding.verifyBanner != null) {
                                binding.verifyBanner.setVisibility(View.GONE);
                            }
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull Call<User> call, @NonNull Throwable t) {
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
