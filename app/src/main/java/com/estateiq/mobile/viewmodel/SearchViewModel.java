package com.estateiq.mobile.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.ApiService;
import java.util.Collections;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchViewModel extends ViewModel {

    private final ApiService apiService;
    private final MutableLiveData<List<Property>> properties = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private Call<Property.Response> currentCall;

    public SearchViewModel() {
        this(ApiClient.getApiService());
    }

    public SearchViewModel(@NonNull ApiService apiService) {
        this.apiService = apiService;
    }

    public LiveData<List<Property>> getProperties() {
        return properties;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void search(
            String query,
            String city,
            String type,
            String bhk,
            Double minPrice,
            Double maxPrice,
            int page) {

        if (currentCall != null) {
            currentCall.cancel();
        }

        isLoading.setValue(true);
        error.setValue(null);

        String searchQuery = (query != null && !query.trim().isEmpty()) ? query.trim() : null;
        String cityFilter = (city != null && !city.equalsIgnoreCase("All") && !city.equalsIgnoreCase("City: All") && !city.trim().isEmpty())
                ? city.replace("City: ", "").trim()
                : null;
        String typeFilter = (type != null && !type.equalsIgnoreCase("Any Type") && !type.trim().isEmpty())
                ? type.toLowerCase().trim()
                : null;
        String bhkFilter = (bhk != null && !bhk.equalsIgnoreCase("Any BHK") && !bhk.trim().isEmpty())
                ? bhk.trim()
                : null;

        currentCall = apiService.searchProperties(searchQuery, cityFilter, typeFilter, bhkFilter, minPrice, maxPrice, page, 20);
        currentCall.enqueue(new Callback<Property.Response>() {
            @Override
            public void onResponse(@NonNull Call<Property.Response> call, @NonNull Response<Property.Response> response) {
                if (call.isCanceled()) {
                    return;
                }
                isLoading.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    List<Property> data = response.body().getData();
                    properties.setValue(data != null ? data : Collections.emptyList());
                    error.setValue(null);
                } else {
                    error.setValue("Server error: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<Property.Response> call, @NonNull Throwable t) {
                if (call.isCanceled()) {
                    return;
                }
                isLoading.setValue(false);
                String msg = t.getLocalizedMessage() != null ? t.getLocalizedMessage() : "";
                String userFriendlyError;
                if (msg.contains("Failed to connect") || msg.contains("Connection refused") || msg.contains("ConnectException")) {
                    userFriendlyError = "Unable to connect to server. Please check your network or server URL.";
                } else if (msg.contains("timeout") || msg.contains("Timeout")) {
                    userFriendlyError = "Search timed out. Please try again.";
                } else if (!msg.isEmpty()) {
                    userFriendlyError = msg;
                } else {
                    userFriendlyError = "Search request failed. Please check your connection.";
                }
                error.setValue(userFriendlyError);
            }
        });
    }
}
