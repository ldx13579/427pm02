package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "aqi_predictions", indexes = {
    @Index(name = "idx_region_code", columnList = "region_code"),
    @Index(name = "idx_prediction_date", columnList = "prediction_date")
})
public class AqiPrediction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "station_code")
    private String stationCode;

    @Column(name = "station_name")
    private String stationName;

    @Column(name = "prediction_date", nullable = false)
    private LocalDate predictionDate;

    @Column(name = "forecast_hours")
    private Integer forecastHours;

    @Column(name = "prediction_source")
    @Enumerated(EnumType.STRING)
    private PredictionSource predictionSource;

    @Column(name = "predicted_aqi")
    private Integer predictedAqi;

    @Column(name = "predicted_air_quality_level")
    @Enumerated(EnumType.STRING)
    private AirQualityLevel predictedAirQualityLevel;

    @Column(name = "predicted_primary_pollutant")
    @Enumerated(EnumType.STRING)
    private PollutantType predictedPrimaryPollutant;

    @Column(name = "predicted_pm2_5", precision = 10, scale = 2)
    private BigDecimal predictedPm2_5;

    @Column(name = "predicted_pm10", precision = 10, scale = 2)
    private BigDecimal predictedPm10;

    @Column(name = "predicted_so2", precision = 10, scale = 2)
    private BigDecimal predictedSo2;

    @Column(name = "predicted_no2", precision = 10, scale = 2)
    private BigDecimal predictedNo2;

    @Column(name = "predicted_co", precision = 10, scale = 2)
    private BigDecimal predictedCo;

    @Column(name = "predicted_o3", precision = 10, scale = 2)
    private BigDecimal predictedO3;

    @Column(name = "confidence_score", precision = 5, scale = 2)
    private BigDecimal confidenceScore;

    @Column(name = "prediction_model")
    private String predictionModel;

    @Column(name = "model_version")
    private String modelVersion;

    @Column(name = "actual_aqi")
    private Integer actualAqi;

    @Column(name = "prediction_error")
    private Integer predictionError;

    @Column(name = "prediction_accuracy", precision = 5, scale = 2)
    private BigDecimal predictionAccuracy;

    @Column(name = "is_verified")
    private Boolean isVerified;

    @Column(name = "health_warning_issued")
    private Boolean healthWarningIssued;

    @Column(name = "health_intervention_suggested")
    private Boolean healthInterventionSuggested;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isVerified == null) isVerified = false;
        if (healthWarningIssued == null) healthWarningIssued = false;
        if (healthInterventionSuggested == null) healthInterventionSuggested = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum PredictionSource {
        OFFICIAL("官方预报"),
        MODEL_PREDICTION("模型预测"),
        HYBRID("混合预测"),
        USER_INPUT("用户输入");

        private final String description;

        PredictionSource(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
