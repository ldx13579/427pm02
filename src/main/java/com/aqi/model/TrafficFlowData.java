package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "traffic_flow_data", indexes = {
    @Index(name = "idx_road_code", columnList = "road_code"),
    @Index(name = "idx_record_time", columnList = "record_time")
})
public class TrafficFlowData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "road_code")
    private String roadCode;

    @Column(name = "road_name")
    private String roadName;

    @Column(name = "road_segment")
    private String roadSegment;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    private Double startLatitude;

    private Double startLongitude;

    private Double endLatitude;

    private Double endLongitude;

    @Column(name = "record_time", nullable = false)
    private LocalDateTime recordTime;

    @Column(name = "traffic_volume")
    private Integer trafficVolume;

    @Column(name = "average_speed", precision = 5, scale = 2)
    private BigDecimal averageSpeed;

    @Column(name = "congestion_level")
    @Enumerated(EnumType.STRING)
    private CongestionLevel congestionLevel;

    @Column(name = "heavy_duty_ratio", precision = 5, scale = 2)
    private BigDecimal heavyDutyRatio;

    @Column(name = "emission_no_x", precision = 10, scale = 2)
    private BigDecimal emissionNoX;

    @Column(name = "emission_pm", precision = 10, scale = 2)
    private BigDecimal emissionPm;

    @Column(name = "emission_co", precision = 10, scale = 2)
    private BigDecimal emissionCo;

    @Column(name = "emission_voc", precision = 10, scale = 2)
    private BigDecimal emissionVoc;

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

    public enum CongestionLevel {
        SMOOTH("畅通"),
        SLOW("缓行"),
        CONGESTED("拥堵"),
        SEVERE("严重拥堵");

        private final String description;

        CongestionLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
