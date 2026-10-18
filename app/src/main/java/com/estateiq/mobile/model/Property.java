package com.estateiq.mobile.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Property implements Serializable {

    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("location")
    private String location;

    @SerializedName("city")
    private String city;

    @SerializedName("state")
    private String state;

    @SerializedName("price")
    private long price;

    @SerializedName("priceLabel")
    private String priceLabel;

    @SerializedName("bhk")
    private int bhk;

    @SerializedName("baths")
    private int baths;

    @SerializedName("sqft")
    private int sqft;

    @SerializedName("parking")
    private int parking;

    @SerializedName("type")
    private String type;

    @SerializedName("listingType")
    private String listingType;

    @SerializedName("lifecycleStatus")
    private String lifecycleStatus;

    @SerializedName("verificationLevel")
    private String verificationLevel;

    @SerializedName("image")
    private String image;

    @SerializedName("images")
    private List<String> images;

    @SerializedName("imageHashes")
    private List<String> imageHashes;

    @SerializedName("photoSources")
    private List<String> photoSources;

    @SerializedName("description")
    private String description;

    @SerializedName("amenities")
    private List<String> amenities;

    @SerializedName("lat")
    private Double lat;

    @SerializedName("lng")
    private Double lng;

    @SerializedName("verified")
    private boolean verified;

    @SerializedName("reraId")
    private String reraId;

    @SerializedName("reraVerified")
    private boolean reraVerified;

    @SerializedName("reraVerifiedAt")
    private String reraVerifiedAt;

    @SerializedName("ownerPhone")
    private String ownerPhone;

    @SerializedName("ownerWhatsapp")
    private String ownerWhatsapp;

    @SerializedName("aiMatch")
    private AiMatch aiMatch;

    @SerializedName("priceIntelligence")
    private PriceIntelligence priceIntelligence;

    @SerializedName("liveScore")
    private LiveScore liveScore;

    @SerializedName("builder")
    private Builder builder;

    @SerializedName("commuteToCity")
    private Integer commuteToCity;

    @SerializedName("possessionStatus")
    private String possessionStatus;

    @SerializedName("furnishing")
    private String furnishing;

    @SerializedName("allInclusivePrice")
    private AllInclusivePrice allInclusivePrice;

    @SerializedName("nearbyPlaces")
    private List<NearbyPlace> nearbyPlaces;

    public Property() {
    }

    public Property(
            String id,
            String name,
            String location,
            String city,
            String state,
            long price,
            String priceLabel,
            int bhk,
            int baths,
            int sqft,
            int parking,
            String type,
            String listingType,
            String lifecycleStatus,
            String verificationLevel,
            String image,
            String description,
            Double lat,
            Double lng,
            boolean verified) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.city = city;
        this.state = state;
        this.price = price;
        this.priceLabel = priceLabel;
        this.bhk = bhk;
        this.baths = baths;
        this.sqft = sqft;
        this.parking = parking;
        this.type = type;
        this.listingType = listingType;
        this.lifecycleStatus = lifecycleStatus;
        this.verificationLevel = verificationLevel;
        this.image = image;
        this.description = description;
        this.lat = lat;
        this.lng = lng;
        this.verified = verified;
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

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }

    public String getPriceLabel() {
        return priceLabel;
    }

    public void setPriceLabel(String priceLabel) {
        this.priceLabel = priceLabel;
    }

    public int getBhk() {
        return bhk;
    }

    public void setBhk(int bhk) {
        this.bhk = bhk;
    }

    public int getBaths() {
        return baths;
    }

    public void setBaths(int baths) {
        this.baths = baths;
    }

    public int getSqft() {
        return sqft;
    }

    public void setSqft(int sqft) {
        this.sqft = sqft;
    }

    public int getParking() {
        return parking;
    }

    public void setParking(int parking) {
        this.parking = parking;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getListingType() {
        return listingType;
    }

    public void setListingType(String listingType) {
        this.listingType = listingType;
    }

    public String getLifecycleStatus() {
        return lifecycleStatus;
    }

    public void setLifecycleStatus(String lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
    }

    public String getVerificationLevel() {
        return verificationLevel;
    }

    public void setVerificationLevel(String verificationLevel) {
        this.verificationLevel = verificationLevel;
    }

    public String getImage() {
        return com.estateiq.mobile.network.ApiClient.getProxiedImageUrl(image);
    }

    public String getRawImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public List<String> getImages() {
        if (images == null) {
            return null;
        }
        List<String> list = new java.util.ArrayList<>();
        for (String img : images) {
            list.add(com.estateiq.mobile.network.ApiClient.getProxiedImageUrl(img));
        }
        return list;
    }

    public List<String> getRawImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }

    public List<String> getImageHashes() {
        return imageHashes;
    }

    public void setImageHashes(List<String> imageHashes) {
        this.imageHashes = imageHashes;
    }

    public List<String> getPhotoSources() {
        return photoSources;
    }

    public void setPhotoSources(List<String> photoSources) {
        this.photoSources = photoSources;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Double getLat() {
        return lat;
    }

    public void setLat(Double lat) {
        this.lat = lat;
    }

    public Double getLng() {
        return lng;
    }

    public void setLng(Double lng) {
        this.lng = lng;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public String getReraId() {
        return reraId;
    }

    public void setReraId(String reraId) {
        this.reraId = reraId;
    }

    public boolean isReraVerified() {
        return reraVerified;
    }

    public void setReraVerified(boolean reraVerified) {
        this.reraVerified = reraVerified;
    }

    public String getReraVerifiedAt() {
        return reraVerifiedAt;
    }

    public void setReraVerifiedAt(String reraVerifiedAt) {
        this.reraVerifiedAt = reraVerifiedAt;
    }

    public String getOwnerPhone() {
        return ownerPhone;
    }

    public void setOwnerPhone(String ownerPhone) {
        this.ownerPhone = ownerPhone;
    }

    public String getOwnerWhatsapp() {
        return ownerWhatsapp;
    }

    public void setOwnerWhatsapp(String ownerWhatsapp) {
        this.ownerWhatsapp = ownerWhatsapp;
    }

    public AiMatch getAiMatch() {
        return aiMatch;
    }

    public void setAiMatch(AiMatch aiMatch) {
        this.aiMatch = aiMatch;
    }

    public PriceIntelligence getPriceIntelligence() {
        return priceIntelligence;
    }

    public void setPriceIntelligence(PriceIntelligence priceIntelligence) {
        this.priceIntelligence = priceIntelligence;
    }

    public LiveScore getLiveScore() {
        return liveScore;
    }

    public void setLiveScore(LiveScore liveScore) {
        this.liveScore = liveScore;
    }

    public Builder getBuilder() {
        return builder;
    }

    public void setBuilder(Builder builder) {
        this.builder = builder;
    }

    public Integer getCommuteToCity() {
        return commuteToCity;
    }

    public void setCommuteToCity(Integer commuteToCity) {
        this.commuteToCity = commuteToCity;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public void setAmenities(List<String> amenities) {
        this.amenities = amenities;
    }

    public String getPossessionStatus() {
        return possessionStatus != null ? possessionStatus : "Ready to Move";
    }

    public void setPossessionStatus(String possessionStatus) {
        this.possessionStatus = possessionStatus;
    }

    public String getFurnishing() {
        return furnishing != null ? furnishing : "Semi-Furnished";
    }

    public void setFurnishing(String furnishing) {
        this.furnishing = furnishing;
    }

    public AllInclusivePrice getAllInclusivePrice() {
        return allInclusivePrice;
    }

    public void setAllInclusivePrice(AllInclusivePrice allInclusivePrice) {
        this.allInclusivePrice = allInclusivePrice;
    }

    public List<NearbyPlace> getNearbyPlaces() {
        return nearbyPlaces;
    }

    public void setNearbyPlaces(List<NearbyPlace> nearbyPlaces) {
        this.nearbyPlaces = nearbyPlaces;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Property property = (Property) o;
        return price == property.price
                && bhk == property.bhk
                && baths == property.baths
                && sqft == property.sqft
                && parking == property.parking
                && verified == property.verified
                && Objects.equals(id, property.id)
                && Objects.equals(name, property.name)
                && Objects.equals(location, property.location)
                && Objects.equals(city, property.city)
                && Objects.equals(state, property.state)
                && Objects.equals(priceLabel, property.priceLabel)
                && Objects.equals(type, property.type)
                && Objects.equals(listingType, property.listingType)
                && Objects.equals(lifecycleStatus, property.lifecycleStatus)
                && Objects.equals(verificationLevel, property.verificationLevel)
                && Objects.equals(image, property.image)
                && Objects.equals(description, property.description)
                && Objects.equals(verified, property.verified);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                name,
                location,
                city,
                state,
                price,
                priceLabel,
                bhk,
                baths,
                sqft,
                parking,
                type,
                listingType,
                lifecycleStatus,
                verificationLevel,
                image,
                description,
                lat,
                lng,
                verified);
    }

    public static class Response implements Serializable {
        @SerializedName("data")
        private List<Property> data;

        @SerializedName("total")
        private int total;

        @SerializedName("page")
        private int page;

        @SerializedName("limit")
        private int limit;

        @SerializedName("totalPages")
        private int totalPages;

        public Response() {}

        public Response(List<Property> data, int total, int page, int limit, int totalPages) {
            this.data = data;
            this.total = total;
            this.page = page;
            this.limit = limit;
            this.totalPages = totalPages;
        }

        public List<Property> getData() { return data; }
        public void setData(List<Property> data) { this.data = data; }
        public int getTotal() { return total; }
        public void setTotal(int total) { this.total = total; }
        public int getPage() { return page; }
        public void setPage(int page) { this.page = page; }
        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }
        public int getTotalPages() { return totalPages; }
        public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
    }

    public static class Builder implements Serializable {
        @SerializedName("name")
        private String name;
        @SerializedName("experience")
        private String experience;
        @SerializedName("totalProjects")
        private int totalProjects;
        @SerializedName("onTimeDelivery")
        private String onTimeDelivery;

        public Builder() {}
        public Builder(String name, String experience, int totalProjects, String onTimeDelivery) {
            this.name = name;
            this.experience = experience;
            this.totalProjects = totalProjects;
            this.onTimeDelivery = onTimeDelivery;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getExperience() { return experience; }
        public void setExperience(String experience) { this.experience = experience; }
        public int getTotalProjects() { return totalProjects; }
        public void setTotalProjects(int totalProjects) { this.totalProjects = totalProjects; }
        public String getOnTimeDelivery() { return onTimeDelivery; }
        public void setOnTimeDelivery(String onTimeDelivery) { this.onTimeDelivery = onTimeDelivery; }
    }

    public static class AiMatch implements Serializable {
        @SerializedName("score")
        private int score;
        @SerializedName("reasons")
        private List<String> reasons;
        @SerializedName("breakdown")
        private Map<String, Boolean> breakdown;

        public AiMatch() {}
        public AiMatch(int score, List<String> reasons, Map<String, Boolean> breakdown) {
            this.score = score;
            this.reasons = reasons;
            this.breakdown = breakdown;
        }

        public int getScore() { return score; }
        public void setScore(int score) { this.score = score; }
        public List<String> getReasons() { return reasons; }
        public void setReasons(List<String> reasons) { this.reasons = reasons; }
        public Map<String, Boolean> getBreakdown() { return breakdown; }
        public void setBreakdown(Map<String, Boolean> breakdown) { this.breakdown = breakdown; }
        public boolean isBreakdownActive(String key) {
            if (breakdown == null || !breakdown.containsKey(key)) return false;
            Boolean val = breakdown.get(key);
            return Boolean.TRUE.equals(val);
        }
    }

    public static class LiveScore implements Serializable {
        @SerializedName("overall")
        private double overall;
        @SerializedName("schools")
        private double schools;
        @SerializedName("healthcare")
        private double healthcare;
        @SerializedName("connectivity")
        private double connectivity;
        @SerializedName("shopping")
        private double shopping;
        @SerializedName("safety")
        private double safety;

        public LiveScore() {}
        public LiveScore(double overall, double schools, double healthcare, double connectivity, double shopping, double safety) {
            this.overall = overall;
            this.schools = schools;
            this.healthcare = healthcare;
            this.connectivity = connectivity;
            this.shopping = shopping;
            this.safety = safety;
        }

        public double getOverall() { return overall; }
        public void setOverall(double overall) { this.overall = overall; }
        public double getSchools() { return schools; }
        public void setSchools(double schools) { this.schools = schools; }
        public double getHealthcare() { return healthcare; }
        public void setHealthcare(double healthcare) { this.healthcare = healthcare; }
        public double getConnectivity() { return connectivity; }
        public void setConnectivity(double connectivity) { this.connectivity = connectivity; }
        public double getShopping() { return shopping; }
        public void setShopping(double shopping) { this.shopping = shopping; }
        public double getSafety() { return safety; }
        public void setSafety(double safety) { this.safety = safety; }
    }

    public static class NearbyPlace implements Serializable {
        @SerializedName("category")
        private String category;
        @SerializedName("name")
        private String name;
        @SerializedName("distance")
        private String distance;
        @SerializedName("travelTime")
        private String travelTime;
        @SerializedName("rating")
        private Double rating;
        @SerializedName("lat")
        private Double lat;
        @SerializedName("lng")
        private Double lng;

        public NearbyPlace() {}
        public NearbyPlace(String category, String name, String distance, String travelTime, Double rating, Double lat, Double lng) {
            this.category = category;
            this.name = name;
            this.distance = distance;
            this.travelTime = travelTime;
            this.rating = rating;
            this.lat = lat;
            this.lng = lng;
        }

        public String getCategory() { return category != null ? category : "transit"; }
        public void setCategory(String category) { this.category = category; }
        public String getName() { return name != null ? name : "Nearby Essential"; }
        public void setName(String name) { this.name = name; }
        public String getDistance() { return distance != null ? distance : "1.0 km"; }
        public void setDistance(String distance) { this.distance = distance; }
        public String getTravelTime() { return travelTime != null ? travelTime : "5 mins"; }
        public void setTravelTime(String travelTime) { this.travelTime = travelTime; }
        public Double getRating() { return rating != null ? rating : 4.5; }
        public void setRating(Double rating) { this.rating = rating; }
        public Double getLat() { return lat; }
        public void setLat(Double lat) { this.lat = lat; }
        public Double getLng() { return lng; }
        public void setLng(Double lng) { this.lng = lng; }
    }

    public static class PriceIntelligence implements Serializable {
        @SerializedName("asking")
        private long asking;
        @SerializedName("estimatedLow")
        private long estimatedLow;
        @SerializedName("estimatedHigh")
        private long estimatedHigh;
        @SerializedName("verdict")
        private String verdict;
        @SerializedName("verdictLabel")
        private String verdictLabel;

        public PriceIntelligence() {}
        public PriceIntelligence(long asking, long estimatedLow, long estimatedHigh, String verdict, String verdictLabel) {
            this.asking = asking;
            this.estimatedLow = estimatedLow;
            this.estimatedHigh = estimatedHigh;
            this.verdict = verdict;
            this.verdictLabel = verdictLabel;
        }

        public long getAsking() { return asking; }
        public void setAsking(long asking) { this.asking = asking; }
        public long getEstimatedLow() { return estimatedLow; }
        public void setEstimatedLow(long estimatedLow) { this.estimatedLow = estimatedLow; }
        public long getEstimatedHigh() { return estimatedHigh; }
        public void setEstimatedHigh(long estimatedHigh) { this.estimatedHigh = estimatedHigh; }
        public String getVerdict() { return verdict; }
        public void setVerdict(String verdict) { this.verdict = verdict; }
        public String getVerdictLabel() { return verdictLabel; }
        public void setVerdictLabel(String verdictLabel) { this.verdictLabel = verdictLabel; }
        public String getDisplayVerdict() {
            if (verdict == null) return "Fair Value";
            if ("above-market".equalsIgnoreCase(verdict) || "above_market".equalsIgnoreCase(verdict)) {
                return "Above Market";
            } else if ("below-market".equalsIgnoreCase(verdict) || "below_market".equalsIgnoreCase(verdict)) {
                return "Below Market";
            } else {
                return "Fair Value";
            }
        }
    }

    public static class AllInclusivePrice implements Serializable {
        @SerializedName("basePrice")
        private long basePrice;
        @SerializedName("stampDuty")
        private long stampDuty;
        @SerializedName("registration")
        private long registration;
        @SerializedName("gst")
        private long gst;
        @SerializedName("maintenanceDeposit")
        private long maintenanceDeposit;
        @SerializedName("totalOnRoad")
        private long totalOnRoad;

        public AllInclusivePrice() {}
        public AllInclusivePrice(long basePrice, long stampDuty, long registration, long gst, long maintenanceDeposit, long totalOnRoad) {
            this.basePrice = basePrice;
            this.stampDuty = stampDuty;
            this.registration = registration;
            this.gst = gst;
            this.maintenanceDeposit = maintenanceDeposit;
            this.totalOnRoad = totalOnRoad;
        }

        public static AllInclusivePrice compute(long price, String possessionStatus) {
            if (price <= 0) return new AllInclusivePrice(0, 0, 0, 0, 0, 0);
            long stampDuty = Math.round(price * 0.06);
            long registration = Math.round(price * 0.01);
            boolean isReady = possessionStatus == null ||
                    possessionStatus.equalsIgnoreCase("Ready to Move") ||
                    possessionStatus.equalsIgnoreCase("ready") ||
                    possessionStatus.isEmpty();
            long gst = isReady ? 0L : Math.round(price * 0.05);
            long maintenanceDeposit = Math.max(120000L, Math.round(price * 0.0075));
            long totalOnRoad = price + stampDuty + registration + gst + maintenanceDeposit;
            return new AllInclusivePrice(price, stampDuty, registration, gst, maintenanceDeposit, totalOnRoad);
        }

        public long getBasePrice() { return basePrice; }
        public void setBasePrice(long basePrice) { this.basePrice = basePrice; }
        public long getStampDuty() { return stampDuty; }
        public void setStampDuty(long stampDuty) { this.stampDuty = stampDuty; }
        public long getRegistration() { return registration; }
        public void setRegistration(long registration) { this.registration = registration; }
        public long getGst() { return gst; }
        public void setGst(long gst) { this.gst = gst; }
        public long getMaintenanceDeposit() { return maintenanceDeposit; }
        public void setMaintenanceDeposit(long maintenanceDeposit) { this.maintenanceDeposit = maintenanceDeposit; }
        public long getTotalOnRoad() { return totalOnRoad; }
        public long getTotalOnRoadPrice() { return totalOnRoad; }
        public long getRegistrationCharges() { return registration; }
        public void setTotalOnRoad(long totalOnRoad) { this.totalOnRoad = totalOnRoad; }
    }
}
