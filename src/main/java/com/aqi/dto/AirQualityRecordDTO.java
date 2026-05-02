package com.aqi.dto;

import com.aqi.model.AirQualityLevel;
import com.aqi.model.PollutantType;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AirQualityRecordDTO {
    private Long id;
    private String stationCode;
    private String stationName;
    private String regionCode;
    private String regionName;
    private String cityCode;
    private String cityName;
    private LocalDateTime recordTime;
    private BigDecimal pm2_5;
    private BigDecimal pm10;
    private BigDecimal so2;
    private BigDecimal no2;
    private BigDecimal co;
    private BigDecimal o3;
    private Integer aqi;
    private PollutantType primaryPollutant;
    private AirQualityLevel airQualityLevel;
    private String airQualityLevelName;
    private String levelColor;
    private String healthAdvice;
}
