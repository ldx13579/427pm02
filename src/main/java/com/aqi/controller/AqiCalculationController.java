package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.dto.AqiCalculationRequest;
import com.aqi.dto.AqiCalculationResult;
import com.aqi.model.AirQualityRecord;
import com.aqi.model.PollutantType;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.service.AqiCalculationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/aqi")
@CrossOrigin(origins = "*")
public class AqiCalculationController {

    @Autowired
    private AqiCalculationService aqiCalculationService;

    @Autowired
    private AirQualityRecordRepository airQualityRecordRepository;

    @PostMapping("/calculate")
    public ApiResponse<AqiCalculationResult> calculateAqi(@Valid @RequestBody AqiCalculationRequest request) {
        AqiCalculationResult result = aqiCalculationService.calculateFromConcentrations(
                request.getPm2_5(),
                request.getPm10(),
                request.getSo2(),
                request.getNo2(),
                request.getCo(),
                request.getO3()
        );
        return ApiResponse.success(result);
    }

    @GetMapping("/calculate")
    public ApiResponse<AqiCalculationResult> calculateAqiByParams(
            @RequestParam(required = false) BigDecimal pm2_5,
            @RequestParam(required = false) BigDecimal pm10,
            @RequestParam(required = false) BigDecimal so2,
            @RequestParam(required = false) BigDecimal no2,
            @RequestParam(required = false) BigDecimal co,
            @RequestParam(required = false) BigDecimal o3
    ) {
        AqiCalculationResult result = aqiCalculationService.calculateFromConcentrations(
                pm2_5, pm10, so2, no2, co, o3
        );
        return ApiResponse.success(result);
    }

    @GetMapping("/station/{stationCode}")
    public ApiResponse<AqiCalculationResult> getLatestByStation(
            @PathVariable String stationCode
    ) {
        var recordOpt = airQualityRecordRepository.findFirstByStationCodeOrderByRecordTimeDesc(stationCode);
        if (recordOpt.isEmpty()) {
            return ApiResponse.error(404, "未找到该监测点的空气质量数据");
        }
        
        AirQualityRecord record = recordOpt.get();
        AqiCalculationResult result = new AqiCalculationResult();
        result.setAqi(record.getAqi());
        result.setAirQualityLevel(record.getAirQualityLevel());
        result.setPrimaryPollutant(record.getPrimaryPollutant());
        
        Map<PollutantType, BigDecimal> concentrations = new HashMap<>();
        concentrations.put(PollutantType.PM2_5, record.getPm2_5());
        concentrations.put(PollutantType.PM10, record.getPm10());
        concentrations.put(PollutantType.SO2, record.getSo2());
        concentrations.put(PollutantType.NO2, record.getNo2());
        concentrations.put(PollutantType.CO, record.getCo());
        concentrations.put(PollutantType.O3, record.getO3());
        result.setConcentrationMap(concentrations);
        
        if (record.getAirQualityLevel() != null) {
            result.setHealthAdvice(record.getAirQualityLevel().getHealthAdvice());
            result.setLevelColor(record.getAirQualityLevel().getColor());
        }
        
        return ApiResponse.success(result);
    }

    @GetMapping("/history")
    public ApiResponse<List<AirQualityRecord>> getHistory(
            @RequestParam String stationCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        List<AirQualityRecord> records = airQualityRecordRepository
                .findByStationCodeAndRecordTimeBetween(stationCode, startTime, endTime);
        return ApiResponse.success(records);
    }

    @GetMapping("/city/{cityCode}/history")
    public ApiResponse<List<AirQualityRecord>> getCityHistory(
            @PathVariable String cityCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        List<AirQualityRecord> records = airQualityRecordRepository
                .findByCityCodeAndRecordTimeBetween(cityCode, startTime, endTime);
        return ApiResponse.success(records);
    }

    @GetMapping("/region/{regionCode}/history")
    public ApiResponse<List<AirQualityRecord>> getRegionHistory(
            @PathVariable String regionCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        List<AirQualityRecord> records = airQualityRecordRepository
                .findByRegionCodeAndRecordTimeBetween(regionCode, startTime, endTime);
        return ApiResponse.success(records);
    }
}
