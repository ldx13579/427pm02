package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.UserHealthProfileRepository;
import com.aqi.repository.PersonalizedTravelAdviceRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.repository.AqiPredictionRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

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

    private static final int AQI_GOOD_THRESHOLD = 50;
    private static final int AQI_MODERATE_THRESHOLD = 100;
    private static final int AQI_UNHEALTHY_SENSITIVE_THRESHOLD = 150;
    private static final int AQI_UNHEALTHY_THRESHOLD = 200;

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
        
        if (aqiContext.currentAqi != null && aqiContext.currentAqi > AQI_MODERATE_THRESHOLD) {
            List<TrafficFlowData.CongestionLevel> highCongestion = Arrays.asList(
                TrafficFlowData.CongestionLevel.CONGESTED,
                TrafficFlowData.CongestionLevel.SEVERE
            );
            
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusHours(24);
            
            List<TrafficFlowData> congestedRoads = trafficFlowRepository.findByRegionCodeAndCongestionLevelInAndRecordTimeBetween(
                profile.getRegionCode(), highCongestion, startTime, endTime
            );
            
            for (TrafficFlowData road : congestedRoads) {
                segments.add(String.format("%s（拥堵等级：%s）", 
                    road.getRoadName(), 
                    road.getCongestionLevel() != null ? road.getCongestionLevel().getDescription() : "未知"));
            }
        }
        
        return segments;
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
        if (profile.getHasRespiratoryDisease() != null && profile.getHasRespiratoryDisease()) {
            return HealthIntervention.MaskType.KN95;
        }
        
        if (aqiContext.currentAqi != null && aqiContext.currentAqi > AQI_UNHEALTHY_SENSITIVE_THRESHOLD) {
            return HealthIntervention.MaskType.KN95;
        }
        
        return HealthIntervention.MaskType.SURGICAL;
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
}
