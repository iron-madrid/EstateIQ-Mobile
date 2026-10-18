package com.estateiq.mobile.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.ApiService;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PropertyDetailViewModel extends ViewModel {

    private final ApiService apiService;
    private final MutableLiveData<Property> propertyLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();

    public PropertyDetailViewModel() {
        this(ApiClient.getApiService());
    }

    public PropertyDetailViewModel(ApiService apiService) {
        this.apiService = apiService;
    }

    public LiveData<Property> getProperty() {
        return propertyLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public void fetchProperty(String id) {
        if (id == null || id.trim().isEmpty()) {
            errorLiveData.setValue("Invalid property ID provided.");
            return;
        }

        isLoadingLiveData.setValue(true);
        errorLiveData.setValue(null);

        apiService.getProperty(id).enqueue(new Callback<Property>() {
            @Override
            public void onResponse(
                    @NonNull Call<Property> call,
                    @NonNull Response<Property> response) {
                isLoadingLiveData.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    propertyLiveData.setValue(response.body());
                    errorLiveData.setValue(null);
                } else {
                    errorLiveData.setValue("Failed to load property: HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<Property> call,
                    @NonNull Throwable t) {
                isLoadingLiveData.setValue(false);
                String errorMessage = t.getLocalizedMessage() != null
                        ? t.getLocalizedMessage()
                        : "Failed to connect to server.";
                errorLiveData.setValue(errorMessage);
            }
        });
    }
}
