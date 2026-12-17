package com.wildscape;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "parks", uniqueConstraints = @UniqueConstraint(name = "uk_parks_name_district", columnNames = {"name", "district"}))
public class Park {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, length = 100)
    private String district;
    @Column(nullable = false, length = 180)
    private String place;
    @Column(nullable = false, length = 80)
    private String category;
    @Column(name = "image_url", length = 600)
    private String imageUrl;
    @Column(length = 1000)
    private String description;

    protected Park() {}
    public Park(String name, String district, String place, String category, String imageUrl, String description) {
        this.name = name; this.district = district; this.place = place;
        this.category = category; this.imageUrl = imageUrl; this.description = description;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDistrict() { return district; }
    public String getPlace() { return place; }
    public String getCategory() { return category; }
    public String getImageUrl() { return imageUrl; }
    public String getDescription() { return description; }
}
