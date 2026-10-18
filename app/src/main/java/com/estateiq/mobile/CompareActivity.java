package com.estateiq.mobile;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.estateiq.mobile.databinding.ActivityCompareBinding;
import com.estateiq.mobile.db.FavoritesRepository;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.ApiService;
import com.estateiq.mobile.ui.MainActivity;
import com.estateiq.mobile.ui.detail.PropertyDetailActivity;
import com.google.android.material.button.MaterialButton;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CompareActivity extends AppCompatActivity {

    public static final String EXTRA_PROPERTY_IDS = "property_ids";

    private ActivityCompareBinding binding;
    private ApiService apiService;
    private final List<Property> properties = new ArrayList<>();
    private final List<String> propertyIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_in);
        binding = ActivityCompareBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupToolbar();
        apiService = ApiClient.getApiService();

        String[] idsExtra = getIntent().getStringArrayExtra(EXTRA_PROPERTY_IDS);
        if (idsExtra != null && idsExtra.length > 0) {
            propertyIds.addAll(Arrays.asList(idsExtra));
        }

        binding.btnBrowse.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        if (propertyIds.isEmpty()) {
            loadFromFavorites();
        } else if (propertyIds.size() < 2) {
            showEmptyState();
        } else {
            loadProperties();
        }
    }

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadFromFavorites() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.scrollView.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);

        FavoritesRepository.getInstance(this).getAll(favList -> {
            if (isFinishing() || isDestroyed()) return;
            if (favList == null || favList.size() < 2) {
                binding.progressBar.setVisibility(View.GONE);
                showEmptyState();
                return;
            }

            propertyIds.clear();
            for (int i = 0; i < Math.min(3, favList.size()); i++) {
                if (favList.get(i).getId() != null) {
                    propertyIds.add(favList.get(i).getId());
                }
            }

            if (propertyIds.size() < 2) {
                binding.progressBar.setVisibility(View.GONE);
                showEmptyState();
            } else {
                loadProperties();
            }
        });
    }

    private void loadProperties() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.scrollView.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        properties.clear();

        final int totalToLoad = propertyIds.size();
        final int[] completedCount = {0};

        for (String id : propertyIds) {
            apiService.getPropertyById(id).enqueue(new Callback<Property>() {
                @Override
                public void onResponse(@NonNull Call<Property> call, @NonNull Response<Property> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        properties.add(response.body());
                    }
                    checkCompletion();
                }

                @Override
                public void onFailure(@NonNull Call<Property> call, @NonNull Throwable t) {
                    checkCompletion();
                }

                private void checkCompletion() {
                    completedCount[0]++;
                    if (completedCount[0] >= totalToLoad) {
                        if (isFinishing() || isDestroyed()) return;
                        binding.progressBar.setVisibility(View.GONE);
                        if (properties.size() < 2) {
                            showEmptyState();
                        } else {
                            renderTable();
                        }
                    }
                }
            });
        }
    }

    private void showEmptyState() {
        binding.progressBar.setVisibility(View.GONE);
        binding.scrollView.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.VISIBLE);
    }

    private void renderTable() {
        binding.emptyState.setVisibility(View.GONE);
        binding.scrollView.setVisibility(View.VISIBLE);
        binding.tableContainer.removeAllViews();

        int columnCount = properties.size();
        int labelColWidth = dpToPx(104);
        int propertyColWidth = columnCount == 2 ? dpToPx(136) : dpToPx(130);

        // Header Row (Images, Names, Remove buttons)
        LinearLayout headerRow = buildHeaderRow(labelColWidth, propertyColWidth);
        binding.tableContainer.addView(headerRow);

        // Metric Rows
        int rowIndex = 0;
        addPriceRow(rowIndex++, labelColWidth, propertyColWidth);
        addAreaRow(rowIndex++, labelColWidth, propertyColWidth);
        addBhkRow(rowIndex++, labelColWidth, propertyColWidth);
        addBathsRow(rowIndex++, labelColWidth, propertyColWidth);
        addTypeRow(rowIndex++, labelColWidth, propertyColWidth);
        addAiMatchRow(rowIndex++, labelColWidth, propertyColWidth);
        addLivabilityRow(rowIndex++, labelColWidth, propertyColWidth);
        addCommuteRow(rowIndex++, labelColWidth, propertyColWidth);
        addPriceIntelligenceRow(rowIndex++, labelColWidth, propertyColWidth);
        addParkingRow(rowIndex++, labelColWidth, propertyColWidth);

        // Recommendation Card
        View recommendationCard = buildRecommendationCard();
        binding.tableContainer.addView(recommendationCard);

        // Add More Properties Button (if < 3 properties)
        if (properties.size() < 3) {
            View addMoreView = buildAddMoreButton();
            binding.tableContainer.addView(addMoreView);
        }

        // Fade-in animation on render
        binding.tableContainer.setAlpha(0f);
        binding.tableContainer.animate()
                .alpha(1f)
                .setDuration(350)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private LinearLayout buildHeaderRow(int labelColWidth, int propertyColWidth) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        row.setPadding(0, dpToPx(8), 0, dpToPx(16));

        // Space for row label column
        View labelSpace = new View(this);
        labelSpace.setLayoutParams(new LinearLayout.LayoutParams(labelColWidth, 1));
        row.addView(labelSpace);

        // Property Columns
        for (int i = 0; i < properties.size(); i++) {
            final Property property = properties.get(i);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(propertyColWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            colParams.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            col.setLayoutParams(colParams);
            col.setGravity(Gravity.CENTER_HORIZONTAL);

            // Thumbnail Container with X remove button
            FrameLayout imageFrame = new FrameLayout(this);
            FrameLayout.LayoutParams frameParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(140)
            );
            imageFrame.setLayoutParams(frameParams);

            ImageView ivProperty = new ImageView(this);
            FrameLayout.LayoutParams ivParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            ivProperty.setLayoutParams(ivParams);
            ivProperty.setScaleType(ImageView.ScaleType.CENTER_CROP);

            String imageUrl = property.getImage();
            if ((imageUrl == null || imageUrl.isEmpty()) && property.getImages() != null && !property.getImages().isEmpty()) {
                imageUrl = property.getImages().get(0);
            }

            Glide.with(this)
                    .load(imageUrl)
                    .transform(new CenterCrop(), new RoundedCorners(dpToPx(10)))
                    .placeholder(R.drawable.bg_best_row)
                    .into(ivProperty);

            // Remove Button (Small X circle button at top right)
            ImageButton btnRemove = new ImageButton(this);
            FrameLayout.LayoutParams btnParams = new FrameLayout.LayoutParams(dpToPx(28), dpToPx(28));
            btnParams.gravity = Gravity.TOP | Gravity.END;
            btnParams.setMargins(0, dpToPx(6), dpToPx(6), 0);
            btnRemove.setLayoutParams(btnParams);
            btnRemove.setBackground(ContextCompat.getDrawable(this, R.drawable.circle_ivory_80));
            btnRemove.setImageResource(R.drawable.ic_close_small);
            btnRemove.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            btnRemove.setContentDescription(getString(R.string.close));
            btnRemove.setOnClickListener(v -> removeProperty(property));

            imageFrame.addView(ivProperty);
            imageFrame.addView(btnRemove);

            // Property Name
            TextView tvName = new TextView(this);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            nameParams.setMargins(0, dpToPx(8), 0, dpToPx(2));
            tvName.setLayoutParams(nameParams);
            tvName.setTypeface(Typeface.create("serif", Typeface.BOLD));
            tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.charcoal));
            tvName.setMaxLines(2);
            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tvName.setGravity(Gravity.CENTER);
            tvName.setText(property.getName() != null ? property.getName() : "Property");

            // Price Label
            TextView tvPrice = new TextView(this);
            tvPrice.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            tvPrice.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            tvPrice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvPrice.setTextColor(ContextCompat.getColor(this, R.color.olive));
            tvPrice.setGravity(Gravity.CENTER);
            tvPrice.setText(property.getPriceLabel() != null ? property.getPriceLabel() : formatPrice(property.getPrice()));

            // Tap on column to open details
            View.OnClickListener openDetailListener = v -> {
                Intent intent = new Intent(CompareActivity.this, PropertyDetailActivity.class);
                intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, property.getId());
                startActivity(intent);
            };
            imageFrame.setOnClickListener(openDetailListener);
            tvName.setOnClickListener(openDetailListener);

            col.addView(imageFrame);
            col.addView(tvName);
            col.addView(tvPrice);

            row.addView(col);
        }

        return row;
    }

    private void removeProperty(Property property) {
        properties.remove(property);
        propertyIds.remove(property.getId());
        if (properties.size() < 2) {
            showEmptyState();
        } else {
            renderTable();
        }
    }

    private void addPriceRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        long lowestPrice = Long.MAX_VALUE;
        for (Property p : properties) {
            if (p.getPrice() > 0 && p.getPrice() < lowestPrice) {
                lowestPrice = p.getPrice();
            }
        }
        final long bestVal = lowestPrice;

        addRow(
                "Price",
                p -> p.getPriceLabel() != null && !p.getPriceLabel().isEmpty() ? p.getPriceLabel() : formatPrice(p.getPrice()),
                p -> p.getPrice() > 0 && p.getPrice() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addAreaRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        int highestArea = 0;
        for (Property p : properties) {
            if (p.getSqft() > highestArea) {
                highestArea = p.getSqft();
            }
        }
        final int bestVal = highestArea;

        addRow(
                "Area",
                p -> p.getSqft() > 0 ? p.getSqft() + " sq.ft" : "-",
                p -> p.getSqft() > 0 && p.getSqft() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addBhkRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        int highestBhk = 0;
        for (Property p : properties) {
            if (p.getBhk() > highestBhk) {
                highestBhk = p.getBhk();
            }
        }
        final int bestVal = highestBhk;

        addRow(
                "BHK",
                p -> p.getBhk() > 0 ? p.getBhk() + " BHK" : "-",
                p -> p.getBhk() > 0 && p.getBhk() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addBathsRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        int highestBaths = 0;
        for (Property p : properties) {
            if (p.getBaths() > highestBaths) {
                highestBaths = p.getBaths();
            }
        }
        final int bestVal = highestBaths;

        addRow(
                "Baths",
                p -> p.getBaths() > 0 ? p.getBaths() + " Baths" : "-",
                p -> p.getBaths() > 0 && p.getBaths() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addTypeRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        addRow(
                "Type",
                p -> p.getType() != null && !p.getType().isEmpty() ? p.getType() : "Apartment",
                p -> false,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addAiMatchRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        int highestMatch = 0;
        for (Property p : properties) {
            Property.AiMatch match = p.getAiMatch();
            if (match != null && match.getScore() > highestMatch) {
                highestMatch = match.getScore();
            }
        }
        final int bestVal = highestMatch;

        addRow(
                "AI Match",
                p -> p.getAiMatch() != null && p.getAiMatch().getScore() > 0 ? p.getAiMatch().getScore() + "%" : "-",
                p -> p.getAiMatch() != null && p.getAiMatch().getScore() > 0 && p.getAiMatch().getScore() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addLivabilityRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        double highestLive = 0.0;
        for (Property p : properties) {
            Property.LiveScore live = p.getLiveScore();
            if (live != null && live.getOverall() > highestLive) {
                highestLive = live.getOverall();
            }
        }
        final double bestVal = highestLive;

        addRow(
                "Livability",
                p -> p.getLiveScore() != null && p.getLiveScore().getOverall() > 0 ? String.format(Locale.US, "%.1f / 10", p.getLiveScore().getOverall()) : "-",
                p -> p.getLiveScore() != null && p.getLiveScore().getOverall() > 0 && Math.abs(p.getLiveScore().getOverall() - bestVal) < 0.01,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addCommuteRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        int lowestCommute = Integer.MAX_VALUE;
        for (Property p : properties) {
            Integer commute = p.getCommuteToCity();
            if (commute != null && commute > 0 && commute < lowestCommute) {
                lowestCommute = commute;
            }
        }
        final int bestVal = lowestCommute;

        addRow(
                "Commute",
                p -> p.getCommuteToCity() != null && p.getCommuteToCity() > 0 ? p.getCommuteToCity() + " mins" : "N/A",
                p -> p.getCommuteToCity() != null && p.getCommuteToCity() > 0 && p.getCommuteToCity() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addPriceIntelligenceRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        addRow(
                "Fair Price",
                p -> {
                    Property.PriceIntelligence pi = p.getPriceIntelligence();
                    return pi != null ? pi.getDisplayVerdict() : "Fair Value";
                },
                p -> {
                    Property.PriceIntelligence pi = p.getPriceIntelligence();
                    if (pi == null) return false;
                    String v = pi.getVerdict();
                    return v != null && (v.equalsIgnoreCase("good-value") || v.equalsIgnoreCase("below-market") || v.equalsIgnoreCase("below_market"));
                },
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private void addParkingRow(int rowIndex, int labelColWidth, int propertyColWidth) {
        int highestParking = 0;
        for (Property p : properties) {
            if (p.getParking() > highestParking) {
                highestParking = p.getParking();
            }
        }
        final int bestVal = highestParking;

        addRow(
                "Parking",
                p -> p.getParking() > 0 ? p.getParking() + " covered" : "Open / None",
                p -> p.getParking() > 0 && p.getParking() == bestVal,
                rowIndex,
                labelColWidth,
                propertyColWidth
        );
    }

    private interface ValueFormatter {
        String format(Property property);
    }

    private interface BestPredicate {
        boolean isBest(Property property);
    }

    private void addRow(
            String label,
            ValueFormatter formatter,
            BestPredicate bestPredicate,
            int rowIndex,
            int labelColWidth,
            int propertyColWidth
    ) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        row.setPadding(0, dpToPx(10), 0, dpToPx(10));
        row.setGravity(Gravity.CENTER_VERTICAL);

        // Alternating row background
        int bgColor = (rowIndex % 2 == 0)
                ? ContextCompat.getColor(this, R.color.cream)
                : ContextCompat.getColor(this, R.color.ivory);
        row.setBackgroundColor(bgColor);

        // Label Column
        TextView tvLabel = new TextView(this);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(labelColWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvLabel.setLayoutParams(labelParams);
        tvLabel.setPadding(dpToPx(10), 0, dpToPx(4), 0);
        tvLabel.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvLabel.setTextColor(ContextCompat.getColor(this, R.color.stone));
        tvLabel.setText(label);
        row.addView(tvLabel);

        // Value Columns
        for (int i = 0; i < properties.size(); i++) {
            Property property = properties.get(i);
            boolean isBest = bestPredicate.isBest(property);

            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(propertyColWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            cellParams.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            cell.setLayoutParams(cellParams);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dpToPx(4), dpToPx(6), dpToPx(4), dpToPx(6));

            if (isBest) {
                cell.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_best_row));
            }

            TextView tvVal = new TextView(this);
            tvVal.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            tvVal.setTypeface(Typeface.create("sans-serif", isBest ? Typeface.BOLD : Typeface.NORMAL));
            tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvVal.setTextColor(ContextCompat.getColor(this, R.color.charcoal));
            tvVal.setGravity(Gravity.CENTER);
            tvVal.setText(formatter.format(property));
            cell.addView(tvVal);

            if (isBest) {
                TextView tvBestBadge = new TextView(this);
                LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                badgeParams.setMargins(0, dpToPx(3), 0, 0);
                tvBestBadge.setLayoutParams(badgeParams);
                tvBestBadge.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_best_badge));
                tvBestBadge.setText(getString(R.string.compare_best));
                tvBestBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
                tvBestBadge.setTextColor(Color.WHITE);
                tvBestBadge.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                tvBestBadge.setPadding(dpToPx(6), dpToPx(1), dpToPx(6), dpToPx(1));
                cell.addView(tvBestBadge);
            }

            row.addView(cell);
        }

        binding.tableContainer.addView(row);
    }

    private View buildRecommendationCard() {
        Property winner = computeWinner();
        if (winner == null) {
            return new View(this);
        }

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, dpToPx(24), 0, dpToPx(16));
        card.setLayoutParams(cardParams);
        card.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_recommendation_card));
        card.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20));

        // Top Badge: ESTATEIQ RECOMMENDS
        TextView tvBadge = new TextView(this);
        tvBadge.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        tvBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvBadge.setTextColor(ContextCompat.getColor(this, R.color.olive));
        tvBadge.setText(getString(R.string.compare_recommends).toUpperCase(Locale.getDefault()));
        tvBadge.setLetterSpacing(0.08f);
        card.addView(tvBadge);

        // Winner Property Name
        TextView tvWinnerName = new TextView(this);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        nameParams.setMargins(0, dpToPx(6), 0, dpToPx(4));
        tvWinnerName.setLayoutParams(nameParams);
        tvWinnerName.setTypeface(Typeface.create("serif", Typeface.BOLD));
        tvWinnerName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        tvWinnerName.setTextColor(ContextCompat.getColor(this, R.color.charcoal));
        tvWinnerName.setText(winner.getName());
        card.addView(tvWinnerName);

        // Winner Subtitle / Reason
        TextView tvReason = new TextView(this);
        LinearLayout.LayoutParams reasonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        reasonParams.setMargins(0, 0, 0, dpToPx(16));
        tvReason.setLayoutParams(reasonParams);
        tvReason.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        tvReason.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvReason.setTextColor(ContextCompat.getColor(this, R.color.stone));

        double live = (winner.getLiveScore() != null) ? winner.getLiveScore().getOverall() : 8.0;
        int match = (winner.getAiMatch() != null) ? winner.getAiMatch().getScore() : 85;
        tvReason.setText(String.format(
                Locale.US,
                "Highest combined score with %.1f/10 Livability and %d%% AI preference match.",
                live,
                match
        ));
        card.addView(tvReason);

        // Action Button: View Winning Property
        MaterialButton btnView = new MaterialButton(this);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dpToPx(44)
        );
        btnView.setLayoutParams(btnParams);
        btnView.setText(getString(R.string.view_details));
        btnView.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        btnView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnView.setTextColor(ContextCompat.getColor(this, R.color.ivory));
        btnView.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.olive));
        btnView.setCornerRadius(dpToPx(10));
        btnView.setOnClickListener(v -> {
            Intent intent = new Intent(CompareActivity.this, PropertyDetailActivity.class);
            intent.putExtra(PropertyDetailActivity.EXTRA_PROPERTY_ID, winner.getId());
            startActivity(intent);
        });
        card.addView(btnView);

        return card;
    }

    private Property computeWinner() {
        if (properties.isEmpty()) return null;

        Property bestProperty = properties.get(0);
        double maxScore = -1.0;

        for (Property p : properties) {
            double score = 0.0;
            if (p.getAiMatch() != null) {
                score += p.getAiMatch().getScore() * 0.4;
            } else {
                score += 30.0;
            }

            if (p.getLiveScore() != null) {
                score += p.getLiveScore().getOverall() * 4.0;
            } else {
                score += 30.0;
            }

            if (p.getPriceIntelligence() != null) {
                String verdict = p.getPriceIntelligence().getVerdict();
                if (verdict != null && (verdict.equalsIgnoreCase("good-value") || verdict.equalsIgnoreCase("below-market") || verdict.equalsIgnoreCase("below_market"))) {
                    score += 10.0;
                }
            }

            if (score > maxScore) {
                maxScore = score;
                bestProperty = p;
            }
        }

        return bestProperty;
    }

    private View buildAddMoreButton() {
        MaterialButton btnAdd = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dpToPx(44)
        );
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dpToPx(8), 0, dpToPx(24));
        btnAdd.setLayoutParams(params);
        btnAdd.setText(getString(R.string.compare_add_more));
        btnAdd.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        btnAdd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnAdd.setTextColor(ContextCompat.getColor(this, R.color.olive));
        btnAdd.setStrokeColor(ContextCompat.getColorStateList(this, R.color.olive));
        btnAdd.setStrokeWidth(dpToPx(1));
        btnAdd.setCornerRadius(dpToPx(10));

        btnAdd.setOnClickListener(v -> promptAddProperty());

        return btnAdd;
    }

    private void promptAddProperty() {
        FavoritesRepository.getInstance(this).getAll(favList -> {
            if (isFinishing() || isDestroyed()) return;
            if (favList == null || favList.isEmpty()) {
                Toast.makeText(this, "No saved favorites available to add", Toast.LENGTH_SHORT).show();
                return;
            }

            List<Property> candidates = new ArrayList<>();
            for (Property fav : favList) {
                boolean alreadyIn = false;
                for (Property current : properties) {
                    if (current.getId() != null && current.getId().equals(fav.getId())) {
                        alreadyIn = true;
                        break;
                    }
                }
                if (!alreadyIn) {
                    candidates.add(fav);
                }
            }

            if (candidates.isEmpty()) {
                Toast.makeText(this, "All saved favorites are already in comparison", Toast.LENGTH_SHORT).show();
                return;
            }

            String[] titles = new String[candidates.size()];
            for (int i = 0; i < candidates.size(); i++) {
                Property c = candidates.get(i);
                titles[i] = (c.getName() != null ? c.getName() : "Property") + " (" + (c.getPriceLabel() != null ? c.getPriceLabel() : "") + ")";
            }

            new AlertDialog.Builder(this)
                    .setTitle(R.string.compare_add_more)
                    .setItems(titles, (dialog, which) -> {
                        Property selected = candidates.get(which);
                        if (selected.getId() != null) {
                            propertyIds.add(selected.getId());
                            binding.progressBar.setVisibility(View.VISIBLE);
                            apiService.getPropertyById(selected.getId()).enqueue(new Callback<Property>() {
                                @Override
                                public void onResponse(@NonNull Call<Property> call, @NonNull Response<Property> response) {
                                    if (response.isSuccessful() && response.body() != null) {
                                        properties.add(response.body());
                                    } else {
                                        properties.add(selected);
                                    }
                                    binding.progressBar.setVisibility(View.GONE);
                                    renderTable();
                                }

                                @Override
                                public void onFailure(@NonNull Call<Property> call, @NonNull Throwable t) {
                                    properties.add(selected);
                                    binding.progressBar.setVisibility(View.GONE);
                                    renderTable();
                                }
                            });
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        });
    }

    private String formatPrice(long price) {
        if (price >= 10000000) {
            double cr = price / 10000000.0;
            return String.format(Locale.US, "₹%.2f Cr", cr);
        } else if (price >= 100000) {
            double lk = price / 100000.0;
            return String.format(Locale.US, "₹%.2f L", lk);
        } else if (price > 0) {
            return "₹" + NumberFormat.getNumberInstance(new Locale("en", "IN")).format(price);
        }
        return "Price on Request";
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
