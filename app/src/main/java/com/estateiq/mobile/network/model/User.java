package com.estateiq.mobile.network.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.Objects;

public class User implements Serializable {

    @SerializedName("id")
    private String id;

    @SerializedName("email")
    private String email;

    @SerializedName("name")
    private String name;

    @SerializedName("role")
    private String role;

    @SerializedName("verifiedLevel")
    private String verifiedLevel;

    @SerializedName("phone")
    private String phone;

    @SerializedName("emailVerified")
    private boolean emailVerified;

    @SerializedName("browseMode")
    private boolean browseMode;

    public User() {
    }

    public User(String id, String email, String name, String role, String verifiedLevel) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.role = role;
        this.verifiedLevel = verifiedLevel;
    }

    public User(String id, String email, String name, String role, String verifiedLevel, String phone) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.role = role;
        this.verifiedLevel = verifiedLevel;
        this.phone = phone;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getVerifiedLevel() {
        return verifiedLevel;
    }

    public void setVerifiedLevel(String verifiedLevel) {
        this.verifiedLevel = verifiedLevel;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public boolean isBrowseMode() {
        return browseMode;
    }

    public void setBrowseMode(boolean browseMode) {
        this.browseMode = browseMode;
    }

    public String getFirstName() {
        if (name == null || name.trim().isEmpty()) {
            return "there";
        }
        String trimmed = name.trim();
        int spaceIdx = trimmed.indexOf(' ');
        if (spaceIdx > 0) {
            return trimmed.substring(0, spaceIdx);
        }
        return trimmed;
    }

    public String getInitial() {
        if (name != null && !name.trim().isEmpty()) {
            return String.valueOf(name.trim().charAt(0)).toUpperCase();
        }
        if (email != null && !email.trim().isEmpty()) {
            return String.valueOf(email.trim().charAt(0)).toUpperCase();
        }
        return "E";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id) &&
                Objects.equals(email, user.email) &&
                Objects.equals(name, user.name) &&
                Objects.equals(role, user.role) &&
                Objects.equals(verifiedLevel, user.verifiedLevel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email, name, role, verifiedLevel);
    }

    public static class LoginRequest {
        @SerializedName("email")
        private String email;
        @SerializedName("password")
        private String password;

        public LoginRequest() {}
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class RegisterRequest {
        @SerializedName("name")
        private String name;
        @SerializedName("email")
        private String email;
        @SerializedName("password")
        private String password;
        @SerializedName("role")
        private String role;

        public RegisterRequest() {}
        public RegisterRequest(String name, String email, String password) {
            this.name = name;
            this.email = email;
            this.password = password;
            this.role = "USER";
        }
        public RegisterRequest(String name, String email, String password, String role) {
            this.name = name;
            this.email = email;
            this.password = password;
            this.role = role;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }

    public static class AuthResponse implements Serializable {
        @SerializedName("accessToken")
        private String accessToken;
        @SerializedName("refreshToken")
        private String refreshToken;
        @SerializedName("user")
        private User user;

        public AuthResponse() {}
        public AuthResponse(String accessToken, String refreshToken, User user) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.user = user;
        }

        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
        public String getRefreshToken() { return refreshToken; }
        public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
        public User getUser() { return user; }
        public void setUser(User user) { this.user = user; }
    }

    public static class ActivityResponse implements Serializable {
        @SerializedName("savedCount")
        private int savedCount;

        @SerializedName("visits")
        private java.util.List<Visit> visits;

        @SerializedName("listings")
        private java.util.List<com.estateiq.mobile.model.Property> listings;

        @SerializedName("hasAgentRole")
        private boolean hasAgentRole;

        @SerializedName("browseMode")
        private boolean browseMode;

        public ActivityResponse() {}

        public int getSavedCount() { return savedCount; }
        public void setSavedCount(int savedCount) { this.savedCount = savedCount; }

        public java.util.List<Visit> getVisits() { return visits; }
        public void setVisits(java.util.List<Visit> visits) { this.visits = visits; }

        public java.util.List<com.estateiq.mobile.model.Property> getListings() { return listings; }
        public void setListings(java.util.List<com.estateiq.mobile.model.Property> listings) { this.listings = listings; }

        public boolean isHasAgentRole() { return hasAgentRole; }
        public void setHasAgentRole(boolean hasAgentRole) { this.hasAgentRole = hasAgentRole; }

        public boolean isBrowseMode() { return browseMode; }
        public void setBrowseMode(boolean browseMode) { this.browseMode = browseMode; }
    }

    public static class MyActivityResponse extends ActivityResponse {}
}
