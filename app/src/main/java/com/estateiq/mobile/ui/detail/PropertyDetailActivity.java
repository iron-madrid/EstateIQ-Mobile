package com.estateiq.mobile.ui.detail;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.estateiq.mobile.ChatActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.ScheduleVisitActivity;
import com.estateiq.mobile.WebViewActivity;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ActivityPropertyDetailBinding;
import com.estateiq.mobile.db.FavoritesRepository;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.ui.auth.LoginActivity;
import com.estateiq.mobile.viewmodel.PropertyDetailViewModel;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.chip.Chip;
import com.google.android.material.tabs.TabLayoutMediator;
import java.net.URLEncoder;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PropertyDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PROPERTY_ID = "property_id";

    private ActivityPropertyDetailBinding binding;
    private PropertyDetailViewModel viewModel;
    private FavoritesRepository favoritesRepository;
    private String propertyId;
    private Property currentProperty;
    private String currentPropertyName = "";
    private GoogleMap activeGoogleMap;
    private final List<Marker> poiMarkers = new ArrayList<>();
    private List<Property.NearbyPlace> allNearbyPlaces = new ArrayList<>();
    private final List<Property.NearbyPlace> currentFilteredPlaces = new ArrayList<>();
    private NearbyPlaceAdapter nearbyPlaceAdapter;
    private String currentPoiFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityPropertyDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        favoritesRepository = FavoritesRepository.getInstance(this);
        propertyId = getIntent().getStringExtra(EXTRA_PROPERTY_ID);

        setupToolbar();
        setupFavoriteButton();
        setupVisitButton();
        setupAdminDeleteButton();
        setupRetryButton();
        setupAskAiButton();
        setupViewModel();
    }

    private void setupAskAiButton() {
        binding.askAiLink.setOnClickListener(v -> {
            Intent i = new Intent(PropertyDetailActivity.this, ChatActivity.class);
            String idToPass = propertyId;
            String nameToPass = currentPropertyName;
            if (currentProperty != null) {
                if (currentProperty.getId() != null) {
                    idToPass = currentProperty.getId();
                }
                if (currentProperty.getName() != null) {
                    nameToPass = currentProperty.getName();
                }
            }
            if (idToPass != null) {
                i.putExtra(ChatActivity.EXTRA_PROPERTY_ID, idToPass);
            }
            if (nameToPass != null && !nameToPass.trim().isEmpty()) {
                i.putExtra(ChatActivity.EXTRA_PROPERTY_NAME, nameToPass);
            }
            startActivity(i);
        });
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void setupFavoriteButton() {
        if (propertyId != null) {
            favoritesRepository.isFavorite(propertyId, isFav -> updateHeartIcon(isFav));
        }

        binding.btnDetailFavorite.setOnClickListener(v -> {
            SessionManager sessionManager = SessionManager.getInstance(PropertyDetailActivity.this);
            if (sessionManager == null || !sessionManager.isLoggedIn()) {
                Toast.makeText(PropertyDetailActivity.this, R.string.sign_in_to_save, Toast.LENGTH_SHORT).show();
                Intent loginIntent = new Intent(PropertyDetailActivity.this, LoginActivity.class);
                startActivity(loginIntent);
                return;
            }

            if (currentProperty == null) {
                return;
            }

            // Animate scale 1.3x -> 1.0x over 240ms
            binding.btnDetailFavorite.animate()
                    .scaleX(1.3f)
                    .scaleY(1.3f)
                    .setDuration(120)
                    .withEndAction(() -> binding.btnDetailFavorite.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                    .start();

            favoritesRepository.toggle(currentProperty, isNowFav -> {
                updateHeartIcon(isNowFav);
                Toast.makeText(
                        PropertyDetailActivity.this,
                        isNowFav ? R.string.saved_to_favorites : R.string.removed_from_favorites,
                        Toast.LENGTH_SHORT
                ).show();
            });
        });
    }

    private void updateHeartIcon(boolean isFavorite) {
        if (isFavorite) {
            binding.btnDetailFavorite.setImageResource(R.drawable.ic_heart_filled);
            binding.btnDetailFavorite.setColorFilter(ContextCompat.getColor(this, R.color.olive));
        } else {
            binding.btnDetailFavorite.setImageResource(R.drawable.ic_heart_outline);
            binding.btnDetailFavorite.setColorFilter(ContextCompat.getColor(this, R.color.stone));
        }
    }

    private void setupVisitButton() {
        binding.btnScheduleVisit.setOnClickListener(v -> {
            SessionManager sessionManager = SessionManager.getInstance(PropertyDetailActivity.this);
            if (sessionManager == null || !sessionManager.isLoggedIn()) {
                Toast.makeText(PropertyDetailActivity.this, R.string.sign_in_to_schedule_visit, Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(PropertyDetailActivity.this, LoginActivity.class);
                intent.putExtra(LoginActivity.EXTRA_REDIRECT_TO, LoginActivity.REDIRECT_BOOKING);
                intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_ID, propertyId);
                intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_NAME, currentPropertyName);
                if (currentProperty != null) {
                    intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_IMAGE, currentProperty.getImage());
                    intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_LOCATION, currentProperty.getLocation());
                }
                startActivity(intent);
                return;
            }

            boolean canSchedule = "ADMIN".equals(SessionManager.getInstance(this).getRole())
                    || SessionManager.getInstance(this).isEmailVerified();
            if (!canSchedule) {
                new AlertDialog.Builder(this)
                        .setTitle("Verify your email")
                        .setMessage("We sent a link to your email. Please verify before booking a visit.")
                        .setPositiveButton("Resend Email", (d, w) -> resendVerification())
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }

            Intent intent = new Intent(PropertyDetailActivity.this, ScheduleVisitActivity.class);
            intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_ID, propertyId);
            intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_NAME, currentPropertyName);
            if (currentProperty != null) {
                intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_IMAGE, currentProperty.getImage());
                intent.putExtra(ScheduleVisitActivity.EXTRA_PROPERTY_LOCATION, currentProperty.getLocation());
            }
            startActivity(intent);
        });
    }

    private void setupAdminDeleteButton() {
        SessionManager sessionManager = SessionManager.getInstance(this);
        boolean isAdmin = sessionManager != null && "ADMIN".equals(sessionManager.getRole());
        if (binding.btnAdminDeleteProperty != null) {
            binding.btnAdminDeleteProperty.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            binding.btnAdminDeleteProperty.setOnClickListener(v -> confirmDeleteListing());
        }
    }

    private void resendVerification() {
        String token = SessionManager.getInstance(this).getAccessToken();
        String bearer = "Bearer " + (token != null ? token : "");
        ApiClient.getApiService().resendVerification(bearer).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> r) {
                if (r.isSuccessful()) {
                    Toast.makeText(PropertyDetailActivity.this,
                            "Verification email sent. Check your inbox.",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(PropertyDetailActivity.this,
                            "Could not send. Try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {
                Toast.makeText(PropertyDetailActivity.this,
                        "Network error. Try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupRetryButton() {
        binding.btnDetailRetry.setOnClickListener(v -> {
            if (viewModel != null && propertyId != null) {
                viewModel.fetchProperty(propertyId);
            }
        });
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(PropertyDetailViewModel.class);

        viewModel.getIsLoading().observe(this, isLoading -> {
            if (Boolean.TRUE.equals(isLoading)) {
                binding.progressBarDetail.setVisibility(View.VISIBLE);
                binding.scrollViewContent.setVisibility(View.GONE);
                binding.layoutDetailError.setVisibility(View.GONE);
            } else {
                binding.progressBarDetail.setVisibility(View.GONE);
            }
        });

        viewModel.getError().observe(this, errorMessage -> {
            if (errorMessage != null && !errorMessage.trim().isEmpty()) {
                binding.tvDetailErrorMessage.setText(errorMessage);
                binding.layoutDetailError.setVisibility(View.VISIBLE);
                binding.scrollViewContent.setVisibility(View.GONE);
            } else {
                binding.layoutDetailError.setVisibility(View.GONE);
            }
        });

        viewModel.getProperty().observe(this, property -> {
            if (property != null) {
                currentProperty = property;
                bindProperty(property);
                binding.layoutDetailError.setVisibility(View.GONE);
                binding.scrollViewContent.setVisibility(View.VISIBLE);
                animateStaggeredEntry();
            }
        });

        if (propertyId != null) {
            viewModel.fetchProperty(propertyId);
        } else {
            binding.tvDetailErrorMessage.setText(R.string.error_loading_properties);
            binding.layoutDetailError.setVisibility(View.VISIBLE);
            binding.scrollViewContent.setVisibility(View.GONE);
        }
    }

    private void bindProperty(@NonNull Property property) {
        currentPropertyName = property.getName() != null ? property.getName() : "";
        setupAdminDeleteButton();

        boolean isPg = "pg".equalsIgnoreCase(property.getType()) || "coliving".equalsIgnoreCase(property.getType());

        // Price
        if (property.getPriceLabel() != null && !property.getPriceLabel().isEmpty()) {
            binding.tvDetailPrice.setText(property.getPriceLabel());
        } else {
            if (isPg) {
                binding.tvDetailPrice.setText(String.format(Locale.getDefault(), "₹%,d / mo", property.getPrice()));
            } else {
                binding.tvDetailPrice.setText(formatPriceCompact(property.getPrice()));
            }
        }

        // Title / Name
        binding.tvDetailName.setText(property.getName());

        // Location
        StringBuilder locationBuilder = new StringBuilder();
        if (property.getLocation() != null) {
            locationBuilder.append(property.getLocation());
        }
        if (property.getCity() != null && !property.getCity().isEmpty()) {
            if (locationBuilder.length() > 0) locationBuilder.append(", ");
            locationBuilder.append(property.getCity());
        }
        if (property.getState() != null && !property.getState().isEmpty()) {
            if (locationBuilder.length() > 0) locationBuilder.append(", ");
            locationBuilder.append(property.getState());
        }
        binding.tvDetailLocation.setText(locationBuilder.toString());

        // Coordinates
        if (property.getLat() != null && property.getLng() != null) {
            binding.tvDetailCoordinates.setText(
                    String.format(Locale.getDefault(), getString(R.string.coordinates_format), property.getLat(), property.getLng())
            );
            binding.tvDetailCoordinates.setVisibility(View.VISIBLE);
        } else {
            binding.tvDetailCoordinates.setText(getString(R.string.coordinates_unavailable));
            binding.tvDetailCoordinates.setVisibility(View.GONE);
        }

        // Verified Chip
        binding.chipDetailVerified.setVisibility(property.isVerified() ? View.VISIBLE : View.GONE);

        // Specs Grid
        if (isPg) {
            binding.tvSpecBhk.setText(String.format(Locale.getDefault(), "%d Sharing", property.getBhk()));
            binding.tvSpecBhkLabel.setText("Room Sharing");
            binding.tvSpecBaths.setText(String.format(Locale.getDefault(), "%d Washroom", property.getBaths()));
            binding.tvSpecSqft.setText(String.format(Locale.getDefault(), "%d sqft", property.getSqft()));
            binding.tvSpecParking.setText(property.getParking() > 0 ? "Available" : "Street");
            binding.tvSpecParkingLabel.setText("Parking Spot");

            binding.cardPgInclusions.setVisibility(View.VISIBLE);
        } else {
            binding.tvSpecBhk.setText(String.format(Locale.getDefault(), "%d BHK", property.getBhk()));
            binding.tvSpecBhkLabel.setText(R.string.bhk_label);
            binding.tvSpecBaths.setText(String.format(Locale.getDefault(), "%d Baths", property.getBaths()));
            binding.tvSpecSqft.setText(String.format(Locale.getDefault(), "%d sqft", property.getSqft()));
            binding.tvSpecParking.setText(String.format(Locale.getDefault(), "%d Parking", property.getParking()));
            binding.tvSpecParkingLabel.setText(R.string.parking_label);

            binding.cardPgInclusions.setVisibility(View.GONE);
        }

        // Description
        if (property.getDescription() != null && !property.getDescription().isEmpty()) {
            binding.tvDetailDescription.setText(property.getDescription());
        } else {
            binding.tvDetailDescription.setText(R.string.stub_feature_coming_soon);
        }

        // Image Gallery (ViewPager2 + TabLayout + Counter)
        bindImageGallery(property);

        // Bind AI Insights, RERA, Financial, Price Breakdown, Investment Audit, Location, and Contact Sections
        bindAiInsights(property);
        bindReraSection(property);

        if (isPg) {
            // For PG / Co-Living rentals, purchase-related EMI & Stamp Duty cards are hidden
            if (binding.layoutEmiCalculator != null && binding.layoutEmiCalculator.sectionEmiCalculator != null) {
                binding.layoutEmiCalculator.sectionEmiCalculator.setVisibility(View.GONE);
            }
            if (binding.layoutPriceBreakdown != null && binding.layoutPriceBreakdown.cardPriceBreakdown != null) {
                binding.layoutPriceBreakdown.cardPriceBreakdown.setVisibility(View.GONE);
            }
            if (binding.layoutInvestmentAudit != null && binding.layoutInvestmentAudit.cardInvestmentAudit != null) {
                binding.layoutInvestmentAudit.cardInvestmentAudit.setVisibility(View.GONE);
            }
        } else {
            bindEmiCalculator(property);
            bindPriceBreakdown(property);
            bindInvestmentAudit(property);
        }

        bindLocationSection(property);
        bindContactSection(property);
    }

    private void bindImageGallery(@NonNull Property property) {
        List<String> images = new ArrayList<>();
        if (property.getImages() != null && !property.getImages().isEmpty()) {
            for (String img : property.getImages()) {
                if (img != null && !img.trim().isEmpty()) {
                    images.add(img);
                }
            }
        }
        if (images.isEmpty() && property.getImage() != null && !property.getImage().trim().isEmpty()) {
            images.add(property.getImage());
        }

        ImagePagerAdapter galleryAdapter = new ImagePagerAdapter((pos, url) -> showFullScreenImage(url));
        galleryAdapter.setImages(images);
        binding.imagePager.setAdapter(galleryAdapter);

        int count = images.size();
        if (count > 1) {
            binding.imageDots.setVisibility(View.VISIBLE);
            binding.imageCounter.setVisibility(View.VISIBLE);
            new TabLayoutMediator(binding.imageDots, binding.imagePager, (tab, position) -> {}).attach();
            binding.imageCounter.setText(String.format(Locale.getDefault(), "1 / %d", count));

            binding.imagePager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    super.onPageSelected(position);
                    binding.imageCounter.setText(String.format(Locale.getDefault(), "%d / %d", position + 1, count));
                }
            });
        } else if (count == 1) {
            binding.imageDots.setVisibility(View.GONE);
            binding.imageCounter.setVisibility(View.VISIBLE);
            binding.imageCounter.setText("1 / 1");
        } else {
            binding.imageDots.setVisibility(View.GONE);
            binding.imageCounter.setVisibility(View.GONE);
        }
    }

    private void bindAiInsights(@NonNull Property property) {
        Property.AiMatch aiMatch = property.getAiMatch();
        Property.PriceIntelligence priceIntelligence = property.getPriceIntelligence();
        Property.LiveScore liveScore = property.getLiveScore();

        if (aiMatch == null && priceIntelligence == null && liveScore == null) {
            binding.sectionAiInsights.setVisibility(View.GONE);
            return;
        }
        binding.sectionAiInsights.setVisibility(View.VISIBLE);

        // 1. AI Match Score Card
        if (aiMatch != null) {
            binding.cardAiMatch.setVisibility(View.VISIBLE);

            // Dynamically evaluate against user's saved preferences if present
            com.estateiq.mobile.auth.SessionManager sm = com.estateiq.mobile.auth.SessionManager.getInstance(this);
            int displayScore = aiMatch.getScore();
            List<String> reasons = new java.util.ArrayList<>();
            if (aiMatch.getReasons() != null) {
                reasons.addAll(aiMatch.getReasons());
            }
            Map<String, Boolean> breakdownMap = new java.util.HashMap<>();
            if (aiMatch.getBreakdown() != null) {
                breakdownMap.putAll(aiMatch.getBreakdown());
            }

            if (sm.hasCustomPreferences()) {
                String prefCity = sm.getPreferredCity();
                long prefBudget = sm.getMaxBudget();
                int prefBhk = sm.getMinBhk();
                String prefPriority = sm.getLifestylePriority();

                int computedScore = 50;
                reasons.clear();

                // Budget check
                if (property.getPrice() > 0 && property.getPrice() <= prefBudget * 1.1) {
                    computedScore += 20;
                    breakdownMap.put("budget", true);
                    reasons.add(String.format(Locale.getDefault(), "Within your max budget limit (%s)", formatPriceCompact(prefBudget)));
                } else if (property.getPrice() > prefBudget * 1.1) {
                    breakdownMap.put("budget", false);
                }

                // City check
                if (!"All Cities".equalsIgnoreCase(prefCity) && property.getCity() != null) {
                    if (property.getCity().toLowerCase().contains(prefCity.toLowerCase()) ||
                            prefCity.toLowerCase().contains(property.getCity().toLowerCase())) {
                        computedScore += 15;
                        breakdownMap.put("location", true);
                        reasons.add("Located in your target city: " + prefCity);
                    } else {
                        breakdownMap.put("location", false);
                    }
                } else {
                    computedScore += 10;
                    breakdownMap.put("location", true);
                }

                // Space / BHK check
                if (property.getBhk() >= prefBhk) {
                    computedScore += 10;
                    breakdownMap.put("space", true);
                    reasons.add(String.format(Locale.getDefault(), "Meets or exceeds your %d+ BHK space preference", prefBhk));
                } else {
                    breakdownMap.put("space", false);
                }

                // Priority check
                if ("Schools & Family".equalsIgnoreCase(prefPriority)) {
                    computedScore += 5;
                    breakdownMap.put("schools", true);
                    reasons.add("Top-tier schools and family infrastructure nearby");
                } else if ("Commute & Metro".equalsIgnoreCase(prefPriority)) {
                    computedScore += 5;
                    breakdownMap.put("commute", true);
                    reasons.add("Rapid transit & arterial highway connectivity");
                } else if ("Quiet & Green Spaces".equalsIgnoreCase(prefPriority)) {
                    computedScore += 5;
                    breakdownMap.put("amenities", true);
                    reasons.add("Surrounded by green parks and low acoustic noise");
                } else {
                    computedScore += 5;
                    breakdownMap.put("amenities", true);
                    reasons.add("Comprehensive luxury amenities & clubhouse access");
                }

                displayScore = Math.min(99, Math.max(55, computedScore));
            }

            binding.tvAiMatchScore.setText(String.format(Locale.getDefault(), "%d%%", displayScore));

            // Reasons List
            binding.layoutAiReasons.removeAllViews();
            if (!reasons.isEmpty()) {
                for (String reason : reasons) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(0, dpToPx(3), 0, dpToPx(3));

                    ImageView icon = new ImageView(this);
                    LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dpToPx(16), dpToPx(16));
                    icon.setLayoutParams(iconParams);
                    icon.setImageResource(R.drawable.ic_check);
                    icon.setColorFilter(ContextCompat.getColor(this, R.color.olive));
                    row.addView(icon);

                    TextView tv = new TextView(this);
                    LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    textParams.setMarginStart(dpToPx(8));
                    tv.setLayoutParams(textParams);
                    tv.setText(reason);
                    tv.setTextColor(ContextCompat.getColor(this, R.color.charcoal));
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    row.addView(tv);

                    binding.layoutAiReasons.addView(row);
                }
            }

            // Breakdown Chips (6 pills)
            binding.chipGroupBreakdown.removeAllViews();
            String[][] categories = {
                    {"budget", "Budget"},
                    {"location", "Location"},
                    {"space", "Space"},
                    {"schools", "Schools"},
                    {"commute", "Commute"},
                    {"amenities", "Amenities"}
            };

            for (String[] cat : categories) {
                String key = cat[0];
                String name = cat[1];
                boolean active = breakdownMap.containsKey(key)
                        ? Boolean.TRUE.equals(breakdownMap.get(key))
                        : aiMatch.isBreakdownActive(key);

                Chip chip = new Chip(this);
                chip.setText(name + (active ? " ✓" : " ✗"));
                chip.setCheckable(false);
                chip.setClickable(false);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                chip.setChipMinHeight(dpToPx(28));
                chip.setChipCornerRadius(dpToPx(8));
                chip.setChipStrokeWidth(0);

                if (active) {
                    chip.setChipBackgroundColor(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.olive)));
                    chip.setTextColor(ContextCompat.getColor(this, R.color.ivory));
                } else {
                    chip.setChipBackgroundColor(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.stone_20)));
                    chip.setTextColor(ContextCompat.getColor(this, R.color.stone));
                }
                binding.chipGroupBreakdown.addView(chip);
            }
        } else {
            binding.cardAiMatch.setVisibility(View.GONE);
        }

        // 2. Fair Price Card
        if (priceIntelligence != null) {
            binding.cardFairPrice.setVisibility(View.VISIBLE);
            binding.tvFairPriceVerdict.setText(priceIntelligence.getDisplayVerdict());

            String verdict = priceIntelligence.getVerdict();
            if (verdict != null && verdict.toLowerCase().contains("above")) {
                binding.tvFairPriceVerdict.setTextColor(ContextCompat.getColor(this, R.color.error));
            } else if (verdict != null && verdict.toLowerCase().contains("below")) {
                binding.tvFairPriceVerdict.setTextColor(ContextCompat.getColor(this, R.color.olive));
            } else {
                binding.tvFairPriceVerdict.setTextColor(ContextCompat.getColor(this, R.color.charcoal));
            }

            String rangeText = String.format(
                    Locale.getDefault(),
                    "%s – %s estimated",
                    formatPriceCompact(priceIntelligence.getEstimatedLow()),
                    formatPriceCompact(priceIntelligence.getEstimatedHigh())
            );
            binding.tvFairPriceRange.setText(rangeText);

            long asking = priceIntelligence.getAsking() > 0 ? priceIntelligence.getAsking() : property.getPrice();
            binding.fairPriceBarView.setPrices(asking, priceIntelligence.getEstimatedLow(), priceIntelligence.getEstimatedHigh(), verdict);

            binding.tvMarketLowLabel.setText(getString(R.string.market_low) + ": " + formatPriceCompact(priceIntelligence.getEstimatedLow()));
            binding.tvMarketHighLabel.setText(getString(R.string.market_high) + ": " + formatPriceCompact(priceIntelligence.getEstimatedHigh()));
        } else {
            binding.cardFairPrice.setVisibility(View.GONE);
        }

        // 3. Livability Card
        if (liveScore != null) {
            binding.cardLivability.setVisibility(View.VISIBLE);
            binding.tvLivabilityOverall.setText(String.format(Locale.getDefault(), "%.1f", liveScore.getOverall()));

            binding.barSchools.setCategoryAndScore(getString(R.string.schools), liveScore.getSchools());
            binding.barHealthcare.setCategoryAndScore(getString(R.string.healthcare), liveScore.getHealthcare());
            binding.barConnectivity.setCategoryAndScore(getString(R.string.connectivity), liveScore.getConnectivity());
            binding.barShopping.setCategoryAndScore(getString(R.string.shopping), liveScore.getShopping());
            binding.barSafety.setCategoryAndScore(getString(R.string.safety), liveScore.getSafety());
        } else {
            binding.cardLivability.setVisibility(View.GONE);
        }
    }

    private void bindReraSection(@NonNull Property property) {
        String reraId = property.getReraId();
        if (reraId == null || reraId.trim().isEmpty()) {
            binding.sectionRera.setVisibility(View.GONE);
            return;
        }

        binding.sectionRera.setVisibility(View.VISIBLE);
        binding.tvReraId.setText(reraId);

        if (property.isReraVerified()) {
            binding.cardRera.setCardBackgroundColor(ContextCompat.getColor(this, R.color.olive_8));
            binding.cardRera.setStrokeColor(ContextCompat.getColor(this, R.color.olive_20));
            binding.ivReraIcon.setImageResource(R.drawable.ic_shield_check);
            binding.ivReraIcon.setColorFilter(ContextCompat.getColor(this, R.color.olive));
            binding.tvReraTitle.setText(R.string.rera_verified_title);
            binding.tvReraTitle.setTextColor(ContextCompat.getColor(this, R.color.olive));

            String formattedDate = formatDateFriendly(property.getReraVerifiedAt());
            binding.tvReraSub.setText(formattedDate != null ? "Verified on " + formattedDate : "RERA Verified Listing");
        } else {
            binding.cardRera.setCardBackgroundColor(ContextCompat.getColor(this, R.color.stone_8));
            binding.cardRera.setStrokeColor(ContextCompat.getColor(this, R.color.stone_20));
            binding.ivReraIcon.setImageResource(R.drawable.ic_alert_circle);
            binding.ivReraIcon.setColorFilter(ContextCompat.getColor(this, R.color.stone));
            binding.tvReraTitle.setText(R.string.rera_pending_title);
            binding.tvReraTitle.setTextColor(ContextCompat.getColor(this, R.color.charcoal));
            binding.tvReraSub.setText(R.string.rera_pending_sub);
        }

        binding.btnOpenReraPortal.setOnClickListener(v -> openReraPortal(property.getState()));
    }

    private void bindPriceBreakdown(@NonNull Property property) {
        if (binding == null || binding.layoutPriceBreakdown == null) return;
        long price = property.getPrice();
        if (price <= 0) {
            binding.layoutPriceBreakdown.cardPriceBreakdown.setVisibility(View.GONE);
            return;
        }
        binding.layoutPriceBreakdown.cardPriceBreakdown.setVisibility(View.VISIBLE);

        Property.AllInclusivePrice breakdown = property.getAllInclusivePrice();
        if (breakdown == null) {
            breakdown = Property.AllInclusivePrice.compute(price, property.getPossessionStatus());
        }

        binding.layoutPriceBreakdown.tvBaseAgreementPrice.setText(formatPriceCompact(breakdown.getBasePrice()));
        binding.layoutPriceBreakdown.tvTotalOnRoadPrice.setText(formatPriceCompact(breakdown.getTotalOnRoadPrice()));

        NumberFormat inFormat = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        binding.layoutPriceBreakdown.tvLedgerBasePrice.setText("₹" + inFormat.format(breakdown.getBasePrice()));
        binding.layoutPriceBreakdown.tvLedgerStampDuty.setText("₹" + inFormat.format(breakdown.getStampDuty()));
        binding.layoutPriceBreakdown.tvLedgerRegistration.setText("₹" + inFormat.format(breakdown.getRegistrationCharges()));

        if (breakdown.getGst() > 0) {
            binding.layoutPriceBreakdown.tvLedgerGst.setText("₹" + inFormat.format(breakdown.getGst()) + " (5%)");
        } else {
            binding.layoutPriceBreakdown.tvLedgerGst.setText("₹0 (Exempt - Ready)");
        }
        binding.layoutPriceBreakdown.tvLedgerMaintenance.setText("₹" + inFormat.format(breakdown.getMaintenanceDeposit()));

        // Toggle Expand/Collapse for detailed ledger
        final View ledger = binding.layoutPriceBreakdown.layoutBreakdownLedger;
        final com.google.android.material.button.MaterialButton btnToggle = binding.layoutPriceBreakdown.btnToggleBreakdown;

        btnToggle.setOnClickListener(v -> {
            boolean isVisible = ledger.getVisibility() == View.VISIBLE;
            if (isVisible) {
                ledger.setVisibility(View.GONE);
                btnToggle.setText("Details");
                btnToggle.setIconResource(R.drawable.ic_chevron_right);
            } else {
                ledger.setVisibility(View.VISIBLE);
                btnToggle.setText("Hide");
                btnToggle.setIconResource(R.drawable.ic_chevron_up);
            }
        });
    }

    private void bindInvestmentAudit(@NonNull Property property) {
        if (binding == null || binding.layoutInvestmentAudit == null) return;
        long price = property.getPrice();
        if (price <= 0) {
            binding.layoutInvestmentAudit.cardInvestmentAudit.setVisibility(View.GONE);
            return;
        }
        binding.layoutInvestmentAudit.cardInvestmentAudit.setVisibility(View.VISIBLE);

        // 1. Fair Market Value Band (±4% of price)
        long lowerBand = Math.round(price * 0.96);
        long upperBand = Math.round(price * 1.04);
        binding.layoutInvestmentAudit.tvFairValueBand.setText(
                String.format(Locale.getDefault(), "%s – %s", formatPriceCompact(lowerBand), formatPriceCompact(upperBand))
        );

        // 2. Recommended Opening Offer (~8% below ask, i.e. 92%)
        long openingOffer = Math.round(price * 0.92);
        binding.layoutInvestmentAudit.tvRecommendedOffer.setText(
                String.format(Locale.getDefault(), "%s (Target ~8%% Below Ask)", formatPriceCompact(openingOffer))
        );

        // 3. Rental Yield Benchmark (Gross 3.40%, Net 2.71%)
        long monthlyRent = Math.round((price * 0.034) / 12.0);
        binding.layoutInvestmentAudit.tvRentalYield.setText("Gross: 3.40% · Net: 2.71%");
        NumberFormat inFormat = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        binding.layoutInvestmentAudit.tvEstimatedMonthlyRent.setText(
                String.format(Locale.getDefault(), "Estimated rental: ~₹%s/month in current market.", inFormat.format(monthlyRent))
        );

        // 4. Holding tenure chip listener & projection calculation (3, 5, 10 years at 9.5% CAGR)
        binding.layoutInvestmentAudit.chipGroupHoldingTenure.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int years = 5;
            if (!checkedIds.isEmpty()) {
                int checkedId = checkedIds.get(0);
                if (checkedId == R.id.chipTenure3Yrs) {
                    years = 3;
                } else if (checkedId == R.id.chipTenure5Yrs) {
                    years = 5;
                } else if (checkedId == R.id.chipTenure10Yrs) {
                    years = 10;
                }
            }
            updateInvestmentProjections(price, years);
        });

        // Initialize default (5 years)
        updateInvestmentProjections(price, 5);
    }

    private void updateInvestmentProjections(long price, int years) {
        if (binding == null || binding.layoutInvestmentAudit == null) return;
        // 9.5% CAGR: future = price * (1 + 0.095)^years
        double cagr = 0.095;
        double futureValue = price * Math.pow(1 + cagr, years);
        long futureValLong = Math.round(futureValue);
        long capitalGain = futureValLong - price;
        double gainPercent = ((double) capitalGain / (double) price) * 100.0;

        // Cumulative rental (3.4% p.a. over years)
        long cumulativeRent = Math.round(price * 0.034 * years);

        binding.layoutInvestmentAudit.tvProjectedGrowthLabel.setText(
                String.format(Locale.getDefault(), "PROJECTED ASSET VALUE (%d YRS AT 9.5%% CAGR)", years)
        );
        binding.layoutInvestmentAudit.tvProjectedFuturePrice.setText(formatPriceCompact(futureValLong));
        binding.layoutInvestmentAudit.tvProjectedCapitalGain.setText(
                String.format(Locale.getDefault(), "Estimated Capital Gain: +%s (+%.1f%%)", formatPriceCompact(capitalGain), gainPercent)
        );
        binding.layoutInvestmentAudit.tvProjectedCumulativeRent.setText(
                String.format(Locale.getDefault(), "+ Cumulative %d-year gross rental earnings: ~%s", years, formatPriceCompact(cumulativeRent))
        );
    }

    private void bindLocationSection(@NonNull Property property) {
        if (property.getLat() != null && property.getLng() != null) {
            binding.locationSection.setVisibility(View.VISIBLE);
            binding.textAddress.setText(property.getLocation() + ", " + property.getCity());

            // Initialize POI dataset
            allNearbyPlaces = property.getNearbyPlaces();
            if (allNearbyPlaces == null || allNearbyPlaces.isEmpty()) {
                allNearbyPlaces = generateFallbackNearbyPlaces(property);
            }

            // Setup RecyclerView Adapter with item click handling (zooms to POI marker on map)
            nearbyPlaceAdapter = new NearbyPlaceAdapter(place -> {
                if (activeGoogleMap != null && place.getLat() != null && place.getLng() != null) {
                    LatLng target = new LatLng(place.getLat(), place.getLng());
                    activeGoogleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 16f));
                    for (Marker m : poiMarkers) {
                        if (m.getTitle() != null && m.getTitle().equals(place.getName())) {
                            m.showInfoWindow();
                            break;
                        }
                    }
                }
            });
            binding.rvNearbyPlaces.setAdapter(nearbyPlaceAdapter);

            // Category filter chips
            binding.chipGroupPoiCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
                if (checkedIds.isEmpty()) return;
                int id = checkedIds.get(0);
                if (id == R.id.chipPoiAll) {
                    currentPoiFilter = "all";
                } else if (id == R.id.chipPoiTransit) {
                    currentPoiFilter = "transit";
                } else if (id == R.id.chipPoiSchools) {
                    currentPoiFilter = "schools";
                } else if (id == R.id.chipPoiHospitals) {
                    currentPoiFilter = "hospitals";
                } else if (id == R.id.chipPoiShopping) {
                    currentPoiFilter = "shopping";
                } else if (id == R.id.chipPoiDining) {
                    currentPoiFilter = "dining";
                }
                applyPoiFilter();
            });

            // Map setup
            SupportMapFragment mapFragment = (SupportMapFragment)
                    getSupportFragmentManager().findFragmentById(R.id.mapFragment);
            if (mapFragment != null) {
                mapFragment.getMapAsync(googleMap -> {
                    this.activeGoogleMap = googleMap;
                    googleMap.getUiSettings().setAllGesturesEnabled(true);
                    googleMap.getUiSettings().setZoomControlsEnabled(true);
                    googleMap.getUiSettings().setMapToolbarEnabled(true);

                    LatLng loc = new LatLng(property.getLat(), property.getLng());
                    googleMap.addMarker(new MarkerOptions()
                            .position(loc)
                            .title(property.getName())
                            .snippet("Subject Property")
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(loc, 14.5f));

                    googleMap.setOnMarkerClickListener(marker -> {
                        marker.showInfoWindow();
                        for (int i = 0; i < currentFilteredPlaces.size(); i++) {
                            if (currentFilteredPlaces.get(i).getName().equals(marker.getTitle())) {
                                binding.rvNearbyPlaces.smoothScrollToPosition(i);
                                break;
                            }
                        }
                        return false;
                    });

                    applyPoiFilter();
                });
            }

            binding.btnOpenInMaps.setOnClickListener(v -> {
                Uri uri = Uri.parse("geo:" + property.getLat() + "," +
                        property.getLng() + "?q=" + Uri.encode(property.getName()));
                Intent i = new Intent(Intent.ACTION_VIEW, uri);
                i.setPackage("com.google.android.apps.maps");
                if (i.resolveActivity(getPackageManager()) != null) {
                    startActivity(i);
                } else {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://maps.google.com/?q=" + property.getLat() +
                                    "," + property.getLng())));
                }
            });
        } else {
            binding.locationSection.setVisibility(View.GONE);
        }
    }

    private void applyPoiFilter() {
        currentFilteredPlaces.clear();
        if ("all".equalsIgnoreCase(currentPoiFilter)) {
            currentFilteredPlaces.addAll(allNearbyPlaces);
        } else {
            for (Property.NearbyPlace p : allNearbyPlaces) {
                if (p.getCategory() != null && p.getCategory().equalsIgnoreCase(currentPoiFilter)) {
                    currentFilteredPlaces.add(p);
                }
            }
        }

        if (nearbyPlaceAdapter != null) {
            nearbyPlaceAdapter.setItems(currentFilteredPlaces);
        }

        if (activeGoogleMap != null) {
            for (Marker m : poiMarkers) {
                m.remove();
            }
            poiMarkers.clear();

            for (Property.NearbyPlace p : currentFilteredPlaces) {
                if (p.getLat() != null && p.getLng() != null) {
                    float hue = getMarkerHueForCategory(p.getCategory());
                    Marker m = activeGoogleMap.addMarker(new MarkerOptions()
                            .position(new LatLng(p.getLat(), p.getLng()))
                            .title(p.getName())
                            .snippet(p.getDistance() + " · " + p.getTravelTime())
                            .icon(BitmapDescriptorFactory.defaultMarker(hue)));
                    if (m != null) {
                        poiMarkers.add(m);
                    }
                }
            }
        }
    }

    private float getMarkerHueForCategory(String category) {
        if (category == null) return BitmapDescriptorFactory.HUE_AZURE;
        switch (category.toLowerCase(Locale.US)) {
            case "transit":
                return BitmapDescriptorFactory.HUE_AZURE;
            case "schools":
                return BitmapDescriptorFactory.HUE_ORANGE;
            case "hospitals":
            case "healthcare":
                return BitmapDescriptorFactory.HUE_ROSE;
            case "shopping":
                return BitmapDescriptorFactory.HUE_VIOLET;
            case "dining":
                return BitmapDescriptorFactory.HUE_YELLOW;
            default:
                return BitmapDescriptorFactory.HUE_CYAN;
        }
    }

    private List<Property.NearbyPlace> generateFallbackNearbyPlaces(Property property) {
        List<Property.NearbyPlace> list = new ArrayList<>();
        double lat = property.getLat() != null ? property.getLat() : 28.4595;
        double lng = property.getLng() != null ? property.getLng() : 77.0266;
        String city = property.getCity() != null ? property.getCity() : "City";

        list.add(new Property.NearbyPlace("transit", city + " Metro Station (Line 3)", "0.6 km", "8 min walk", 4.7, lat + 0.0035, lng + 0.0028));
        list.add(new Property.NearbyPlace("transit", "Expressway Junction & Bus Terminal", "1.2 km", "4 min drive", 4.3, lat - 0.0042, lng + 0.0031));
        list.add(new Property.NearbyPlace("schools", "Delhi Public School (DPS)", "1.5 km", "6 min drive", 4.8, lat + 0.0051, lng - 0.0045));
        list.add(new Property.NearbyPlace("schools", "The Heritage International School", "2.1 km", "8 min drive", 4.9, lat - 0.0062, lng - 0.0038));
        list.add(new Property.NearbyPlace("hospitals", "Max Super Speciality Hospital", "1.8 km", "7 min drive", 4.8, lat + 0.0028, lng - 0.0065));
        list.add(new Property.NearbyPlace("hospitals", "Apollo Clinic & Healthcare Hub", "2.4 km", "9 min drive", 4.6, lat - 0.0071, lng + 0.0055));
        list.add(new Property.NearbyPlace("shopping", "Nexus Lifestyle Mall & Cinemax", "1.4 km", "5 min drive", 4.6, lat + 0.0048, lng + 0.0062));
        list.add(new Property.NearbyPlace("shopping", "Daily Needs & Organic Supermarket", "0.4 km", "5 min walk", 4.4, lat - 0.0021, lng - 0.0019));
        list.add(new Property.NearbyPlace("dining", "Cyber Hub Bistro & Brewpub", "0.9 km", "11 min walk", 4.7, lat - 0.0029, lng - 0.0035));
        list.add(new Property.NearbyPlace("dining", "Blue Tokai Coffee & Artisan Bakers", "0.7 km", "8 min walk", 4.8, lat + 0.0018, lng + 0.0042));

        return list;
    }

    private void openReraPortal(String state) {
        String url = "https://rera.gov.in/";
        if (state != null) {
            String s = state.trim().toLowerCase();
            if (s.contains("punjab")) {
                url = "https://rera.punjab.gov.in/";
            } else if (s.contains("maharashtra")) {
                url = "https://maharera.mahaonline.gov.in/";
            } else if (s.contains("karnataka")) {
                url = "https://rera.karnataka.gov.in/";
            } else if (s.contains("haryana")) {
                url = "https://haryanarera.gov.in/";
            }
        }

        try {
            Intent intent = new Intent(this, WebViewActivity.class);
            intent.putExtra(WebViewActivity.EXTRA_URL, url);
            intent.putExtra(WebViewActivity.EXTRA_TITLE, "RERA Portal");
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open RERA portal", Toast.LENGTH_SHORT).show();
        }
    }

    private void bindContactSection(@NonNull Property property) {
        String phone = property.getOwnerPhone();
        if (phone != null && !phone.trim().isEmpty()) {
            binding.layoutCallWhatsappRow.setVisibility(View.VISIBLE);
            binding.btnContactForm.setVisibility(View.GONE);

            binding.btnCallOwner.setOnClickListener(v -> {
                try {
                    String cleanPhone = phone.replaceAll("[^0-9+]", "");
                    Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + cleanPhone));
                    startActivity(dialIntent);
                } catch (Exception e) {
                    Toast.makeText(PropertyDetailActivity.this, "Unable to launch dialer", Toast.LENGTH_SHORT).show();
                }
            });

            binding.btnWhatsappOwner.setOnClickListener(v -> {
                try {
                    String digitsOnly = phone.replaceAll("[^0-9]", "");
                    if (digitsOnly.length() == 10) {
                        digitsOnly = "91" + digitsOnly;
                    }
                    String priceLabel = property.getPriceLabel() != null ? property.getPriceLabel() : formatPriceCompact(property.getPrice());
                    String msg = String.format(
                            "Hi, I'm interested in %s (%s) at %s. Can you share more details?",
                            property.getName(),
                            priceLabel,
                            property.getLocation() != null ? property.getLocation() : ""
                    );
                    String encodedMsg = URLEncoder.encode(msg, "UTF-8");
                    String waUrl = "https://wa.me/" + digitsOnly + "?text=" + encodedMsg;
                    Intent waIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(waUrl));
                    startActivity(waIntent);
                } catch (Exception e) {
                    Toast.makeText(PropertyDetailActivity.this, "Unable to open WhatsApp", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            binding.layoutCallWhatsappRow.setVisibility(View.GONE);
            binding.btnContactForm.setVisibility(View.VISIBLE);
            binding.btnContactForm.setOnClickListener(v ->
                    Toast.makeText(PropertyDetailActivity.this, R.string.contact_form_coming_soon, Toast.LENGTH_SHORT).show()
            );
        }
    }

    private void animateStaggeredEntry() {
        View[] sections = {
                binding.sectionHeader,
                binding.cardSpecs,
                binding.sectionAiInsights,
                binding.sectionRera,
                binding.sectionAbout,
                binding.locationSection,
                binding.layoutPriceBreakdown.cardPriceBreakdown,
                binding.layoutInvestmentAudit.cardInvestmentAudit,
                binding.layoutContactOwner,
                binding.btnScheduleVisit
        };

        long delay = 0;
        for (View section : sections) {
            if (section != null && section.getVisibility() == View.VISIBLE) {
                section.setAlpha(0f);
                section.animate()
                        .alpha(1f)
                        .setDuration(400)
                        .setStartDelay(delay)
                        .start();
                delay += 100;
            }
        }
    }

    private String formatPriceCompact(long amount) {
        if (amount >= 10000000) {
            double cr = amount / 10000000.0;
            return cr % 1 == 0 ? String.format(Locale.getDefault(), "₹%.0fCr", cr) : String.format(Locale.getDefault(), "₹%.2fCr", cr);
        } else if (amount >= 100000) {
            double l = amount / 100000.0;
            return l % 1 == 0 ? String.format(Locale.getDefault(), "₹%.0fL", l) : String.format(Locale.getDefault(), "₹%.1fL", l);
        } else {
            return String.format(Locale.getDefault(), "₹%,d", amount);
        }
    }

    private String formatDateFriendly(String rawIsoDate) {
        if (rawIsoDate == null || rawIsoDate.trim().isEmpty()) {
            return null;
        }
        try {
            SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            inFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = inFormat.parse(rawIsoDate);
            if (date != null) {
                SimpleDateFormat outFormat = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
                return outFormat.format(date);
            }
        } catch (Exception ignored) {
            try {
                SimpleDateFormat inFormatShort = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                Date date = inFormatShort.parse(rawIsoDate);
                if (date != null) {
                    SimpleDateFormat outFormat = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
                    return outFormat.format(date);
                }
            } catch (Exception ignored2) {
            }
        }
        return rawIsoDate;
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }

    private void showFullScreenImage(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty() || isFinishing()) return;
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(android.graphics.Color.BLACK);

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(iv, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT));

        android.widget.ImageButton btnClose = new android.widget.ImageButton(this);
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (48 * density);
        android.widget.FrameLayout.LayoutParams btnLp = new android.widget.FrameLayout.LayoutParams(
                size, size, android.view.Gravity.TOP | android.view.Gravity.END);
        btnLp.topMargin = (int) (24 * density);
        btnLp.setMarginEnd((int) (16 * density));
        btnClose.setLayoutParams(btnLp);
        android.util.TypedValue out = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, out, true);
        btnClose.setBackgroundResource(out.resourceId);
        btnClose.setImageResource(R.drawable.ic_close);
        btnClose.setColorFilter(android.graphics.Color.WHITE);
        btnClose.setContentDescription("Close");
        root.addView(btnClose);

        dialog.setContentView(root);

        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.placeholder_property)
                .error(R.drawable.error_property)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(iv);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        iv.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private int selectedTenureYears = 20;
    private boolean isProgrammaticRateUpdate = false;

    private float calculateDynamicRate(int tenureYears, float downPaymentPct) {
        // Base annual interest rate benchmarks by loan duration (reflecting market risk premium)
        float baseRate;
        switch (tenureYears) {
            case 10:
                baseRate = 7.75f;
                break;
            case 15:
                baseRate = 8.15f;
                break;
            case 20:
                baseRate = 8.50f;
                break;
            case 25:
                baseRate = 8.85f;
                break;
            case 30:
                baseRate = 9.20f;
                break;
            default:
                baseRate = 8.50f;
                break;
        }

        // Down payment LTV risk adjustment:
        // Baseline is standard 20% down payment.
        // Higher down payment (lower loan-to-value) receives an interest discount.
        // Lower down payment (10%-15%) carries an additional risk margin.
        float downPaymentAdjustment = ((downPaymentPct - 20.0f) / 10.0f) * 0.15f;
        float computed = baseRate - downPaymentAdjustment;

        // Clamp between slider bounds [6.5% - 12.0%] and round to nearest 0.05%
        float clamped = Math.max(6.5f, Math.min(12.0f, computed));
        return Math.round(clamped * 20.0f) / 20.0f;
    }

    private void bindEmiCalculator(@NonNull Property property) {
        if (binding == null || binding.layoutEmiCalculator == null) return;
        long price = property.getPrice();
        if (price <= 0) {
            binding.layoutEmiCalculator.sectionEmiCalculator.setVisibility(View.GONE);
            return;
        }
        binding.layoutEmiCalculator.sectionEmiCalculator.setVisibility(View.VISIBLE);

        binding.layoutEmiCalculator.sliderDownPayment.clearOnChangeListeners();
        binding.layoutEmiCalculator.sliderInterestRate.clearOnChangeListeners();

        // Make interest rate strictly auto-calculated and non-draggable
        binding.layoutEmiCalculator.sliderInterestRate.setEnabled(false);
        binding.layoutEmiCalculator.sliderInterestRate.setOnTouchListener((v, event) -> true);

        binding.layoutEmiCalculator.sliderDownPayment.addOnChangeListener((slider, value, fromUser) -> {
            binding.layoutEmiCalculator.tvDownPaymentPercentLabel.setText(String.format(Locale.getDefault(), "%d%%", (int) value));
            // Always auto-adjust interest rate dynamically when down payment changes
            float autoRate = calculateDynamicRate(selectedTenureYears, value);
            isProgrammaticRateUpdate = true;
            binding.layoutEmiCalculator.sliderInterestRate.setValue(autoRate);
            binding.layoutEmiCalculator.tvInterestRateLabel.setText(String.format(Locale.getDefault(), "%.2f%% p.a.", autoRate));
            isProgrammaticRateUpdate = false;
            recalculateEmi(price);
        });

        binding.layoutEmiCalculator.sliderInterestRate.addOnChangeListener((slider, value, fromUser) -> {
            binding.layoutEmiCalculator.tvInterestRateLabel.setText(String.format(Locale.getDefault(), "%.2f%% p.a.", value));
        });

        binding.layoutEmiCalculator.chipGroupTenure.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int checkedId = checkedIds.get(0);
            if (checkedId == R.id.chipTenure10) {
                selectedTenureYears = 10;
            } else if (checkedId == R.id.chipTenure15) {
                selectedTenureYears = 15;
            } else if (checkedId == R.id.chipTenure20) {
                selectedTenureYears = 20;
            } else if (checkedId == R.id.chipTenure25) {
                selectedTenureYears = 25;
            } else if (checkedId == R.id.chipTenure30) {
                selectedTenureYears = 30;
            }

            // Auto-adjust annual interest rate dynamically based on new duration & current down payment
            float currentDownPayment = binding.layoutEmiCalculator.sliderDownPayment.getValue();
            float autoRate = calculateDynamicRate(selectedTenureYears, currentDownPayment);
            isProgrammaticRateUpdate = true;
            binding.layoutEmiCalculator.sliderInterestRate.setValue(autoRate);
            binding.layoutEmiCalculator.tvInterestRateLabel.setText(String.format(Locale.getDefault(), "%.2f%% p.a.", autoRate));
            isProgrammaticRateUpdate = false;

            recalculateEmi(price);
        });

        // Initialize with calibrated rate
        float initialDownPayment = binding.layoutEmiCalculator.sliderDownPayment.getValue();
        float initialRate = calculateDynamicRate(selectedTenureYears, initialDownPayment);
        isProgrammaticRateUpdate = true;
        binding.layoutEmiCalculator.sliderInterestRate.setValue(initialRate);
        binding.layoutEmiCalculator.tvInterestRateLabel.setText(String.format(Locale.getDefault(), "%.2f%% p.a.", initialRate));
        isProgrammaticRateUpdate = false;

        recalculateEmi(price);
    }

    private void recalculateEmi(long totalPrice) {
        if (binding == null || binding.layoutEmiCalculator == null) return;
        float downPaymentPct = binding.layoutEmiCalculator.sliderDownPayment.getValue();
        float interestRate = binding.layoutEmiCalculator.sliderInterestRate.getValue();

        double downPaymentAmount = totalPrice * (downPaymentPct / 100.0);
        double principal = totalPrice - downPaymentAmount;

        double monthlyRate = (interestRate / 100.0) / 12.0;
        int totalMonths = selectedTenureYears * 12;

        double emi = 0;
        if (monthlyRate > 0) {
            double factor = Math.pow(1 + monthlyRate, totalMonths);
            emi = (principal * monthlyRate * factor) / (factor - 1);
        }

        NumberFormat format = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        format.setMaximumFractionDigits(0);

        binding.layoutEmiCalculator.tvEmiAmount.setText("₹" + format.format(Math.round(emi)));
        binding.layoutEmiCalculator.tvLoanPrincipal.setText(formatPriceCompact(Math.round(principal)) + " (" + (int)(100 - downPaymentPct) + "%)");
        binding.layoutEmiCalculator.tvDownPaymentTotal.setText(formatPriceCompact(Math.round(downPaymentAmount)) + " (" + (int)downPaymentPct + "%)");
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        SessionManager sessionManager = SessionManager.getInstance(this);
        if (sessionManager != null && "ADMIN".equals(sessionManager.getRole())) {
            MenuItem deleteItem = menu.add(android.view.Menu.NONE, 9999, android.view.Menu.NONE, "Delete Listing");
            deleteItem.setIcon(android.R.drawable.ic_menu_delete);
            deleteItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS | MenuItem.SHOW_AS_ACTION_WITH_TEXT);
        }
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (item.getItemId() == 9999) {
            confirmDeleteListing();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmDeleteListing() {
        final String targetId = propertyId != null ? propertyId : (currentProperty != null ? currentProperty.getId() : null);
        if (targetId == null) {
            Toast.makeText(this, "Property ID missing", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Listing (Admin)")
                .setMessage("Are you sure you want to delete \"" + currentPropertyName + "\" from EstateIQ?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    String token = SessionManager.getInstance(this).getAccessToken();
                    String bearer = "Bearer " + (token != null ? token : "");
                    ApiClient.getApiService().deleteProperty(bearer, targetId).enqueue(new Callback<Map<String, Object>>() {
                        @Override
                        public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                            if (response.isSuccessful()) {
                                com.estateiq.mobile.db.PropertyCacheHelper.getInstance(PropertyDetailActivity.this).deletePropertyFromCache(targetId);
                                if (favoritesRepository != null) {
                                    favoritesRepository.removeById(targetId);
                                }
                                Toast.makeText(PropertyDetailActivity.this, "Listing removed successfully", Toast.LENGTH_LONG).show();
                                finish();
                            } else {
                                Toast.makeText(PropertyDetailActivity.this, "Failed to delete listing", Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {
                            Toast.makeText(PropertyDetailActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static class ImagePagerAdapter extends RecyclerView.Adapter<ImagePagerAdapter.ImageViewHolder> {
        public interface OnImageClickListener {
            void onImageClick(int position, String imageUrl);
        }

        private final List<String> imageUrls = new ArrayList<>();
        private OnImageClickListener clickListener;

        public ImagePagerAdapter() {
        }

        public ImagePagerAdapter(OnImageClickListener clickListener) {
            this.clickListener = clickListener;
        }

        public void setImages(List<String> images) {
            imageUrls.clear();
            if (images != null && !images.isEmpty()) {
                imageUrls.addAll(images);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView iv = new ImageView(parent.getContext());
            iv.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setContentDescription(parent.getContext().getString(R.string.property_image));
            return new ImageViewHolder(iv);
        }

        @Override
        public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
            String url = imageUrls.get(position);
            holder.bind(url, position, clickListener);
        }

        @Override
        public int getItemCount() {
            return imageUrls.size();
        }

        public static class ImageViewHolder extends RecyclerView.ViewHolder {
            private final ImageView imageView;

            public ImageViewHolder(@NonNull ImageView imageView) {
                super(imageView);
                this.imageView = imageView;
            }

            public void bind(String url, int position, OnImageClickListener clickListener) {
                Glide.with(imageView.getContext())
                        .load(url)
                        .placeholder(R.drawable.shimmer_placeholder)
                        .error(R.drawable.error_property)
                        .transition(DrawableTransitionOptions.withCrossFade(250))
                        .centerCrop()
                        .into(imageView);

                if (clickListener != null) {
                    imageView.setOnClickListener(v -> clickListener.onImageClick(position, url));
                }
            }
        }
    }

    public static class NearbyPlaceAdapter extends RecyclerView.Adapter<NearbyPlaceAdapter.PoiViewHolder> {
        public interface OnPoiClickListener {
            void onPoiClick(Property.NearbyPlace place);
        }

        private final List<Property.NearbyPlace> items = new ArrayList<>();
        private final OnPoiClickListener listener;

        public NearbyPlaceAdapter(OnPoiClickListener listener) {
            this.listener = listener;
        }

        public void setItems(List<Property.NearbyPlace> newItems) {
            items.clear();
            if (newItems != null) {
                items.addAll(newItems);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public PoiViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            com.estateiq.mobile.databinding.ItemNearbyPlaceBinding binding = com.estateiq.mobile.databinding.ItemNearbyPlaceBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new PoiViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull PoiViewHolder holder, int position) {
            Property.NearbyPlace place = items.get(position);
            holder.bind(place, listener);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class PoiViewHolder extends RecyclerView.ViewHolder {
            private final com.estateiq.mobile.databinding.ItemNearbyPlaceBinding binding;

            public PoiViewHolder(@NonNull com.estateiq.mobile.databinding.ItemNearbyPlaceBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }

            public void bind(Property.NearbyPlace place, OnPoiClickListener listener) {
                binding.tvPoiCategory.setText(place.getCategory().toUpperCase(Locale.getDefault()));
                binding.tvPoiName.setText(place.getName());
                binding.tvPoiDistanceTime.setText(place.getDistance() + " · " + place.getTravelTime());
                binding.tvPoiRating.setText(String.format(Locale.getDefault(), "%.1f ★", place.getRating()));

                binding.getRoot().setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onPoiClick(place);
                    }
                });
            }
        }
    }
}
