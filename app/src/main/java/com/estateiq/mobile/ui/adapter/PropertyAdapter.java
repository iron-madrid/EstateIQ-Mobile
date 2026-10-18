package com.estateiq.mobile.ui.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.ItemPropertyBinding;
import com.estateiq.mobile.db.FavoritesRepository;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.ui.auth.LoginActivity;
import java.util.Locale;

public class PropertyAdapter extends ListAdapter<Property, PropertyAdapter.PropertyViewHolder> {

    public interface OnPropertyClickListener {
        void onPropertyClick(@NonNull Property property);
    }

    public interface OnFavoriteChangeListener {
        void onFavoriteChanged(@NonNull Property property, boolean isFavorite);
    }

    private final OnPropertyClickListener clickListener;
    private final OnFavoriteChangeListener favoriteChangeListener;

    private static final DiffUtil.ItemCallback<Property> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Property>() {
                @Override
                public boolean areItemsTheSame(@NonNull Property oldItem, @NonNull Property newItem) {
                    return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Property oldItem, @NonNull Property newItem) {
                    return oldItem.equals(newItem);
                }
            };

    public PropertyAdapter(@NonNull OnPropertyClickListener clickListener) {
        this(clickListener, null);
    }

    public PropertyAdapter(
            @NonNull OnPropertyClickListener clickListener,
            @Nullable OnFavoriteChangeListener favoriteChangeListener) {
        super(DIFF_CALLBACK);
        this.clickListener = clickListener;
        this.favoriteChangeListener = favoriteChangeListener;
    }

    @NonNull
    @Override
    public PropertyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPropertyBinding binding = ItemPropertyBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new PropertyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PropertyViewHolder holder, int position) {
        Property property = getItem(position);
        if (property != null) {
            holder.bind(property, clickListener, favoriteChangeListener);

            // Fade-in animation on card mount
            holder.itemView.setAlpha(0f);
            holder.itemView.animate().alpha(1f).setDuration(300).start();
        }
    }

    public static class PropertyViewHolder extends RecyclerView.ViewHolder {

        public final ItemPropertyBinding binding;

        public PropertyViewHolder(@NonNull ItemPropertyBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(
                @NonNull Property property,
                @NonNull OnPropertyClickListener clickListener,
                @Nullable OnFavoriteChangeListener favoriteChangeListener) {
            Context context = binding.getRoot().getContext();

            // Set text details
            binding.textName.setText(property.getName());
            binding.textLocation.setText(property.getLocation() != null ? property.getLocation() : "");

            if (property.getPriceLabel() != null && !property.getPriceLabel().isEmpty()) {
                binding.textPrice.setText(property.getPriceLabel());
            } else {
                binding.textPrice.setText(String.format(Locale.getDefault(), "₹%,d", property.getPrice()));
            }

            boolean isPg = "pg".equalsIgnoreCase(property.getType()) || "coliving".equalsIgnoreCase(property.getType());
            if (isPg) {
                binding.textSpecs.setText(
                        String.format(Locale.getDefault(), "%d Sharing Beds  •  %d sqft", property.getBhk(), property.getSqft())
                );
                binding.textType.setText("PG / CO-LIVING");
            } else {
                binding.textSpecs.setText(
                        String.format(Locale.getDefault(), "%d BHK  •  %d sqft", property.getBhk(), property.getSqft())
                );
                String propertyType = property.getType() != null ? property.getType().toUpperCase(Locale.getDefault()) : "RESIDENTIAL";
                binding.textType.setText(propertyType);
            }

            String city = property.getCity() != null ? property.getCity().toUpperCase(Locale.getDefault()) : "";
            binding.textCity.setText(city);

            // Verified badge
            binding.textVerified.setVisibility(property.isVerified() ? View.VISIBLE : View.GONE);

            // Load Image with Glide
            Glide.with(context)
                    .load(property.getImage())
                    .placeholder(R.drawable.shimmer_placeholder)
                    .error(R.drawable.error_property)
                    .transition(DrawableTransitionOptions.withCrossFade(300))
                    .centerCrop()
                    .into(binding.imageProperty);

            // Check favorite state asynchronously from SQLite repository
            FavoritesRepository repository = FavoritesRepository.getInstance(context);
            if (property.getId() != null) {
                repository.isFavorite(property.getId(), isFav -> {
                    binding.btnFavorite.setImageResource(
                            isFav ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline
                    );
                    binding.btnFavorite.setColorFilter(
                            ContextCompat.getColor(context, isFav ? R.color.olive : R.color.stone)
                    );
                });
            }

            // Heart button click handler
            binding.btnFavorite.setOnClickListener(v -> {
                SessionManager sessionManager = SessionManager.getInstance(context);
                if (sessionManager == null || !sessionManager.isLoggedIn()) {
                    Toast.makeText(context, R.string.sign_in_to_save, Toast.LENGTH_SHORT).show();
                    Intent loginIntent = new Intent(context, LoginActivity.class);
                    context.startActivity(loginIntent);
                    return;
                }

                // Animate scale 1.3x -> 1.0x over 240ms
                binding.btnFavorite.animate()
                        .scaleX(1.3f)
                        .scaleY(1.3f)
                        .setDuration(120)
                        .withEndAction(() -> binding.btnFavorite.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                        .start();

                // Persist toggle in repository and update UI
                repository.toggle(property, isNowFav -> {
                    binding.btnFavorite.setImageResource(
                            isNowFav ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline
                    );
                    binding.btnFavorite.setColorFilter(
                            ContextCompat.getColor(context, isNowFav ? R.color.olive : R.color.stone)
                    );
                    Toast.makeText(
                            context,
                            isNowFav ? R.string.saved_to_favorites : R.string.removed_from_favorites,
                            Toast.LENGTH_SHORT
                    ).show();

                    if (favoriteChangeListener != null) {
                        favoriteChangeListener.onFavoriteChanged(property, isNowFav);
                    }
                });
            });

            // Card item click
            binding.cardProperty.setOnClickListener(v -> clickListener.onPropertyClick(property));
        }
    }
}
