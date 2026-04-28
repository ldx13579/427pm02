package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.HospitalOutpatientDataRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.repository.AqiPredictionRepository;
import com.aqi.repository.HealthInterventionRepository;
import com.aqi.repository.UserHealthProfileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class HealthInterventionService {

    @Autowired
    private HospitalOutpatientDataRepository outpatientRepository;

    @Autowired
    private AirQualityRecordRepository airQualityRepository;

    @Autowired
    private AqiPredictionRepository predictionRepository;

    @Autowired
    private HealthInterventionRepository interventionRepository;

    @Autowired
    private UserHealthProfileRepository userProfileRepository;

    private static final int LAG_DAYS_MIN = 1;
    private static final int LAG_DAYS_MAX = 7;
    private static final double CORRELATION_THRESHOLD = 0.5;

    public CorrelationAnalysisResult analyzeAqiOutpatientCorrelation(
            String regionCode,
            LocalDate startDate,
            LocalDate endDate
    ) {
        LocalDate actualStart = startDate != null ? startDate : LocalDate.now().minusMonths(3);
        LocalDate actualEnd = endDate != null ? endDate : LocalDate.now();
        
        List<HospitalOutpatientData> outpatientData = outpatientRepository.findRespiratoryDataForAnalysis(
            regionCode,
            HospitalOutpatientData.Department.RESPIRATORY,
            actualStart,
            actualEnd
        );
        
        CorrelationAnalysisResult result = new CorrelationAnalysisResult();
        result.setRegionCode(regionCode);
        result.setStartDate(actualStart);
        result.setEndDate(actualEnd);
        
        if (outpatientData.isEmpty()) {
            result.setMessage("没有足够的门诊数据进行分析");
            return result;
        }
        
        Map<Integer, Double> lagCorrelations = new HashMap<>();
        int bestLag = 1;
        double bestCorrelation = 0.0;
        
        for (int lag = LAG_DAYS_MIN; lag <= LAG_DAYS_MAX; lag++) {
            double correlation = calculateLagCorrelation(outpatientData, lag);
            lagCorrelations.put(lag, correlation);
            
            if (correlation > bestCorrelation) {
                bestCorrelation = correlation;
                bestLag = lag;
            }
        }
        
        result.setLagCorrelations(lagCorrelations);
        result.setBestLagDays(bestLag);
        result.setBestCorrelationCoefficient(BigDecimal.valueOf(bestCorrelation));
        
        if (bestCorrelation >= CORRELATION_THRESHOLD) {
            result.setStrongCorrelation(true);
            result.setMessage(String.format(
                "分析发现AQI与呼吸科就诊量存在显著相关性，最佳滞后时间为%d天，相关系数为%.2f",
                bestLag, bestCorrelation
            ));
        } else {
            result.setStrongCorrelation(false);
            result.setMessage(String.format(
                "分析未发现AQI与呼吸科就诊量存在显著相关性，最佳相关系数为%.2f（阈值为%.2f）",
                bestCorrelation, CORRELATION_THRESHOLD
            ));
        }
        
        result.setAnalysisTime(LocalDateTime.now());
        
        return result;
    }

    private double calculateLagCorrelation(List<HospitalOutpatientData> data, int lagDays) {
        if (data.size() < lagDays + 10) {
            return 0.0;
        }
        
        List<Double> aqiValues = new ArrayList<>();
        List<Double> patientValues = new ArrayList<>();
        
        for (int i = lagDays; i < data.size(); i++) {
            HospitalOutpatientData aqiRecord = data.get(i - lagDays);
            HospitalOutpatientData patientRecord = data.get(i);
            
            aqiValues.add(patientRecord.getRespiratoryRatio() != null ? 
                patientRecord.getRespiratoryRatio().doubleValue() : 0.0);
            patientValues.add(patientRecord.getRespiratoryPatients() != null ? 
                patientRecord.getRespiratoryPatients().doubleValue() : 0.0);
        }
        
        if (aqiValues.size() < 10) {
            return 0.0;
        }
        
        return calculatePearsonCorrelation(aqiValues, patientValues);
    }

    private double calculatePearsonCorrelation(List<Double> x, List<Double> y) {
        if (x.size() != y.size() || x.isEmpty()) {
            return 0.0;
        }
        
        int n = x.size();
        
        double meanX = x.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double meanY = y.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        
        double covariance = 0.0;
        double varianceX = 0.0;
        double varianceY = 0.0;
        
        for (int i = 0; i < n; i++) {
            double dx = x.get(i) - meanX;
            double dy = y.get(i) - meanY;
            covariance += dx * dy;
            varianceX += dx * dx;
            varianceY += dy * dy;
        }
        
        if (varianceX == 0 || varianceY == 0) {
            return 0.0;
        }
        
        return covariance / (Math.sqrt(varianceX) * Math.sqrt(varianceY));
    }

    @Transactional
    public HealthIntervention generateHealthIntervention(String regionCode) {
        LocalDate today = LocalDate.now();
        LocalDate forecastStart = today.plusDays(1);
        LocalDate forecastEnd = today.plusDays(3);
        
        List<AirQualityLevel> riskyLevels = Arrays.asList(
            AirQualityLevel.LIGHT_POLLUTION,
            AirQualityLevel.MODERATE_POLLUTION,
            AirQualityLevel.HEAVY_POLLUTION,
            AirQualityLevel.SEVERE_POLLUTION
        );
        
        List<AqiPrediction> highRiskPredictions = predictionRepository.findHighRiskPredictions(
            regionCode, forecastStart, riskyLevels
        );
        
        HealthIntervention intervention = new HealthIntervention();
        intervention.setRegionCode(regionCode);
        intervention.setInterventionDate(today);
        intervention.setForecastDays(3);
        
        if (highRiskPredictions.isEmpty()) {
            Optional<AqiPrediction> latestPrediction = predictionRepository.findFirstByRegionCodeOrderByPredictionDateDesc(regionCode);
            
            if (latestPrediction.isPresent()) {
                AqiPrediction prediction = latestPrediction.get();
                intervention.setForecastAqiMin(prediction.getPredictedAqi());
                intervention.setForecastAqiMax(prediction.getPredictedAqi());
                intervention.setForecastAirQualityLevel(prediction.getPredictedAirQualityLevel());
                intervention.setForecastPrimaryPollutant(prediction.getPredictedPrimaryPollutant());
            }
            
            intervention.setInterventionLevel(HealthIntervention.InterventionLevel.LEVEL_1);
            intervention.setTargetPopulation(HealthIntervention.TargetPopulation.GENERAL);
            intervention.setGeneralAdvice("未来3天空气质量良好，适合进行户外活动。");
            intervention.setHealthInterventionSuggested(false);
            
            return interventionRepository.save(intervention);
        }
        
        int minAqi = Integer.MAX_VALUE;
        int maxAqi = Integer.MIN_VALUE;
        AirQualityLevel worstLevel = AirQualityLevel.EXCELLENT;
        PollutantType primaryPollutant = null;
        
        for (AqiPrediction prediction : highRiskPredictions) {
            if (prediction.getPredictedAqi() != null) {
                minAqi = Math.min(minAqi, prediction.getPredictedAqi());
                maxAqi = Math.max(maxAqi, prediction.getPredictedAqi());
            }
            if (prediction.getPredictedAirQualityLevel() != null) {
                if (prediction.getPredictedAirQualityLevel().ordinal() > worstLevel.ordinal()) {
                    worstLevel = prediction.getPredictedAirQualityLevel();
                }
            }
            if (prediction.getPredictedPrimaryPollutant() != null) {
                primaryPollutant = prediction.getPredictedPrimaryPollutant();
            }
        }
        
        intervention.setForecastAqiMin(minAqi);
        intervention.setForecastAqiMax(maxAqi);
        intervention.setForecastAirQualityLevel(worstLevel);
        intervention.setForecastPrimaryPollutant(primaryPollutant);
        
        HealthIntervention.InterventionLevel level;
        if (worstLevel == AirQualityLevel.SEVERE_POLLUTION) {
            level = HealthIntervention.InterventionLevel.LEVEL_5;
        } else if (worstLevel == AirQualityLevel.HEAVY_POLLUTION) {
            level = HealthIntervention.InterventionLevel.LEVEL_4;
        } else if (worstLevel == AirQualityLevel.MODERATE_POLLUTION) {
            level = HealthIntervention.InterventionLevel.LEVEL_3;
        } else {
            level = HealthIntervention.InterventionLevel.LEVEL_2;
        }
        
        intervention.setInterventionLevel(level);
        intervention.setTargetPopulation(HealthIntervention.TargetPopulation.SENSITIVE);
        intervention.setHealthInterventionSuggested(true);
        
        generateAdviceByLevel(intervention, level, worstLevel);
        
        long sensitiveUsers = userProfileRepository.countRespiratoryDiseaseUsersByRegionCode(regionCode) +
                              userProfileRepository.countAllergyUsersByRegionCode(regionCode);
        intervention.setHospitalPreparationNeeded(sensitiveUsers > 100);
        
        if (intervention.isHospitalPreparationNeeded()) {
            intervention.setHospitalPreparationAdvice(
                String.format("预计该区域敏感人群（呼吸道疾病患者、过敏人群）约%d人，建议医院做好呼吸科就诊量增加的准备工作。", sensitiveUsers)
            );
        }
        
        intervention.setPublicNotificationLevel(getNotificationLevel(worstLevel));
        
        return interventionRepository.save(intervention);
    }

    private void generateAdviceByLevel(
            HealthIntervention intervention,
            HealthIntervention.InterventionLevel level,
            AirQualityLevel aqiLevel
    ) {
        switch (level) {
            case LEVEL_5:
                intervention.setGeneralAdvice("空气质量极差，建议所有人尽量避免户外活动，关闭门窗。");
                intervention.setSensitiveGroupAdvice("呼吸道疾病患者、老年人、儿童应留在室内，避免外出。如需外出请佩戴N95口罩。");
                intervention.setChildrenAdvice("儿童应停止所有户外活动，在家中学习和玩耍。");
                intervention.setElderlyAdvice("老年人应留在室内，保持门窗关闭，开启空气净化器。");
                intervention.setChronicDiseaseAdvice("慢性病患者应坚持服药，如有不适及时就医。");
                intervention.setMaskRecommendation(true);
                intervention.setMaskTypeRecommended(HealthIntervention.MaskType.FFP2);
                intervention.setOutdoorActivityRestriction(true);
                intervention.setSchoolActivityAdjustment(true);
                break;
                
            case LEVEL_4:
                intervention.setGeneralAdvice("空气质量很差，建议减少户外活动，尤其是剧烈运动。");
                intervention.setSensitiveGroupAdvice("敏感人群应避免外出，如需外出请佩戴KN95/N95口罩。");
                intervention.setChildrenAdvice("儿童应减少户外活动时间。");
                intervention.setElderlyAdvice("老年人应尽量留在室内。");
                intervention.setChronicDiseaseAdvice("慢性病患者注意自我监测症状。");
                intervention.setMaskRecommendation(true);
                intervention.setMaskTypeRecommended(HealthIntervention.MaskType.KN95);
                intervention.setOutdoorActivityRestriction(true);
                break;
                
            case LEVEL_3:
                intervention.setGeneralAdvice("空气质量较差，建议减少长时间、高强度的户外活动。");
                intervention.setSensitiveGroupAdvice("敏感人群减少户外活动，外出时佩戴医用外科口罩。");
                intervention.setChildrenAdvice("儿童可适当进行户外活动，但避免剧烈运动。");
                intervention.setElderlyAdvice("老年人减少外出活动。");
                intervention.setChronicDiseaseAdvice("慢性病患者注意症状变化。");
                intervention.setMaskRecommendation(true);
                intervention.setMaskTypeRecommended(HealthIntervention.MaskType.SURGICAL);
                break;
                
            case LEVEL_2:
                intervention.setGeneralAdvice("空气质量一般，可正常进行户外活动，但敏感人群需注意。");
                intervention.setSensitiveGroupAdvice("敏感人群根据自身情况适当减少户外活动。");
                intervention.setMaskRecommendation(false);
                break;
                
            default:
                intervention.setGeneralAdvice("空气质量良好，适合进行各种户外活动。");
                intervention.setMaskRecommendation(false);
        }
        
        intervention.setPregnantWomenAdvice("孕妇注意减少户外活动，保持室内空气流通。");
    }

    private HealthIntervention.NotificationLevel getNotificationLevel(AirQualityLevel level) {
        return switch (level) {
            case SEVERE_POLLUTION -> HealthIntervention.NotificationLevel.EMERGENCY;
            case HEAVY_POLLUTION -> HealthIntervention.NotificationLevel.ALERT;
            case MODERATE_POLLUTION -> HealthIntervention.NotificationLevel.WARNING;
            case LIGHT_POLLUTION -> HealthIntervention.NotificationLevel.ATTENTION;
            default -> HealthIntervention.NotificationLevel.NORMAL;
        };
    }

    public Page<HealthIntervention> getInterventionHistory(
            String regionCode,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("interventionDate").descending());
        
        if (regionCode != null && !regionCode.isEmpty() && startDate != null && endDate != null) {
            return interventionRepository.findByRegionCodeAndInterventionDateBetween(
                regionCode, startDate, endDate, pageable
            );
        } else if (regionCode != null && !regionCode.isEmpty()) {
            return interventionRepository.findByRegionCodeAndInterventionDateBetween(
                regionCode, LocalDate.now().minusMonths(3), LocalDate.now(), pageable
            );
        } else {
            return interventionRepository.findAll(pageable);
        }
    }

    public Optional<HealthIntervention> getLatestIntervention(String regionCode) {
        return interventionRepository.findFirstByRegionCodeOrderByInterventionDateDesc(regionCode);
    }

    @Transactional
    public HealthIntervention markAsNotified(Long interventionId) {
        Optional<HealthIntervention> interventionOpt = interventionRepository.findById(interventionId);
        
        if (interventionOpt.isEmpty()) {
            throw new IllegalArgumentException("干预记录不存在");
        }
        
        HealthIntervention intervention = interventionOpt.get();
        intervention.setNotificationSent(true);
        intervention.setNotificationSentAt(LocalDateTime.now());
        
        return interventionRepository.save(intervention);
    }

    public static class CorrelationAnalysisResult {
        private String regionCode;
        private LocalDate startDate;
        private LocalDate endDate;
        private Map<Integer, Double> lagCorrelations;
        private int bestLagDays;
        private BigDecimal bestCorrelationCoefficient;
        private boolean strongCorrelation;
        private String message;
        private LocalDateTime analysisTime;

        public String getRegionCode() { return regionCode; }
        public void setRegionCode(String regionCode) { this.regionCode = regionCode; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
        public Map<Integer, Double> getLagCorrelations() { return lagCorrelations; }
        public void setLagCorrelations(Map<Integer, Double> lagCorrelations) { this.lagCorrelations = lagCorrelations; }
        public int getBestLagDays() { return bestLagDays; }
        public void setBestLagDays(int bestLagDays) { this.bestLagDays = bestLagDays; }
        public BigDecimal getBestCorrelationCoefficient() { return bestCorrelationCoefficient; }
        public void setBestCorrelationCoefficient(BigDecimal bestCorrelationCoefficient) { this.bestCorrelationCoefficient = bestCorrelationCoefficient; }
        public boolean isStrongCorrelation() { return strongCorrelation; }
        public void setStrongCorrelation(boolean strongCorrelation) { this.strongCorrelation = strongCorrelation; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public LocalDateTime getAnalysisTime() { return analysisTime; }
        public void setAnalysisTime(LocalDateTime analysisTime) { this.analysisTime = analysisTime; }
    }
}
