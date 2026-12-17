package com.wildscape;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "hotels")
public class Hotel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, length = 100)
    private String district;
    @Column(nullable = false, length = 220)
    private String address;
    @Column(name = "total_rooms", nullable = false)
    private int totalRooms;
    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;
    @Column(name = "image_url", length = 600)
    private String imageUrl;
    @Column(name = "demo_listing", nullable = false)
    private boolean demoListing;
    @Column(name = "distance_km", precision = 6, scale = 2)
    private BigDecimal distanceKm;
    @Column(length = 400)
    private String facilities;
    @Column(precision = 3, scale = 2)
    private BigDecimal rating;
    @Column(name = "rating_verified")
    private Boolean ratingVerified = Boolean.FALSE;

    protected Hotel() {}

    public Hotel(String name, String district, String address, int totalRooms, BigDecimal pricePerNight, String imageUrl, boolean demoListing) {
        this(name, district, address, totalRooms, pricePerNight, imageUrl, demoListing, null, null, null, false);
    }

    public Hotel(String name, String district, String address, int totalRooms, BigDecimal pricePerNight,
                 String imageUrl, boolean demoListing, BigDecimal distanceKm, String facilities,
                 BigDecimal rating, boolean ratingVerified) {
        this.name = name;
        this.district = district;
        this.address = address;
        this.totalRooms = totalRooms;
        this.pricePerNight = pricePerNight;
        this.imageUrl = imageUrl;
        this.demoListing = demoListing;
        this.distanceKm = distanceKm;
        this.facilities = facilities;
        this.rating = rating;
        this.ratingVerified = ratingVerified;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDistrict() { return district; }
    public String getAddress() { return address; }
    public int getTotalRooms() { return totalRooms; }
    public BigDecimal getPricePerNight() { return pricePerNight; }
    public String getImageUrl() { return imageUrl; }
    public boolean isDemoListing() { return demoListing; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public String getFacilities() { return facilities; }
    public BigDecimal getRating() { return rating; }
    public boolean isRatingVerified() { return Boolean.TRUE.equals(ratingVerified); }

    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public void setFacilities(String facilities) { this.facilities = facilities; }
    public void setRating(BigDecimal rating) { this.rating = rating; }
    public void setRatingVerified(boolean ratingVerified) { this.ratingVerified = ratingVerified; }
}
