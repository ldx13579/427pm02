package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Data
@Entity
@Table(name = "user_health_profiles", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id", unique = true)
})
public class UserHealthProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", unique = true, nullable = false)
    private String userId;

    @Column(name = "user_name")
    private String userName;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(name = "email")
    private String email;

    @Column(name = "gender")
    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "age")
    private Integer age;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "address")
    private String address;

    @Column(name = "work_address")
    private String workAddress;

    @Column(name = "home_latitude")
    private Double homeLatitude;

    @Column(name = "home_longitude")
    private Double homeLongitude;

    @Column(name = "work_latitude")
    private Double workLatitude;

    @Column(name = "work_longitude")
    private Double workLongitude;

    @Column(name = "has_respiratory_disease")
    private Boolean hasRespiratoryDisease;

    @Column(name = "respiratory_diseases")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_respiratory_diseases", joinColumns = @JoinColumn(name = "profile_id"))
    @Enumerated(EnumType.STRING)
    private Set<RespiratoryDisease> respiratoryDiseases;

    @Column(name = "has_allergy")
    private Boolean hasAllergy;

    @Column(name = "allergy_types")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_allergy_types", joinColumns = @JoinColumn(name = "profile_id"))
    @Enumerated(EnumType.STRING)
    private Set<AllergyType> allergyTypes;

    @Column(name = "allergy_season_start_month")
    private Integer allergySeasonStartMonth;

    @Column(name = "allergy_season_end_month")
    private Integer allergySeasonEndMonth;

    @Column(name = "smoking_status")
    @Enumerated(EnumType.STRING)
    private SmokingStatus smokingStatus;

    @Column(name = "exercise_frequency")
    @Enumerated(EnumType.STRING)
    private ExerciseFrequency exerciseFrequency;

    @Column(name = "mask_sensitivity_level")
    @Enumerated(EnumType.STRING)
    private MaskSensitivityLevel maskSensitivityLevel;

    @Column(name = "commute_mode")
    @Enumerated(EnumType.STRING)
    private CommuteMode commuteMode;

    @Column(name = "commute_route", length = 500)
    private String commuteRoute;

    @Column(name = "commute_start_time")
    private String commuteStartTime;

    @Column(name = "commute_end_time")
    private String commuteEndTime;

    @Column(name = "preferred_outdoor_hours")
    private String preferredOutdoorHours;

    @Column(name = "mask_threshold_aqi")
    private Integer maskThresholdAqi;

    @Column(name = "notification_enabled")
    private Boolean notificationEnabled;

    @Column(name = "last_modified_at")
    private LocalDateTime lastModifiedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (hasRespiratoryDisease == null) hasRespiratoryDisease = false;
        if (hasAllergy == null) hasAllergy = false;
        if (notificationEnabled == null) notificationEnabled = true;
        if (maskThresholdAqi == null) maskThresholdAqi = 100;
        if (maskSensitivityLevel == null) maskSensitivityLevel = MaskSensitivityLevel.NORMAL;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        lastModifiedAt = LocalDateTime.now();
    }

    public enum Gender {
        MALE("男"),
        FEMALE("女"),
        UNKNOWN("未知");

        private final String description;

        Gender(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum RespiratoryDisease {
        ASTHMA("哮喘"),
        COPD("慢性阻塞性肺疾病(COPD)"),
        BRONCHITIS("支气管炎"),
        EMPHYSEMA("肺气肿"),
        PULMONARY_FIBROSIS("肺纤维化"),
        SINUSITIS("鼻窦炎"),
        RHINITIS("鼻炎"),
        OTHER("其他呼吸道疾病");

        private final String description;

        RespiratoryDisease(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum AllergyType {
        POLLEN("花粉过敏"),
        DUST_MITE("尘螨过敏"),
        ANIMAL("动物毛发过敏"),
        MOLD("霉菌过敏"),
        FOOD("食物过敏"),
        DRUG("药物过敏"),
        OTHER("其他过敏");

        private final String description;

        AllergyType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum SmokingStatus {
        NEVER_SMOKER("从不吸烟"),
        FORMER_SMOKER("已戒烟"),
        LIGHT_SMOKER("轻度吸烟"),
        HEAVY_SMOKER("重度吸烟");

        private final String description;

        SmokingStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum ExerciseFrequency {
        NEVER("从不"),
        RARELY("偶尔"),
        OCCASIONAL("每周1-2次"),
        REGULAR("每周3-5次"),
        DAILY("每天");

        private final String description;

        ExerciseFrequency(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum MaskSensitivityLevel {
        LOW("低敏感度"),
        NORMAL("正常敏感度"),
        HIGH("高敏感度"),
        VERY_HIGH("极高敏感度");

        private final String description;

        MaskSensitivityLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum CommuteMode {
        WALK("步行"),
        BICYCLE("自行车"),
        PUBLIC_TRANSIT("公共交通"),
        PRIVATE_CAR("私家车"),
        MOTORCYCLE("摩托车"),
        OTHER("其他");

        private final String description;

        CommuteMode(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
