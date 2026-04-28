package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.dto.PageResult;
import com.aqi.model.HealthIntervention;
import com.aqi.service.HealthInterventionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Optional;

@Tag(name = "健康干预", description = "AQI与就诊量相关性分析、健康干预建议生成")
@RestController
@RequestMapping("/api/health-intervention")
public class HealthInterventionController {

    @Autowired
    private HealthInterventionService interventionService;

    @Operation(summary = "分析AQI与就诊量相关性", description = "计算AQI变化与医院呼吸科就诊量的滞后相关性")
    @GetMapping("/correlation")
    public ApiResponse<HealthInterventionService.CorrelationAnalysisResult> analyzeCorrelation(
            @Parameter(description = "区域编码") @RequestParam String regionCode,
            @Parameter(description = "分析开始日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "分析结束日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        HealthInterventionService.CorrelationAnalysisResult result = 
            interventionService.analyzeAqiOutpatientCorrelation(regionCode, startDate, endDate);
        return ApiResponse.success(result);
    }

    @Operation(summary = "生成健康干预建议", description = "基于未来3天AQI预测，生成健康干预建议")
    @PostMapping("/generate")
    public ApiResponse<HealthIntervention> generateIntervention(
            @Parameter(description = "区域编码") @RequestParam String regionCode
    ) {
        HealthIntervention intervention = interventionService.generateHealthIntervention(regionCode);
        return ApiResponse.success(intervention, "健康干预建议已生成");
    }

    @Operation(summary = "获取历史干预建议", description = "分页查询健康干预建议的历史记录")
    @GetMapping("/history")
    public ApiResponse<PageResult<HealthIntervention>> getInterventionHistory(
            @Parameter(description = "区域编码") @RequestParam(required = false) String regionCode,
            @Parameter(description = "开始日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "页码，从1开始") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size
    ) {
        Page<HealthIntervention> pageData = interventionService.getInterventionHistory(
            regionCode, startDate, endDate, page, size
        );
        
        PageResult<HealthIntervention> result = new PageResult<>();
        result.setContent(pageData.getContent());
        result.setTotalElements(pageData.getTotalElements());
        result.setTotalPages(pageData.getTotalPages());
        result.setCurrentPage(page);
        result.setSize(size);
        
        return ApiResponse.success(result);
    }

    @Operation(summary = "获取最新干预建议", description = "获取指定区域最新的健康干预建议")
    @GetMapping("/latest")
    public ApiResponse<HealthIntervention> getLatestIntervention(
            @Parameter(description = "区域编码") @RequestParam String regionCode
    ) {
        Optional<HealthIntervention> intervention = interventionService.getLatestIntervention(regionCode);
        return intervention
            .map(ApiResponse::success)
            .orElseGet(() -> ApiResponse.error("该区域暂无干预建议记录"));
    }

    @Operation(summary = "标记干预建议已通知", description = "标记健康干预建议已发送给相关人群")
    @PostMapping("/{id}/mark-notified")
    public ApiResponse<HealthIntervention> markAsNotified(
            @Parameter(description = "干预记录ID") @PathVariable Long id
    ) {
        try {
            HealthIntervention updated = interventionService.markAsNotified(id);
            return ApiResponse.success(updated, "已标记为已通知");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }
}
