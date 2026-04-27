package com.aqi.service;

import com.aqi.config.PollutantLimits;
import com.aqi.dto.AqiCalculationResult;
import com.aqi.model.AirQualityLevel;
import com.aqi.model.PollutantType;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@Service
public class AqiCalculationService {
    
    public AqiCalculationResult calculateAqi(Map<PollutantType, BigDecimal> concentrations) {
        AqiCalculationResult result = new AqiCalculationResult();
        result.setConcentrationMap(concentrations);
        
        Map<PollutantType, Integer> iaqiMap = new HashMap<>();
        int maxIaqi = 0;
        PollutantType primaryPollutant = null;
        
        for (PollutantType type : PollutantType.values()) {
            BigDecimal concentration = concentrations.get(type);
            if (concentration == null) {
                continue;
            }
            
            int iaqi = calculateIaqi(type, concentration);
            iaqiMap.put(type, iaqi);
            
            if (iaqi > maxIaqi) {
                maxIaqi = iaqi;
                primaryPollutant = type;
            }
        }
        
        result.setIaqiMap(iaqiMap);
        result.setAqi(maxIaqi);
        
        AirQualityLevel level = AirQualityLevel.fromAqi(maxIaqi);
        result.setAirQualityLevel(level);
        result.setHealthAdvice(level.getHealthAdvice());
        result.setLevelColor(level.getColor());
        
        if (maxIaqi > 50 && primaryPollutant != null) {
            result.setPrimaryPollutant(primaryPollutant);
        }
        
        return result;
    }
    
    public int calculateIaqi(PollutantType type, BigDecimal concentration) {
        if (concentration == null || concentration.compareTo(BigDecimal.ZERO) < 0) {
            return 0;
        }
        
        var limits = PollutantLimits.getLimits(type);
        
        for (var limit : limits) {
            if (concentration.compareTo(limit.bpHigh()) <= 0) {
                return calculateIaqiValue(
                    concentration,
                    limit.bpLow(),
                    limit.bpHigh(),
                    limit.iaqiLow(),
                    limit.iaqiHigh()
                );
            }
        }
        
        var lastLimit = limits.get(limits.size() - 1);
        return lastLimit.iaqiHigh();
    }
    
    private int calculateIaqiValue(
            BigDecimal c,
            BigDecimal bpLow,
            BigDecimal bpHigh,
            int iaqiLow,
            int iaqiHigh
    ) {
        if (bpHigh.compareTo(bpLow) == 0) {
            return iaqiLow;
        }
        
        BigDecimal iaqiRange = BigDecimal.valueOf(iaqiHigh - iaqiLow);
        BigDecimal bpRange = bpHigh.subtract(bpLow);
        BigDecimal cOffset = c.subtract(bpLow);
        
        BigDecimal iaqi = iaqiRange
                .multiply(cOffset)
                .divide(bpRange, 4, RoundingMode.HALF_UP)
                .add(BigDecimal.valueOf(iaqiLow));
        
        return iaqi.setScale(0, RoundingMode.HALF_UP).intValue();
    }
    
    public AqiCalculationResult calculateFromConcentrations(
            BigDecimal pm2_5,
            BigDecimal pm10,
            BigDecimal so2,
            BigDecimal no2,
            BigDecimal co,
            BigDecimal o3
    ) {
        Map<PollutantType, BigDecimal> concentrations = new HashMap<>();
        
        if (pm2_5 != null) concentrations.put(PollutantType.PM2_5, pm2_5);
        if (pm10 != null) concentrations.put(PollutantType.PM10, pm10);
        if (so2 != null) concentrations.put(PollutantType.SO2, so2);
        if (no2 != null) concentrations.put(PollutantType.NO2, no2);
        if (co != null) concentrations.put(PollutantType.CO, co);
        if (o3 != null) concentrations.put(PollutantType.O3, o3);
        
        return calculateAqi(concentrations);
    }
}
