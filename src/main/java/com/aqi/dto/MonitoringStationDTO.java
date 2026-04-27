package com.aqi.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MonitoringStationDTO {
    private Long id;
    private String code;
    private String name;
    private String address;
    private Double latitude;
    private Double longitude;
    private String regionCode;
    private String regionName;
    private String cityCode;
    private String cityName;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
