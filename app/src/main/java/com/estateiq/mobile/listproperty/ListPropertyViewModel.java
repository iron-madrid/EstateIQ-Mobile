package com.estateiq.mobile.listproperty;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.estateiq.mobile.model.Property;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ListPropertyViewModel extends ViewModel {

    private final MutableLiveData<Property> property = new MutableLiveData<>(new Property());
    private final MutableLiveData<List<String>> images = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<String>> imageHashes = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<String>> photoSources = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> currentStep = new MutableLiveData<>(1);

    public ListPropertyViewModel() {
        Property p = property.getValue();
        if (p != null) {
            p.setType("apartment");
            p.setListingType("sale");
            p.setAmenities(new ArrayList<>(Arrays.asList("Parking", "24/7 Security", "Power Backup", "Clubhouse")));
        }
    }

    public LiveData<Property> getProperty() {
        return property;
    }

    public LiveData<List<String>> getImages() {
        return images;
    }

    public LiveData<Integer> getCurrentStep() {
        return currentStep;
    }

    public void setCurrentStep(int step) {
        currentStep.setValue(step);
    }

    public void setName(String name) {
        Property p = property.getValue();
        if (p != null) {
            p.setName(name);
            property.setValue(p);
        }
    }

    public void setType(String type) {
        Property p = property.getValue();
        if (p != null) {
            p.setType(type);
            property.setValue(p);
        }
    }

    public void setListingType(String listingType) {
        Property p = property.getValue();
        if (p != null) {
            p.setListingType(listingType);
            property.setValue(p);
        }
    }

    public void setPrice(double price) {
        Property p = property.getValue();
        if (p != null) {
            p.setPrice((long) price);
            p.setPriceLabel(formatPrice((long) price));
            property.setValue(p);
        }
    }

    public void setLocation(String location) {
        Property p = property.getValue();
        if (p != null) {
            p.setLocation(location);
            property.setValue(p);
        }
    }

    public void setCity(String city) {
        Property p = property.getValue();
        if (p != null) {
            p.setCity(city);
            property.setValue(p);
        }
    }

    public void setState(String state) {
        Property p = property.getValue();
        if (p != null) {
            p.setState(state);
            property.setValue(p);
        }
    }

    public void setBhk(int bhk) {
        Property p = property.getValue();
        if (p != null) {
            p.setBhk(bhk);
            property.setValue(p);
        }
    }

    public void setBaths(int baths) {
        Property p = property.getValue();
        if (p != null) {
            p.setBaths(baths);
            property.setValue(p);
        }
    }

    public void setSqft(int sqft) {
        Property p = property.getValue();
        if (p != null) {
            p.setSqft(sqft);
            property.setValue(p);
        }
    }

    public void setParking(int parking) {
        Property p = property.getValue();
        if (p != null) {
            p.setParking(parking);
            property.setValue(p);
        }
    }

    public void setDescription(String description) {
        Property p = property.getValue();
        if (p != null) {
            p.setDescription(description);
            property.setValue(p);
        }
    }

    public void addImage(String url) {
        if (url == null || url.trim().isEmpty()) return;
        List<String> current = images.getValue();
        if (current == null) {
            current = new ArrayList<>();
        }
        if (!current.contains(url.trim())) {
            current.add(url.trim());
            images.setValue(new ArrayList<>(current));
        }
    }

    public void removeImage(String url) {
        List<String> current = images.getValue();
        if (current != null) {
            int index = current.indexOf(url);
            if (index != -1) {
                current.remove(index);
                images.setValue(new ArrayList<>(current));

                List<String> hashes = imageHashes.getValue();
                if (hashes != null && index < hashes.size()) {
                    hashes.remove(index);
                    imageHashes.setValue(new ArrayList<>(hashes));
                }

                List<String> sources = photoSources.getValue();
                if (sources != null && index < sources.size()) {
                    sources.remove(index);
                    photoSources.setValue(new ArrayList<>(sources));
                }
            }
        }
    }

    public void addImageHash(String hash) {
        List<String> current = imageHashes.getValue();
        if (current == null) current = new ArrayList<>();
        current.add(hash);
        imageHashes.setValue(new ArrayList<>(current));
    }

    public void addPhotoSource(String source) {
        List<String> current = photoSources.getValue();
        if (current == null) current = new ArrayList<>();
        current.add(source);
        photoSources.setValue(new ArrayList<>(current));
    }

    public List<String> getImageHashes() {
        return imageHashes.getValue() != null ? imageHashes.getValue() : new ArrayList<>();
    }

    public List<String> getPhotoSources() {
        return photoSources.getValue() != null ? photoSources.getValue() : new ArrayList<>();
    }

    public void setLatLng(double lat, double lng) {
        Property p = property.getValue();
        if (p != null) {
            p.setLat(lat);
            p.setLng(lng);
            property.setValue(p);
        }
    }

    public boolean isStepValid(int step) {
        Property p = property.getValue();
        if (p == null) return false;

        switch (step) {
            case 1:
                return p.getName() != null && p.getName().trim().length() >= 3
                        && p.getType() != null && !p.getType().trim().isEmpty()
                        && p.getListingType() != null && !p.getListingType().trim().isEmpty()
                        && p.getPrice() > 0;
            case 2:
                return p.getLocation() != null && !p.getLocation().trim().isEmpty()
                        && p.getCity() != null && !p.getCity().trim().isEmpty()
                        && p.getState() != null && !p.getState().trim().isEmpty()
                        && p.getSqft() > 0
                        && p.getDescription() != null && p.getDescription().trim().length() >= 20;
            case 3:
                List<String> imgs = images.getValue();
                return imgs != null && imgs.size() >= 3;
            case 4:
                return isStepValid(1) && isStepValid(2) && isStepValid(3);
            default:
                return false;
        }
    }

    public Property buildFinalProperty() {
        Property p = property.getValue();
        if (p == null) {
            p = new Property();
        }

        List<String> currentImages = images.getValue();
        if (currentImages != null && !currentImages.isEmpty()) {
            p.setImage(currentImages.get(0));
            p.setImages(new ArrayList<>(currentImages));
        } else {
            p.setImage("https://images.unsplash.com/photo-1545324418-cc1a3fa10c00?w=1200&q=80");
            p.setImages(new ArrayList<>(Arrays.asList("https://images.unsplash.com/photo-1545324418-cc1a3fa10c00?w=1200&q=80")));
        }

        p.setImageHashes(new ArrayList<>(getImageHashes()));
        p.setPhotoSources(new ArrayList<>(getPhotoSources()));

        if (p.getPriceLabel() == null || p.getPriceLabel().isEmpty()) {
            p.setPriceLabel(formatPrice(p.getPrice()));
        }

        if (p.getAmenities() == null || p.getAmenities().isEmpty()) {
            p.setAmenities(new ArrayList<>(Arrays.asList("Parking", "24/7 Security", "Power Backup", "Clubhouse")));
        }

        if (p.getLat() == null || p.getLng() == null) {
            p.setLat(30.7333);
            p.setLng(76.7794);
        }

        p.setLifecycleStatus("active");
        p.setVerified(false);

        return p;
    }

    public static String formatPrice(long price) {
        if (price >= 10000000) {
            double cr = price / 10000000.0;
            return String.format(Locale.US, "₹%.2fCr", cr);
        } else if (price >= 100000) {
            double lk = price / 100000.0;
            return String.format(Locale.US, "₹%.2fL", lk);
        } else if (price > 0) {
            return "₹" + NumberFormat.getNumberInstance(new Locale("en", "IN")).format(price);
        }
        return "₹0";
    }
}
