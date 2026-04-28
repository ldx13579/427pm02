package com.aqi.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Set;

@Data
@Entity
@Table(name = "enterprise_info")
public class EnterpriseInfo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "enterprise_code", unique = true, nullable = false)
    private String enterpriseCode;

    @Column(name = "enterprise_name", nullable = false)
    private String enterpriseName;

    @Column(name = "legal_person")
    private String legalPerson;

    @Column(name = "business_license")
    private String businessLicense;

    @Column(name = "industry_type")
    private String industryType;

    @Column(name = "industry_category")
    @Enumerated(EnumType.STRING)
    private IndustryCategory industryCategory;

    @Column(name = "region_code")
    private String regionCode;

    @Column(name = "region_name")
    private String regionName;

    @Column(name = "address", length = 500)
    private String address;

    private Double latitude;

    private Double longitude;

    @Column(name = "emission_type")
    @Enumerated(EnumType.STRING)
    private EmissionType emissionType;

    @Column(name = "is_key_monitor")
    private Boolean isKeyMonitor;

    @Column(name = "monitor_level")
    private String monitorLevel;

    @Column(name = "annual_emission_co2", precision = 12, scale = 2)
    private java.math.BigDecimal annualEmissionCo2;

    @Column(name = "annual_emission_so2", precision = 12, scale = 2)
    private java.math.BigDecimal annualEmissionSo2;

    @Column(name = "annual_emission_nox", precision = 12, scale = 2)
    private java.math.BigDecimal annualEmissionNox;

    @Column(name = "annual_emission_pm", precision = 12, scale = 2)
    private java.math.BigDecimal annualEmissionPm;

    @Column(name = "annual_emission_voc", precision = 12, scale = 2)
    private java.math.BigDecimal annualEmissionVoc;

    @Column(name = "compliance_rate", precision = 5, scale = 2)
    private java.math.BigDecimal complianceRate;

    @Column(name = "violation_count")
    private Integer violationCount;

    @Column(name = "last_violation_date")
    private LocalDateTime lastViolationDate;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private EnterpriseStatus status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isKeyMonitor == null) isKeyMonitor = false;
        if (status == null) status = EnterpriseStatus.ACTIVE;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum IndustryCategory {
        HEAVY_INDUSTRY("重工业"),
        CHEMICAL("化工"),
        METALLURGY("冶金"),
        POWER("电力"),
        BUILDING_MATERIALS("建材"),
        MANUFACTURING("制造业"),
        MINING("采矿"),
        TRANSPORTATION("交通运输"),
        OTHER("其他");

        private final String description;

        IndustryCategory(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum EmissionType {
        POINT_SOURCE("点源"),
        LINE_SOURCE("线源"),
        AREA_SOURCE("面源"),
        MOBILE_SOURCE("移动源");

        private final String description;

        EmissionType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum EnterpriseStatus {
        ACTIVE("正常运营"),
        SUSPENDED("停产"),
        CLOSED("关闭"),
        RECTIFICATION("整改中");

        private final String description;

        EnterpriseStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
