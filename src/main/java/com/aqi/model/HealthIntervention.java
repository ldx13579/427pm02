package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "health_interventions", indexes = {
    @Index(name = "idx_region_code", columnList = "region_code"),
    @Index(name = "idx_intervention_date", columnList = "intervention_date")
})
public class HealthIntervention {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "intervention_date", nullable = false)
    private LocalDate interventionDate;

    @Column(name = "forecast_days")
    private Integer forecastDays;

    @Column(name = "forecast_aqi_min")
    private Integer forecastAqiMin;

    @Column(name = "forecast_aqi_max")
    private Integer forecastAqiMax;

    @Column(name = "forecast_air_quality_level")
    @Enumerated(EnumType.STRING)
    private AirQualityLevel forecastAirQualityLevel;

    @Column(name = "forecast_primary_pollutant")
    @Enumerated(EnumType.STRING)
    private PollutantType forecastPrimaryPollutant;

    @Column(name = "historical_correlation_days")
    private Integer historicalCorrelationDays;

    @Column(name = "respiratory_patients_increase_rate")
    private java.math.BigDecimal respiratoryPatientsIncreaseRate;

    @Column(name = "allergy_patients_increase_rate")
    private java.math.BigDecimal allergyPatientsIncreaseRate;

    @Column(name = "cardiovascular_patients_increase_rate")
    private java.math.BigDecimal cardiovascularPatientsIncreaseRate;

    @Column(name = "intervention_level")
    @Enumerated(EnumType.STRING)
    private InterventionLevel interventionLevel;

    @Column(name = "target_population")
    @Enumerated(EnumType.STRING)
    private TargetPopulation targetPopulation;

    @Column(name = "general_advice", length = 500)
    private String generalAdvice;

    @Column(name = "sensitive_group_advice", length = 500)
    private String sensitiveGroupAdvice;

    @Column(name = "children_advice", length = 500)
    private String childrenAdvice;

    @Column(name = "elderly_advice", length = 500)
    private String elderlyAdvice;

    @Column(name = "chronic_disease_advice", length = 500)
    private String chronicDiseaseAdvice;

    @Column(name = "pregnant_women_advice", length = 500)
    private String pregnantWomenAdvice;

    @Column(name = "outdoor_activity_restriction")
    private Boolean outdoorActivityRestriction;

    @Column(name = "mask_recommendation")
    private Boolean maskRecommendation;

    @Column(name = "mask_type_recommended")
    @Enumerated(EnumType.STRING)
    private MaskType maskTypeRecommended;

    @Column(name = "school_activity_adjustment")
    private Boolean schoolActivityAdjustment;

    @Column(name = "hospital_preparation_needed")
    private Boolean hospitalPreparationNeeded;

    @Column(name = "hospital_preparation_advice", length = 500)
    private String hospitalPreparationAdvice;

    @Column(name = "public_notification_level")
    @Enumerated(EnumType.STRING)
    public NotificationLevel publicNotificationLevel;

    @Column(name = "notification_sent")
    private Boolean notificationSent;

    @Column(name = "notification_sent_at")
    private LocalDateTime notificationSentAt;

    @Column(name = "intervention_effectiveness", precision = 5, scale = 2)
    private java.math.BigDecimal interventionEffectiveness;

    @Column(name = "actual_respiratory_patients_change")
    private java.math.BigDecimal actualRespiratoryPatientsChange;

    @Column(name = "verified")
    private Boolean verified;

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
        if (outdoorActivityRestriction == null) outdoorActivityRestriction = false;
        if (maskRecommendation == null) maskRecommendation = false;
        if (schoolActivityAdjustment == null) schoolActivityAdjustment = false;
        if (hospitalPreparationNeeded == null) hospitalPreparationNeeded = false;
        if (notificationSent == null) notificationSent = false;
        if (verified == null) verified = false;
        if (forecastDays == null) forecastDays = 3;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum InterventionLevel {
        LEVEL_1("一级建议"),
        LEVEL_2("二级建议"),
        LEVEL_3("三级建议"),
        LEVEL_4("四级建议"),
        LEVEL_5("五级建议");

        private final String description;

        InterventionLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum TargetPopulation {
        GENERAL("普通人群"),
        SENSITIVE("敏感人群"),
        CHILDREN("儿童"),
        ELDERLY("老年人"),
        CHRONIC_DISEASE("慢性病患者"),
        PREGNANT_WOMEN("孕妇"),
        ALL("所有人群");

        private final String description;

        TargetPopulation(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum MaskType {
        SURGICAL("医用外科口罩"),
        KN95("KN95/N95 口罩"),
        FFP2("FFP2 口罩"),
        RESPIRATOR("专业防护面罩");

        private final String description;

        MaskType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum NotificationLevel {
        NORMAL("正常"),
        ATTENTION("注意"),
        WARNING("警告"),
        ALERT("警报"),
        EMERGENCY("紧急");

        private final String description;

        NotificationLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
