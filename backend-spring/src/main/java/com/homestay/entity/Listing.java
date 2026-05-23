package com.homestay.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "listing")
public class Listing {

    @Id
    private Long id;

    @Column(length = 512)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(length = 200)
    private String neighbourhood;

    @Column(length = 200)
    private String district;

    @Column(length = 120)
    private String city;

    @Column(name = "room_type", length = 80)
    private String roomType;

    private Double latitude;
    private Double longitude;

    @Column(name = "reviews_count")
    private Integer reviewsCount;

    @Column(name = "property_type", length = 120)
    private String propertyType;

    private Integer accommodates;

    private Double bedrooms;

    @Column(columnDefinition = "TEXT")
    private String amenities;

    @Column(name = "minimum_nights")
    private Integer minimumNights;

    @Column(name = "maximum_nights")
    private Integer maximumNights;

    @Column(name = "instant_bookable", length = 8)
    private String instantBookable;

    @Column(name = "review_scores_rating")
    private Double reviewScoresRating;

    @Column(name = "review_scores_accuracy")
    private Double reviewScoresAccuracy;

    @Column(name = "review_scores_cleanliness")
    private Double reviewScoresCleanliness;

    @Column(name = "review_scores_checkin")
    private Double reviewScoresCheckin;

    @Column(name = "review_scores_communication")
    private Double reviewScoresCommunication;

    @Column(name = "review_scores_location")
    private Double reviewScoresLocation;

    @Column(name = "review_scores_value")
    private Double reviewScoresValue;

    @Column(name = "host_is_superhost", length = 8)
    private String hostIsSuperhost;

    /**
     * Whether the listing is visible and bookable; false when admin unpublished it.
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getNeighbourhood() {
        return neighbourhood;
    }

    public void setNeighbourhood(String neighbourhood) {
        this.neighbourhood = neighbourhood;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String roomType) {
        this.roomType = roomType;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public Integer getReviewsCount() {
        return reviewsCount;
    }

    public void setReviewsCount(Integer reviewsCount) {
        this.reviewsCount = reviewsCount;
    }

    public String getPropertyType() {
        return propertyType;
    }

    public void setPropertyType(String propertyType) {
        this.propertyType = propertyType;
    }

    public Integer getAccommodates() {
        return accommodates;
    }

    public void setAccommodates(Integer accommodates) {
        this.accommodates = accommodates;
    }

    public Double getBedrooms() {
        return bedrooms;
    }

    public void setBedrooms(Double bedrooms) {
        this.bedrooms = bedrooms;
    }

    public String getAmenities() {
        return amenities;
    }

    public void setAmenities(String amenities) {
        this.amenities = amenities;
    }

    public Integer getMinimumNights() {
        return minimumNights;
    }

    public void setMinimumNights(Integer minimumNights) {
        this.minimumNights = minimumNights;
    }

    public Integer getMaximumNights() {
        return maximumNights;
    }

    public void setMaximumNights(Integer maximumNights) {
        this.maximumNights = maximumNights;
    }

    public String getInstantBookable() {
        return instantBookable;
    }

    public void setInstantBookable(String instantBookable) {
        this.instantBookable = instantBookable;
    }

    public Double getReviewScoresRating() {
        return reviewScoresRating;
    }

    public void setReviewScoresRating(Double reviewScoresRating) {
        this.reviewScoresRating = reviewScoresRating;
    }

    public Double getReviewScoresAccuracy() {
        return reviewScoresAccuracy;
    }

    public void setReviewScoresAccuracy(Double reviewScoresAccuracy) {
        this.reviewScoresAccuracy = reviewScoresAccuracy;
    }

    public Double getReviewScoresCleanliness() {
        return reviewScoresCleanliness;
    }

    public void setReviewScoresCleanliness(Double reviewScoresCleanliness) {
        this.reviewScoresCleanliness = reviewScoresCleanliness;
    }

    public Double getReviewScoresCheckin() {
        return reviewScoresCheckin;
    }

    public void setReviewScoresCheckin(Double reviewScoresCheckin) {
        this.reviewScoresCheckin = reviewScoresCheckin;
    }

    public Double getReviewScoresCommunication() {
        return reviewScoresCommunication;
    }

    public void setReviewScoresCommunication(Double reviewScoresCommunication) {
        this.reviewScoresCommunication = reviewScoresCommunication;
    }

    public Double getReviewScoresLocation() {
        return reviewScoresLocation;
    }

    public void setReviewScoresLocation(Double reviewScoresLocation) {
        this.reviewScoresLocation = reviewScoresLocation;
    }

    public Double getReviewScoresValue() {
        return reviewScoresValue;
    }

    public void setReviewScoresValue(Double reviewScoresValue) {
        this.reviewScoresValue = reviewScoresValue;
    }

    public String getHostIsSuperhost() {
        return hostIsSuperhost;
    }

    public void setHostIsSuperhost(String hostIsSuperhost) {
        this.hostIsSuperhost = hostIsSuperhost;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
