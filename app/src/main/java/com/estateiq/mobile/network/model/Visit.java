package com.estateiq.mobile.network.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class Visit implements Serializable {

    @SerializedName("id")
    private String id;

    @SerializedName("propertyId")
    private String propertyId;

    @SerializedName("property")
    private Property property;

    @SerializedName("tourType")
    private String tourType;

    @SerializedName("date")
    private String date;

    @SerializedName("timeSlot")
    private String timeSlot;

    @SerializedName("visitorName")
    private String visitorName;

    @SerializedName("phone")
    private String phone;

    @SerializedName("email")
    private String email;

    @SerializedName("status")
    private String status;

    @SerializedName("createdAt")
    private String createdAt;

    public Visit() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(String propertyId) {
        this.propertyId = propertyId;
    }

    public Property getProperty() {
        return property;
    }

    public void setProperty(Property property) {
        this.property = property;
    }

    public String getTourType() {
        return tourType;
    }

    public void setTourType(String tourType) {
        this.tourType = tourType;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot;
    }

    public String getVisitorName() {
        return visitorName;
    }

    public void setVisitorName(String visitorName) {
        this.visitorName = visitorName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public static class Property implements Serializable {
        @SerializedName("id")
        private String id;

        @SerializedName("name")
        private String name;

        @SerializedName("location")
        private String location;

        @SerializedName("city")
        private String city;

        @SerializedName("image")
        private String image;

        @SerializedName("priceLabel")
        private String priceLabel;

        public Property() {
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getLocation() {
            return location;
        }

        public void setLocation(String location) {
            this.location = location;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getImage() {
            return image;
        }

        public void setImage(String image) {
            this.image = image;
        }

        public String getPriceLabel() {
            return priceLabel;
        }

        public void setPriceLabel(String priceLabel) {
            this.priceLabel = priceLabel;
        }
    }

    public static class Request implements Serializable {
        @SerializedName("propertyId")
        private String propertyId;
        @SerializedName("tourType")
        private String tourType;
        @SerializedName("date")
        private String date;
        @SerializedName("timeSlot")
        private String timeSlot;
        @SerializedName("visitorName")
        private String visitorName;
        @SerializedName("phone")
        private String phone;
        @SerializedName("email")
        private String email;

        public Request() {}
        public Request(String propertyId, String tourType, String date, String timeSlot, String visitorName, String phone, String email) {
            this.propertyId = propertyId;
            this.tourType = tourType;
            this.date = date;
            this.timeSlot = timeSlot;
            this.visitorName = visitorName;
            this.phone = phone;
            this.email = email;
        }

        public String getPropertyId() { return propertyId; }
        public void setPropertyId(String propertyId) { this.propertyId = propertyId; }
        public String getTourType() { return tourType; }
        public void setTourType(String tourType) { this.tourType = tourType; }
        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
        public String getTimeSlot() { return timeSlot; }
        public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
        public String getVisitorName() { return visitorName; }
        public void setVisitorName(String visitorName) { this.visitorName = visitorName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }

    public static class Response implements Serializable {
        @SerializedName("message")
        private String message;
        @SerializedName("visit")
        private java.util.Map<String, Object> visit;

        public Response() {}
        public Response(String message, java.util.Map<String, Object> visit) {
            this.message = message;
            this.visit = visit;
        }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public java.util.Map<String, Object> getVisit() { return visit; }
        public void setVisit(java.util.Map<String, Object> visit) { this.visit = visit; }
    }
}
