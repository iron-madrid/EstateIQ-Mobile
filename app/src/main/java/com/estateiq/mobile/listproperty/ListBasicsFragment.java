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
import com.estateiq.mobile.R;
import com.estateiq.mobile.databinding.FragmentListBasicsBinding;
import com.estateiq.mobile.model.Property;

public class ListBasicsFragment extends Fragment {

    private FragmentListBasicsBinding binding;
    private ListPropertyViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentListBasicsBinding.inflate(inflater, container, false);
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

        if (p.getName() != null && !p.getName().isEmpty()) {
            binding.etName.setText(p.getName());
        }

        com.estateiq.mobile.auth.SessionManager sm = com.estateiq.mobile.auth.SessionManager.getInstance(requireContext());
        boolean isFullSeller = "AGENT".equalsIgnoreCase(sm.getUserRole()) || "ADMIN".equalsIgnoreCase(sm.getUserRole());

        if (!isFullSeller) {
            // Standard USER role can ONLY list PG / Co-Living
            binding.rbPg.setChecked(true);
            viewModel.setType("pg");
            viewModel.setListingType("rent");
            binding.rbRent.setChecked(true);

            binding.rbApartment.setEnabled(false);
            binding.rbVilla.setEnabled(false);
            binding.rbHouse.setEnabled(false);
            binding.rbPenthouse.setEnabled(false);

            binding.rbApartment.setAlpha(0.4f);
            binding.rbVilla.setAlpha(0.4f);
            binding.rbHouse.setAlpha(0.4f);
            binding.rbPenthouse.setAlpha(0.4f);

            binding.tvPgOnlyNotice.setVisibility(View.VISIBLE);
        } else {
            binding.tvPgOnlyNotice.setVisibility(View.GONE);
            if ("villa".equalsIgnoreCase(p.getType())) {
                binding.rbVilla.setChecked(true);
            } else if ("house".equalsIgnoreCase(p.getType())) {
                binding.rbHouse.setChecked(true);
            } else if ("penthouse".equalsIgnoreCase(p.getType())) {
                binding.rbPenthouse.setChecked(true);
            } else if ("pg".equalsIgnoreCase(p.getType()) || "coliving".equalsIgnoreCase(p.getType())) {
                binding.rbPg.setChecked(true);
            } else {
                binding.rbApartment.setChecked(true);
            }

            if ("rent".equalsIgnoreCase(p.getListingType())) {
                binding.rbRent.setChecked(true);
            } else {
                binding.rbSale.setChecked(true);
            }
        }

        if (p.getPrice() > 0) {
            binding.etPrice.setText(String.valueOf(p.getPrice()));
        }
    }

    private void setupListeners() {
        binding.etName.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilName.setError(null);
            }
            @Override public void afterTextChanged(Editable s) {
                if (s != null) {
                    viewModel.setName(s.toString().trim());
                }
            }
        });

        binding.rgType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbVilla) {
                viewModel.setType("villa");
            } else if (checkedId == R.id.rbHouse) {
                viewModel.setType("house");
            } else if (checkedId == R.id.rbPenthouse) {
                viewModel.setType("penthouse");
            } else if (checkedId == R.id.rbPg) {
                viewModel.setType("pg");
                binding.rbRent.setChecked(true);
            } else {
                viewModel.setType("apartment");
            }
        });

        binding.rgListingType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbRent) {
                viewModel.setListingType("rent");
            } else {
                viewModel.setListingType("sale");
            }
        });

        binding.etPrice.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilPrice.setError(null);
            }
            @Override public void afterTextChanged(Editable s) {
                if (s != null && s.length() > 0) {
                    try {
                        long price = Long.parseLong(s.toString().trim());
                        viewModel.setPrice(price);
                    } catch (NumberFormatException ignored) {}
                } else {
                    viewModel.setPrice(0);
                }
            }
        });

        binding.btnCancel.setOnClickListener(v -> {
            if (getActivity() instanceof ListPropertyActivity) {
                ((ListPropertyActivity) getActivity()).showDiscardDialog();
            } else if (getActivity() != null) {
                getActivity().finish();
            }
        });

        binding.btnNext.setOnClickListener(v -> {
            if (validateInputs()) {
                if (getActivity() instanceof ListPropertyActivity) {
                    ((ListPropertyActivity) getActivity()).goToStep(2);
                }
            }
        });
    }

    private boolean validateInputs() {
        boolean valid = true;
        String name = binding.etName.getText() != null ? binding.etName.getText().toString().trim() : "";
        if (name.length() < 3) {
            binding.tilName.setError("Property name must be at least 3 characters");
            valid = false;
        } else {
            binding.tilName.setError(null);
            viewModel.setName(name);
        }

        String priceStr = binding.etPrice.getText() != null ? binding.etPrice.getText().toString().trim() : "";
        if (priceStr.isEmpty()) {
            binding.tilPrice.setError("Please enter a valid price");
            valid = false;
        } else {
            try {
                long price = Long.parseLong(priceStr);
                if (price <= 0) {
                    binding.tilPrice.setError("Price must be greater than zero");
                    valid = false;
                } else {
                    binding.tilPrice.setError(null);
                    viewModel.setPrice(price);
                }
            } catch (NumberFormatException e) {
                binding.tilPrice.setError("Invalid number");
                valid = false;
            }
        }

        return valid;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
