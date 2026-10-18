package com.estateiq.mobile.ui.stub;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.estateiq.mobile.CompareActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.databinding.FragmentFavoritesBinding;
import com.estateiq.mobile.db.FavoritesRepository;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.ui.adapter.PropertyAdapter;
import com.estateiq.mobile.ui.detail.PropertyDetailActivity;
import java.util.ArrayList;
import java.util.List;

public class FavoritesFragment extends Fragment implements PropertyAdapter.OnPropertyClickListener {

    private FragmentFavoritesBinding binding;
    private PropertyAdapter adapter;
    private FavoritesRepository repository;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentFavoritesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = FavoritesRepository.getInstance(requireContext());
        setupRecyclerView();
        setupSwipeRefresh();
        setupCompareButton();
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(this::loadFavorites);
    }

    private void setupCompareButton() {
        binding.btnCompare.setOnClickListener(v -> {
            List<Property> currentList = adapter.getCurrentList();
            if (currentList == null || currentList.size() < 2) return;
            List<String> ids = new ArrayList<>();
            for (Property p : currentList) {
                if (p.getId() != null) ids.add(p.getId());
            }
            Intent i = new Intent(getContext(), CompareActivity.class);
            i.putExtra("property_ids", ids.toArray(new String[0]));
            startActivity(i);
        });
    }

    private void setupRecyclerView() {
        adapter = new PropertyAdapter(this, (property, isFavorite) -> {
            if (!isFavorite) {
                // If a property is removed from favorites within this tab, remove from view
                List<Property> currentList = new ArrayList<>(adapter.getCurrentList());
                currentList.remove(property);
                adapter.submitList(currentList);
                int count = currentList.size();
                binding.tvFavoritesHeader.setText(getString(R.string.saved_properties_count, count));
                binding.btnCompare.setVisibility(count >= 2 ? View.VISIBLE : View.GONE);
                updateVisibility(currentList.isEmpty());
            }
        });

        binding.recyclerFavorites.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerFavorites.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFavorites();
    }

    public void reload() {
        loadFavorites();
    }

    public void loadFavorites() {
        if (binding == null || repository == null) {
            return;
        }

        if (!binding.swipeRefresh.isRefreshing()) {
            binding.progressBarFavorites.setVisibility(View.VISIBLE);
        }

        repository.getAll(favorites -> {
            if (binding != null) {
                binding.progressBarFavorites.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);

                int count = (favorites != null) ? favorites.size() : 0;
                binding.tvFavoritesHeader.setText(getString(R.string.saved_properties_count, count));
                binding.btnCompare.setVisibility(count >= 2 ? View.VISIBLE : View.GONE);

                boolean isEmpty = (favorites == null || favorites.isEmpty());
                updateVisibility(isEmpty);
                adapter.submitList(favorites != null ? favorites : new ArrayList<>());
            }
        });
    }

    private void updateVisibility(boolean isEmpty) {
        if (isEmpty) {
            binding.emptyState.setVisibility(View.VISIBLE);
            binding.recyclerFavorites.setVisibility(View.GONE);
        } else {
            binding.emptyState.setVisibility(View.GONE);
            binding.recyclerFavorites.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onPropertyClick(@NonNull Property property) {
        Intent intent = new Intent(requireContext(), PropertyDetailActivity.class);
        intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, property.getId());
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
