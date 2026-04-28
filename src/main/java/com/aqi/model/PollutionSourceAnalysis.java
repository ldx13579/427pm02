package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "pollution_source_analysis", indexes = {
    @Index(name = "idx_station_code", columnList = "station_code"),
    @Index(name = "idx_analysis_time", columnList = "analysis_time")
})
public class PollutionSourceAnalysis {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "station_code")
    private String stationCode;

    @Column(name = "station_name")
    private String stationName;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "analysis_time", nullable = false)
    private LocalDateTime analysisTime;

    @Column(name = "trigger_aqi")
    private Integer triggerAqi;

    @Column(name = "trigger_pollutant")
    @Enumerated(EnumType.STRING)
    private PollutantType triggerPollutant;

    @Column(name = "trigger_concentration", precision = 10, scale = 2)
    private BigDecimal triggerConcentration;

    @Column(name = "analysis_status")
    @Enumerated(EnumType.STRING)
    private AnalysisStatus analysisStatus;

    @Column(name = "backward_trajectory_hours")
    private Integer backwardTrajectoryHours;

    @Column(name = "source_region_code")
    private String sourceRegionCode;

    @Column(name = "source_region_name")
    private String sourceRegionName;

    @Column(name = "source_latitude")
    private Double sourceLatitude;

    @Column(name = "source_longitude")
    private Double sourceLongitude;

    @Column(name = "source_confidence", precision = 5, scale = 2)
    private BigDecimal sourceConfidence;

    @Column(name = "suspected_enterprise_count")
    private Integer suspectedEnterpriseCount;

    @Column(name = "suspected_enterprises", length = 1000)
    private String suspectedEnterprises;

    @Column(name = "suspected_traffic_segments", length = 1000)
    private String suspectedTrafficSegments;

    @Column(name = "traffic_congestion_level")
    @Enumerated(EnumType.STRING)
    private TrafficFlowData.CongestionLevel trafficCongestionLevel;

    @Column(name = "wind_direction_at_source")
    private Integer windDirectionAtSource;

    @Column(name = "wind_speed_at_source", precision = 5, scale = 2)
    private BigDecimal windSpeedAtSource;

    @Column(name = "source_type")
    @Enumerated(EnumType.STRING)
    private SourceType sourceType;

    @Column(name = "analysis_report", length = 2000)
    private String analysisReport;

    @Column(name = "law_enforcement_suggested")
    private Boolean lawEnforcementSuggested;

    @Column(name = "law_enforcement_priority")
    @Enumerated(EnumType.STRING)
    private PriorityLevel lawEnforcementPriority;

    @Column(name = "verification_status")
    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus;

    @Column(name = "verification_notes", length = 500)
    private String verificationNotes;

    @Column(name = "verified_by")
    private String verifiedBy;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (lawEnforcementSuggested == null) lawEnforcementSuggested = false;
        if (analysisStatus == null) analysisStatus = AnalysisStatus.PENDING;
        if (verificationStatus == null) verificationStatus = VerificationStatus.PENDING;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum AnalysisStatus {
        PENDING("待分析"),
        PROCESSING("分析中"),
        COMPLETED("已完成"),
        FAILED("分析失败");

        private final String description;

        AnalysisStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum SourceType {
        INDUSTRIAL("工业排放"),
        TRAFFIC("交通排放"),
        DOMESTIC("生活排放"),
        AGRICULTURAL("农业排放"),
        NATURAL("自然源"),
        TRANSBOUNDARY("跨界传输"),
        UNKNOWN("未知");

        private final String description;

        SourceType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum PriorityLevel {
        LOW("低"),
        MEDIUM("中"),
        HIGH("高"),
        CRITICAL("紧急");

        private final String description;

        PriorityLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum VerificationStatus {
        PENDING("待核实"),
        VERIFIED("已核实"),
        PARTIALLY_VERIFIED("部分核实"),
        NOT_VERIFIED("未核实");

        private final String description;

        VerificationStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
