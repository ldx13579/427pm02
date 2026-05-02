package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "air_quality_records")
public class AirQualityRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "station_code", nullable = false)
    private String stationCode;

    @Column(name = "station_name")
    private String stationName;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "city_code")
    private String cityCode;

    @Column(name = "city_name")
    private String cityName;

    @Column(name = "record_time", nullable = false)
    private LocalDateTime recordTime;

    @Column(name = "pm2_5", precision = 10, scale = 2)
    private BigDecimal pm2_5;

    @Column(name = "pm10", precision = 10, scale = 2)
    private BigDecimal pm10;

    @Column(name = "so2", precision = 10, scale = 2)
    private BigDecimal so2;

    @Column(name = "no2", precision = 10, scale = 2)
    private BigDecimal no2;

    @Column(name = "co", precision = 10, scale = 2)
    private BigDecimal co;

    @Column(name = "o3", precision = 10, scale = 2)
    private BigDecimal o3;

    @Column(name = "aqi")
    private Integer aqi;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_pollutant")
    private PollutantType primaryPollutant;

    @Enumerated(EnumType.STRING)
    @Column(name = "air_quality_level")
    private AirQualityLevel airQualityLevel;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
