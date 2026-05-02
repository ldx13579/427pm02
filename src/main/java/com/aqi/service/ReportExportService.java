package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.AnalysisReportRepository;
import com.aqi.repository.PollutionSourceAnalysisRepository;
import com.aqi.repository.TrajectoryHeatmapRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ReportExportService {

    @Autowired
    private AnalysisReportRepository reportRepository;

    @Autowired
    private PollutionSourceAnalysisRepository analysisRepository;

    @Autowired
    private TrajectoryHeatmapRepository heatmapRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Transactional
    public AnalysisReport generateReport(
            String stationCode,
            Long pollutionAnalysisId,
            AnalysisReport.ReportType reportType,
            String generatedBy
    ) {
        PollutionSourceAnalysis analysis = null;
        if (pollutionAnalysisId != null) {
            var analysisOpt = analysisRepository.findById(pollutionAnalysisId);
            if (analysisOpt.isPresent()) {
                analysis = analysisOpt.get();
            }
        }
        
        if (analysis == null && stationCode != null) {
            var analysisList = analysisRepository.findByStationCodeOrderByAnalysisTimeDesc(stationCode);
            if (!analysisList.isEmpty()) {
                analysis = analysisList.get(0);
            }
        }
        
        if (analysis == null) {
            throw new IllegalArgumentException("无法找到有效的污染来源分析数据");
        }
        
        AnalysisReport report = new AnalysisReport();
        report.setReportCode(generateReportCode());
        report.setReportType(reportType != null ? reportType : AnalysisReport.ReportType.POLLUTION_SOURCE);
        report.setStationCode(analysis.getStationCode());
        report.setStationName(analysis.getStationName());
        report.setRegionCode(analysis.getRegionCode());
        report.setRegionName(analysis.getRegionName());
        report.setReportDate(LocalDate.now());
        report.setAnalysisTime(analysis.getAnalysisTime());
        report.setTriggerAqi(analysis.getTriggerAqi());
        report.setTriggerPollutant(analysis.getTriggerPollutant());
        report.setAirQualityLevel(analysis.getAnalysisTime() != null ? 
            determineAirQualityLevel(analysis.getTriggerAqi()) : null);
        report.setBackwardTrajectoryHours(analysis.getBackwardTrajectoryHours());
        report.setPrimarySourceType(analysis.getSourceType());
        report.setPrimarySourceConfidence(analysis.getSourceConfidence());
        report.setSuspectedEnterpriseCount(analysis.getSuspectedEnterpriseCount());
        report.setLawEnforcementSuggested(analysis.getLawEnforcementSuggested());
        report.setLawEnforcementPriority(analysis.getLawEnforcementPriority());
        report.setGeneratedBy(generatedBy);
        report.setReportStatus(AnalysisReport.ReportStatus.DRAFT);
        
        report.setReportTitle(generateReportTitle(analysis, reportType));
        report.setReportSummary(generateReportSummary(analysis));
        report.setDetailedAnalysis(generateDetailedAnalysis(analysis));
        report.setRecommendations(generateRecommendations(analysis));
        
        return reportRepository.save(report);
    }

    public byte[] exportReportAsHtml(Long reportId) {
        var reportOpt = reportRepository.findById(reportId);
        if (reportOpt.isEmpty()) {
            throw new IllegalArgumentException("报告不存在");
        }
        
        AnalysisReport report = reportOpt.get();
        String html = generateHtmlReport(report);
        return html.getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportReportAsText(Long reportId) {
        var reportOpt = reportRepository.findById(reportId);
        if (reportOpt.isEmpty()) {
            throw new IllegalArgumentException("报告不存在");
        }
        
        AnalysisReport report = reportOpt.get();
        String text = generateTextReport(report);
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private String generateReportCode() {
        return "RPT_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + 
               "_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private AirQualityLevel determineAirQualityLevel(Integer aqi) {
        if (aqi == null) return null;
        if (aqi <= 50) return AirQualityLevel.EXCELLENT;
        if (aqi <= 100) return AirQualityLevel.GOOD;
        if (aqi <= 150) return AirQualityLevel.LIGHT_POLLUTION;
        if (aqi <= 200) return AirQualityLevel.MODERATE_POLLUTION;
        if (aqi <= 300) return AirQualityLevel.HEAVY_POLLUTION;
        return AirQualityLevel.SEVERE_POLLUTION;
    }

    private String generateReportTitle(PollutionSourceAnalysis analysis, AnalysisReport.ReportType type) {
        String typeText = type != null ? type.getDescription() : "污染来源分析报告";
        String stationName = analysis.getStationName() != null ? analysis.getStationName() : "未知监测点";
        return String.format("%s - %s - %s", 
            typeText, 
            stationName, 
            analysis.getAnalysisTime() != null ? 
                analysis.getAnalysisTime().format(DATE_FORMATTER) : LocalDate.now().format(DATE_FORMATTER)
        );
    }

    private String generateReportSummary(PollutionSourceAnalysis analysis) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("【报告摘要】\n\n");
        sb.append(String.format("监测点：%s (%s)\n", 
            analysis.getStationName() != null ? analysis.getStationName() : "未知",
            analysis.getStationCode() != null ? analysis.getStationCode() : "-"
        ));
        
        if (analysis.getTriggerAqi() != null) {
            sb.append(String.format("触发AQI：%d\n", analysis.getTriggerAqi()));
        }
        
        if (analysis.getTriggerPollutant() != null) {
            sb.append(String.format("首要污染物：%s\n", analysis.getTriggerPollutant().getDescription()));
        }
        
        if (analysis.getSourceType() != null) {
            sb.append(String.format("嫌疑源类型：%s\n", analysis.getSourceType().getDescription()));
        }
        
        if (analysis.getSourceConfidence() != null) {
            sb.append(String.format("置信度：%.1f%%\n", 
                analysis.getSourceConfidence().multiply(BigDecimal.valueOf(100))
                    .setScale(1, RoundingMode.HALF_UP).doubleValue()));
        }
        
        if (analysis.getLawEnforcementSuggested() != null) {
            sb.append(String.format("执法建议：%s\n", 
                analysis.getLawEnforcementSuggested() ? "建议执法" : "暂无需执法"));
        }
        
        if (analysis.getLawEnforcementPriority() != null) {
            sb.append(String.format("执法优先级：%s\n", 
                analysis.getLawEnforcementPriority().name()));
        }
        
        return sb.toString();
    }

    private String generateDetailedAnalysis(PollutionSourceAnalysis analysis) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("【详细分析】\n\n");
        
        sb.append("=== 基本信息 ===\n");
        sb.append(String.format("监测点编码：%s\n", analysis.getStationCode() != null ? analysis.getStationCode() : "-"));
        sb.append(String.format("监测点名称：%s\n", analysis.getStationName() != null ? analysis.getStationName() : "-"));
        sb.append(String.format("区域编码：%s\n", analysis.getRegionCode() != null ? analysis.getRegionCode() : "-"));
        sb.append(String.format("区域名称：%s\n", analysis.getRegionName() != null ? analysis.getRegionName() : "-"));
        sb.append(String.format("分析时间：%s\n", 
            analysis.getAnalysisTime() != null ? analysis.getAnalysisTime().format(DATETIME_FORMATTER) : "-"));
        sb.append("\n");
        
        sb.append("=== 触发条件 ===\n");
        sb.append(String.format("触发AQI：%d\n", analysis.getTriggerAqi() != null ? analysis.getTriggerAqi() : 0));
        sb.append(String.format("首要污染物：%s\n", 
            analysis.getTriggerPollutant() != null ? 
                analysis.getTriggerPollutant().getDescription() : "无"));
        sb.append(String.format("触发浓度：%s\n", 
            analysis.getTriggerConcentration() != null ? 
                analysis.getTriggerConcentration().toString() : "-"));
        sb.append("\n");
        
        sb.append("=== 反向轨迹分析 ===\n");
        sb.append(String.format("反向推演时长：%d小时\n", 
            analysis.getBackwardTrajectoryHours() != null ? analysis.getBackwardTrajectoryHours() : 24));
        
        if (analysis.getSourceRegionCode() != null) {
            sb.append(String.format("来源区域编码：%s\n", analysis.getSourceRegionCode()));
        }
        if (analysis.getSourceRegionName() != null) {
            sb.append(String.format("来源区域名称：%s\n", analysis.getSourceRegionName()));
        }
        
        sb.append(String.format("来源类型：%s\n", 
            analysis.getSourceType() != null ? 
                analysis.getSourceType().getDescription() : "未知"));
        
        if (analysis.getSourceConfidence() != null) {
            sb.append(String.format("来源置信度：%.2f%%\n", 
                analysis.getSourceConfidence().multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP).doubleValue()));
        }
        sb.append("\n");
        
        sb.append("=== 疑似污染源 ===\n");
        if (analysis.getSuspectedEnterpriseCount() != null && analysis.getSuspectedEnterpriseCount() > 0) {
            sb.append(String.format("疑似企业数量：%d家\n", analysis.getSuspectedEnterpriseCount()));
        }
        if (analysis.getSuspectedEnterprises() != null) {
            sb.append(String.format("疑似企业：%s\n", analysis.getSuspectedEnterprises()));
        }
        if (analysis.getSuspectedTrafficSegments() != null) {
            sb.append(String.format("疑似交通路段：%s\n", analysis.getSuspectedTrafficSegments()));
        }
        sb.append("\n");
        
        sb.append("=== 执法建议 ===\n");
        sb.append(String.format("是否建议执法：%s\n", 
            analysis.getLawEnforcementSuggested() != null && analysis.getLawEnforcementSuggested() ? "是" : "否"));
        
        if (analysis.getLawEnforcementPriority() != null) {
            sb.append(String.format("执法优先级：%s\n", analysis.getLawEnforcementPriority().name()));
        }
        
        if (analysis.getAnalysisReport() != null) {
            sb.append("\n=== 详细报告 ===\n");
            sb.append(analysis.getAnalysisReport());
        }
        
        return sb.toString();
    }

    private String generateRecommendations(PollutionSourceAnalysis analysis) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("【建议措施】\n\n");
        
        if (analysis.getLawEnforcementSuggested() != null && analysis.getLawEnforcementSuggested()) {
            sb.append("1. 执法建议\n");
            sb.append("   - 建议对嫌疑源进行现场核查\n");
            
            if (analysis.getSourceType() == PollutionSourceAnalysis.SourceType.INDUSTRIAL) {
                sb.append("   - 重点检查企业废气处理设施运行情况\n");
                sb.append("   - 核查企业近期排放记录和合规情况\n");
            } else if (analysis.getSourceType() == PollutionSourceAnalysis.SourceType.TRAFFIC) {
                sb.append("   - 加强相关路段交通管控\n");
                sb.append("   - 核查车辆限行措施执行情况\n");
            }
            sb.append("\n");
        }
        
        sb.append("2. 监测建议\n");
        sb.append("   - 加强该区域空气质量监测密度\n");
        sb.append("   - 增加气象数据（风场、温度、湿度）采集频率\n");
        sb.append("   - 持续关注嫌疑源周边空气质量变化\n");
        sb.append("\n");
        
        sb.append("3. 预警建议\n");
        sb.append("   - 如AQI持续上升，建议启动应急预案\n");
        sb.append("   - 向周边居民发布健康预警信息\n");
        sb.append("   - 建议敏感人群减少户外活动\n");
        sb.append("\n");
        
        sb.append("4. 健康建议\n");
        sb.append("   - 儿童、老年人、呼吸道疾病患者减少户外活动\n");
        sb.append("   - 外出时佩戴防护口罩\n");
        sb.append("   - 保持室内空气流通，可开启空气净化器\n");
        
        return sb.toString();
    }

    private String generateHtmlReport(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html lang=\"zh-CN\">\n");
        sb.append("<head>\n");
        sb.append("    <meta charset=\"UTF-8\">\n");
        sb.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        sb.append("    <title>").append(report.getReportTitle() != null ? report.getReportTitle() : "空气质量分析报告").append("</title>\n");
        sb.append("    <style>\n");
        sb.append("        body { font-family: 'Microsoft YaHei', Arial, sans-serif; margin: 40px; line-height: 1.8; }\n");
        sb.append("        h1 { color: #333; border-bottom: 2px solid #409EFF; padding-bottom: 10px; }\n");
        sb.append("        h2 { color: #409EFF; border-left: 4px solid #409EFF; padding-left: 10px; }\n");
        sb.append("        .section { margin: 20px 0; padding: 20px; background: #f9f9f9; border-radius: 8px; }\n");
        sb.append("        .info-table { width: 100%; border-collapse: collapse; margin: 10px 0; }\n");
        sb.append("        .info-table th, .info-table td { border: 1px solid #ddd; padding: 12px; text-align: left; }\n");
        sb.append("        .info-table th { background: #409EFF; color: white; }\n");
        sb.append("        .info-table tr:nth-child(even) { background: #f2f2f2; }\n");
        sb.append("        .highlight { color: #F56C6C; font-weight: bold; }\n");
        sb.append("        .warning { background: #FEF0F0; border: 1px solid #FBC4C4; padding: 15px; border-radius: 4px; margin: 10px 0; }\n");
        sb.append("        .footer { margin-top: 40px; padding-top: 20px; border-top: 1px solid #ddd; color: #999; font-size: 12px; }\n");
        sb.append("    </style>\n");
        sb.append("</head>\n");
        sb.append("<body>\n");
        
        sb.append("    <h1>").append(report.getReportTitle() != null ? report.getReportTitle() : "空气质量分析报告").append("</h1>\n");
        
        sb.append("    <div class=\"section\">\n");
        sb.append("        <h2>报告摘要</h2>\n");
        if (report.getReportSummary() != null) {
            sb.append("        <pre>").append(escapeHtml(report.getReportSummary())).append("</pre>\n");
        }
        sb.append("    </div>\n");
        
        if (report.getReportSummary() != null && report.getReportSummary().contains("执法建议")) {
            sb.append("    <div class=\"warning\">\n");
            sb.append("        <strong>⚠️ 重要提示：</strong>根据分析结果，建议对嫌疑源进行核查。\n");
            sb.append("    </div>\n");
        }
        
        sb.append("    <div class=\"section\">\n");
        sb.append("        <h2>基本信息</h2>\n");
        sb.append("        <table class=\"info-table\">\n");
        sb.append("            <tr><th>项目</th><th>内容</th></tr>\n");
        sb.append("            <tr><td>报告编码</td><td>").append(report.getReportCode() != null ? report.getReportCode() : "-").append("</td></tr>\n");
        sb.append("            <tr><td>监测点</td><td>").append(report.getStationName() != null ? report.getStationName() : "-").append(" (").append(report.getStationCode() != null ? report.getStationCode() : "-").append(")</td></tr>\n");
        sb.append("            <tr><td>区域</td><td>").append(report.getRegionName() != null ? report.getRegionName() : "-").append(" (").append(report.getRegionCode() != null ? report.getRegionCode() : "-").append(")</td></tr>\n");
        sb.append("            <tr><td>报告日期</td><td>").append(report.getReportDate() != null ? report.getReportDate().format(DATE_FORMATTER) : "-").append("</td></tr>\n");
        sb.append("            <tr><td>触发AQI</td><td><span class=\"highlight\">").append(report.getTriggerAqi() != null ? report.getTriggerAqi() : "-").append("</span></td></tr>\n");
        sb.append("            <tr><td>首要污染物</td><td>").append(report.getTriggerPollutant() != null ? report.getTriggerPollutant().getDescription() : "-").append("</td></tr>\n");
        sb.append("            <tr><td>报告类型</td><td>").append(report.getReportType() != null ? report.getReportType().getDescription() : "-").append("</td></tr>\n");
        sb.append("            <tr><td>报告状态</td><td>").append(report.getReportStatus() != null ? report.getReportStatus().getDescription() : "-").append("</td></tr>\n");
        sb.append("        </table>\n");
        sb.append("    </div>\n");
        
        if (report.getDetailedAnalysis() != null) {
            sb.append("    <div class=\"section\">\n");
            sb.append("        <h2>详细分析</h2>\n");
            sb.append("        <pre>").append(escapeHtml(report.getDetailedAnalysis())).append("</pre>\n");
            sb.append("    </div>\n");
        }
        
        if (report.getRecommendations() != null) {
            sb.append("    <div class=\"section\">\n");
            sb.append("        <h2>建议措施</h2>\n");
            sb.append("        <pre>").append(escapeHtml(report.getRecommendations())).append("</pre>\n");
            sb.append("    </div>\n");
        }
        
        sb.append("    <div class=\"footer\">\n");
        sb.append("        <p>报告生成时间：").append(LocalDateTime.now().format(DATETIME_FORMATTER)).append("</p>\n");
        sb.append("        <p>本报告由空气质量分析系统自动生成，仅供参考。</p>\n");
        sb.append("    </div>\n");
        
        sb.append("</body>\n");
        sb.append("</html>\n");
        
        return sb.toString();
    }

    private String generateTextReport(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("================================================================================\n");
        sb.append("                        空气质量分析报告\n");
        sb.append("================================================================================\n\n");
        
        sb.append("【报告标题】").append(report.getReportTitle() != null ? report.getReportTitle() : "-").append("\n");
        sb.append("【报告编码】").append(report.getReportCode() != null ? report.getReportCode() : "-").append("\n");
        sb.append("【报告类型】").append(report.getReportType() != null ? report.getReportType().getDescription() : "-").append("\n");
        sb.append("【报告日期】").append(report.getReportDate() != null ? report.getReportDate().format(DATE_FORMATTER) : "-").append("\n\n");
        
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("一、基本信息\n");
        sb.append("--------------------------------------------------------------------------------\n\n");
        
        sb.append(String.format("监测点：%s (%s)\n", 
            report.getStationName() != null ? report.getStationName() : "-",
            report.getStationCode() != null ? report.getStationCode() : "-"
        ));
        sb.append(String.format("区域：%s (%s)\n", 
            report.getRegionName() != null ? report.getRegionName() : "-",
            report.getRegionCode() != null ? report.getRegionCode() : "-"
        ));
        sb.append(String.format("触发AQI：%d\n", report.getTriggerAqi() != null ? report.getTriggerAqi() : 0));
        sb.append(String.format("首要污染物：%s\n", 
            report.getTriggerPollutant() != null ? report.getTriggerPollutant().getDescription() : "-"
        ));
        sb.append("\n");
        
        if (report.getReportSummary() != null) {
            sb.append("--------------------------------------------------------------------------------\n");
            sb.append("二、报告摘要\n");
            sb.append("--------------------------------------------------------------------------------\n\n");
            sb.append(report.getReportSummary()).append("\n\n");
        }
        
        if (report.getDetailedAnalysis() != null) {
            sb.append("--------------------------------------------------------------------------------\n");
            sb.append("三、详细分析\n");
            sb.append("--------------------------------------------------------------------------------\n\n");
            sb.append(report.getDetailedAnalysis()).append("\n\n");
        }
        
        if (report.getRecommendations() != null) {
            sb.append("--------------------------------------------------------------------------------\n");
            sb.append("四、建议措施\n");
            sb.append("--------------------------------------------------------------------------------\n\n");
            sb.append(report.getRecommendations()).append("\n\n");
        }
        
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("报告附注\n");
        sb.append("--------------------------------------------------------------------------------\n\n");
        sb.append("1. 本报告由空气质量分析系统自动生成，仅供参考。\n");
        sb.append("2. 报告内容基于系统采集的监测数据和分析算法得出。\n");
        sb.append(String.format("3. 报告生成时间：%s\n", LocalDateTime.now().format(DATETIME_FORMATTER)));
        
        sb.append("\n================================================================================\n");
        sb.append("                              报告结束\n");
        sb.append("================================================================================\n");
        
        return sb.toString();
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#039;");
    }

    public Optional<AnalysisReport> getReportByCode(String reportCode) {
        return reportRepository.findByReportCode(reportCode);
    }

    public Optional<AnalysisReport> getReportById(Long id) {
        return reportRepository.findById(id);
    }
}
