package com.aqi.service;

import com.aqi.dto.ApiResponse;
import com.aqi.model.*;
import com.aqi.repository.PollutionSourceAnalysisRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.repository.EnterpriseInfoRepository;
import com.aqi.repository.TrafficFlowDataRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PollutionSourceAnalysisService {

    @Autowired
    private PollutionSourceAnalysisRepository analysisRepository;

    @Autowired
    private AirQualityRecordRepository airQualityRecordRepository;

    @Autowired
    private EnterpriseInfoRepository enterpriseInfoRepository;

    @Autowired
    private TrafficFlowDataRepository trafficFlowDataRepository;

    @Autowired
    private BackwardTrajectoryService backwardTrajectoryService;

    private static final int HIGH_AQI_THRESHOLD = 150;
    private static final int SEVERE_AQI_THRESHOLD = 200;

    @Transactional
    public PollutionSourceAnalysis analyzePollutionSource(String stationCode, LocalDateTime analysisTime) {
        var recordOpt = airQualityRecordRepository.findFirstByStationCodeOrderByRecordTimeDesc(stationCode);
        
        if (recordOpt.isEmpty()) {
            throw new IllegalArgumentException("未找到该监测点的空气质量数据");
        }
        
        AirQualityRecord record = recordOpt.get();
        
        if (record.getAqi() == null || record.getAqi() < HIGH_AQI_THRESHOLD) {
            throw new IllegalArgumentException("当前AQI未达到触发分析阈值（≥150）");
        }
        
        LocalDateTime actualTime = analysisTime != null ? analysisTime : record.getRecordTime();
        
        BackwardTrajectoryService.TrajectoryResult trajectoryResult = 
            backwardTrajectoryService.calculateBackwardTrajectory(stationCode, actualTime, 24);
        
        PollutionSourceAnalysis analysis = new PollutionSourceAnalysis();
        analysis.setStationCode(stationCode);
        analysis.setStationName(record.getStationName());
        analysis.setRegionCode(record.getRegionCode());
        analysis.setRegionName(record.getRegionName());
        analysis.setAnalysisTime(actualTime);
        analysis.setTriggerAqi(record.getAqi());
        PollutantType primaryPollutant = record.getPrimaryPollutant();
        if (primaryPollutant == null) {
            primaryPollutant = PollutantType.PM2_5;
        }
        analysis.setTriggerPollutant(primaryPollutant);
        analysis.setTriggerConcentration(getTriggerConcentration(record));
        analysis.setAnalysisStatus(PollutionSourceAnalysis.AnalysisStatus.COMPLETED);
        analysis.setBackwardTrajectoryHours(24);
        
        if (!trajectoryResult.getSourceCandidates().isEmpty()) {
            BackwardTrajectoryService.SourceCandidate primary = trajectoryResult.getSourceCandidates().get(0);
            
            analysis.setSourceRegionCode(primary.getSourceId());
            analysis.setSourceRegionName(primary.getSourceName());
            analysis.setSourceLatitude(primary.getLatitude());
            analysis.setSourceLongitude(primary.getLongitude());
            analysis.setSourceConfidence(primary.getConfidence());
            analysis.setSourceType(primary.getSourceType());
            
            StringBuilder suspectedEnterprises = new StringBuilder();
            StringBuilder suspectedTraffic = new StringBuilder();
            
            int enterpriseCount = 0;
            int trafficCount = 0;
            
            for (BackwardTrajectoryService.SourceCandidate candidate : trajectoryResult.getSourceCandidates()) {
                if (candidate.getSourceType() == PollutionSourceAnalysis.SourceType.INDUSTRIAL) {
                    if (enterpriseCount > 0) suspectedEnterprises.append("; ");
                    suspectedEnterprises.append(candidate.getSourceName())
                        .append(" (置信度: ").append(candidate.getConfidence().multiply(BigDecimal.valueOf(100))
                        .setScale(1, RoundingMode.HALF_UP)).append("%)");
                    enterpriseCount++;
                } else if (candidate.getSourceType() == PollutionSourceAnalysis.SourceType.TRAFFIC) {
                    if (trafficCount > 0) suspectedTraffic.append("; ");
                    suspectedTraffic.append(candidate.getSourceName())
                        .append(" (置信度: ").append(candidate.getConfidence().multiply(BigDecimal.valueOf(100))
                        .setScale(1, RoundingMode.HALF_UP)).append("%)");
                    trafficCount++;
                }
            }
            
            analysis.setSuspectedEnterpriseCount(enterpriseCount);
            if (enterpriseCount > 0) {
                analysis.setSuspectedEnterprises(suspectedEnterprises.toString());
            }
            if (trafficCount > 0) {
                analysis.setSuspectedTrafficSegments(suspectedTraffic.toString());
            }
            
            analysis.setAnalysisReport(generateAnalysisReport(trajectoryResult, record));
            
            if (primary.getConfidence().compareTo(BigDecimal.valueOf(0.6)) >= 0) {
                analysis.setLawEnforcementSuggested(true);
                
                if (primary.getConfidence().compareTo(BigDecimal.valueOf(0.9)) >= 0) {
                    analysis.setLawEnforcementPriority(PollutionSourceAnalysis.PriorityLevel.CRITICAL);
                } else if (primary.getConfidence().compareTo(BigDecimal.valueOf(0.75)) >= 0) {
                    analysis.setLawEnforcementPriority(PollutionSourceAnalysis.PriorityLevel.HIGH);
                } else {
                    analysis.setLawEnforcementPriority(PollutionSourceAnalysis.PriorityLevel.MEDIUM);
                }
            } else {
                analysis.setLawEnforcementSuggested(false);
            }
        } else {
            analysis.setAnalysisStatus(PollutionSourceAnalysis.AnalysisStatus.COMPLETED);
            analysis.setSourceType(PollutionSourceAnalysis.SourceType.UNKNOWN);
            analysis.setAnalysisReport("未发现明确的污染来源，请结合更多数据进行综合分析。");
        }
        
        analysis.setVerificationStatus(PollutionSourceAnalysis.VerificationStatus.PENDING);
        
        return analysisRepository.save(analysis);
    }

    private BigDecimal getTriggerConcentration(AirQualityRecord record) {
        PollutantType primary = record.getPrimaryPollutant();
        if (primary == null) {
            primary = PollutantType.PM2_5;
        }
        
        return switch (primary) {
            case PM2_5 -> record.getPm2_5();
            case PM10 -> record.getPm10();
            case SO2 -> record.getSo2();
            case NO2 -> record.getNo2();
            case CO -> record.getCo();
            case O3 -> record.getO3();
        };
    }

    private String generateAnalysisReport(
            BackwardTrajectoryService.TrajectoryResult trajectoryResult,
            AirQualityRecord record
    ) {
        StringBuilder report = new StringBuilder();
        
        report.append("【污染来源分析报告】\n\n");
        report.append("监测点: ").append(trajectoryResult.getStationName()).append("\n");
        report.append("分析时间: ").append(trajectoryResult.getAnalysisTime()).append("\n");
        report.append("触发AQI: ").append(trajectoryResult.getTriggerAqi()).append("\n");
        report.append("首要污染物: ").append(trajectoryResult.getTriggerPollutant() != null ? 
            trajectoryResult.getTriggerPollutant().getDescription() : "无").append("\n\n");
        
        report.append("【反向轨迹分析】\n");
        report.append("反向推演时长: ").append(trajectoryResult.getBackwardHours()).append("小时\n");
        report.append("轨迹点数量: ").append(trajectoryResult.getTrajectoryPoints().size()).append("\n\n");
        
        List<BackwardTrajectoryService.SourceCandidate> candidates = trajectoryResult.getSourceCandidates();
        
        if (candidates.isEmpty()) {
            report.append("【结论】未发现明确的污染来源。\n");
        } else {
            report.append("【潜在污染源】\n");
            
            BackwardTrajectoryService.SourceCandidate primary = candidates.get(0);
            report.append("★ 主要嫌疑源: ").append(primary.getSourceName()).append("\n");
            report.append("  类型: ").append(primary.getSourceType().getDescription()).append("\n");
            report.append("  置信度: ").append(primary.getConfidence().multiply(BigDecimal.valueOf(100))
                .setScale(1, RoundingMode.HALF_UP)).append("%\n");
            report.append("  距离: ").append(primary.getDistanceKm() != null ? 
                primary.getDistanceKm().setScale(2, RoundingMode.HALF_UP) : "未知").append("公里\n");
            
            if (candidates.size() > 1) {
                report.append("\n【其他嫌疑源】\n");
                for (int i = 1; i < Math.min(5, candidates.size()); i++) {
                    BackwardTrajectoryService.SourceCandidate candidate = candidates.get(i);
                    report.append(i).append(". ").append(candidate.getSourceName())
                        .append(" (").append(candidate.getSourceType().getDescription())
                        .append(") - 置信度: ").append(candidate.getConfidence().multiply(BigDecimal.valueOf(100))
                        .setScale(1, RoundingMode.HALF_UP)).append("%\n");
                }
            }
            
            if (primary.getConfidence().compareTo(BigDecimal.valueOf(0.6)) >= 0) {
                report.append("\n【执法建议】\n");
                report.append("建议对主要嫌疑源进行现场核查。\n");
                if (primary.getSourceType() == PollutionSourceAnalysis.SourceType.INDUSTRIAL) {
                    report.append("重点检查企业的废气处理设施运行情况及排放浓度。\n");
                } else if (primary.getSourceType() == PollutionSourceAnalysis.SourceType.TRAFFIC) {
                    report.append("重点检查该路段的车辆限行措施执行情况及拥堵疏导。\n");
                }
            }
        }
        
        return report.toString();
    }

    public Page<PollutionSourceAnalysis> getAnalysisHistory(
            String regionCode,
            String stationCode,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("analysisTime").descending());
        
        if (stationCode != null && !stationCode.isEmpty()) {
            return analysisRepository.findByStationCodeOrderByAnalysisTimeDesc(stationCode, pageable);
        } else if (regionCode != null && !regionCode.isEmpty()) {
            return analysisRepository.findByRegionCodeOrderByAnalysisTimeDesc(regionCode, pageable);
        } else {
            return analysisRepository.findAll(pageable);
        }
    }

    public Optional<PollutionSourceAnalysis> getAnalysisById(Long id) {
        return analysisRepository.findById(id);
    }

    public List<PollutionSourceAnalysis> getLawEnforcementCases(
            String regionCode,
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {
        LocalDateTime actualStart = startTime != null ? startTime : LocalDateTime.now().minusDays(7);
        LocalDateTime actualEnd = endTime != null ? endTime : LocalDateTime.now();
        
        return analysisRepository.findLawEnforcementCases(regionCode, actualStart, actualEnd);
    }

    @Transactional
    public PollutionSourceAnalysis updateVerificationStatus(
            Long id,
            PollutionSourceAnalysis.VerificationStatus status,
            String notes,
            String verifiedBy
    ) {
        Optional<PollutionSourceAnalysis> analysisOpt = analysisRepository.findById(id);
        
        if (analysisOpt.isEmpty()) {
            throw new IllegalArgumentException("分析记录不存在");
        }
        
        PollutionSourceAnalysis analysis = analysisOpt.get();
        analysis.setVerificationStatus(status);
        analysis.setVerificationNotes(notes);
        analysis.setVerifiedBy(verifiedBy);
        analysis.setVerifiedAt(LocalDateTime.now());
        
        return analysisRepository.save(analysis);
    }
}
