package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.NotificationRecordRepository;
import com.aqi.repository.UserHealthProfileRepository;
import com.aqi.repository.AqiPredictionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class NotificationService {

    @Autowired
    private NotificationRecordRepository notificationRepository;

    @Autowired
    private UserHealthProfileRepository userProfileRepository;

    @Autowired
    private AqiPredictionRepository predictionRepository;

    private static final int HIGH_AQI_THRESHOLD = 150;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Transactional
    public NotificationRecord createNotification(
            String userId,
            String regionCode,
            NotificationRecord.NotificationType type,
            String messageTitle,
            String messageContent,
            NotificationRecord.NotificationChannel channel,
            String targetPhone,
            Integer triggerAqiMin,
            Integer triggerAqiMax,
            AirQualityLevel aqiLevel,
            PollutantType primaryPollutant,
            String maskRecommendation,
            String sensitiveGroupAdvice
    ) {
        NotificationRecord record = new NotificationRecord();
        record.setNotificationCode(generateNotificationCode());
        record.setUserId(userId);
        record.setRegionCode(regionCode);
        record.setNotificationType(type);
        record.setChannel(channel);
        record.setTargetPhone(targetPhone);
        record.setMessageTitle(messageTitle);
        record.setMessageContent(messageContent);
        record.setTriggerAqiMin(triggerAqiMin);
        record.setTriggerAqiMax(triggerAqiMax);
        record.setTriggerDate(LocalDate.now());
        record.setAqiLevel(aqiLevel);
        record.setPrimaryPollutant(primaryPollutant);
        record.setMaskRecommendation(maskRecommendation);
        record.setSensitiveGroupAdvice(sensitiveGroupAdvice);
        record.setStatus(NotificationRecord.NotificationStatus.PENDING);
        
        return notificationRepository.save(record);
    }

    @Transactional
    public List<NotificationRecord> createHighAqiNotifications(
            String regionCode,
            int forecastAqiMin,
            int forecastAqiMax,
            AirQualityLevel aqiLevel,
            PollutantType primaryPollutant
    ) {
        List<NotificationRecord> notifications = new ArrayList<>();
        
        List<UserHealthProfile> sensitiveUsers = userProfileRepository.findSensitiveUsersByRegionCode(regionCode);
        
        String messageTitle = generateNotificationTitle(forecastAqiMax, aqiLevel);
        String messageContent = generateNotificationContent(forecastAqiMin, forecastAqiMax, aqiLevel, primaryPollutant);
        String maskRecommendation = generateMaskRecommendation(aqiLevel);
        String sensitiveGroupAdvice = generateSensitiveGroupAdvice(aqiLevel);
        
        for (UserHealthProfile user : sensitiveUsers) {
            NotificationRecord record = createNotification(
                user.getUserId(),
                regionCode,
                NotificationRecord.NotificationType.AQI_WARNING,
                messageTitle,
                messageContent,
                NotificationRecord.NotificationChannel.APP_PUSH,
                null,
                forecastAqiMin,
                forecastAqiMax,
                aqiLevel,
                primaryPollutant,
                maskRecommendation,
                sensitiveGroupAdvice
            );
            notifications.add(record);
        }
        
        return notifications;
    }

    @Transactional
    public NotificationRecord sendNotification(Long notificationId) {
        Optional<NotificationRecord> recordOpt = notificationRepository.findById(notificationId);
        if (recordOpt.isEmpty()) {
            throw new IllegalArgumentException("通知记录不存在");
        }
        
        NotificationRecord record = recordOpt.get();
        record.setStatus(NotificationRecord.NotificationStatus.SENDING);
        notificationRepository.save(record);
        
        try {
            doSendNotification(record);
            
            record.setStatus(NotificationRecord.NotificationStatus.SENT);
            record.setSentAt(LocalDateTime.now());
            record.setDelivered(true);
            
            return notificationRepository.save(record);
        } catch (Exception e) {
            record.setStatus(NotificationRecord.NotificationStatus.FAILED);
            record.setErrorMessage(e.getMessage());
            record.setRetryCount(record.getRetryCount() != null ? record.getRetryCount() + 1 : 1);
            
            return notificationRepository.save(record);
        }
    }

    private void doSendNotification(NotificationRecord record) {
        // 这里是实际发送通知的实现
        // 可以集成短信网关、App推送服务等
        
        // 模拟发送成功
        // 实际项目中需要替换为真实的发送逻辑
        System.out.println("发送通知: " + record.getMessageTitle());
        System.out.println("内容: " + record.getMessageContent());
    }

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void checkAndSendAqiWarnings() {
        LocalDate today = LocalDate.now();
        LocalDate forecastStart = today.plusDays(1);
        LocalDate forecastEnd = today.plusDays(3);
        
        List<AirQualityLevel> riskyLevels = Arrays.asList(
            AirQualityLevel.LIGHT_POLLUTION,
            AirQualityLevel.MODERATE_POLLUTION,
            AirQualityLevel.HEAVY_POLLUTION,
            AirQualityLevel.SEVERE_POLLUTION
        );
        
        // 这里需要遍历所有区域进行检查
        // 为简化实现，这里需要从其他数据源获取所有区域
        
        System.out.println("执行定时任务：检查并发送AQI预警通知");
    }

    private String generateNotificationCode() {
        return "NOTI_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String generateNotificationTitle(int maxAqi, AirQualityLevel level) {
        if (maxAqi >= 300) {
            return "【紧急预警】空气质量严重污染，请立即采取防护措施";
        } else if (maxAqi >= 200) {
            return "【红色预警】空气质量重度污染，敏感人群请避免外出";
        } else if (maxAqi >= 150) {
            return "【橙色预警】空气质量中度污染，建议佩戴口罩";
        } else if (maxAqi >= 100) {
            return "【黄色预警】空气质量轻度污染，敏感人群请注意";
        } else {
            return "空气质量良好";
        }
    }

    private String generateNotificationContent(
            int minAqi, 
            int maxAqi, 
            AirQualityLevel level, 
            PollutantType primaryPollutant
    ) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("未来3天空气质量预警：\n\n");
        sb.append(String.format("预测AQI范围：%d - %d\n", minAqi, maxAqi));
        sb.append(String.format("空气质量等级：%s\n", level != null ? getLevelName(level) : "未知"));
        
        if (primaryPollutant != null) {
            sb.append(String.format("首要污染物：%s\n", primaryPollutant.getDescription()));
        }
        
        sb.append("\n防护建议：\n");
        
        if (maxAqi >= 200) {
            sb.append("1. 建议儿童、老年人和呼吸道、心脑血管疾病及其他慢性疾病患者留在室内，避免体力消耗\n");
            sb.append("2. 建议停止所有户外活动\n");
            sb.append("3. 必须外出时请佩戴N95/KN95口罩\n");
            sb.append("4. 保持室内门窗紧闭，开启空气净化器\n");
        } else if (maxAqi >= 150) {
            sb.append("1. 儿童、老年人和呼吸道、心脑血管疾病及其他慢性疾病患者应留在室内，避免户外活动\n");
            sb.append("2. 一般人群减少户外活动\n");
            sb.append("3. 外出时请佩戴KN95/N95或医用外科口罩\n");
            sb.append("4. 建议关闭门窗\n");
        } else if (maxAqi >= 100) {
            sb.append("1. 儿童、老年人及心脏病、呼吸系统疾病患者应减少长时间、高强度的户外锻炼\n");
            sb.append("2. 一般人群适量减少户外活动\n");
            sb.append("3. 敏感人群外出时建议佩戴口罩\n");
        }
        
        return sb.toString();
    }

    private String generateMaskRecommendation(AirQualityLevel level) {
        if (level == null) return "普通口罩";
        
        return switch (level) {
            case SEVERE_POLLUTION, HEAVY_POLLUTION -> "N95/KN95口罩";
            case MODERATE_POLLUTION -> "KN95或医用外科口罩";
            case LIGHT_POLLUTION -> "医用外科口罩";
            default -> "普通口罩";
        };
    }

    private String generateSensitiveGroupAdvice(AirQualityLevel level) {
        if (level == null) return "请减少户外活动";
        
        return switch (level) {
            case SEVERE_POLLUTION -> "建议留在室内，避免任何户外活动";
            case HEAVY_POLLUTION -> "避免外出，如需就医请佩戴N95口罩";
            case MODERATE_POLLUTION -> "减少户外活动，外出时佩戴口罩";
            case LIGHT_POLLUTION -> "适量减少户外活动时间";
            default -> "可正常进行户外活动";
        };
    }

    private String getLevelName(AirQualityLevel level) {
        if (level == null) return "未知";
        return switch (level) {
            case EXCELLENT -> "优";
            case GOOD -> "良";
            case LIGHT_POLLUTION -> "轻度污染";
            case MODERATE_POLLUTION -> "中度污染";
            case HEAVY_POLLUTION -> "重度污染";
            case SEVERE_POLLUTION -> "严重污染";
        };
    }

    public Optional<NotificationRecord> getNotificationById(Long id) {
        return notificationRepository.findById(id);
    }

    public List<NotificationRecord> getNotificationsByUserId(String userId, int limit) {
        return notificationRepository.findByUserId(userId);
    }
}
