package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalTime;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "user_commute_route")
public class UserCommuteRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_code", unique = true, nullable = false)
    private String routeCode;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "route_name")
    private String routeName;

    @Column(name = "route_type")
    @Enumerated(EnumType.STRING)
    private RouteType routeType;

    @Column(name = "start_address", length = 200)
    private String startAddress;

    @Column(name = "start_latitude")
    private Double startLatitude;

    @Column(name = "start_longitude")
    private Double startLongitude;

    @Column(name = "end_address", length = 200)
    private String endAddress;

    @Column(name = "end_latitude")
    private Double endLatitude;

    @Column(name = "end_longitude")
    private Double endLongitude;

    @Column(name = "waypoints", columnDefinition = "TEXT")
    private String waypoints;

    @Column(name = "distance_km", precision = 10, scale = 2)
    private java.math.BigDecimal distanceKm;

    @Column(name = "estimated_duration_minutes")
    private Integer estimatedDurationMinutes;

    @Column(name = "commute_mode")
    @Enumerated(EnumType.STRING)
    private UserHealthProfile.CommuteMode commuteMode;

    @Column(name = "morning_commute_start")
    private LocalTime morningCommuteStart;

    @Column(name = "morning_commute_end")
    private LocalTime morningCommuteEnd;

    @Column(name = "evening_commute_start")
    private LocalTime eveningCommuteStart;

    @Column(name = "evening_commute_end")
    private LocalTime eveningCommuteEnd;

    @Column(name = "work_days")
    private String workDays;

    @Column(name = "is_preferred")
    private Boolean isPreferred;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "avoid_segments", columnDefinition = "TEXT")
    private String avoidSegments;

    @Column(name = "nearby_pharmacies", columnDefinition = "TEXT")
    private String nearbyPharmacies;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isPreferred == null) isPreferred = false;
        if (isActive == null) isActive = true;
        if (workDays == null) workDays = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum RouteType {
        MORNING_COMMUTE("上班路线"),
        EVENING_COMMUTE("下班路线"),
        ROUND_TRIP("往返路线"),
        CUSTOM("自定义路线");

        private final String description;

        RouteType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
