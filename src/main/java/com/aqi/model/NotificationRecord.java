package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "notification_record")
public class NotificationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notification_code", unique = true, nullable = false)
    private String notificationCode;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "notification_type")
    @Enumerated(EnumType.STRING)
    private NotificationType notificationType;

    @Column(name = "channel")
    @Enumerated(EnumType.STRING)
    private NotificationChannel channel;

    @Column(name = "target_phone")
    private String targetPhone;

    @Column(name = "message_title", length = 200)
    private String messageTitle;

    @Column(name = "message_content", length = 1000)
    private String messageContent;

    @Column(name = "trigger_aqi_min")
    private Integer triggerAqiMin;

    @Column(name = "trigger_aqi_max")
    private Integer triggerAqiMax;

    @Column(name = "trigger_date")
    private LocalDate triggerDate;

    @Column(name = "aqi_level")
    @Enumerated(EnumType.STRING)
    private AirQualityLevel aqiLevel;

    @Column(name = "primary_pollutant")
    @Enumerated(EnumType.STRING)
    private PollutantType primaryPollutant;

    @Column(name = "intervention_level")
    @Enumerated(EnumType.STRING)
    private HealthIntervention.InterventionLevel interventionLevel;

    @Column(name = "mask_recommendation")
    private String maskRecommendation;

    @Column(name = "outdoor_restriction")
    private Boolean outdoorRestriction;

    @Column(name = "sensitive_group_advice", length = 500)
    private String sensitiveGroupAdvice;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private NotificationStatus status;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "delivered")
    private Boolean delivered;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "retry_count")
    private Integer retryCount;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) status = NotificationStatus.PENDING;
        if (retryCount == null) retryCount = 0;
        if (delivered == null) delivered = false;
        if (outdoorRestriction == null) outdoorRestriction = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum NotificationType {
        AQI_WARNING("AQI预警"),
        HEALTH_INTERVENTION("健康干预"),
        PERSONALIZED_ADVICE("个性化建议"),
        SEVERE_POLLUTION("重污染天气"),
        EMERGENCY("紧急通知");

        private final String description;

        NotificationType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum NotificationChannel {
        SMS("短信"),
        APP_PUSH("App推送"),
        WECHAT("微信"),
        ALL("全部渠道");

        private final String description;

        NotificationChannel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum NotificationStatus {
        PENDING("待发送"),
        SENDING("发送中"),
        SENT("已发送"),
        DELIVERED("已送达"),
        FAILED("发送失败"),
        CANCELLED("已取消");

        private final String description;

        NotificationStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
