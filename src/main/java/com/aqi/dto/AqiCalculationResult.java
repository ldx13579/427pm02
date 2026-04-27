package com.aqi.dto;

import com.aqi.model.AirQualityLevel;
import com.aqi.model.PollutantType;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Map;

@Data
public class AqiCalculationResult {
    private Integer aqi;
    private AirQualityLevel airQualityLevel;
    private PollutantType primaryPollutant;
    private Map<PollutantType, Integer> iaqiMap;
    private Map<PollutantType, BigDecimal> concentrationMap;
    private String healthAdvice;
    private String levelColor;
}
