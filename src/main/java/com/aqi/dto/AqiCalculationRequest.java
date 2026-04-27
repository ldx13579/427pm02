package com.aqi.dto;

import jakarta.validation.constraints.DecimalMin;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class AqiCalculationRequest {
    
    @DecimalMin(value = "0.0", message = "PM2.5 浓度不能为负数")
    private BigDecimal pm2_5;
    
    @DecimalMin(value = "0.0", message = "PM10 浓度不能为负数")
    private BigDecimal pm10;
    
    @DecimalMin(value = "0.0", message = "SO2 浓度不能为负数")
    private BigDecimal so2;
    
    @DecimalMin(value = "0.0", message = "NO2 浓度不能为负数")
    private BigDecimal no2;
    
    @DecimalMin(value = "0.0", message = "CO 浓度不能为负数")
    private BigDecimal co;
    
    @DecimalMin(value = "0.0", message = "O3 浓度不能为负数")
    private BigDecimal o3;
    
    private String stationCode;
    private String regionCode;
}
