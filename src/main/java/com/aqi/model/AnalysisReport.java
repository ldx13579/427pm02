package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "analysis_report")
public class AnalysisReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_code", unique = true, nullable = false)
    private String reportCode;

    @Column(name = "report_type")
    @Enumerated(EnumType.STRING)
    private ReportType reportType;

    @Column(name = "station_code")
    private String stationCode;

    @Column(name = "station_name")
    private String stationName;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "report_date")
    private LocalDate reportDate;

    @Column(name = "analysis_time")
    private LocalDateTime analysisTime;

    @Column(name = "trigger_aqi")
    private Integer triggerAqi;

    @Column(name = "trigger_pollutant")
    @Enumerated(EnumType.STRING)
    private PollutantType triggerPollutant;

    @Column(name = "air_quality_level")
    @Enumerated(EnumType.STRING)
    private AirQualityLevel airQualityLevel;

    @Column(name = "backward_trajectory_hours")
    private Integer backwardTrajectoryHours;

    @Column(name = "source_clusters_count")
    private Integer sourceClustersCount;

    @Column(name = "primary_source_type")
    @Enumerated(EnumType.STRING)
    private PollutionSourceAnalysis.SourceType primarySourceType;

    @Column(name = "primary_source_confidence", precision = 5, scale = 4)
    private BigDecimal primarySourceConfidence;

    @Column(name = "suspected_enterprise_count")
    private Integer suspectedEnterpriseCount;

    @Column(name = "suspected_traffic_count")
    private Integer suspectedTrafficCount;

    @Column(name = "law_enforcement_suggested")
    private Boolean lawEnforcementSuggested;

    @Column(name = "law_enforcement_priority")
    @Enumerated(EnumType.STRING)
    private PollutionSourceAnalysis.PriorityLevel lawEnforcementPriority;

    @Column(name = "report_title", length = 200)
    private String reportTitle;

    @Column(name = "report_summary", length = 1000)
    private String reportSummary;

    @Column(name = "detailed_analysis", columnDefinition = "TEXT")
    private String detailedAnalysis;

    @Column(name = "recommendations", columnDefinition = "TEXT")
    private String recommendations;

    @Column(name = "trajectory_heatmap_id")
    private Long trajectoryHeatmapId;

    @Column(name = "pollution_analysis_id")
    private Long pollutionAnalysisId;

    @Column(name = "report_format")
    @Enumerated(EnumType.STRING)
    private ReportFormat reportFormat;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "generated_by")
    private String generatedBy;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "report_status")
    @Enumerated(EnumType.STRING)
    private ReportStatus reportStatus;

    @Column(name = "download_count")
    private Integer downloadCount;

    @Column(name = "last_download_at")
    private LocalDateTime lastDownloadAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (backwardTrajectoryHours == null) backwardTrajectoryHours = 24;
        if (reportFormat == null) reportFormat = ReportFormat.PDF;
        if (reportStatus == null) reportStatus = ReportStatus.DRAFT;
        if (downloadCount == null) downloadCount = 0;
        if (lawEnforcementSuggested == null) lawEnforcementSuggested = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum ReportType {
        POLLUTION_SOURCE("污染来源分析报告"),
        AIR_QUALITY("空气质量报告"),
        HEALTH_INTERVENTION("健康干预报告"),
        EMERGENCY("应急报告");

        private final String description;

        ReportType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum ReportFormat {
        PDF("PDF格式"),
        WORD("Word格式"),
        EXCEL("Excel格式"),
        HTML("HTML格式");

        private final String description;

        ReportFormat(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum ReportStatus {
        DRAFT("草稿"),
        PENDING_REVIEW("待审核"),
        REVIEWED("已审核"),
        PUBLISHED("已发布"),
        ARCHIVED("已归档");

        private final String description;

        ReportStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
