package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.dto.PageResult;
import com.aqi.model.PollutionSourceAnalysis;
import com.aqi.model.TrajectoryHeatmap;
import com.aqi.model.AnalysisReport;
import com.aqi.service.BackwardTrajectoryService;
import com.aqi.service.PollutionSourceAnalysisService;
import com.aqi.service.TrajectoryHeatmapService;
import com.aqi.service.ReportExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "污染来源分析", description = "反向轨迹模型、污染来源推演、执法辅助")
@RestController
@RequestMapping("/api/pollution-analysis")
public class PollutionSourceAnalysisController {

    @Autowired
    private PollutionSourceAnalysisService analysisService;

    @Autowired
    private BackwardTrajectoryService backwardTrajectoryService;

    @Autowired
    private TrajectoryHeatmapService trajectoryHeatmapService;

    @Autowired
    private ReportExportService reportExportService;

    @Operation(summary = "触发污染来源分析", description = "当监测点AQI爆表时，触发反向轨迹模型分析污染来源")
    @PostMapping("/analyze")
    public ApiResponse<PollutionSourceAnalysis> analyzePollutionSource(
            @Parameter(description = "监测点编码") @RequestParam String stationCode,
            @Parameter(description = "分析时间（可选，默认使用最新数据时间）")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime analysisTime
    ) {
        try {
            PollutionSourceAnalysis analysis = analysisService.analyzePollutionSource(stationCode, analysisTime);
            return ApiResponse.success(analysis, "污染来源分析完成");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @Operation(summary = "获取反向轨迹计算结果", description = "直接调用反向轨迹模型获取详细轨迹点数据")
    @GetMapping("/trajectory")
    public ApiResponse<BackwardTrajectoryService.TrajectoryResult> calculateTrajectory(
            @Parameter(description = "监测点编码") @RequestParam String stationCode,
            @Parameter(description = "分析时间（可选）")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime analysisTime,
            @Parameter(description = "反向推演小时数，默认24小时")
            @RequestParam(required = false, defaultValue = "24") Integer backwardHours
    ) {
        try {
            LocalDateTime time = analysisTime != null ? analysisTime : LocalDateTime.now();
            BackwardTrajectoryService.TrajectoryResult result = 
                backwardTrajectoryService.calculateBackwardTrajectory(stationCode, time, backwardHours);
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @Operation(summary = "获取分析历史记录", description = "分页查询污染来源分析的历史记录")
    @GetMapping("/history")
    public ApiResponse<PageResult<PollutionSourceAnalysis>> getAnalysisHistory(
            @Parameter(description = "区域编码") @RequestParam(required = false) String regionCode,
            @Parameter(description = "监测点编码") @RequestParam(required = false) String stationCode,
            @Parameter(description = "开始时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @Parameter(description = "结束时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @Parameter(description = "页码，从1开始") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size
    ) {
        Page<PollutionSourceAnalysis> pageData = analysisService.getAnalysisHistory(
            regionCode, stationCode, startTime, endTime, page, size
        );
        
        PageResult<PollutionSourceAnalysis> result = new PageResult<>();
        result.setContent(pageData.getContent());
        result.setTotalElements(pageData.getTotalElements());
        result.setTotalPages(pageData.getTotalPages());
        result.setCurrentPage(page);
        result.setSize(size);
        
        return ApiResponse.success(result);
    }

    @Operation(summary = "获取分析详情", description = "根据ID获取单个分析记录的详细信息")
    @GetMapping("/{id}")
    public ApiResponse<PollutionSourceAnalysis> getAnalysisById(
            @Parameter(description = "分析记录ID") @PathVariable Long id
    ) {
        return analysisService.getAnalysisById(id)
            .map(analysis -> ApiResponse.success(analysis))
            .orElse(ApiResponse.error("分析记录不存在"));
    }

    @Operation(summary = "获取执法案件列表", description = "获取建议执法的分析记录，按优先级排序")
    @GetMapping("/law-enforcement-cases")
    public ApiResponse<List<PollutionSourceAnalysis>> getLawEnforcementCases(
            @Parameter(description = "区域编码") @RequestParam String regionCode,
            @Parameter(description = "开始时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @Parameter(description = "结束时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        List<PollutionSourceAnalysis> cases = analysisService.getLawEnforcementCases(
            regionCode, startTime, endTime
        );
        return ApiResponse.success(cases);
    }

    @Operation(summary = "更新核查状态", description = "标记分析记录的核查状态，支持添加备注")
    @PostMapping("/{id}/verify")
    public ApiResponse<PollutionSourceAnalysis> updateVerificationStatus(
            @Parameter(description = "分析记录ID") @PathVariable Long id,
            @Parameter(description = "核查状态") @RequestParam PollutionSourceAnalysis.VerificationStatus status,
            @Parameter(description = "核查备注") @RequestParam(required = false) String notes,
            @Parameter(description = "核查人员") @RequestParam(required = false) String verifiedBy
    ) {
        try {
            PollutionSourceAnalysis updated = analysisService.updateVerificationStatus(
                id, status, notes, verifiedBy
            );
            return ApiResponse.success(updated, "核查状态已更新");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @Operation(summary = "生成轨迹热图", description = "基于反向轨迹数据生成概率热图，圈出可能的污染源区域")
    @PostMapping("/heatmap/generate")
    public ApiResponse<TrajectoryHeatmap> generateHeatmap(
            @Parameter(description = "监测点编码") @RequestParam String stationCode,
            @Parameter(description = "分析时间（可选）")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime analysisTime,
            @Parameter(description = "反向推演小时数，默认24小时")
            @RequestParam(required = false, defaultValue = "24") Integer backwardHours
    ) {
        try {
            LocalDateTime time = analysisTime != null ? analysisTime : LocalDateTime.now();
            TrajectoryHeatmap heatmap = trajectoryHeatmapService.generateHeatmap(
                stationCode, time, backwardHours
            );
            return ApiResponse.success(heatmap, "轨迹热图生成完成");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @Operation(summary = "获取热图历史记录", description = "分页查询轨迹热图的历史记录")
    @GetMapping("/heatmap/history")
    public ApiResponse<PageResult<TrajectoryHeatmap>> getHeatmapHistory(
            @Parameter(description = "区域编码") @RequestParam(required = false) String regionCode,
            @Parameter(description = "监测点编码") @RequestParam(required = false) String stationCode,
            @Parameter(description = "开始时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @Parameter(description = "结束时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @Parameter(description = "页码，从1开始") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size
    ) {
        Page<TrajectoryHeatmap> pageData = trajectoryHeatmapService.getHeatmapHistory(
            regionCode, stationCode, startTime, endTime, page, size
        );
        
        PageResult<TrajectoryHeatmap> result = new PageResult<>();
        result.setContent(pageData.getContent());
        result.setTotalElements(pageData.getTotalElements());
        result.setTotalPages(pageData.getTotalPages());
        result.setCurrentPage(page);
        result.setSize(size);
        
        return ApiResponse.success(result);
    }

    @Operation(summary = "获取热图详情", description = "根据ID获取单个热图记录的详细信息")
    @GetMapping("/heatmap/{id}")
    public ApiResponse<TrajectoryHeatmap> getHeatmapById(
            @Parameter(description = "热图记录ID") @PathVariable Long id
    ) {
        return trajectoryHeatmapService.getHeatmapById(id)
            .map(heatmap -> ApiResponse.success(heatmap))
            .orElse(ApiResponse.error("热图记录不存在"));
    }

    @Operation(summary = "生成分析报告", description = "基于污染来源分析结果生成完整的执法辅助报告")
    @PostMapping("/report/generate")
    public ApiResponse<AnalysisReport> generateReport(
            @Parameter(description = "监测点编码") @RequestParam String stationCode,
            @Parameter(description = "分析时间（可选）")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime analysisTime,
            @Parameter(description = "报告格式：HTML 或 TEXT")
            @RequestParam(required = false, defaultValue = "HTML") AnalysisReport.ReportFormat format
    ) {
        try {
            LocalDateTime time = analysisTime != null ? analysisTime : LocalDateTime.now();
            AnalysisReport report = reportExportService.generateReport(stationCode, time, format);
            return ApiResponse.success(report, "分析报告生成完成");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @Operation(summary = "导出报告为HTML", description = "根据报告ID导出HTML格式的报告")
    @GetMapping("/report/{id}/html")
    public ResponseEntity<String> exportReportAsHtml(
            @Parameter(description = "报告记录ID") @PathVariable Long id
    ) {
        return reportExportService.getReportById(id)
            .map(report -> {
                String htmlContent = reportExportService.exportReportAsHtml(report);
                return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "attachment; filename=\"report_" + report.getReportCode() + ".html\"")
                    .body(htmlContent);
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "导出报告为文本", description = "根据报告ID导出纯文本格式的报告")
    @GetMapping("/report/{id}/text")
    public ResponseEntity<String> exportReportAsText(
            @Parameter(description = "报告记录ID") @PathVariable Long id
    ) {
        return reportExportService.getReportById(id)
            .map(report -> {
                String textContent = reportExportService.exportReportAsText(report);
                return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_PLAIN)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                        "attachment; filename=\"report_" + report.getReportCode() + ".txt\"")
                    .body(textContent);
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "获取报告历史记录", description = "分页查询分析报告的历史记录")
    @GetMapping("/report/history")
    public ApiResponse<PageResult<AnalysisReport>> getReportHistory(
            @Parameter(description = "区域编码") @RequestParam(required = false) String regionCode,
            @Parameter(description = "监测点编码") @RequestParam(required = false) String stationCode,
            @Parameter(description = "开始日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "页码，从1开始") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size
    ) {
        Page<AnalysisReport> pageData = reportExportService.getReportHistory(
            regionCode, stationCode, startDate, endDate, page, size
        );
        
        PageResult<AnalysisReport> result = new PageResult<>();
        result.setContent(pageData.getContent());
        result.setTotalElements(pageData.getTotalElements());
        result.setTotalPages(pageData.getTotalPages());
        result.setCurrentPage(page);
        result.setSize(size);
        
        return ApiResponse.success(result);
    }

    @Operation(summary = "获取报告详情", description = "根据ID获取单个报告记录的详细信息")
    @GetMapping("/report/{id}")
    public ApiResponse<AnalysisReport> getReportById(
            @Parameter(description = "报告记录ID") @PathVariable Long id
    ) {
        return reportExportService.getReportById(id)
            .map(report -> ApiResponse.success(report))
            .orElse(ApiResponse.error("报告记录不存在"));
    }
}
