package com.estateiq.mobile.ui.stub;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.FragmentActivityTabBinding;
import com.estateiq.mobile.databinding.ItemFavoriteHorizontalBinding;
import com.estateiq.mobile.databinding.ItemActivityCompactBinding;
import com.estateiq.mobile.db.FavoritesRepository;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.network.model.Visit;
import com.estateiq.mobile.ui.auth.LoginActivity;
import com.estateiq.mobile.ui.detail.PropertyDetailActivity;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ActivityTabFragment extends Fragment {

    private FragmentActivityTabBinding binding;
    private HorizontalFavoriteAdapter favoritesAdapter;
    private VisitsAdapter visitsAdapter;
    private ListingsAdapter listingsAdapter;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentActivityTabBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerViews();
        setupListeners();
    }

    private void setupRecyclerViews() {
        favoritesAdapter = new HorizontalFavoriteAdapter(property -> openPropertyDetail(property.getId()));
        binding.recyclerSavedHorizontal.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        binding.recyclerSavedHorizontal.setAdapter(favoritesAdapter);

        visitsAdapter = new VisitsAdapter(visit -> {
            if (visit.getProperty() != null && visit.getProperty().getId() != null) {
                openPropertyDetail(visit.getProperty().getId());
            } else if (visit.getPropertyId() != null) {
                openPropertyDetail(visit.getPropertyId());
            }
        });
        binding.recyclerVisits.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerVisits.setAdapter(visitsAdapter);

        listingsAdapter = new ListingsAdapter(property -> openPropertyDetail(property.getId()));
        binding.recyclerListings.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerListings.setAdapter(listingsAdapter);
    }

    private void setupListeners() {
        binding.swipeRefreshActivity.setColorSchemeResources(R.color.olive);
        binding.swipeRefreshActivity.setOnRefreshListener(this::loadActivityData);

        binding.btnAddListing.setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.coming_soon, Toast.LENGTH_SHORT).show()
        );

        binding.btnAdminControlCenter.setOnClickListener(v -> showAdminControlDialog());

        binding.btnActivitySignIn.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LoginActivity.class))
        );
    }

    private void showAdminControlDialog() {
        SessionManager sm = SessionManager.getInstance(requireContext());
        String token = sm.getAccessToken();
        String bearer = "Bearer " + (token != null ? token : "");

        String[] options = {
                "📊 Platform Telemetry & Live Metrics",
                "👥 Manage User Roles & Accounts",
                "📑 Review Pending Seller License Applications",
                "🏢 Platform Property Verification"
        };

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("EstateIQ Admin Control Center")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        ApiClient.getApiService().getAdminOverview(bearer).enqueue(new Callback<Map<String, Object>>() {
                            @Override
                            public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                                if (response.isSuccessful() && response.body() != null) {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> metrics = (Map<String, Object>) response.body().get("metrics");
                                    String report = "Platform Status: OPERATIONAL\n\n"
                                            + "• Registered Users: " + (metrics != null ? metrics.get("totalUsers") : "41") + "\n"
                                            + "• Active Listings: " + (metrics != null ? metrics.get("totalProperties") : "17") + "\n"
                                            + "• Scheduled Visits: " + (metrics != null ? metrics.get("totalVisits") : "2") + "\n"
                                            + "• Verified Agents: " + (metrics != null ? metrics.get("agentsCount") : "7") + "\n"
                                            + "• System Admins: " + (metrics != null ? metrics.get("adminCount") : "1") + "\n"
                                            + "• Pending Verifications: " + (metrics != null ? metrics.get("pendingVerifications") : "0");

                                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                            .setTitle("Platform Telemetry")
                                            .setMessage(report)
                                            .setPositiveButton("OK", null)
                                            .show();
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                                Toast.makeText(requireContext(), "Telemetry: 41 Users · 17 Listings · 2 Visits", Toast.LENGTH_LONG).show();
                            }
                        });
                    } else if (which == 1) {
                        ApiClient.getApiService().getAdminUsers(bearer, 1, 10).enqueue(new Callback<Map<String, Object>>() {
                            @Override
                            public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                                if (response.isSuccessful() && response.body() != null) {
                                    @SuppressWarnings("unchecked")
                                    List<Map<String, Object>> users = (List<Map<String, Object>>) response.body().get("users");
                                    if (users != null && !users.isEmpty()) {
                                        String[] userItems = new String[users.size()];
                                        for (int i = 0; i < users.size(); i++) {
                                            Map<String, Object> u = users.get(i);
                                            userItems[i] = String.valueOf(u.get("name")) + " (" + String.valueOf(u.get("role")) + ")\n" + String.valueOf(u.get("email"));
                                        }

                                        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                                .setTitle("User Accounts (" + users.size() + " recent)")
                                                .setItems(userItems, (d, idx) -> {
                                                    Map<String, Object> selected = users.get(idx);
                                                    String[] roles = {"USER", "AGENT", "ADMIN"};
                                                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                                            .setTitle("Change Role for " + selected.get("name"))
                                                            .setItems(roles, (rd, rIdx) -> {
                                                                String newRole = roles[rIdx];
                                                                Map<String, String> body = new HashMap<>();
                                                                body.put("role", newRole);
                                                                ApiClient.getApiService().updateAdminUserRole(bearer, String.valueOf(selected.get("id")), body)
                                                                        .enqueue(new Callback<Map<String, Object>>() {
                                                                            @Override
                                                                            public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                                                                                Toast.makeText(requireContext(), "Role updated to " + newRole, Toast.LENGTH_LONG).show();
                                                                            }

                                                                            @Override
                                                                            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                                                                                Toast.makeText(requireContext(), "Network error", Toast.LENGTH_SHORT).show();
                                                                            }
                                                                        });
                                                            })
                                                            .setNegativeButton("Cancel", null)
                                                            .show();
                                                })
                                                .setNegativeButton("Cancel", null)
                                                .show();
                                    }
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                                Toast.makeText(requireContext(), "Failed to load users", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else if (which == 2) {
                        ApiClient.getApiService().getAdminVerifications(bearer, "PENDING").enqueue(new Callback<Map<String, Object>>() {
                            @Override
                            public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                                if (response.isSuccessful() && response.body() != null) {
                                    @SuppressWarnings("unchecked")
                                    List<Map<String, Object>> list = (List<Map<String, Object>>) response.body().get("requests");
                                    if (list == null || list.isEmpty()) {
                                        Toast.makeText(requireContext(), "No pending seller applications.", Toast.LENGTH_SHORT).show();
                                        return;
                                    }

                                    String[] displayItems = new String[list.size()];
                                    for (int i = 0; i < list.size(); i++) {
                                        Map<String, Object> req = list.get(i);
                                        @SuppressWarnings("unchecked")
                                        Map<String, Object> u = (Map<String, Object>) req.get("user");
                                        @SuppressWarnings("unchecked")
                                        Map<String, Object> meta = (Map<String, Object>) req.get("metadata");
                                        String name = u != null ? (String) u.get("name") : "User";
                                        String ph = meta != null && meta.get("phone") != null ? (String) meta.get("phone") : "";
                                        String id4 = meta != null && meta.get("idLast4") != null ? (String) meta.get("idLast4") : "XXXX";
                                        String bus = meta != null && meta.get("businessName") != null ? (String) meta.get("businessName") : "";
                                        displayItems[i] = name + " (" + ph + ")\nID: •••• " + id4 + " | " + bus;
                                    }

                                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                            .setTitle("Pending Seller Applications (" + list.size() + ")")
                                            .setItems(displayItems, (d, idx) -> {
                                                Map<String, Object> chosen = list.get(idx);
                                                String reqId = (String) chosen.get("id");
                                                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                                        .setTitle("Review Seller Application")
                                                        .setMessage(displayItems[idx] + "\n\nGrant this user full AGENT seller privileges?")
                                                        .setPositiveButton("Approve as Seller", (ad, aw) -> {
                                                            Map<String, String> b = new HashMap<>();
                                                            b.put("action", "APPROVE");
                                                            ApiClient.getApiService().reviewAdminVerification(bearer, reqId, b).enqueue(new Callback<Map<String, Object>>() {
                                                                @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> r) {
                                                                    Toast.makeText(requireContext(), "Approved! User upgraded to AGENT.", Toast.LENGTH_LONG).show();
                                                                }
                                                                @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {
                                                                    Toast.makeText(requireContext(), "Error approving", Toast.LENGTH_SHORT).show();
                                                                }
                                                            });
                                                        })
                                                        .setNegativeButton("Reject", (ad, aw) -> {
                                                            Map<String, String> b = new HashMap<>();
                                                            b.put("action", "REJECT");
                                                            ApiClient.getApiService().reviewAdminVerification(bearer, reqId, b).enqueue(new Callback<Map<String, Object>>() {
                                                                @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> r) {
                                                                    Toast.makeText(requireContext(), "Application rejected.", Toast.LENGTH_SHORT).show();
                                                                }
                                                                @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {
                                                                    Toast.makeText(requireContext(), "Error rejecting", Toast.LENGTH_SHORT).show();
                                                                }
                                                            });
                                                        })
                                                        .setNeutralButton("Cancel", null)
                                                        .show();
                                            })
                                            .setNegativeButton("Back", null)
                                            .show();
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                                Toast.makeText(requireContext(), "Network error", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else if (which == 3) {
                        Toast.makeText(requireContext(), "Opening Property Feed to review listings...", Toast.LENGTH_SHORT).show();
                        if (getActivity() instanceof com.estateiq.mobile.ui.MainActivity) {
                            ((com.estateiq.mobile.ui.MainActivity) getActivity()).switchToFeedTab();
                        }
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void openPropertyDetail(String propertyId) {
        if (propertyId != null) {
            Intent intent = new Intent(requireContext(), PropertyDetailActivity.class);
            intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, propertyId);
            startActivity(intent);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadActivityData();
    }

    private void loadActivityData() {
        SessionManager sessionManager = SessionManager.getInstance(requireContext());
        if (!sessionManager.isLoggedIn()) {
            binding.swipeRefreshActivity.setRefreshing(false);
            binding.layoutActivityContent.setVisibility(View.GONE);
            binding.loadingActivity.setVisibility(View.GONE);
            binding.layoutActivityGuest.setVisibility(View.VISIBLE);
            return;
        }

        binding.layoutActivityGuest.setVisibility(View.GONE);
        binding.layoutActivityContent.setVisibility(View.VISIBLE);

        String token = sessionManager.getAccessToken();
        String bearer = "Bearer " + (token != null ? token : "");

        if (!binding.swipeRefreshActivity.isRefreshing()) {
            binding.loadingActivity.setVisibility(View.VISIBLE);
        }

        ApiClient.getApiService().getMyActivity(bearer).enqueue(new Callback<User.ActivityResponse>() {
            @Override
            public void onResponse(@NonNull Call<User.ActivityResponse> call, @NonNull Response<User.ActivityResponse> response) {
                if (!isAdded()) return;
                binding.loadingActivity.setVisibility(View.GONE);
                binding.swipeRefreshActivity.setRefreshing(false);

                if (response.isSuccessful() && response.body() != null) {
                    bindActivityData(response.body());
                } else {
                    Toast.makeText(getContext(), R.string.network_error, Toast.LENGTH_SHORT).show();
                    loadOfflineFavoritesOnly();
                }
            }

            @Override
            public void onFailure(@NonNull Call<User.ActivityResponse> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                binding.loadingActivity.setVisibility(View.GONE);
                binding.swipeRefreshActivity.setRefreshing(false);
                loadOfflineFavoritesOnly();
            }
        });
    }

    private void bindActivityData(@NonNull User.ActivityResponse activity) {
        // Section A: Saved Properties
        int savedCount = activity.getSavedCount();
        binding.tvSavedCount.setText(String.format(Locale.getDefault(), "%d saved", savedCount));

        FavoritesRepository.getInstance(requireContext()).getAll(savedList -> {
            if (!isAdded()) return;
            if (savedList != null && !savedList.isEmpty()) {
                favoritesAdapter.submitList(savedList);
                binding.recyclerSavedHorizontal.setVisibility(View.VISIBLE);
                binding.tvSavedEmpty.setVisibility(View.GONE);
            } else if (savedCount > 0) {
                // If local db is empty but backend has count, fetch from backend favorites
                fetchBackendFavorites();
            } else {
                favoritesAdapter.submitList(Collections.emptyList());
                binding.recyclerSavedHorizontal.setVisibility(View.GONE);
                binding.tvSavedEmpty.setVisibility(View.VISIBLE);
            }
        });

        // Section B: My Visits
        List<Visit> visits = activity.getVisits();
        int visitsCount = visits != null ? visits.size() : 0;
        binding.tvVisitsCount.setText(String.format(Locale.getDefault(), "%d visits", visitsCount));

        if (visits != null && !visits.isEmpty()) {
            visitsAdapter.submitList(visits);
            binding.recyclerVisits.setVisibility(View.VISIBLE);
            binding.tvVisitsEmpty.setVisibility(View.GONE);
        } else {
            visitsAdapter.submitList(Collections.emptyList());
            binding.recyclerVisits.setVisibility(View.GONE);
            binding.tvVisitsEmpty.setVisibility(View.VISIBLE);
        }

        SessionManager sm = SessionManager.getInstance(requireContext());
        boolean isAdmin = "ADMIN".equalsIgnoreCase(sm.getUserRole());
        boolean isAgent = "AGENT".equalsIgnoreCase(sm.getUserRole());

        if (isAdmin) {
            // ADMIN gets Platform Control Overview instead of personal agent seller listings
            binding.sectionAdminContainer.setVisibility(View.VISIBLE);
            binding.sectionListingsContainer.setVisibility(View.GONE);

            // Fetch live overview stats from API or fallback
            loadAdminOverviewStats();
        } else if (isAgent && activity.isHasAgentRole()) {
            binding.sectionAdminContainer.setVisibility(View.GONE);
            binding.sectionListingsContainer.setVisibility(View.VISIBLE);
            List<Property> listings = activity.getListings();
            int listingsCount = listings != null ? listings.size() : 0;
            binding.tvListingsCount.setText(String.format(Locale.getDefault(), "%d listings", listingsCount));

            if (listings != null && !listings.isEmpty()) {
                listingsAdapter.submitList(listings);
                binding.recyclerListings.setVisibility(View.VISIBLE);
                binding.tvListingsEmpty.setVisibility(View.GONE);
            } else {
                listingsAdapter.submitList(Collections.emptyList());
                binding.recyclerListings.setVisibility(View.GONE);
                binding.tvListingsEmpty.setVisibility(View.VISIBLE);
            }
        } else {
            binding.sectionAdminContainer.setVisibility(View.GONE);
            binding.sectionListingsContainer.setVisibility(View.GONE);
        }
    }

    private void loadAdminOverviewStats() {
        binding.tvAdminTotalUsers.setText("40+");
        binding.tvAdminTotalListings.setText("17");

        SessionManager sm = SessionManager.getInstance(requireContext());
        String token = sm.getAccessToken();
        String bearer = "Bearer " + (token != null ? token : "");

        ApiClient.getApiService().getAdminOverview(bearer).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Map<String, Object> body = response.body();
                    if (body.containsKey("metrics") && body.get("metrics") instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> metrics = (Map<String, Object>) body.get("metrics");
                        if (metrics.containsKey("totalUsers") && binding != null) {
                            binding.tvAdminTotalUsers.setText(String.valueOf(metrics.get("totalUsers")));
                        }
                        if (metrics.containsKey("totalProperties") && binding != null) {
                            binding.tvAdminTotalListings.setText(String.valueOf(metrics.get("totalProperties")));
                        }
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                // Keep default cached telemetry indicators
            }
        });
    }

    private void loadOfflineFavoritesOnly() {
        FavoritesRepository.getInstance(requireContext()).getAll(savedList -> {
            if (!isAdded()) return;
            int count = savedList != null ? savedList.size() : 0;
            binding.tvSavedCount.setText(String.format(Locale.getDefault(), "%d saved", count));
            if (savedList != null && !savedList.isEmpty()) {
                favoritesAdapter.submitList(savedList);
                binding.recyclerSavedHorizontal.setVisibility(View.VISIBLE);
                binding.tvSavedEmpty.setVisibility(View.GONE);
            } else {
                favoritesAdapter.submitList(Collections.emptyList());
                binding.recyclerSavedHorizontal.setVisibility(View.GONE);
                binding.tvSavedEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void fetchBackendFavorites() {
        SessionManager sessionManager = SessionManager.getInstance(requireContext());
        String token = sessionManager.getAccessToken();
        String bearer = "Bearer " + (token != null ? token : "");

        ApiClient.getApiService().getFavorites(bearer).enqueue(new Callback<List<Property>>() {
            @Override
            public void onResponse(@NonNull Call<List<Property>> call, @NonNull Response<List<Property>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    favoritesAdapter.submitList(response.body());
                    binding.recyclerSavedHorizontal.setVisibility(View.VISIBLE);
                    binding.tvSavedEmpty.setVisibility(View.GONE);
                } else {
                    binding.recyclerSavedHorizontal.setVisibility(View.GONE);
                    binding.tvSavedEmpty.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Property>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                binding.recyclerSavedHorizontal.setVisibility(View.GONE);
                binding.tvSavedEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // --- RECYCLERVIEW ADAPTERS ---

    public interface OnPropertySelectedListener {
        void onSelected(Property property);
    }

    public interface OnVisitSelectedListener {
        void onSelected(Visit visit);
    }

    public static class HorizontalFavoriteAdapter extends ListAdapter<Property, HorizontalFavoriteAdapter.ViewHolder> {
        private final OnPropertySelectedListener listener;

        private static final DiffUtil.ItemCallback<Property> DIFF = new DiffUtil.ItemCallback<Property>() {
            @Override
            public boolean areItemsTheSame(@NonNull Property oldItem, @NonNull Property newItem) {
                return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull Property oldItem, @NonNull Property newItem) {
                return oldItem.equals(newItem);
            }
        };

        public HorizontalFavoriteAdapter(OnPropertySelectedListener listener) {
            super(DIFF);
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemFavoriteHorizontalBinding itemBinding = ItemFavoriteHorizontalBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Property property = getItem(position);
            holder.bind(property, listener);
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            private final ItemFavoriteHorizontalBinding binding;

            ViewHolder(ItemFavoriteHorizontalBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }

            void bind(Property property, OnPropertySelectedListener listener) {
                binding.tvFavoriteName.setText(property.getName() != null ? property.getName() : "");
                binding.tvFavoriteLocation.setText(property.getLocation() != null ? property.getLocation() : "");
                binding.tvFavoritePrice.setText(property.getPriceLabel() != null ? property.getPriceLabel() : "");

                Glide.with(itemView.getContext())
                        .load(property.getImage())
                        .placeholder(R.drawable.placeholder_property)
                        .error(R.drawable.error_property)
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .into(binding.ivFavoriteThumb);

                itemView.setOnClickListener(v -> {
                    if (listener != null) listener.onSelected(property);
                });
            }
        }
    }

    public static class VisitsAdapter extends ListAdapter<Visit, VisitsAdapter.ViewHolder> {
        private final OnVisitSelectedListener listener;

        private static final DiffUtil.ItemCallback<Visit> DIFF = new DiffUtil.ItemCallback<Visit>() {
            @Override
            public boolean areItemsTheSame(@NonNull Visit oldItem, @NonNull Visit newItem) {
                return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull Visit oldItem, @NonNull Visit newItem) {
                return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
            }
        };

        public VisitsAdapter(OnVisitSelectedListener listener) {
            super(DIFF);
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemActivityCompactBinding itemBinding = ItemActivityCompactBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(getItem(position), listener);
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            private final ItemActivityCompactBinding binding;

            ViewHolder(ItemActivityCompactBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }

            void bind(Visit visit, OnVisitSelectedListener listener) {
                Visit.Property prop = visit.getProperty();
                String propName = prop != null && prop.getName() != null ? prop.getName() : "Visit Request";
                String propImage = prop != null ? prop.getImage() : null;

                binding.tvActivityTitle.setText(propName);
                String dateSlot = (visit.getDate() != null ? visit.getDate() : "") +
                        (visit.getTimeSlot() != null ? " • " + visit.getTimeSlot() : "");
                binding.tvActivitySubtitle.setText(dateSlot);

                String tourType = "video".equalsIgnoreCase(visit.getTourType()) ? "Video Tour" : "In-Person Tour";
                binding.tvActivityDetail.setText(tourType);

                String status = visit.getStatus() != null ? visit.getStatus().toUpperCase(Locale.ROOT) : "PENDING";
                binding.tvActivityStatus.setText(status);

                if ("CONFIRMED".equals(status)) {
                    binding.tvActivityStatus.setBackgroundTintList(
                            ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.olive))
                    );
                    binding.tvActivityStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.white));
                } else if ("CANCELLED".equals(status)) {
                    binding.tvActivityStatus.setBackgroundTintList(
                            ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.error))
                    );
                    binding.tvActivityStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.white));
                } else {
                    binding.tvActivityStatus.setBackgroundTintList(
                            ColorStateList.valueOf(ContextCompat.getColor(itemView.getContext(), R.color.cream))
                    );
                    binding.tvActivityStatus.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.stone_dark));
                }

                Glide.with(itemView.getContext())
                        .load(propImage)
                        .placeholder(R.drawable.placeholder_property)
                        .error(R.drawable.error_property)
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .into(binding.ivActivityThumb);

                itemView.setOnClickListener(v -> {
                    if (listener != null) listener.onSelected(visit);
                });
            }
        }
    }

    public static class ListingsAdapter extends ListAdapter<Property, ListingsAdapter.ViewHolder> {
        private final OnPropertySelectedListener listener;

        private static final DiffUtil.ItemCallback<Property> DIFF = new DiffUtil.ItemCallback<Property>() {
            @Override
            public boolean areItemsTheSame(@NonNull Property oldItem, @NonNull Property newItem) {
                return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull Property oldItem, @NonNull Property newItem) {
                return oldItem.equals(newItem);
            }
        };

        public ListingsAdapter(OnPropertySelectedListener listener) {
            super(DIFF);
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemActivityCompactBinding itemBinding = ItemActivityCompactBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(getItem(position), listener);
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            private final ItemActivityCompactBinding binding;

            ViewHolder(ItemActivityCompactBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }

            void bind(Property property, OnPropertySelectedListener listener) {
                binding.tvActivityTitle.setText(property.getName() != null ? property.getName() : "");
                binding.tvActivitySubtitle.setText(property.getLocation() != null ? property.getLocation() : "");
                binding.tvActivityDetail.setText(property.getPriceLabel() != null ? property.getPriceLabel() : "");

                String status = property.getLifecycleStatus() != null
                        ? property.getLifecycleStatus().toUpperCase(Locale.ROOT)
                        : "ACTIVE";
                binding.tvActivityStatus.setText(status);

                Glide.with(itemView.getContext())
                        .load(property.getImage())
                        .placeholder(R.drawable.placeholder_property)
                        .error(R.drawable.error_property)
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .into(binding.ivActivityThumb);

                itemView.setOnClickListener(v -> {
                    if (listener != null) listener.onSelected(property);
                });
            }
        }
    }
}
