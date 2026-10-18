package com.estateiq.mobile.ui.stub;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.estateiq.mobile.R;
import com.estateiq.mobile.databinding.FragmentSearchBinding;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.ui.adapter.PropertyAdapter;
import com.estateiq.mobile.ui.detail.PropertyDetailActivity;
import com.estateiq.mobile.viewmodel.SearchViewModel;
import com.google.android.material.chip.Chip;

public class SearchFragment extends Fragment {

    private FragmentSearchBinding binding;
    private SearchViewModel viewModel;
    private PropertyAdapter adapter;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    // Filter states
    private String selectedCity = "All";
    private String selectedType = "Any Type";
    private String selectedBhk = "Any BHK";
    private String selectedBudget = "Any Budget";

    private Double minPrice = null;
    private Double maxPrice = null;

    private boolean isFirstLoad = true;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.setAlpha(0f);
        view.animate().alpha(1f).setDuration(300).start();

        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);

        setupRecyclerView();
        setupSearchInput();
        setupFilterChips();
        observeViewModel();

        // Initial search to display curated inventory
        performSearch(binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "");
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void setupRecyclerView() {
        adapter = new PropertyAdapter(property -> {
            Intent intent = new Intent(requireContext(), PropertyDetailActivity.class);
            intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, property.getId());
            startActivity(intent);
        });

        LinearLayoutManager lm = new LinearLayoutManager(getContext());
        binding.recyclerSearch.setLayoutManager(lm);
        binding.recyclerSearch.setAdapter(adapter);
    }

    private void setupSearchInput() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                debouncedSearch(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void debouncedSearch(String query) {
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        searchRunnable = () -> performSearch(query);
        searchHandler.postDelayed(searchRunnable, 300);
    }

    private void performSearch(String query) {
        viewModel.search(query, selectedCity, selectedType, selectedBhk, minPrice, maxPrice, 1);
    }

    private void setupFilterChips() {
        binding.chipCity.setOnClickListener(v -> showCityMenu());
        binding.chipType.setOnClickListener(v -> showTypeMenu());
        binding.chipBhk.setOnClickListener(v -> showBhkMenu());
        binding.chipBudget.setOnClickListener(v -> showBudgetMenu());
    }

    private void showCityMenu() {
        PopupMenu popup = new PopupMenu(requireContext(), binding.chipCity);
        String[] cities = {
                "All",
                "Mumbai",
                "Delhi NCR",
                "Bangalore",
                "Hyderabad",
                "Pune",
                "Chandigarh Tricity",
                "Goa"
        };
        for (int i = 0; i < cities.length; i++) {
            popup.getMenu().add(0, i, i, cities[i]);
        }
        popup.setOnMenuItemClickListener(item -> {
            selectedCity = item.getTitle().toString();
            boolean isActive = !"All".equals(selectedCity);
            binding.chipCity.setText(isActive ? "City: " + selectedCity : getString(R.string.filter_city));
            binding.chipCity.setChecked(isActive);
            updateChipStyle(binding.chipCity, isActive);
            performSearch(binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "");
            return true;
        });
        popup.show();
    }

    private void showTypeMenu() {
        PopupMenu popup = new PopupMenu(requireContext(), binding.chipType);
        String[] types = {"Any Type", "Apartment", "Villa", "House", "Penthouse", "PG / Co-Living"};
        for (int i = 0; i < types.length; i++) {
            popup.getMenu().add(0, i, i, types[i]);
        }
        popup.setOnMenuItemClickListener(item -> {
            String title = item.getTitle().toString();
            if ("PG / Co-Living".equalsIgnoreCase(title)) {
                selectedType = "pg";
            } else {
                selectedType = title;
            }
            boolean isActive = !"Any Type".equals(selectedType);
            binding.chipType.setText(title);
            binding.chipType.setChecked(isActive);
            updateChipStyle(binding.chipType, isActive);
            performSearch(binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "");
            return true;
        });
        popup.show();
    }

    private void showBhkMenu() {
        PopupMenu popup = new PopupMenu(requireContext(), binding.chipBhk);
        String[] bhkOptions = {"Any BHK", "1 BHK", "2 BHK", "3 BHK", "4+ BHK"};
        for (int i = 0; i < bhkOptions.length; i++) {
            popup.getMenu().add(0, i, i, bhkOptions[i]);
        }
        popup.setOnMenuItemClickListener(item -> {
            selectedBhk = item.getTitle().toString();
            boolean isActive = !"Any BHK".equals(selectedBhk);
            binding.chipBhk.setText(selectedBhk);
            binding.chipBhk.setChecked(isActive);
            updateChipStyle(binding.chipBhk, isActive);
            performSearch(binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "");
            return true;
        });
        popup.show();
    }

    private void showBudgetMenu() {
        PopupMenu popup = new PopupMenu(requireContext(), binding.chipBudget);
        String[] budgets = {
                "Any Budget",
                "Under ₹50L",
                "₹50L–₹1Cr",
                "₹1Cr–₹2Cr",
                "₹2Cr+"
        };
        for (int i = 0; i < budgets.length; i++) {
            popup.getMenu().add(0, i, i, budgets[i]);
        }
        popup.setOnMenuItemClickListener(item -> {
            selectedBudget = item.getTitle().toString();
            boolean isActive = !"Any Budget".equals(selectedBudget);
            binding.chipBudget.setText(selectedBudget);
            binding.chipBudget.setChecked(isActive);
            updateChipStyle(binding.chipBudget, isActive);

            switch (selectedBudget) {
                case "Under ₹50L":
                    minPrice = null;
                    maxPrice = 5000000.0;
                    break;
                case "₹50L–₹1Cr":
                    minPrice = 5000000.0;
                    maxPrice = 10000000.0;
                    break;
                case "₹1Cr–₹2Cr":
                    minPrice = 10000000.0;
                    maxPrice = 20000000.0;
                    break;
                case "₹2Cr+":
                    minPrice = 20000000.0;
                    maxPrice = null;
                    break;
                default:
                    minPrice = null;
                    maxPrice = null;
                    break;
            }

            performSearch(binding.etSearch.getText() != null ? binding.etSearch.getText().toString() : "");
            return true;
        });
        popup.show();
    }

    private void updateChipStyle(Chip chip, boolean isActive) {
        if (isActive) {
            chip.setChipBackgroundColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.olive)));
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            chip.setChipStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.olive)));
        } else {
            chip.setChipBackgroundColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.white)));
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.charcoal));
            chip.setChipStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.cream)));
        }
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = loading != null && loading;
            if (isLoading) {
                if (isFirstLoad) {
                    binding.skeletonContainer.setVisibility(View.VISIBLE);
                    binding.recyclerSearch.setVisibility(View.GONE);
                    binding.emptyState.setVisibility(View.GONE);
                    binding.searchLoading.setVisibility(View.GONE);
                } else {
                    binding.searchLoading.setVisibility(View.VISIBLE);
                }
            } else {
                binding.skeletonContainer.setVisibility(View.GONE);
                binding.searchLoading.setVisibility(View.GONE);
            }
        });

        viewModel.getError().observe(getViewLifecycleOwner(), errorMsg -> {
            if (errorMsg != null && !errorMsg.trim().isEmpty() && isAdded()) {
                binding.skeletonContainer.setVisibility(View.GONE);
                binding.searchLoading.setVisibility(View.GONE);
                android.widget.Toast.makeText(requireContext(), errorMsg, android.widget.Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getProperties().observe(getViewLifecycleOwner(), properties -> {
            isFirstLoad = false;
            binding.skeletonContainer.setVisibility(View.GONE);
            if (properties == null || properties.isEmpty()) {
                adapter.submitList(null);
                Boolean isLoading = viewModel.getIsLoading().getValue();
                boolean showEmpty = isLoading == null || !isLoading;
                binding.emptyState.setVisibility(showEmpty ? View.VISIBLE : View.GONE);
                binding.recyclerSearch.setVisibility(View.GONE);
            } else {
                binding.emptyState.setVisibility(View.GONE);
                binding.recyclerSearch.setVisibility(View.VISIBLE);
                adapter.submitList(properties);

                // Pre-cache search result images for smooth scrolling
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
        });
    }

    @Override
    public void onDestroyView() {
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        super.onDestroyView();
        binding = null;
    }
}
