package com.estateiq.mobile.listproperty;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.bumptech.glide.Glide;
import com.estateiq.mobile.ListPropertyActivity;
import com.estateiq.mobile.R;
import com.estateiq.mobile.databinding.FragmentListImagesBinding;
import android.content.Intent;
import android.os.Environment;
import androidx.core.content.FileProvider;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ListImagesFragment extends Fragment {

    private FragmentListImagesBinding binding;
    private ListPropertyViewModel viewModel;
    private ImagePreviewAdapter adapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private Uri pendingCameraUri;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (Boolean.TRUE.equals(success) && pendingCameraUri != null) {
                        handleCapturedPhoto(pendingCameraUri, "camera");
                        pendingCameraUri = null;
                    } else {
                        Toast.makeText(getContext(),
                                "Capture cancelled", Toast.LENGTH_SHORT).show();
                    }
                });

        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (Boolean.TRUE.equals(granted)) {
                        launchCamera();
                    } else {
                        Toast.makeText(getContext(),
                                "Camera permission required", Toast.LENGTH_SHORT).show();
                    }
                });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetMultipleContents(),
                uris -> {
                    if (uris != null && !uris.isEmpty()) {
                        for (Uri uri : uris) {
                            handleCapturedPhoto(uri, "gallery");
                        }
                    }
                });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentListImagesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ListPropertyViewModel.class);

        setupRecyclerView();
        setupObservers();
        setupListeners();
    }

    private void setupRecyclerView() {
        adapter = new ImagePreviewAdapter(true, url -> {
            viewModel.removeImage(url);
            Toast.makeText(requireContext(), "Photo removed", Toast.LENGTH_SHORT).show();
        });

        binding.rvImagesPreview.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvImagesPreview.setAdapter(adapter);
    }

    private void setupObservers() {
        viewModel.getImages().observe(getViewLifecycleOwner(), images -> {
            updateImagesUi(images);
        });
    }

    private void updateImagesUi(List<String> images) {
        int count = images != null ? images.size() : 0;
        if (count == 0) {
            binding.rvImagesPreview.setVisibility(View.GONE);
            binding.tvEmptyPhotos.setVisibility(View.VISIBLE);
            binding.tvImageCount.setText("0 photos (3 required)");
            adapter.setImages(null);
        } else {
            binding.rvImagesPreview.setVisibility(View.VISIBLE);
            binding.tvEmptyPhotos.setVisibility(View.GONE);
            if (count < 3) {
                binding.tvImageCount.setText(count + " photo" + (count > 1 ? "s" : "") + " (" + (3 - count) + " more required)");
            } else {
                binding.tvImageCount.setText(count + " photos added (Ready)");
            }
            adapter.setImages(images);
        }

        binding.btnNext.setEnabled(count >= 3);
        binding.btnNext.setAlpha(count >= 3 ? 1.0f : 0.6f);
    }

    private void setupListeners() {
        binding.btnAddUrl.setOnClickListener(v -> {
            String url = binding.etImageUrl.getText() != null ? binding.etImageUrl.getText().toString().trim() : "";
            if (url.isEmpty()) {
                binding.tilImageUrl.setError("Please enter an image URL");
                return;
            }
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                binding.tilImageUrl.setError("URL must start with http:// or https://");
                return;
            }

            validateAndAddImageAsync(url, "url");
        });

        binding.btnCapturePhoto.setOnClickListener(v -> {
            if (!CameraCaptureHelper.isCameraAvailable(requireContext())) {
                Toast.makeText(getContext(),
                        "No camera app available", Toast.LENGTH_SHORT).show();
                return;
            }

            if (ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            } else {
                launchCamera();
            }
        });

        binding.btnPickGallery.setOnClickListener(v -> {
            galleryLauncher.launch("image/*");
        });

        binding.btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).goToStep(2);
            }
        });

        binding.btnNext.setOnClickListener(v -> {
            List<String> current = viewModel.getImages().getValue();
            if (current == null || current.size() < 3) {
                Toast.makeText(requireContext(), R.string.need_three_images, Toast.LENGTH_SHORT).show();
            } else {
                if (getActivity() instanceof ListPropertyActivity) {
                    ((ListPropertyActivity) getActivity()).goToStep(4);
                }
            }
        });
    }

    private void launchCamera() {
        try {
            File photoFile = CameraCaptureHelper.createImageFile(requireContext());
            pendingCameraUri = CameraCaptureHelper.getUriForFile(
                    requireContext(), photoFile);
            cameraLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(getContext(),
                    "Failed to create image: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void handleCapturedPhoto(Uri uri, String source) {
        try {
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(
                    requireContext().getContentResolver(), uri);
            if (bitmap == null) {
                Toast.makeText(getContext(), "Could not decode image", Toast.LENGTH_SHORT).show();
                return;
            }

            List<String> current = viewModel.getImages().getValue();
            if (current != null && current.contains(uri.toString())) {
                Toast.makeText(requireContext(), R.string.image_already_added, Toast.LENGTH_SHORT).show();
                return;
            }

            String hash = computeImageHash(bitmap);

            viewModel.addImage(uri.toString());
            if (hash != null) {
                viewModel.addImageHash(hash);
            }
            viewModel.addPhotoSource(source != null ? source : "camera");

            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }

            String msg = "gallery".equals(source) ? "Photo added from gallery" : "Photo captured";
            Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(getContext(),
                    "Failed to load photo: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isValidImageFormat(String url) {
        if (url == null || url.trim().isEmpty()) return false;
        String cleanUrl = url.split("\\?")[0].toLowerCase(Locale.ROOT);
        if (cleanUrl.endsWith(".jpg") || cleanUrl.endsWith(".jpeg")
                || cleanUrl.endsWith(".png") || cleanUrl.endsWith(".webp")) {
            return true;
        }
        // Check query parameters or known image providers
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.contains("format=jpg") || lower.contains("format=jpeg")
                || lower.contains("format=png") || lower.contains("format=webp")
                || lower.contains("images.unsplash.com");
    }

    private void validateAndAddImageAsync(String url, String photoSource) {
        if (!isValidImageFormat(url)) {
            Toast.makeText(requireContext(), R.string.image_wrong_format, Toast.LENGTH_SHORT).show();
            binding.tilImageUrl.setError(getString(R.string.image_wrong_format));
            return;
        }

        List<String> current = viewModel.getImages().getValue();
        if (current != null && current.contains(url)) {
            Toast.makeText(requireContext(), R.string.image_already_added, Toast.LENGTH_SHORT).show();
            return;
        }

        binding.tilImageUrl.setError(null);
        binding.btnAddUrl.setEnabled(false);
        binding.btnCapturePhoto.setEnabled(false);
        Toast.makeText(requireContext(), "Validating image resolution...", Toast.LENGTH_SHORT).show();

        Context appContext = requireContext().getApplicationContext();

        executor.execute(() -> {
            try {
                Bitmap bitmap = Glide.with(appContext)
                        .asBitmap()
                        .load(url)
                        .submit()
                        .get();

                if (bitmap == null) {
                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(requireContext(), "Unable to decode image", Toast.LENGTH_SHORT).show();
                            binding.btnAddUrl.setEnabled(true);
                            binding.btnCapturePhoto.setEnabled(true);
                        });
                    }
                    return;
                }

                int width = bitmap.getWidth();
                int height = bitmap.getHeight();

                if (width < 800 || height < 600) {
                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(requireContext(), R.string.image_too_small, Toast.LENGTH_SHORT).show();
                            binding.btnAddUrl.setEnabled(true);
                            binding.btnCapturePhoto.setEnabled(true);
                        });
                    }
                    return;
                }

                String hash = computeImageHash(bitmap);

                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        viewModel.addImage(url);
                        if (hash != null) {
                            viewModel.addImageHash(hash);
                        }
                        viewModel.addPhotoSource(photoSource);
                        binding.etImageUrl.setText("");
                        binding.btnAddUrl.setEnabled(true);
                        binding.btnCapturePhoto.setEnabled(true);
                        Toast.makeText(requireContext(), "Photo verified & added", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(requireContext(), "Validation failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        binding.btnAddUrl.setEnabled(true);
                        binding.btnCapturePhoto.setEnabled(true);
                    });
                }
            }
        });
    }

    public static String computeImageHash(Bitmap bitmap) {
        if (bitmap == null) return null;
        try {
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
            byte[] bytes = stream.toByteArray();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    public static class ImagePreviewAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<ImagePreviewAdapter.ViewHolder> {
        public interface OnRemoveClickListener {
            void onRemove(String url);
        }

        private final List<String> images = new ArrayList<>();
        private final boolean canRemove;
        private final OnRemoveClickListener removeListener;

        public ImagePreviewAdapter(boolean canRemove, OnRemoveClickListener removeListener) {
            this.canRemove = canRemove;
            this.removeListener = removeListener;
        }

        public void setImages(List<String> newImages) {
            images.clear();
            if (newImages != null) {
                images.addAll(newImages);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            com.estateiq.mobile.databinding.ItemImagePreviewBinding binding = com.estateiq.mobile.databinding.ItemImagePreviewBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String url = images.get(position);
            Glide.with(holder.itemView.getContext())
                    .load(url)
                    .placeholder(R.drawable.placeholder_property)
                    .error(R.drawable.error_property)
                    .centerCrop()
                    .into(holder.binding.ivPreview);

            if (canRemove) {
                holder.binding.btnRemoveImage.setVisibility(View.VISIBLE);
                holder.binding.btnRemoveImage.setOnClickListener(v -> {
                    if (removeListener != null) {
                        removeListener.onRemove(url);
                    }
                });
            } else {
                holder.binding.btnRemoveImage.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return images.size();
        }

        public static class ViewHolder extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            final com.estateiq.mobile.databinding.ItemImagePreviewBinding binding;

            public ViewHolder(com.estateiq.mobile.databinding.ItemImagePreviewBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    public static class CameraCaptureHelper {
        public static File createImageFile(Context context) throws IOException {
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new java.util.Date());
            String fileName = "IMG_" + timestamp + "_";
            File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            return File.createTempFile(fileName, ".jpg", storageDir);
        }

        public static Uri getUriForFile(Context context, File file) {
            String authority = context.getPackageName() + ".fileprovider";
            return FileProvider.getUriForFile(context, authority, file);
        }

        public static Intent buildCameraIntent(Uri outputUri) {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, outputUri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            return intent;
        }

        public static boolean isCameraAvailable(Context context) {
            if (context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                return true;
            }
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            return intent.resolveActivity(context.getPackageManager()) != null;
        }
    }
}
