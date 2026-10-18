package com.estateiq.mobile.network;

import com.estateiq.mobile.model.Property;
import com.estateiq.mobile.network.model.User;
import com.estateiq.mobile.network.model.Visit;
import com.estateiq.mobile.chat.ChatMessage;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // Properties
    @GET("properties")
    Call<Property.Response> getProperties(
            @Query("page") int page,
            @Query("limit") int limit
    );

    @GET("properties")
    Call<Property.Response> searchProperties(
            @Query("search") String search,
            @Query("city") String city,
            @Query("type") String type,
            @Query("bhk") String bhk,
            @Query("minPrice") Double minPrice,
            @Query("maxPrice") Double maxPrice,
            @Query("page") int page,
            @Query("limit") int limit
    );

    @GET("properties/{id}")
    Call<Property> getProperty(
            @Path("id") String id
    );

    @GET("properties/{id}")
    Call<Property> getPropertyById(
            @Path("id") String id
    );

    @POST("properties")
    Call<Property> createProperty(
            @Header("Authorization") String bearer,
            @Body Property body
    );

    @DELETE("properties/{id}")
    Call<Map<String, Object>> deleteProperty(
            @Header("Authorization") String bearer,
            @Path("id") String id
    );

    // Visits
    @POST("visits")
    Call<Visit.Response> bookVisit(
            @Header("Authorization") String bearer,
            @Body Visit.Request body
    );

    @POST("visits")
    Call<Visit.Response> bookVisit(
            @Body Visit.Request request
    );

    // Authentication
    @POST("auth/register")
    Call<User.AuthResponse> register(
            @Body User.RegisterRequest request
    );

    @POST("auth/login")
    Call<User.AuthResponse> login(
            @Body User.LoginRequest request
    );

    @POST("auth/forgot-password")
    Call<Map<String, Object>> forgotPassword(
            @Body Map<String, String> body
    );

    @POST("auth/refresh")
    Call<User.AuthResponse> refresh();

    @GET("auth/me")
    Call<User> getMe();

    @POST("auth/logout")
    Call<Void> logout();

    @POST("auth/resend-verification")
    Call<Map<String, Object>> resendVerification(
            @Header("Authorization") String bearer
    );

    @POST("auth/resend-verification")
    Call<Map<String, Object>> resendVerification();

    @POST("auth/become-agent")
    Call<Map<String, Object>> becomeAgent(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> body
    );

    // Favorites
    @GET("auth/favorites")
    Call<List<Property>> getFavorites(
            @Header("Authorization") String bearer
    );

    @POST("auth/favorites/{id}")
    Call<Map<String, Object>> toggleFavorite(
            @Header("Authorization") String bearer,
            @Path("id") String propertyId
    );

    @GET("auth/my-activity")
    Call<User.ActivityResponse> getMyActivity(
            @Header("Authorization") String bearer
    );

    @PATCH("auth/me")
    Call<User> updateMe(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> updates
    );

    // AI Chat
    @POST("ai/chat")
    Call<com.estateiq.mobile.chat.ChatMessage.Response> chat(
            @Header("Authorization") String bearer,
            @Body com.estateiq.mobile.chat.ChatMessage.Request request
    );

    // Admin Control Center
    @GET("admin/overview")
    Call<Map<String, Object>> getAdminOverview(
            @Header("Authorization") String bearer
    );

    @GET("admin/users")
    Call<Map<String, Object>> getAdminUsers(
            @Header("Authorization") String bearer,
            @Query("page") int page,
            @Query("limit") int limit
    );

    @POST("admin/users/{id}/role")
    Call<Map<String, Object>> updateAdminUserRole(
            @Header("Authorization") String bearer,
            @Path("id") String userId,
            @Body Map<String, String> body
    );

    @POST("admin/properties/{id}/verify")
    Call<Map<String, Object>> verifyAdminProperty(
            @Header("Authorization") String bearer,
            @Path("id") String propertyId,
            @Body Map<String, Boolean> body
    );

    @GET("admin/verifications")
    Call<Map<String, Object>> getAdminVerifications(
            @Header("Authorization") String bearer,
            @Query("status") String status
    );

    @POST("admin/verifications/{id}/review")
    Call<Map<String, Object>> reviewAdminVerification(
            @Header("Authorization") String bearer,
            @Path("id") String verificationId,
            @Body Map<String, String> body
    );
}
