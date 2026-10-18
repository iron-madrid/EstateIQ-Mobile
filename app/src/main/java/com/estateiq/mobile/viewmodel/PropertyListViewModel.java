package com.estateiq.mobile.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.estateiq.mobile.db.PropertyCacheHelper;
import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.ApiClient;
import com.estateiq.mobile.network.ApiService;
import java.util.Collections;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PropertyListViewModel extends AndroidViewModel {

    private final ApiService apiService;
    private final PropertyCacheHelper cacheHelper;
    private final MutableLiveData<List<Property>> propertiesLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>();
    private final MutableLiveData<String> errorLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isOfflineCached = new MutableLiveData<>(false);

    public PropertyListViewModel(@NonNull Application application) {
        this(application, ApiClient.getApiService());
    }

    public PropertyListViewModel(@NonNull Application application, @NonNull ApiService apiService) {
        super(application);
        this.apiService = apiService;
        this.cacheHelper = PropertyCacheHelper.getInstance(application);

        // Load cached properties immediately so UI is populated instantly
        loadFromCache();

        // Then trigger network refresh
        fetchProperties(1, 20);
    }

    public LiveData<List<Property>> getProperties() {
        return propertiesLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    public LiveData<Boolean> getIsOfflineCached() {
        return isOfflineCached;
    }

    private void loadFromCache() {
        new Thread(() -> {
            List<Property> cached = cacheHelper.getCachedFeed();
            if (cached != null && !cached.isEmpty()) {
                propertiesLiveData.postValue(cached);
                isOfflineCached.postValue(true);
            }
        }).start();
    }

    public void fetchProperties() {
        fetchProperties(1, 20);
    }

    public void fetchProperties(int page, int limit) {
        isLoadingLiveData.setValue(true);
        errorLiveData.setValue(null);

        apiService.getProperties(page, limit).enqueue(new Callback<Property.Response>() {
            @Override
            public void onResponse(
                    @NonNull Call<Property.Response> call,
                    @NonNull Response<Property.Response> response) {
                isLoadingLiveData.setValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    List<Property> propertyList = response.body().getData();
                    if (propertyList == null) {
                        propertyList = Collections.emptyList();
                    }
                    propertiesLiveData.setValue(propertyList);
                    isOfflineCached.setValue(false);
                    errorLiveData.setValue(null);

                    // Persist to local cache in background thread
                    final List<Property> toCache = propertyList;
                    new Thread(() -> cacheHelper.saveFeedCache(toCache)).start();
                } else {
                    handleFetchError("Server error: " + response.code() + " " + response.message());
                }
            }

            @Override
            public void onFailure(
                    @NonNull Call<Property.Response> call,
                    @NonNull Throwable t) {
                isLoadingLiveData.setValue(false);
                String msg = t.getLocalizedMessage() != null ? t.getLocalizedMessage() : "";
                String userFriendlyError;
                if (msg.contains("Failed to connect") || msg.contains("Connection refused") || msg.contains("ConnectException")) {
                    userFriendlyError = "Unable to connect to server. Please ensure the backend is running or check your network.";
                } else if (msg.contains("timeout") || msg.contains("Timeout")) {
                    userFriendlyError = "Connection timed out. Please try again.";
                } else if (!msg.isEmpty()) {
                    userFriendlyError = msg;
                } else {
                    userFriendlyError = "Network connection failed. Please ensure the backend is running.";
                }
                handleFetchError(userFriendlyError);
            }
        });
    }

    private void handleFetchError(String errorMsg) {
        List<Property> current = propertiesLiveData.getValue();
        if (current != null && !current.isEmpty()) {
            // Keep displaying cached properties, flag as offline
            isOfflineCached.setValue(true);
            errorLiveData.setValue(errorMsg);
        } else {
            // Check cache one more time in case background thread completed
            List<Property> cached = cacheHelper.getCachedFeed();
            if (cached != null && !cached.isEmpty()) {
                propertiesLiveData.setValue(cached);
                isOfflineCached.setValue(true);
                errorLiveData.setValue(errorMsg);
            } else {
                errorLiveData.setValue(errorMsg);
            }
        }
    }
}
