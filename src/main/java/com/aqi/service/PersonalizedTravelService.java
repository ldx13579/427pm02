package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.UserHealthProfileRepository;
import com.aqi.repository.PersonalizedTravelAdviceRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.repository.AqiPredictionRepository;
import com.aqi.repository.TrafficFlowDataRepository;
import com.aqi.repository.UserCommuteRouteRepository;
import com.aqi.repository.PharmacyLocationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PersonalizedTravelService {

    @Autowired
    private UserHealthProfileRepository userProfileRepository;

    @Autowired
    private PersonalizedTravelAdviceRepository travelAdviceRepository;

    @Autowired
    private AirQualityRecordRepository airQualityRepository;

    @Autowired
    private AqiPredictionRepository predictionRepository;

    @Autowired
    private TrafficFlowDataRepository trafficFlowRepository;

    @Autowired
    private UserCommuteRouteRepository commuteRouteRepository;

    @Autowired
    private PharmacyLocationRepository pharmacyLocationRepository;

    private static final double PHARMACY_SEARCH_RADIUS_KM = 2.0;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private static final int AQI_GOOD_THRESHOLD = 50;
    private static final int AQI_MODERATE_THRESHOLD = 100;
    private static final int AQI_UNHEALTHY_SENSITIVE_THRESHOLD = 150;
    private static final int AQI_UNHEALTHY_THRESHOLD = 200;
    
    private static final Map<UserHealthProfile.AllergyType, Set<PollutantType>> ALLERGY_POLLUTANT_MAPPING;
    
    static {
        ALLERGY_POLLUTANT_MAPPING = new HashMap<>();
        ALLERGY_POLLUTANT_MAPPING.put(UserHealthProfile.AllergyType.POLLEN, 
            EnumSet.of(PollutantType.PM2_5, PollutantType.PM10, PollutantType.O3));
        ALLERGY_POLLUTANT_MAPPING.put(UserHealthProfile.AllergyType.DUST_MITE, 
            EnumSet.of(PollutantType.PM2_5, PollutantType.PM10));
        ALLERGY_POLLUTANT_MAPPING.put(UserHealthProfile.AllergyType.MOLD, 
            EnumSet.of(PollutantType.PM2_5, PollutantType.PM10));
        ALLERGY_POLLUTANT_MAPPING.put(UserHealthProfile.AllergyType.ANIMAL, 
            EnumSet.of(PollutantType.PM2_5));
        ALLERGY_POLLUTANT_MAPPING.put(UserHealthProfile.AllergyType.OTHER, 
            EnumSet.of(PollutantType.PM2_5, PollutantType.PM10));
    }

    @Transactional
    public UserHealthProfile createOrUpdateUserProfile(UserHealthProfile profile) {
        Optional<UserHealthProfile> existing = userProfileRepository.findByUserId(profile.getUserId());
        
        if (existing.isPresent()) {
            UserHealthProfile existingProfile = existing.get();
            
            existingProfile.setRegionCode(profile.getRegionCode());
            existingProfile.setRegionName(profile.getRegionName());
            existingProfile.setGender(profile.getGender());
            existingProfile.setAge(profile.getAge());
            existingProfile.setHasRespiratoryDisease(profile.getHasRespiratoryDisease());
            existingProfile.setRespiratoryDiseaseTypes(profile.getRespiratoryDiseaseTypes());
            existingProfile.setHasAllergy(profile.getHasAllergy());
            existingProfile.setAllergyTypes(profile.getAllergyTypes());
            existingProfile.setSmokingStatus(profile.getSmokingStatus());
            existingProfile.setExerciseFrequency(profile.getExerciseFrequency());
            existingProfile.setMaskSensitivity(profile.getMaskSensitivity());
            existingProfile.setCommuteMode(profile.getCommuteMode());
            existingProfile.setCommuteStartTime(profile.getCommuteStartTime());
            existingProfile.setCommuteEndTime(profile.getCommuteEndTime());
            existingProfile.setUpdatedAt(LocalDateTime.now());
            
            return userProfileRepository.save(existingProfile);
        } else {
            profile.setCreatedAt(LocalDateTime.now());
            profile.setUpdatedAt(LocalDateTime.now());
            return userProfileRepository.save(profile);
        }
    }

    public Optional<UserHealthProfile> getUserProfile(String userId) {
        return userProfileRepository.findByUserId(userId);
    }

    public void deleteUserProfile(String userId) {
        userProfileRepository.deleteByUserId(userId);
    }

    @Transactional
    public PersonalizedTravelAdvice generateTravelAdvice(String userId) {
        Optional<UserHealthProfile> profileOpt = userProfileRepository.findByUserId(userId);
        
        if (profileOpt.isEmpty()) {
            throw new IllegalArgumentException("用户健康档案不存在，请先创建档案");
        }
        
        UserHealthProfile profile = profileOpt.get();
        
        LocalDate today = LocalDate.now();
        
        PersonalizedTravelAdvice existing = travelAdviceRepository.findByUserIdAndAdviceDate(userId, today).orElse(null);
        
        if (existing != null && existing.getGeneratedAt() != null &&
            existing.getGeneratedAt().isAfter(LocalDateTime.now().minusHours(2))) {
            return existing;
        }
        
        PersonalizedTravelAdvice advice = new PersonalizedTravelAdvice();
        advice.setUserId(userId);
        advice.setRegionCode(profile.getRegionCode());
        advice.setAdviceDate(today);
        advice.setGeneratedAt(LocalDateTime.now());
        
        HealthAssessment healthAssessment = assessUserHealth(profile);
        advice.setHealthFactor(healthAssessment.factor);
        advice.setHealthDescription(healthAssessment.description);
        
        AqiContext aqiContext = getAqiContext(profile.getRegionCode(), today);
        advice.setCurrentAqi(aqiContext.currentAqi);
        advice.setCurrentAirQualityLevel(aqiContext.currentLevel);
        advice.setPrimaryPollutant(aqiContext.primaryPollutant);
        
        PersonalizedTravelAdvice.RiskLevel riskLevel = calculateRiskLevel(
            aqiContext.currentAqi, healthAssessment.factor
        );
        advice.setRiskLevel(riskLevel);
        advice.setRiskDescription(getRiskDescription(riskLevel));
        
        advice.setBestMaskTimeWindows(generateBestMaskTimeWindows(aqiContext, profile, healthAssessment));
        
        List<String> avoidSegments = generateAvoidSegments(aqiContext, profile);
        if (!avoidSegments.isEmpty()) {
            advice.setAvoidSegments(String.join("; ", avoidSegments));
            advice.setAvoidSegmentCount(avoidSegments.size());
        }
        
        advice.setTravelAdvice(generateTravelAdvice(profile, aqiContext, riskLevel));
        advice.setExerciseAdvice(generateExerciseAdvice(profile, aqiContext, riskLevel));
        advice.setMaskRecommendation(shouldRecommendMask(riskLevel, healthAssessment));
        advice.setRecommendedMaskType(getRecommendedMaskType(profile, aqiContext));
        
        advice.setAlertTriggered(riskLevel != PersonalizedTravelAdvice.RiskLevel.LOW);
        
        return travelAdviceRepository.save(advice);
    }

    private HealthAssessment assessUserHealth(UserHealthProfile profile) {
        double factor = 1.0;
        StringBuilder description = new StringBuilder();
        
        if (Boolean.TRUE.equals(profile.getHasRespiratoryDisease())) {
            factor *= 1.5;
            description.append("有呼吸道疾病史");
            
            if (profile.getRespiratoryDiseaseTypes() != null) {
                for (UserHealthProfile.RespiratoryDisease disease : profile.getRespiratoryDiseaseTypes()) {
                    if (disease == UserHealthProfile.RespiratoryDisease.ASTHMA) {
                        factor *= 1.2;
                    } else if (disease == UserHealthProfile.RespiratoryDisease.COPD) {
                        factor *= 1.3;
                    }
                }
            }
        }
        
        if (Boolean.TRUE.equals(profile.getHasAllergy())) {
            factor *= 1.3;
            if (description.length() > 0) description.append("、");
            description.append("有过敏史");
        }
        
        if (profile.getAge() != null) {
            if (profile.getAge() < 6 || profile.getAge() >= 65) {
                factor *= 1.2;
                if (description.length() > 0) description.append("、");
                description.append(profile.getAge() < 6 ? "儿童" : "老年人");
            }
        }
        
        if (profile.getSmokingStatus() == UserHealthProfile.SmokingStatus.SMOKER) {
            factor *= 1.2;
            if (description.length() > 0) description.append("、");
            description.append("吸烟者");
        }
        
        if (description.length() == 0) {
            description.append("普通健康人群");
        }
        
        return new HealthAssessment(BigDecimal.valueOf(factor).setScale(2, RoundingMode.HALF_UP), description.toString());
    }

    private AqiContext getAqiContext(String regionCode, LocalDate date) {
        AqiContext context = new AqiContext();
        
        var latestRecord = airQualityRepository.findFirstByRegionCodeOrderByRecordTimeDesc(regionCode);
        
        if (latestRecord.isPresent()) {
            AirQualityRecord record = latestRecord.get();
            context.currentAqi = record.getAqi();
            context.currentLevel = record.getAirQualityLevel();
            context.primaryPollutant = record.getPrimaryPollutant();
        } else {
            context.currentAqi = 50;
            context.currentLevel = AirQualityLevel.GOOD;
        }
        
        var predictions = predictionRepository.findPredictionsForAnalysis(
            regionCode, date, date.plusDays(3)
        );
        
        if (!predictions.isEmpty()) {
            int minAqi = Integer.MAX_VALUE;
            int maxAqi = Integer.MIN_VALUE;
            
            for (AqiPrediction prediction : predictions) {
                if (prediction.getPredictedAqi() != null) {
                    minAqi = Math.min(minAqi, prediction.getPredictedAqi());
                    maxAqi = Math.max(maxAqi, prediction.getPredictedAqi());
                }
            }
            
            if (minAqi != Integer.MAX_VALUE) {
                context.predictionMinAqi = minAqi;
                context.predictionMaxAqi = maxAqi;
            }
        }
        
        return context;
    }

    private PersonalizedTravelAdvice.RiskLevel calculateRiskLevel(Integer aqi, BigDecimal healthFactor) {
        if (aqi == null) {
            return PersonalizedTravelAdvice.RiskLevel.LOW;
        }
        
        double adjustedAqi = aqi * healthFactor.doubleValue();
        
        if (adjustedAqi <= AQI_GOOD_THRESHOLD) {
            return PersonalizedTravelAdvice.RiskLevel.LOW;
        } else if (adjustedAqi <= AQI_MODERATE_THRESHOLD) {
            return PersonalizedTravelAdvice.RiskLevel.MEDIUM;
        } else if (adjustedAqi <= AQI_UNHEALTHY_SENSITIVE_THRESHOLD) {
            return PersonalizedTravelAdvice.RiskLevel.HIGH;
        } else if (adjustedAqi <= AQI_UNHEALTHY_THRESHOLD) {
            return PersonalizedTravelAdvice.RiskLevel.HIGH;
        } else {
            return PersonalizedTravelAdvice.RiskLevel.VERY_HIGH;
        }
    }

    private String getRiskDescription(PersonalizedTravelAdvice.RiskLevel level) {
        return switch (level) {
            case LOW -> "空气质量良好，适合进行各种户外活动";
            case MEDIUM -> "空气质量一般，敏感人群需注意防护";
            case HIGH -> "空气质量较差，建议减少户外活动，敏感人群应采取防护措施";
            case VERY_HIGH -> "空气质量很差，应避免户外活动，建议所有人采取防护措施";
        };
    }

    private String generateBestMaskTimeWindows(
            AqiContext aqiContext,
            UserHealthProfile profile,
            HealthAssessment healthAssessment
    ) {
        List<TimeWindow> windows = new ArrayList<>();
        
        if (profile.getCommuteStartTime() != null && profile.getCommuteEndTime() != null) {
            LocalTime morningStart = profile.getCommuteStartTime();
            LocalTime morningEnd = morningStart.plusMinutes(30);
            
            if (morningEnd.isBefore(morningStart)) {
                windows.add(new TimeWindow(
                    morningStart,
                    LocalTime.of(23, 59),
                    "上班通勤时段(今日)"
                ));
                windows.add(new TimeWindow(
                    LocalTime.of(0, 0),
                    morningEnd,
                    "上班通勤时段(次日)"
                ));
            } else {
                windows.add(new TimeWindow(morningStart, morningEnd, "上班通勤时段"));
            }
            
            LocalTime eveningStart = profile.getCommuteEndTime();
            LocalTime eveningEnd = eveningStart.plusMinutes(30);
            
            if (eveningEnd.isBefore(eveningStart)) {
                windows.add(new TimeWindow(
                    eveningStart,
                    LocalTime.of(23, 59),
                    "下班通勤时段(今日)"
                ));
                windows.add(new TimeWindow(
                    LocalTime.of(0, 0),
                    eveningEnd,
                    "下班通勤时段(次日)"
                ));
            } else {
                windows.add(new TimeWindow(eveningStart, eveningEnd, "下班通勤时段"));
            }
        }
        
        if (aqiContext.currentAqi != null) {
            if (aqiContext.currentAqi > AQI_UNHEALTHY_SENSITIVE_THRESHOLD) {
                windows.clear();
                windows.add(new TimeWindow(LocalTime.of(0, 0), LocalTime.of(23, 59), "全天防护"));
            } else if (aqiContext.currentAqi > AQI_MODERATE_THRESHOLD) {
                windows.add(new TimeWindow(LocalTime.of(7, 0), LocalTime.of(10, 0), "早高峰时段"));
                windows.add(new TimeWindow(LocalTime.of(17, 0), LocalTime.of(20, 0), "晚高峰时段"));
            }
        }
        
        if (healthAssessment.factor.compareTo(BigDecimal.valueOf(1.3)) >= 0) {
            windows.add(new TimeWindow(LocalTime.of(10, 0), LocalTime.of(16, 0), "日间户外活动时段"));
        }
        
        if (windows.isEmpty()) {
            return "当前空气质量良好，无需特殊时段防护";
        }
        
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < windows.size(); i++) {
            if (i > 0) result.append("; ");
            TimeWindow w = windows.get(i);
            result.append(w.description).append(": ").append(w.start).append("-").append(w.end);
        }
        
        return result.toString();
    }

    private List<String> generateAvoidSegments(AqiContext aqiContext, UserHealthProfile profile) {
        List<String> segments = new ArrayList<>();
        
        if (profile.getRegionCode() == null) {
            return segments;
        }
        
        List<AvoidSegmentInfo> highRiskSegments = new ArrayList<>();
        
        if (aqiContext.currentAqi != null && aqiContext.currentAqi > AQI_MODERATE_THRESHOLD) {
            List<AvoidSegmentInfo> realtimeAqiSegments = getHighPollutionSegmentsFromRealtimeData(
                profile.getRegionCode(), aqiContext.currentAqi
            );
            highRiskSegments.addAll(realtimeAqiSegments);
        }
        
        List<AvoidSegmentInfo> predictionSegments = getHighPollutionSegmentsFromPrediction(
            profile.getRegionCode()
        );
        highRiskSegments.addAll(predictionSegments);
        
        if (aqiContext.currentAqi != null && aqiContext.currentAqi > AQI_MODERATE_THRESHOLD) {
            List<AvoidSegmentInfo> congestionSegments = getCongestedSegments(profile.getRegionCode());
            highRiskSegments.addAll(congestionSegments);
        }
        
        Map<String, AvoidSegmentInfo> uniqueSegments = new LinkedHashMap<>();
        for (AvoidSegmentInfo info : highRiskSegments) {
            String key = info.roadName;
            if (uniqueSegments.containsKey(key)) {
                AvoidSegmentInfo existing = uniqueSegments.get(key);
                existing.severity = Math.max(existing.severity, info.severity);
                existing.reasons.addAll(info.reasons);
            } else {
                uniqueSegments.put(key, info);
            }
        }
        
        List<AvoidSegmentInfo> sortedSegments = new ArrayList<>(uniqueSegments.values());
        sortedSegments.sort((a, b) -> Integer.compare(b.severity, a.severity));
        
        for (AvoidSegmentInfo info : sortedSegments) {
            String reasons = String.join("、", info.reasons);
            segments.add(String.format("%s（%s）", info.roadName, reasons));
        }
        
        return segments;
    }
    
    private List<AvoidSegmentInfo> getHighPollutionSegmentsFromRealtimeData(String regionCode, int currentAqi) {
        List<AvoidSegmentInfo> segments = new ArrayList<>();
        
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusHours(2);
        
        List<AirQualityRecord> recentRecords = airQualityRepository
            .findByRegionCodeOrderByRecordTimeDesc(regionCode, PageRequest.of(0, 10));
        
        for (AirQualityRecord record : recentRecords) {
            if (record.getAqi() != null && record.getAqi() > AQI_MODERATE_THRESHOLD) {
                int severity = calculatePollutionSeverity(record.getAqi());
                String pollutantInfo = record.getPrimaryPollutant() != null 
                    ? record.getPrimaryPollutant().getDescription() 
                    : "空气污染";
                
                AvoidSegmentInfo info = new AvoidSegmentInfo();
                info.roadName = record.getStationName() + "周边区域";
                info.severity = severity;
                info.reasons.add(String.format("实时AQI:%d（%s）", record.getAqi(), pollutantInfo));
                segments.add(info);
            }
        }
        
        return segments;
    }
    
    private List<AvoidSegmentInfo> getHighPollutionSegmentsFromPrediction(String regionCode) {
        List<AvoidSegmentInfo> segments = new ArrayList<>();
        
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        
        List<AqiPrediction> predictions = predictionRepository.findPredictionsForAnalysis(
            regionCode, today, tomorrow.plusDays(1)
        );
        
        for (AqiPrediction prediction : predictions) {
            if (prediction.getPredictedAqi() != null && prediction.getPredictedAqi() > AQI_MODERATE_THRESHOLD) {
                int severity = calculatePollutionSeverity(prediction.getPredictedAqi());
                String pollutantInfo = prediction.getPredictedPrimaryPollutant() != null 
                    ? prediction.getPredictedPrimaryPollutant().getDescription() 
                    : "空气污染";
                
                AvoidSegmentInfo info = new AvoidSegmentInfo();
                info.roadName = prediction.getStationName() != null 
                    ? prediction.getStationName() + "周边区域" 
                    : "该区域";
                info.severity = severity;
                info.reasons.add(String.format("预测AQI:%d（%s，%s）", 
                    prediction.getPredictedAqi(), 
                    pollutantInfo,
                    prediction.getPredictionDate().equals(today) ? "今日" : "明日"));
                segments.add(info);
            }
        }
        
        return segments;
    }
    
    private List<AvoidSegmentInfo> getCongestedSegments(String regionCode) {
        List<AvoidSegmentInfo> segments = new ArrayList<>();
        
        List<TrafficFlowData.CongestionLevel> highCongestion = Arrays.asList(
            TrafficFlowData.CongestionLevel.CONGESTED,
            TrafficFlowData.CongestionLevel.SEVERE
        );
        
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusHours(24);
        
        List<TrafficFlowData> congestedRoads = trafficFlowRepository.findByRegionCodeAndCongestionLevelInAndRecordTimeBetween(
            regionCode, highCongestion, startTime, endTime
        );
        
        for (TrafficFlowData road : congestedRoads) {
            int severity = road.getCongestionLevel() == TrafficFlowData.CongestionLevel.SEVERE ? 3 : 2;
            
            AvoidSegmentInfo info = new AvoidSegmentInfo();
            info.roadName = road.getRoadName();
            info.severity = severity;
            info.reasons.add(String.format("拥堵等级：%s", 
                road.getCongestionLevel() != null ? road.getCongestionLevel().getDescription() : "未知"));
            segments.add(info);
        }
        
        return segments;
    }
    
    private int calculatePollutionSeverity(int aqi) {
        if (aqi > AQI_UNHEALTHY_THRESHOLD) {
            return 4;
        } else if (aqi > AQI_UNHEALTHY_SENSITIVE_THRESHOLD) {
            return 3;
        } else if (aqi > AQI_MODERATE_THRESHOLD) {
            return 2;
        } else if (aqi > AQI_GOOD_THRESHOLD) {
            return 1;
        }
        return 0;
    }
    
    private static class AvoidSegmentInfo {
        String roadName;
        int severity;
        Set<String> reasons = new LinkedHashSet<>();
    }

    private String generateTravelAdvice(
            UserHealthProfile profile,
            AqiContext aqiContext,
            PersonalizedTravelAdvice.RiskLevel riskLevel
    ) {
        StringBuilder advice = new StringBuilder();
        
        switch (riskLevel) {
            case VERY_HIGH:
                advice.append("建议取消或推迟非必要出行。");
                if (profile.getCommuteMode() != null) {
                    if (profile.getCommuteMode() == UserHealthProfile.CommuteMode.BICYCLE ||
                        profile.getCommuteMode() == UserHealthProfile.CommuteMode.WALKING) {
                        advice.append("骑行/步行易暴露在污染空气中，建议改乘公共交通工具。");
                    } else if (profile.getCommuteMode() == UserHealthProfile.CommuteMode.DRIVING) {
                        advice.append("驾车时请关闭车窗，开启内循环模式。");
                    }
                }
                break;
                
            case HIGH:
                advice.append("建议减少不必要的出行。");
                if (profile.getCommuteMode() != null) {
                    if (profile.getCommuteMode() == UserHealthProfile.CommuteMode.BICYCLE) {
                        advice.append("骑行时建议佩戴口罩，并减少骑行时间。");
                    }
                }
                break;
                
            case MEDIUM:
                advice.append("可正常出行，但敏感人群建议在高峰期佩戴口罩。");
                break;
                
            default:
                advice.append("空气质量良好，适合各种出行方式。");
        }
        
        return advice.toString();
    }

    private String generateExerciseAdvice(
            UserHealthProfile profile,
            AqiContext aqiContext,
            PersonalizedTravelAdvice.RiskLevel riskLevel
    ) {
        StringBuilder advice = new StringBuilder();
        
        switch (riskLevel) {
            case VERY_HIGH:
                advice.append("建议避免所有户外运动，改为室内运动。");
                break;
                
            case HIGH:
                advice.append("建议减少户外运动时间和强度。");
                if (profile.getExerciseFrequency() != null) {
                    if (profile.getExerciseFrequency() == UserHealthProfile.ExerciseFrequency.DAILY) {
                        advice.append("日常锻炼者可选择室内健身房或进行轻度室内运动。");
                    }
                }
                break;
                
            case MEDIUM:
                advice.append("可进行户外运动，但敏感人群建议缩短运动时间。");
                advice.append("避免在交通繁忙区域运动。");
                break;
                
            default:
                advice.append("适合各种户外运动，请继续保持良好的运动习惯。");
        }
        
        return advice.toString();
    }

    private boolean shouldRecommendMask(
            PersonalizedTravelAdvice.RiskLevel riskLevel,
            HealthAssessment healthAssessment
    ) {
        if (riskLevel == PersonalizedTravelAdvice.RiskLevel.VERY_HIGH ||
            riskLevel == PersonalizedTravelAdvice.RiskLevel.HIGH) {
            return true;
        }
        
        if (riskLevel == PersonalizedTravelAdvice.RiskLevel.MEDIUM &&
            healthAssessment.factor.compareTo(BigDecimal.valueOf(1.2)) >= 0) {
            return true;
        }
        
        return false;
    }

    private HealthIntervention.MaskType getRecommendedMaskType(
            UserHealthProfile profile,
            AqiContext aqiContext
    ) {
        boolean hasMatchingAllergyPollutant = checkAllergyPollutantMatch(profile, aqiContext);
        boolean hasRespiratoryDisease = profile.getHasRespiratoryDisease() != null && profile.getHasRespiratoryDisease();
        boolean isInAllergySeason = isInAllergySeason(profile);
        
        int protectionLevel = 0;
        
        if (hasRespiratoryDisease) {
            protectionLevel = Math.max(protectionLevel, 3);
        }
        
        if (hasMatchingAllergyPollutant) {
            if (isInAllergySeason) {
                protectionLevel = Math.max(protectionLevel, 3);
            } else {
                protectionLevel = Math.max(protectionLevel, 2);
            }
        }
        
        if (aqiContext.currentAqi != null) {
            if (aqiContext.currentAqi > AQI_UNHEALTHY_SENSITIVE_THRESHOLD) {
                protectionLevel = Math.max(protectionLevel, 3);
            } else if (aqiContext.currentAqi > AQI_MODERATE_THRESHOLD) {
                protectionLevel = Math.max(protectionLevel, 2);
            }
        }
        
        if (hasMatchingAllergyPollutant && aqiContext.currentAqi != null && 
            aqiContext.currentAqi > AQI_MODERATE_THRESHOLD) {
            protectionLevel = Math.max(protectionLevel, 4);
        }
        
        return switch (protectionLevel) {
            case 4 -> HealthIntervention.MaskType.FFP2;
            case 3 -> HealthIntervention.MaskType.KN95;
            case 2 -> HealthIntervention.MaskType.SURGICAL;
            default -> HealthIntervention.MaskType.SURGICAL;
        };
    }
    
    private boolean checkAllergyPollutantMatch(UserHealthProfile profile, AqiContext aqiContext) {
        if (profile.getHasAllergy() == null || !profile.getHasAllergy()) {
            return false;
        }
        
        if (aqiContext.primaryPollutant == null) {
            return false;
        }
        
        Set<UserHealthProfile.AllergyType> allergyTypes = profile.getAllergyTypes();
        if (allergyTypes == null || allergyTypes.isEmpty()) {
            return false;
        }
        
        for (UserHealthProfile.AllergyType allergy : allergyTypes) {
            Set<PollutantType> relatedPollutants = ALLERGY_POLLUTANT_MAPPING.get(allergy);
            if (relatedPollutants != null && relatedPollutants.contains(aqiContext.primaryPollutant)) {
                return true;
            }
        }
        
        return false;
    }
    
    private boolean isInAllergySeason(UserHealthProfile profile) {
        if (profile.getAllergyTypes() == null || profile.getAllergyTypes().isEmpty()) {
            return false;
        }
        
        boolean hasSeasonalAllergy = profile.getAllergyTypes().contains(UserHealthProfile.AllergyType.POLLEN) ||
            profile.getAllergyTypes().contains(UserHealthProfile.AllergyType.MOLD);
        
        if (!hasSeasonalAllergy) {
            return false;
        }
        
        Month currentMonth = LocalDate.now().getMonth();
        
        if (profile.getAllergySeasonStartMonth() != null && profile.getAllergySeasonEndMonth() != null) {
            int startMonth = profile.getAllergySeasonStartMonth();
            int endMonth = profile.getAllergySeasonEndMonth();
            int current = currentMonth.getValue();
            
            if (startMonth <= endMonth) {
                return current >= startMonth && current <= endMonth;
            } else {
                return current >= startMonth || current <= endMonth;
            }
        }
        
        return isDefaultAllergySeason(currentMonth);
    }
    
    private boolean isDefaultAllergySeason(Month month) {
        return month == Month.MARCH || month == Month.APRIL || month == Month.MAY ||
            month == Month.SEPTEMBER || month == Month.OCTOBER;
    }

    public Page<PersonalizedTravelAdvice> getTravelAdviceHistory(
            String userId,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("adviceDate").descending());
        
        if (startDate != null && endDate != null) {
            return travelAdviceRepository.findByUserIdAndAdviceDateBetween(
                userId, startDate, endDate
            ).stream().collect(
                () -> new org.springframework.data.domain.PageImpl<>(
                    new java.util.ArrayList<>(),
                    pageable,
                    0
                ),
                (p, item) -> p.getContent().add(item),
                (p1, p2) -> p1.getContent().addAll(p2.getContent())
            );
        }
        
        return travelAdviceRepository.findByUserIdOrderByAdviceDateDesc(userId, pageable);
    }

    public Optional<PersonalizedTravelAdvice> getLatestTravelAdvice(String userId) {
        return travelAdviceRepository.findFirstByUserIdOrderByAdviceDateDesc(userId);
    }

    private static class HealthAssessment {
        BigDecimal factor;
        String description;
        
        HealthAssessment(BigDecimal factor, String description) {
            this.factor = factor;
            this.description = description;
        }
    }

    private static class TimeWindow {
        LocalTime start;
        LocalTime end;
        String description;
        
        TimeWindow(LocalTime start, LocalTime end, String description) {
            this.start = start;
            this.end = end;
            this.description = description;
        }
    }

    private static class AqiContext {
        Integer currentAqi;
        AirQualityLevel currentLevel;
        PollutantType primaryPollutant;
        Integer predictionMinAqi;
        Integer predictionMaxAqi;
    }

    @Transactional
    public UserCommuteRoute createCommuteRoute(UserCommuteRoute route) {
        if (route.getUserId() == null || route.getUserId().isEmpty()) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        
        if (route.getStartAddress() == null || route.getStartAddress().isEmpty()) {
            throw new IllegalArgumentException("起点地址不能为空");
        }
        
        if (route.getEndAddress() == null || route.getEndAddress().isEmpty()) {
            throw new IllegalArgumentException("终点地址不能为空");
        }
        
        route.setRouteCode(generateRouteCode());
        
        if (route.getIsPreferred() != null && route.getIsPreferred()) {
            List<UserCommuteRoute> existingRoutes = commuteRouteRepository.findByUserIdAndIsActiveTrue(route.getUserId());
            for (UserCommuteRoute existing : existingRoutes) {
                if (existing.getIsPreferred() != null && existing.getIsPreferred()) {
                    existing.setIsPreferred(false);
                    commuteRouteRepository.save(existing);
                }
            }
        }
        
        UserCommuteRoute savedRoute = commuteRouteRepository.save(route);
        
        updateNearbyPharmacies(savedRoute);
        
        return savedRoute;
    }

    @Transactional
    public UserCommuteRoute updateCommuteRoute(Long id, UserCommuteRoute routeUpdates) {
        Optional<UserCommuteRoute> existingOpt = commuteRouteRepository.findById(id);
        if (existingOpt.isEmpty()) {
            throw new IllegalArgumentException("通勤路线不存在");
        }
        
        UserCommuteRoute existing = existingOpt.get();
        
        if (routeUpdates.getRouteName() != null) {
            existing.setRouteName(routeUpdates.getRouteName());
        }
        if (routeUpdates.getRouteType() != null) {
            existing.setRouteType(routeUpdates.getRouteType());
        }
        if (routeUpdates.getStartAddress() != null) {
            existing.setStartAddress(routeUpdates.getStartAddress());
        }
        if (routeUpdates.getStartLatitude() != null) {
            existing.setStartLatitude(routeUpdates.getStartLatitude());
        }
        if (routeUpdates.getStartLongitude() != null) {
            existing.setStartLongitude(routeUpdates.getStartLongitude());
        }
        if (routeUpdates.getEndAddress() != null) {
            existing.setEndAddress(routeUpdates.getEndAddress());
        }
        if (routeUpdates.getEndLatitude() != null) {
            existing.setEndLatitude(routeUpdates.getEndLatitude());
        }
        if (routeUpdates.getEndLongitude() != null) {
            existing.setEndLongitude(routeUpdates.getEndLongitude());
        }
        if (routeUpdates.getWaypoints() != null) {
            existing.setWaypoints(routeUpdates.getWaypoints());
        }
        if (routeUpdates.getDistanceKm() != null) {
            existing.setDistanceKm(routeUpdates.getDistanceKm());
        }
        if (routeUpdates.getEstimatedDurationMinutes() != null) {
            existing.setEstimatedDurationMinutes(routeUpdates.getEstimatedDurationMinutes());
        }
        if (routeUpdates.getCommuteMode() != null) {
            existing.setCommuteMode(routeUpdates.getCommuteMode());
        }
        if (routeUpdates.getMorningCommuteStart() != null) {
            existing.setMorningCommuteStart(routeUpdates.getMorningCommuteStart());
        }
        if (routeUpdates.getMorningCommuteEnd() != null) {
            existing.setMorningCommuteEnd(routeUpdates.getMorningCommuteEnd());
        }
        if (routeUpdates.getEveningCommuteStart() != null) {
            existing.setEveningCommuteStart(routeUpdates.getEveningCommuteStart());
        }
        if (routeUpdates.getEveningCommuteEnd() != null) {
            existing.setEveningCommuteEnd(routeUpdates.getEveningCommuteEnd());
        }
        if (routeUpdates.getWorkDays() != null) {
            existing.setWorkDays(routeUpdates.getWorkDays());
        }
        if (routeUpdates.getIsPreferred() != null && routeUpdates.getIsPreferred()) {
            List<UserCommuteRoute> existingRoutes = commuteRouteRepository.findByUserIdAndIsActiveTrue(existing.getUserId());
            for (UserCommuteRoute r : existingRoutes) {
                if (!r.getId().equals(id) && r.getIsPreferred() != null && r.getIsPreferred()) {
                    r.setIsPreferred(false);
                    commuteRouteRepository.save(r);
                }
            }
            existing.setIsPreferred(true);
        }
        
        existing.setUpdatedAt(LocalDateTime.now());
        
        UserCommuteRoute updatedRoute = commuteRouteRepository.save(existing);
        
        updateNearbyPharmacies(updatedRoute);
        
        return updatedRoute;
    }

    @Transactional
    public void deleteCommuteRoute(Long id) {
        Optional<UserCommuteRoute> existingOpt = commuteRouteRepository.findById(id);
        if (existingOpt.isEmpty()) {
            throw new IllegalArgumentException("通勤路线不存在");
        }
        
        UserCommuteRoute existing = existingOpt.get();
        existing.setIsActive(false);
        existing.setUpdatedAt(LocalDateTime.now());
        
        commuteRouteRepository.save(existing);
    }

    public Optional<UserCommuteRoute> getCommuteRouteById(Long id) {
        return commuteRouteRepository.findById(id);
    }

    public List<UserCommuteRoute> getCommuteRoutesByUserId(String userId) {
        return commuteRouteRepository.findActiveRoutesByUserId(userId);
    }

    public Optional<UserCommuteRoute> getPreferredCommuteRoute(String userId) {
        return commuteRouteRepository.findByUserIdAndIsPreferredTrue(userId);
    }

    public List<PharmacyLocation> getNearbyPharmaciesForRoute(UserCommuteRoute route) {
        List<PharmacyLocation> pharmacies = new ArrayList<>();
        
        if (route.getStartLatitude() != null && route.getStartLongitude() != null) {
            List<PharmacyLocation> startPharmacies = findNearbyPharmacies(
                route.getStartLatitude(),
                route.getStartLongitude()
            );
            pharmacies.addAll(startPharmacies);
        }
        
        if (route.getEndLatitude() != null && route.getEndLongitude() != null) {
            List<PharmacyLocation> endPharmacies = findNearbyPharmacies(
                route.getEndLatitude(),
                route.getEndLongitude()
            );
            pharmacies.addAll(endPharmacies);
        }
        
        Map<Long, PharmacyLocation> uniquePharmacies = new LinkedHashMap<>();
        for (PharmacyLocation pharmacy : pharmacies) {
            uniquePharmacies.put(pharmacy.getId(), pharmacy);
        }
        
        return new ArrayList<>(uniquePharmacies.values());
    }

    private List<PharmacyLocation> findNearbyPharmacies(double lat, double lng) {
        double latRange = PHARMACY_SEARCH_RADIUS_KM / 111.0;
        double lngRange = PHARMACY_SEARCH_RADIUS_KM / (111.0 * Math.cos(Math.toRadians(lat)));
        
        List<PharmacyLocation> candidates = pharmacyLocationRepository.findActivePharmaciesInArea(
            lat - latRange,
            lat + latRange,
            lng - lngRange,
            lng + lngRange
        );
        
        List<PharmacyLocationWithDistance> withDistance = new ArrayList<>();
        for (PharmacyLocation pharmacy : candidates) {
            if (pharmacy.getLatitude() != null && pharmacy.getLongitude() != null) {
                double distance = calculateDistance(
                    lat, lng,
                    pharmacy.getLatitude(), pharmacy.getLongitude()
                );
                if (distance <= PHARMACY_SEARCH_RADIUS_KM) {
                    withDistance.add(new PharmacyLocationWithDistance(pharmacy, distance));
                }
            }
        }
        
        withDistance.sort(Comparator.comparingDouble(p -> p.distance));
        
        List<PharmacyLocation> result = new ArrayList<>();
        for (int i = 0; i < Math.min(5, withDistance.size()); i++) {
            PharmacyLocationWithDistance pwd = withDistance.get(i);
            pwd.pharmacy.setDistanceFromRoute(BigDecimal.valueOf(pwd.distance).setScale(2, RoundingMode.HALF_UP));
            pwd.pharmacy.setWalkTimeMinutes(estimateWalkTime(pwd.distance));
            result.add(pwd.pharmacy);
        }
        
        return result;
    }

    private void updateNearbyPharmacies(UserCommuteRoute route) {
        List<PharmacyLocation> pharmacies = getNearbyPharmaciesForRoute(route);
        
        if (!pharmacies.isEmpty()) {
            List<Map<String, Object>> pharmacyInfo = new ArrayList<>();
            for (PharmacyLocation pharmacy : pharmacies) {
                Map<String, Object> info = new LinkedHashMap<>();
                info.put("id", pharmacy.getId());
                info.put("name", pharmacy.getPharmacyName());
                info.put("address", pharmacy.getAddress());
                info.put("latitude", pharmacy.getLatitude());
                info.put("longitude", pharmacy.getLongitude());
                info.put("phone", pharmacy.getPhoneNumber());
                info.put("businessHours", pharmacy.getBusinessHours());
                info.put("is24h", pharmacy.getIs24h());
                info.put("distanceKm", pharmacy.getDistanceFromRoute());
                info.put("walkTimeMinutes", pharmacy.getWalkTimeMinutes());
                info.put("rating", pharmacy.getRating());
                pharmacyInfo.add(info);
            }
            
            try {
                ObjectMapper mapper = new ObjectMapper();
                route.setNearbyPharmacies(mapper.writeValueAsString(pharmacyInfo));
                commuteRouteRepository.save(route);
            } catch (Exception e) {
                System.err.println("序列化药店信息失败: " + e.getMessage());
            }
        }
    }

    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return EARTH_RADIUS_KM * c;
    }

    private Integer estimateWalkTime(double distanceKm) {
        double walkSpeedKmPerHour = 4.5;
        double timeHours = distanceKm / walkSpeedKmPerHour;
        return (int) Math.ceil(timeHours * 60);
    }

    private String generateRouteCode() {
        return "ROUTE_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static class PharmacyLocationWithDistance {
        PharmacyLocation pharmacy;
        double distance;

        PharmacyLocationWithDistance(PharmacyLocation pharmacy, double distance) {
            this.pharmacy = pharmacy;
            this.distance = distance;
        }
    }

    @Transactional
    public PersonalizedTravelAdvice generateTravelAdviceWithRoute(String userId, Long routeId) {
        Optional<UserHealthProfile> profileOpt = userProfileRepository.findByUserId(userId);
        if (profileOpt.isEmpty()) {
            throw new IllegalArgumentException("用户健康档案不存在，请先创建档案");
        }
        
        Optional<UserCommuteRoute> routeOpt = routeId != null ? 
            commuteRouteRepository.findById(routeId) : 
            commuteRouteRepository.findByUserIdAndIsPreferredTrue(userId);
        
        PersonalizedTravelAdvice baseAdvice = generateTravelAdvice(userId);
        
        if (routeOpt.isPresent()) {
            UserCommuteRoute route = routeOpt.get();
            
            List<PharmacyLocation> pharmacies = getNearbyPharmaciesForRoute(route);
            
            StringBuilder pharmacyInfo = new StringBuilder();
            for (int i = 0; i < pharmacies.size(); i++) {
                if (i > 0) pharmacyInfo.append("; ");
                PharmacyLocation p = pharmacies.get(i);
                pharmacyInfo.append(p.getPharmacyName())
                    .append(" (距离: ").append(p.getDistanceFromRoute()).append("km, ")
                    .append("步行: ").append(p.getWalkTimeMinutes()).append("分钟");
                if (p.getIs24h() != null && p.getIs24h()) {
                    pharmacyInfo.append(", 24小时营业");
                }
                pharmacyInfo.append(")");
            }
            
            if (pharmacyInfo.length() > 0) {
                String existingAdvice = baseAdvice.getTravelAdvice() != null ? baseAdvice.getTravelAdvice() : "";
                baseAdvice.setTravelAdvice(existingAdvice + " 沿途药店：" + pharmacyInfo.toString());
            }
            
            if (route.getAvoidSegments() != null && !route.getAvoidSegments().isEmpty()) {
                String existingAvoid = baseAdvice.getAvoidSegments() != null ? baseAdvice.getAvoidSegments() : "";
                if (!existingAvoid.isEmpty()) {
                    existingAvoid += "; ";
                }
                baseAdvice.setAvoidSegments(existingAvoid + route.getAvoidSegments());
            }
        }
        
        return baseAdvice;
    }
    
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void refreshAllRoutePharmaciesDaily() {
        List<UserCommuteRoute> activeRoutes = commuteRouteRepository.findActiveRoutes();
        
        int refreshedCount = 0;
        for (UserCommuteRoute route : activeRoutes) {
            try {
                updateNearbyPharmacies(route);
                route.setUpdatedAt(LocalDateTime.now());
                commuteRouteRepository.save(route);
                refreshedCount++;
            } catch (Exception e) {
                System.err.println("刷新路线药店信息失败，路线ID: " + route.getId() + ", 错误: " + e.getMessage());
            }
        }
        
        System.out.println("定时任务完成：共刷新 " + refreshedCount + " 条路线的药店信息");
    }
    
    @Transactional
    public void refreshRoutePharmacies(Long routeId) {
        Optional<UserCommuteRoute> routeOpt = commuteRouteRepository.findById(routeId);
        if (routeOpt.isEmpty()) {
            throw new IllegalArgumentException("路线不存在");
        }
        
        UserCommuteRoute route = routeOpt.get();
        updateNearbyPharmacies(route);
        route.setUpdatedAt(LocalDateTime.now());
        commuteRouteRepository.save(route);
    }
}
