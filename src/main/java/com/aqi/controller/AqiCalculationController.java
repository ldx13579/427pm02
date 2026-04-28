package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.dto.AqiCalculationRequest;
import com.aqi.dto.AqiCalculationResult;
import com.aqi.dto.AirQualityRecordDTO;
import com.aqi.dto.PageResult;
import com.aqi.mapper.AirQualityRecordMapper;
import com.aqi.model.AirQualityLevel;
import com.aqi.model.AirQualityRecord;
import com.aqi.model.PollutantType;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.service.AqiCalculationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

    @Autowired
    private AirQualityRecordMapper airQualityRecordMapper;

    @PostMapping("/calculate")
    public ApiResponse<AqiCalculationResult> calculateAqi(@Valid @RequestBody AqiCalculationRequest request) {
        boolean hasAnyConcentration = request.getPm2_5() != null
                || request.getPm10() != null
                || request.getSo2() != null
                || request.getNo2() != null
                || request.getCo() != null
                || request.getO3() != null;
        
        if (!hasAnyConcentration) {
            return ApiResponse.error(400, "至少需要传入一种污染物浓度参数");
        }
        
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

    @GetMapping("/station/{stationCode}")
    public ApiResponse<AirQualityRecordDTO> getLatestByStation(
            @PathVariable String stationCode
    ) {
        var recordOpt = airQualityRecordRepository.findFirstByStationCodeOrderByRecordTimeDesc(stationCode);
        if (recordOpt.isEmpty()) {
            return ApiResponse.error(404, "未找到该监测点的空气质量数据");
        }
        
        AirQualityRecord record = recordOpt.get();
        AirQualityRecordDTO dto = airQualityRecordMapper.toDTO(record);
        
        return ApiResponse.success(dto);
    }

    @GetMapping("/history")
    public ApiResponse<PageResult<AirQualityRecordDTO>> getHistory(
            @RequestParam(required = false) String stationCode,
            @RequestParam(required = false) String cityCode,
            @RequestParam(required = false) String regionCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int queryTypeCount = 0;
        if (stationCode != null && !stationCode.isEmpty()) queryTypeCount++;
        if (cityCode != null && !cityCode.isEmpty()) queryTypeCount++;
        if (regionCode != null && !regionCode.isEmpty()) queryTypeCount++;
        
        if (queryTypeCount == 0) {
            return ApiResponse.error(400, "必须指定 stationCode、cityCode 或 regionCode 中的一个");
        }
        if (queryTypeCount > 1) {
            return ApiResponse.error(400, "只能指定 stationCode、cityCode 或 regionCode 中的一个");
        }
        
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("recordTime").ascending());
        Page<AirQualityRecord> recordPage;
        
        if (stationCode != null && !stationCode.isEmpty()) {
            recordPage = airQualityRecordRepository.findByStationCodeAndRecordTimeBetween(
                    stationCode, startTime, endTime, pageable);
        } else if (cityCode != null && !cityCode.isEmpty()) {
            recordPage = airQualityRecordRepository.findByCityCodeAndRecordTimeBetween(
                    cityCode, startTime, endTime, pageable);
        } else {
            recordPage = airQualityRecordRepository.findByRegionCodeAndRecordTimeBetween(
                    regionCode, startTime, endTime, pageable);
        }
        
        List<AirQualityRecordDTO> dtoList = airQualityRecordMapper.toDTOList(recordPage.getContent());
        
        PageResult<AirQualityRecordDTO> pageResult = PageResult.of(
                dtoList,
                recordPage.getTotalElements(),
                recordPage.getNumber() + 1,
                recordPage.getSize()
        );
        
        return ApiResponse.success(pageResult);
    }
}
