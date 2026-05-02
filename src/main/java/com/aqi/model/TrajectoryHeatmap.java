package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Entity
@Table(name = "trajectory_heatmap")
public class TrajectoryHeatmap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "heatmap_code", unique = true, nullable = false)
    private String heatmapCode;

    @Column(name = "station_code")
    private String stationCode;

    @Column(name = "station_name")
    private String stationName;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "analysis_time")
    private LocalDateTime analysisTime;

    @Column(name = "backward_hours")
    private Integer backwardHours;

    @Column(name = "center_latitude")
    private Double centerLatitude;

    @Column(name = "center_longitude")
    private Double centerLongitude;

    @Column(name = "radius_km")
    private Double radiusKm;

    @Column(name = "grid_resolution")
    private Integer gridResolution;

    @Column(name = "grid_points_count")
    private Integer gridPointsCount;

    @Column(name = "max_probability", precision = 5, scale = 4)
    private BigDecimal maxProbability;

    @Column(name = "avg_probability", precision = 5, scale = 4)
    private BigDecimal avgProbability;

    @Column(name = "high_probability_areas_count")
    private Integer highProbabilityAreasCount;

    @Column(name = "heatmap_data", columnDefinition = "TEXT")
    private String heatmapData;

    @Column(name = "source_clusters", columnDefinition = "TEXT")
    private String sourceClusters;

    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (generatedAt == null) generatedAt = LocalDateTime.now();
        if (backwardHours == null) backwardHours = 24;
        if (gridResolution == null) gridResolution = 50;
        if (radiusKm == null) radiusKm = 50.0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Data
    @Embeddable
    public static class HeatmapPoint {
        private Double latitude;
        private Double longitude;
        private BigDecimal probability;
        private Integer trajectoryCount;

        public HeatmapPoint() {}

        public HeatmapPoint(Double latitude, Double longitude, BigDecimal probability, Integer trajectoryCount) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.probability = probability;
            this.trajectoryCount = trajectoryCount;
        }
    }

    @Data
    @Embeddable
    public static class SourceCluster {
        private String clusterId;
        private Double centerLatitude;
        private Double centerLongitude;
        private BigDecimal avgProbability;
        private Integer pointCount;
        private Double radiusKm;
        private List<String> suspectedSources;

        public SourceCluster() {}
    }
}
