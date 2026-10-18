package com.estateiq.mobile.listproperty;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.estateiq.mobile.ListPropertyActivity;
import com.estateiq.mobile.ui.MainActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.auth.SessionManager;
import com.estateiq.mobile.databinding.FragmentListReviewBinding;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListReviewFragment extends Fragment {

    private FragmentListReviewBinding binding;
    private ListPropertyViewModel viewModel;
    private ListImagesFragment.ImagePreviewAdapter imagesAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentListReviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ListPropertyViewModel.class);

        setupRecyclerView();
        populateSummary();
        setupListeners();
    }

    private void setupRecyclerView() {
        imagesAdapter = new ListImagesFragment.ImagePreviewAdapter(false, null);
        binding.rvReviewImages.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvReviewImages.setAdapter(imagesAdapter);
    }

    private void populateSummary() {
        Property p = viewModel.getProperty().getValue();
        if (p != null) {
            binding.tvReviewName.setText(p.getName() != null ? p.getName() : "Untitled Residence");

            String type = capitalize(p.getType() != null ? p.getType() : "apartment");
            String listingType = "rent".equalsIgnoreCase(p.getListingType()) ? "For Rent" : "For Sale";
            binding.tvReviewTypeListing.setText(type + " • " + listingType);

            binding.tvReviewPrice.setText(ListPropertyViewModel.formatPrice(p.getPrice()));

            String locationFull = (p.getLocation() != null ? p.getLocation() : "")
                    + (p.getCity() != null ? ", " + p.getCity() : "")
                    + (p.getState() != null ? ", " + p.getState() : "");
            binding.tvReviewLocation.setText(locationFull);

            String specs = p.getBhk() + " BHK • " + p.getBaths() + " Baths • "
                    + p.getSqft() + " sq.ft • " + p.getParking() + " Parking";
            binding.tvReviewSpecs.setText(specs);

            binding.tvReviewDescription.setText(
                    p.getDescription() != null && !p.getDescription().isEmpty()
                            ? p.getDescription()
                            : "No description provided.");
        }

        List<String> images = viewModel.getImages().getValue();
        if (images != null) {
            binding.tvReviewPhotoCount.setText("Photos (" + images.size() + ")");
            imagesAdapter.setImages(images);
        } else {
            binding.tvReviewPhotoCount.setText("Photos (0)");
            imagesAdapter.setImages(null);
        }
    }

    private void setupListeners() {
        binding.btnEditBasics.setOnClickListener(v -> {
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).goToStep(1);
            }
        });

        binding.btnEditDetails.setOnClickListener(v -> {
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).goToStep(2);
            }
        });

        binding.btnEditImages.setOnClickListener(v -> {
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).goToStep(3);
            }
        });

        binding.btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).goToStep(3);
            }
        });

        binding.btnPublish.setOnClickListener(v -> publishListing());
    }

    private void publishListing() {
        if (!viewModel.isStepValid(4)) {
            Toast.makeText(requireContext(), "Please ensure all steps are completely filled out.", Toast.LENGTH_LONG).show();
            return;
        }

        String token = SessionManager.getInstance(requireContext()).getAccessToken();
        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Session expired. Please sign in again.", Toast.LENGTH_LONG).show();
            return;
        }

        binding.progressBarPublish.setVisibility(View.VISIBLE);
        binding.btnPublish.setEnabled(false);
        binding.btnBack.setEnabled(false);

        Property payload = viewModel.buildFinalProperty();
        if (viewModel.getImageHashes() != null) {
            payload.setImageHashes(viewModel.getImageHashes());
        }
        if (viewModel.getPhotoSources() != null) {
            payload.setPhotoSources(viewModel.getPhotoSources());
        }
        String bearer = "Bearer " + token;

        ApiClient.getApiService().createProperty(bearer, payload).enqueue(new Callback<Property>() {
            @Override
            public void onResponse(@NonNull Call<Property> call, @NonNull Response<Property> response) {
                if (!isAdded()) return;
                binding.progressBarPublish.setVisibility(View.GONE);
                binding.btnPublish.setEnabled(true);
                binding.btnBack.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle(R.string.publish_success_title)
                            .setMessage(R.string.publish_success_message)
                            .setPositiveButton("Done", (dialog, which) -> {
                                Intent intent = new Intent(requireContext(), MainActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(intent);
                                requireActivity().finish();
                            })
                            .setCancelable(false)
                            .show();
                } else if (response.code() == 409) {
                    String conflictingName = "another listing";
                    try {
                        if (response.errorBody() != null) {
                            String errJson = response.errorBody().string();
                            org.json.JSONObject obj = new org.json.JSONObject(errJson);
                            if (obj.has("conflictingPropertyName")) {
                                conflictingName = "\"" + obj.getString("conflictingPropertyName") + "\"";
                            }
                        }
                    } catch (Exception ignored) {}

                    new AlertDialog.Builder(requireContext())
                            .setTitle(R.string.image_duplicate_title)
                            .setMessage("One or more images already exist on another listing (" + conflictingName + "). Each property must have unique, original photos.")
                            .setPositiveButton("Edit Photos", (dialog, which) -> {
                                if (getActivity() instanceof ListPropertyActivity) {
                                    ((ListPropertyActivity) getActivity()).goToStep(3);
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                } else if (response.code() == 403) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Seller Permissions Required")
                            .setMessage("Only verified seller accounts can publish new properties. Please ensure your email is verified.")
                            .setPositiveButton("OK", null)
                            .show();
                } else {
                    String errorMsg = getString(R.string.publish_failed);
                    try {
                        if (response.errorBody() != null) {
                            errorMsg += " (" + response.code() + ")";
                        }
                    } catch (Exception ignored) {}
                    Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Property> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                binding.progressBarPublish.setVisibility(View.GONE);
                binding.btnPublish.setEnabled(true);
                binding.btnBack.setEnabled(true);
                Toast.makeText(requireContext(), "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return "";
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
