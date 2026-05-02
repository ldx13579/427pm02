package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Entity
@Table(name = "personalized_travel_advices", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_advice_date", columnList = "advice_date")
})
public class PersonalizedTravelAdvice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "advice_date", nullable = false)
    private LocalDate adviceDate;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "current_aqi")
    private Integer currentAqi;

    @Column(name = "current_air_quality_level")
    @Enumerated(EnumType.STRING)
    private AirQualityLevel currentAirQualityLevel;

    @Column(name = "forecast_aqi_min")
    private Integer forecastAqiMin;

    @Column(name = "forecast_aqi_max")
    private Integer forecastAqiMax;

    @Column(name = "risk_level")
    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    @Column(name = "mask_needed")
    private Boolean maskNeeded;

    @Column(name = "mask_type_recommended")
    @Enumerated(EnumType.STRING)
    private HealthIntervention.MaskType maskTypeRecommended;

    @Column(name = "best_mask_hours_start")
    private String bestMaskHoursStart;

    @Column(name = "best_mask_hours_end")
    private String bestMaskHoursEnd;

    @Column(name = "best_mask_hours_description", length = 200)
    private String bestMaskHoursDescription;

    @Column(name = "avoided_roads", length = 1000)
    private String avoidedRoads;

    @Column(name = "avoided_areas", length = 1000)
    private String avoidedAreas;

    @Column(name = "avoided_time_periods", length = 500)
    private String avoidedTimePeriods;

    @Column(name = "recommended_routes", length = 1000)
    private String recommendedRoutes;

    @Column(name = "recommended_outdoor_hours_start")
    private String recommendedOutdoorHoursStart;

    @Column(name = "recommended_outdoor_hours_end")
    private String recommendedOutdoorHoursEnd;

    @Column(name = "recommended_outdoor_hours_description", length = 200)
    private String recommendedOutdoorHoursDescription;

    @Column(name = "commute_advice", length = 500)
    private String commuteAdvice;

    @Column(name = "commute_mode_recommended")
    @Enumerated(EnumType.STRING)
    private UserHealthProfile.CommuteMode commuteModeRecommended;

    @Column(name = "exercise_allowed")
    private Boolean exerciseAllowed;

    @Column(name = "exercise_restriction", length = 300)
    private String exerciseRestriction;

    @Column(name = "personalized_advice", length = 1000)
    private String personalizedAdvice;

    @Column(name = "user_risk_factors", length = 500)
    private String userRiskFactors;

    @Column(name = "alert_triggered")
    private Boolean alertTriggered;

    @Column(name = "alert_sent_at")
    private LocalDateTime alertSentAt;

    @Column(name = "notification_sent")
    private Boolean notificationSent;

    @Column(name = "notification_sent_at")
    private LocalDateTime notificationSentAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (maskNeeded == null) maskNeeded = false;
        if (exerciseAllowed == null) exerciseAllowed = true;
        if (alertTriggered == null) alertTriggered = false;
        if (notificationSent == null) notificationSent = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum RiskLevel {
        NO_RISK("无风险"),
        LOW("低风险"),
        MEDIUM("中风险"),
        HIGH("高风险"),
        VERY_HIGH("极高风险");

        private final String description;

        RiskLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
