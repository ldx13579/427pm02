package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "hospital_outpatient_data", indexes = {
    @Index(name = "idx_hospital_code", columnList = "hospital_code"),
    @Index(name = "idx_record_date", columnList = "record_date"),
    @Index(name = "idx_department", columnList = "department")
})
public class HospitalOutpatientData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hospital_code")
    private String hospitalCode;

    @Column(name = "hospital_name")
    private String hospitalName;

    @Column(name = "hospital_level")
    private String hospitalLevel;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @Column(name = "department")
    @Enumerated(EnumType.STRING)
    private Department department;

    @Column(name = "total_patients")
    private Integer totalPatients;

    @Column(name = "respiratory_patients")
    private Integer respiratoryPatients;

    @Column(name = "allergy_patients")
    private Integer allergyPatients;

    @Column(name = "asthma_patients")
    private Integer asthmaPatients;

    @Column(name = "copd_patients")
    private Integer copdPatients;

    @Column(name = "pneumonia_patients")
    private Integer pneumoniaPatients;

    @Column(name = "cardiovascular_patients")
    private Integer cardiovascularPatients;

    @Column(name = "pediatric_patients")
    private Integer pediatricPatients;

    @Column(name = "emergency_patients")
    private Integer emergencyPatients;

    @Column(name = "admission_patients")
    private Integer admissionPatients;

    @Column(name = "average_wait_time_minutes")
    private Integer averageWaitTimeMinutes;

    @Column(name = "average_treatment_time_minutes")
    private Integer averageTreatmentTimeMinutes;

    @Column(name = "respiratory_ratio", precision = 5, scale = 2)
    private BigDecimal respiratoryRatio;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (totalPatients != null && totalPatients > 0 && respiratoryPatients != null) {
            respiratoryRatio = BigDecimal.valueOf(respiratoryPatients)
                    .divide(BigDecimal.valueOf(totalPatients), 4, java.math.RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
        if (totalPatients != null && totalPatients > 0 && respiratoryPatients != null) {
            respiratoryRatio = BigDecimal.valueOf(respiratoryPatients)
                    .divide(BigDecimal.valueOf(totalPatients), 4, java.math.RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }
    }

    public enum Department {
        RESPIRATORY("呼吸内科"),
        CARDIOLOGY("心血管内科"),
        PEDIATRICS("儿科"),
        EMERGENCY("急诊科"),
        ALLERGY("变态反应科"),
        INTERNAL_MEDICINE("内科"),
        OTHER("其他");

        private final String description;

        Department(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
