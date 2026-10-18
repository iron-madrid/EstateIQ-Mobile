package com.estateiq.mobile.listproperty;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.estateiq.mobile.ListPropertyActivity;
import com.estateiq.mobile.databinding.FragmentListDetailsBinding;
import com.estateiq.mobile.model.Property;

public class ListDetailsFragment extends Fragment {

    private FragmentListDetailsBinding binding;
    private ListPropertyViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentListDetailsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(ListPropertyViewModel.class);

        populateFromViewModel();
        setupListeners();
    }

    private void populateFromViewModel() {
        Property p = viewModel.getProperty().getValue();
        if (p == null) return;

        if (p.getLocation() != null) binding.etLocation.setText(p.getLocation());
        if (p.getCity() != null) binding.etCity.setText(p.getCity());
        if (p.getState() != null) binding.etState.setText(p.getState());
        if (p.getBhk() > 0) binding.etBhk.setText(String.valueOf(p.getBhk()));
        if (p.getBaths() > 0) binding.etBaths.setText(String.valueOf(p.getBaths()));
        if (p.getSqft() > 0) binding.etSqft.setText(String.valueOf(p.getSqft()));
        if (p.getParking() >= 0) binding.etParking.setText(String.valueOf(p.getParking()));
        if (p.getDescription() != null) binding.etDescription.setText(p.getDescription());

        if ("pg".equalsIgnoreCase(p.getType()) || "coliving".equalsIgnoreCase(p.getType())) {
            binding.tilBhk.setHint("Sharing Beds (1=Single, 2=Double)");
            binding.tilBaths.setHint("Attached Washrooms");
            binding.tilSqft.setHint("Room Area (Sq.Ft)");
            binding.tilDescription.setHint("PG Rules, Inclusions (Meals, WiFi, AC) & Amenities");
        }
    }

    private void setupListeners() {
        binding.etLocation.addTextChangedListener(createClearWatcher(binding.tilLocation));
        binding.etCity.addTextChangedListener(createClearWatcher(binding.tilCity));
        binding.etState.addTextChangedListener(createClearWatcher(binding.tilState));
        binding.etBhk.addTextChangedListener(createClearWatcher(binding.tilBhk));
        binding.etBaths.addTextChangedListener(createClearWatcher(binding.tilBaths));
        binding.etSqft.addTextChangedListener(createClearWatcher(binding.tilSqft));
        binding.etParking.addTextChangedListener(createClearWatcher(binding.tilParking));
        binding.etDescription.addTextChangedListener(createClearWatcher(binding.tilDescription));

        binding.btnBack.setOnClickListener(v -> {
            saveCurrentInputsToViewModel();
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).goToStep(1);
            }
        });

        binding.btnNext.setOnClickListener(v -> {
            if (validateAndSave()) {
                if (getActivity() instanceof ListPropertyActivity) {
                    ((ListPropertyActivity) getActivity()).goToStep(3);
                }
            }
        });
    }

    private TextWatcher createClearWatcher(com.google.android.material.textfield.TextInputLayout layout) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }
            @Override public void afterTextChanged(Editable s) {}
        };
    }

    private void saveCurrentInputsToViewModel() {
        if (binding.etLocation.getText() != null) viewModel.setLocation(binding.etLocation.getText().toString().trim());
        if (binding.etCity.getText() != null) viewModel.setCity(binding.etCity.getText().toString().trim());
        if (binding.etState.getText() != null) viewModel.setState(binding.etState.getText().toString().trim());
        
        try {
            if (binding.etBhk.getText() != null && binding.etBhk.getText().length() > 0) {
                viewModel.setBhk(Integer.parseInt(binding.etBhk.getText().toString().trim()));
            }
        } catch (NumberFormatException ignored) {}

        try {
            if (binding.etBaths.getText() != null && binding.etBaths.getText().length() > 0) {
                viewModel.setBaths(Integer.parseInt(binding.etBaths.getText().toString().trim()));
            }
        } catch (NumberFormatException ignored) {}

        try {
            if (binding.etSqft.getText() != null && binding.etSqft.getText().length() > 0) {
                viewModel.setSqft(Integer.parseInt(binding.etSqft.getText().toString().trim()));
            }
        } catch (NumberFormatException ignored) {}

        try {
            if (binding.etParking.getText() != null && binding.etParking.getText().length() > 0) {
                viewModel.setParking(Integer.parseInt(binding.etParking.getText().toString().trim()));
            }
        } catch (NumberFormatException ignored) {}

        if (binding.etDescription.getText() != null) {
            viewModel.setDescription(binding.etDescription.getText().toString().trim());
        }
    }

    private boolean validateAndSave() {
        boolean valid = true;

        String location = binding.etLocation.getText() != null ? binding.etLocation.getText().toString().trim() : "";
        if (location.isEmpty()) {
            binding.tilLocation.setError("Address or locality is required");
            valid = false;
        } else {
            viewModel.setLocation(location);
        }

        String city = binding.etCity.getText() != null ? binding.etCity.getText().toString().trim() : "";
        if (city.isEmpty()) {
            binding.tilCity.setError("City is required");
            valid = false;
        } else {
            viewModel.setCity(city);
        }

        String state = binding.etState.getText() != null ? binding.etState.getText().toString().trim() : "";
        if (state.isEmpty()) {
            binding.tilState.setError("State is required");
            valid = false;
        } else {
            viewModel.setState(state);
        }

        String bhkStr = binding.etBhk.getText() != null ? binding.etBhk.getText().toString().trim() : "";
        int bhk = 1;
        if (!bhkStr.isEmpty()) {
            try {
                bhk = Integer.parseInt(bhkStr);
            } catch (NumberFormatException e) {
                binding.tilBhk.setError("Invalid number");
                valid = false;
            }
        }
        viewModel.setBhk(Math.max(0, bhk));

        String bathsStr = binding.etBaths.getText() != null ? binding.etBaths.getText().toString().trim() : "";
        int baths = 1;
        if (!bathsStr.isEmpty()) {
            try {
                baths = Integer.parseInt(bathsStr);
            } catch (NumberFormatException e) {
                binding.tilBaths.setError("Invalid number");
                valid = false;
            }
        }
        viewModel.setBaths(Math.max(0, baths));

        String sqftStr = binding.etSqft.getText() != null ? binding.etSqft.getText().toString().trim() : "";
        if (sqftStr.isEmpty()) {
            binding.tilSqft.setError("Area is required");
            valid = false;
        } else {
            try {
                int sqft = Integer.parseInt(sqftStr);
                if (sqft <= 0) {
                    binding.tilSqft.setError("Area must be positive");
                    valid = false;
                } else {
                    viewModel.setSqft(sqft);
                }
            } catch (NumberFormatException e) {
                binding.tilSqft.setError("Invalid number");
                valid = false;
            }
        }

        String parkingStr = binding.etParking.getText() != null ? binding.etParking.getText().toString().trim() : "";
        int parking = 0;
        if (!parkingStr.isEmpty()) {
            try {
                parking = Integer.parseInt(parkingStr);
            } catch (NumberFormatException ignored) {}
        }
        viewModel.setParking(Math.max(0, parking));

        String desc = binding.etDescription.getText() != null ? binding.etDescription.getText().toString().trim() : "";
        if (desc.length() < 20) {
            binding.tilDescription.setError("Description must be at least 20 characters");
            valid = false;
        } else {
            viewModel.setDescription(desc);
        }

        return valid;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
