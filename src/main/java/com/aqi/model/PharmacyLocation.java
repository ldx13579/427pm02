package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "pharmacy_location")
public class PharmacyLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pharmacy_code", unique = true, nullable = false)
    private String pharmacyCode;

    @Column(name = "pharmacy_name", nullable = false)
    private String pharmacyName;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "address", length = 500)
    private String address;

    private Double latitude;

    private Double longitude;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(name = "business_hours")
    private String businessHours;

    @Column(name = "is_24h")
    private Boolean is24h;

    @Column(name = "is_chain")
    private Boolean isChain;

    @Column(name = "chain_brand")
    private String chainBrand;

    @Column(name = "rating", precision = 3, scale = 1)
    private BigDecimal rating;

    @Column(name = "distance_from_route", precision = 10, scale = 2)
    private BigDecimal distanceFromRoute;

    @Column(name = "walk_time_minutes")
    private Integer walkTimeMinutes;

    @Column(name = "services")
    private String services;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isActive == null) isActive = true;
        if (is24h == null) is24h = false;
        if (isChain == null) isChain = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
