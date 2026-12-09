package africa.samaki.marketplace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "listings")
public class Listing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private User fisher;

    @Column(nullable = false)
    private String fishType;

    private String quality;

    @Column(nullable = false)
    private Double quantityKg;

    private Integer fishPerKg;

    @Column(nullable = false)
    private BigDecimal pricePerKg;

    @Column(nullable = false)
    private String currency = "KES";

    @Column(nullable = false)
    private String country = "Kenya";

    @Column(nullable = false)
    private String fishingGround;

    private String landingSite;

    @Column(length = 100)
    private String region;

    @Column(length = 100)
    private String county;

    @Column(length = 180)
    private String sellingLocation;

    private Double latitude;

    private Double longitude;

    @Transient
    private Double distanceKm;

    @Column(length = 1000)
    private String terms;

    @Column(length = 2000)
    private String description;

    @Column(length = 500)
    private String imageUrl;

    @Column(length = 4000)
    private String galleryImageUrls;

    @Column(length = 500)
    private String videoUrl;

    

    @Column(length = 100)
    private String cageDetails; // e.g. "Cage #3 - Deep Channel Aquaculture"

    @Column(length = 100)
    private String farmingMethod = "Wild Harvest"; // "Wild Harvest", "Cage Aquaculture", "Earthen Pond", "RAS"

    @Column(nullable = false)
    private Double minOrderQuantityKg = 1.0;

    @Column(length = 80)
    private String productCategory = "Fresh Fish"; // "Fresh Fish", "Frozen Fish", "Processed Seafood", "Aquaculture Fingerlings"

    @Column(nullable = false)
    private boolean featured = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ListingStatus status = ListingStatus.GOING_FISHING;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public User getFisher() { return fisher; }
    public void setFisher(User fisher) { this.fisher = fisher; }
    
    public String getFishType() { return fishType; }
    public void setFishType(String fishType) { this.fishType = fishType; }
    
    public String getQuality() { return quality; }
    public void setQuality(String quality) { this.quality = quality; }
    
    public Double getQuantityKg() { return quantityKg; }
    public void setQuantityKg(Double quantityKg) { this.quantityKg = quantityKg; }
    
    public Integer getFishPerKg() { return fishPerKg; }
    public void setFishPerKg(Integer fishPerKg) { this.fishPerKg = fishPerKg; }
    
    public BigDecimal getPricePerKg() { return pricePerKg; }
    public void setPricePerKg(BigDecimal pricePerKg) { this.pricePerKg = pricePerKg; }
    
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    
    public String getFishingGround() { return fishingGround; }
    public void setFishingGround(String fishingGround) { this.fishingGround = fishingGround; }
    
    public String getLandingSite() { return landingSite; }
    public void setLandingSite(String landingSite) { this.landingSite = landingSite; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getCounty() { return county; }
    public void setCounty(String county) { this.county = county; }

    public String getSellingLocation() { return sellingLocation; }
    public void setSellingLocation(String sellingLocation) { this.sellingLocation = sellingLocation; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }

    public String getEffectiveSellingPlace() {
        if (sellingLocation != null && !sellingLocation.isBlank()) return sellingLocation;
        if (landingSite != null && !landingSite.isBlank()) return landingSite;
        return fishingGround;
    }

    public String getEffectiveRegion() {
        if (region != null && !region.isBlank()) return region;
        return AfricanFisheries.inferRegion(landingSite, county, fishingGround, country);
    }

    public String getFormattedDistance() {
        if (distanceKm == null) return null;
        if (distanceKm < 1.0) return "< 1 km";
        if (distanceKm < 10.0) return String.format(java.util.Locale.US, "%.1f km", distanceKm);
        return Math.round(distanceKm) + " km";
    }
    
    public String getTerms() { return terms; }
    public void setTerms(String terms) { this.terms = terms; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getGalleryImageUrls() { return galleryImageUrls; }
    public void setGalleryImageUrls(String galleryImageUrls) { this.galleryImageUrls = galleryImageUrls; }

    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }

    

    public String getCageDetails() { return cageDetails; }
    public void setCageDetails(String cageDetails) { this.cageDetails = cageDetails; }

    public String getFarmingMethod() { return farmingMethod != null ? farmingMethod : "Wild Harvest"; }
    public void setFarmingMethod(String farmingMethod) { this.farmingMethod = farmingMethod; }

    public Double getMinOrderQuantityKg() { return minOrderQuantityKg != null ? minOrderQuantityKg : 1.0; }
    public void setMinOrderQuantityKg(Double minOrderQuantityKg) { this.minOrderQuantityKg = minOrderQuantityKg; }

    public String getProductCategory() { return productCategory != null ? productCategory : "Fresh Fish"; }
    public void setProductCategory(String productCategory) { this.productCategory = productCategory; }

    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }

    public ListingStatus getStatus() { return status; }
    public void setStatus(ListingStatus status) { this.status = status; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // Helper methods for presentation and financial calculations
    public BigDecimal getTotalPrice() {
        if (pricePerKg == null || quantityKg == null) return BigDecimal.ZERO;
        return pricePerKg.multiply(BigDecimal.valueOf(quantityKg));
    }

    public java.util.List<String> getAllPhotoUrls() {
        java.util.LinkedHashSet<String> urls = new java.util.LinkedHashSet<>();
        if (imageUrl != null && !imageUrl.isBlank() && !imageUrl.contains("unsplash.com")) {
            urls.add(imageUrl.trim());
        }
        if (galleryImageUrls != null && !galleryImageUrls.isBlank()) {
            for (String raw : galleryImageUrls.split("[\\r\\n,]+")) {
                if (raw != null && !raw.isBlank() && !raw.contains("unsplash.com")) {
                    urls.add(raw.trim());
                }
            }
        }
        return new java.util.ArrayList<>(urls);
    }

    public int getPhotoCount() {
        return getAllPhotoUrls().size();
    }

    public boolean hasRealPhoto() {
        return !getAllPhotoUrls().isEmpty();
    }

    public String getEffectiveImageUrl() {
        java.util.List<String> photos = getAllPhotoUrls();
        return photos.isEmpty() ? null : photos.get(0);
    }

    public String getStatusBadgeClass() {
        if (status == null) return "badge-default";
        switch (status) {
            case READY: return "badge-ready";
            case CAUGHT: return "badge-caught";
            case GOING_FISHING: return "badge-going";
            case SOLD: return "badge-sold";
            default: return "badge-default";
        }
    }

    public String getStatusLabel() {
        if (status == null) return "Unknown";
        switch (status) {
            case READY: return "Ready for Pickup";
            case CAUGHT: return "Fresh Catch Caught";
            case GOING_FISHING: return "Going Fishing (Pre-order)";
            case SOLD: return "Sold Out";
            default: return status.name();
        }
    }
}
