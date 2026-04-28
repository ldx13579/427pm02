package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.WindFieldDataRepository;
import com.aqi.repository.EnterpriseInfoRepository;
import com.aqi.repository.TrafficFlowDataRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.repository.MonitoringStationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BackwardTrajectoryService {

    @Autowired
    private WindFieldDataRepository windFieldDataRepository;

    @Autowired
    private EnterpriseInfoRepository enterpriseInfoRepository;

    @Autowired
    private TrafficFlowDataRepository trafficFlowDataRepository;

    @Autowired
    private AirQualityRecordRepository airQualityRecordRepository;

    @Autowired
    private MonitoringStationRepository monitoringStationRepository;

    private static final double WIND_SEARCH_RADIUS_KM = 10.0;
    private static final double KM_PER_DEGREE_LAT = 111.0;

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final int DEFAULT_BACKWARD_HOURS = 24;
    private static final int TIME_STEP_MINUTES = 30;
    private static final double CONFIDENCE_THRESHOLD = 0.5;

    public TrajectoryResult calculateBackwardTrajectory(
            String stationCode,
            LocalDateTime analysisTime,
            Integer backwardHours
    ) {
        var stationRecord = airQualityRecordRepository.findFirstByStationCodeOrderByRecordTimeDesc(stationCode);
        
        if (stationRecord.isEmpty()) {
            throw new IllegalArgumentException("未找到该监测点的空气质量数据");
        }
        
        AirQualityRecord record = stationRecord.get();
        
        double startLat;
        double startLng;
        var stationOpt = monitoringStationRepository.findByCode(stationCode);
        if (stationOpt.isPresent()) {
            MonitoringStation station = stationOpt.get();
            startLat = station.getLatitude() != null ? station.getLatitude() : 39.9042;
            startLng = station.getLongitude() != null ? station.getLongitude() : 116.4074;
        } else {
            startLat = 39.9042;
            startLng = 116.4074;
        }
        
        int hours = backwardHours != null ? backwardHours : DEFAULT_BACKWARD_HOURS;
        int totalSteps = hours * 60 / TIME_STEP_MINUTES;
        
        List<TrajectoryPoint> trajectoryPoints = new ArrayList<>();
        double currentLat = startLat;
        double currentLng = startLng;
        
        trajectoryPoints.add(new TrajectoryPoint(
            0, currentLat, currentLng, analysisTime, BigDecimal.ONE
        ));
        
        for (int i = 1; i <= totalSteps; i++) {
            LocalDateTime time = analysisTime.minusMinutes((long) i * TIME_STEP_MINUTES);
            
            WindInfo windInfo = getWindInfoAtLocation(currentLat, currentLng, time);
            
            if (windInfo == null) {
                windInfo = new WindInfo(BigDecimal.valueOf(5.0), 180);
            }
            
            double[] newCoords = calculateNextPosition(
                currentLat, currentLng, windInfo.speed, windInfo.direction, TIME_STEP_MINUTES
            );
            
            currentLat = newCoords[0];
            currentLng = newCoords[1];
            
            double confidence = calculateConfidence(windInfo, i, totalSteps);
            
            trajectoryPoints.add(new TrajectoryPoint(
                i, currentLat, currentLng, time, BigDecimal.valueOf(confidence)
            ));
        }
        
        List<SourceCandidate> candidates = identifySourceCandidates(trajectoryPoints, record);
        
        TrajectoryResult result = new TrajectoryResult();
        result.setStationCode(stationCode);
        result.setStationName(record.getStationName());
        result.setAnalysisTime(analysisTime);
        result.setBackwardHours(hours);
        result.setTrajectoryPoints(trajectoryPoints);
        result.setSourceCandidates(candidates);
        result.setTriggerAqi(record.getAqi());
        PollutantType primaryPollutant = record.getPrimaryPollutant();
        if (primaryPollutant == null) {
            primaryPollutant = PollutantType.PM2_5;
        }
        result.setTriggerPollutant(primaryPollutant);
        
        if (!candidates.isEmpty()) {
            result.setPrimarySource(candidates.get(0));
        }
        
        return result;
    }

    private WindInfo getWindInfoAtLocation(double lat, double lng, LocalDateTime time) {
        LocalDateTime startTime = time.minusHours(1);
        LocalDateTime endTime = time.plusHours(1);
        
        double latRange = WIND_SEARCH_RADIUS_KM / KM_PER_DEGREE_LAT;
        double lngRange = WIND_SEARCH_RADIUS_KM / (KM_PER_DEGREE_LAT * Math.cos(Math.toRadians(lat)));
        
        double latMin = lat - latRange;
        double latMax = lat + latRange;
        double lngMin = lng - lngRange;
        double lngMax = lng + lngRange;
        
        List<WindFieldData> windDataList = windFieldDataRepository.findByLatitudeBetweenAndLongitudeBetweenAndRecordTimeBetween(
            latMin, latMax, lngMin, lngMax, startTime, endTime
        );
        
        if (windDataList.isEmpty()) {
            windDataList = windFieldDataRepository.findByRecordTimeBetween(startTime, endTime);
        }
        
        if (windDataList.isEmpty()) {
            return null;
        }
        
        WindFieldData nearest = null;
        double minDistance = Double.MAX_VALUE;
        
        for (WindFieldData wind : windDataList) {
            if (wind.getLatitude() != null && wind.getLongitude() != null) {
                double distance = calculateDistance(lat, lng, wind.getLatitude(), wind.getLongitude());
                if (distance < minDistance) {
                    minDistance = distance;
                    nearest = wind;
                }
            }
        }
        
        if (nearest != null) {
            return new WindInfo(
                nearest.getWindSpeed() != null ? nearest.getWindSpeed() : BigDecimal.valueOf(5.0),
                nearest.getWindDirection() != null ? nearest.getWindDirection() : 180
            );
        }
        
        return null;
    }

    private double[] calculateNextPosition(
            double lat, double lng, BigDecimal speed, Integer direction, int timeMinutes
    ) {
        if (speed == null || direction == null || speed.compareTo(BigDecimal.ZERO) == 0) {
            return new double[]{lat, lng};
        }
        
        double speedKmH = speed.doubleValue() * 3.6;
        double distanceKm = speedKmH * (timeMinutes / 60.0);
        
        double bearingRad = Math.toRadians(direction);
        
        double latRad = Math.toRadians(lat);
        double lngRad = Math.toRadians(lng);
        
        double newLatRad = Math.asin(
            Math.sin(latRad) * Math.cos(distanceKm / EARTH_RADIUS_KM) +
            Math.cos(latRad) * Math.sin(distanceKm / EARTH_RADIUS_KM) * Math.cos(bearingRad)
        );
        
        double newLngRad = lngRad + Math.atan2(
            Math.sin(bearingRad) * Math.sin(distanceKm / EARTH_RADIUS_KM) * Math.cos(latRad),
            Math.cos(distanceKm / EARTH_RADIUS_KM) - Math.sin(latRad) * Math.sin(newLatRad)
        );
        
        return new double[]{
            Math.toDegrees(newLatRad),
            Math.toDegrees(newLngRad)
        };
    }

    private double calculateConfidence(WindInfo windInfo, int step, int totalSteps) {
        double timeDecay = 1.0 - ((double) step / totalSteps);
        
        double windConfidence = Math.min(1.0, windInfo.speed.doubleValue() / 20.0);
        
        return timeDecay * (0.5 + 0.5 * windConfidence);
    }

    private List<SourceCandidate> identifySourceCandidates(
            List<TrajectoryPoint> trajectoryPoints,
            AirQualityRecord record
    ) {
        List<SourceCandidate> candidates = new ArrayList<>();
        
        if (trajectoryPoints.isEmpty()) {
            return candidates;
        }
        
        TrajectoryPoint endPoint = trajectoryPoints.get(trajectoryPoints.size() - 1);
        
        double searchRadiusKm = 50.0;
        
        List<EnterpriseInfo> enterprises = enterpriseInfoRepository.findHighEmissionEnterprisesInArea(
            endPoint.latitude - 0.5,
            endPoint.latitude + 0.5,
            endPoint.longitude - 0.7,
            endPoint.longitude + 0.7
        );
        
        for (EnterpriseInfo enterprise : enterprises) {
            double distance = calculateDistance(
                endPoint.latitude, endPoint.longitude,
                enterprise.getLatitude(), enterprise.getLongitude()
            );
            
            if (distance <= searchRadiusKm) {
                SourceCandidate candidate = new SourceCandidate();
                candidate.setSourceType(PollutionSourceAnalysis.SourceType.INDUSTRIAL);
                candidate.setSourceId(enterprise.getEnterpriseCode());
                candidate.setSourceName(enterprise.getEnterpriseName());
                candidate.setLatitude(enterprise.getLatitude());
                candidate.setLongitude(enterprise.getLongitude());
                candidate.setDistanceKm(BigDecimal.valueOf(distance));
                candidate.setConfidence(calculateEnterpriseConfidence(enterprise, distance, record));
                candidate.setAdditionalInfo(buildEnterpriseInfo(enterprise));
                candidates.add(candidate);
            }
        }
        
        List<TrafficFlowData.CongestionLevel> congestionLevels = Arrays.asList(
            TrafficFlowData.CongestionLevel.CONGESTED,
            TrafficFlowData.CongestionLevel.SEVERE
        );
        
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusHours(24);
        
        List<TrafficFlowData> trafficFlows = trafficFlowDataRepository.findCongestedTrafficInArea(
            endPoint.latitude - 0.5,
            endPoint.latitude + 0.5,
            endPoint.longitude - 0.7,
            endPoint.longitude + 0.7,
            congestionLevels,
            startTime,
            endTime
        );
        
        for (TrafficFlowData traffic : trafficFlows) {
            double midLat = (traffic.getStartLatitude() + traffic.getEndLatitude()) / 2.0;
            double midLng = (traffic.getStartLongitude() + traffic.getEndLongitude()) / 2.0;
            
            double distance = calculateDistance(endPoint.latitude, endPoint.longitude, midLat, midLng);
            
            if (distance <= searchRadiusKm) {
                SourceCandidate candidate = new SourceCandidate();
                candidate.setSourceType(PollutionSourceAnalysis.SourceType.TRAFFIC);
                candidate.setSourceId(traffic.getRoadCode());
                candidate.setSourceName(traffic.getRoadName());
                candidate.setLatitude(midLat);
                candidate.setLongitude(midLng);
                candidate.setDistanceKm(BigDecimal.valueOf(distance));
                candidate.setConfidence(calculateTrafficConfidence(traffic, distance, record));
                candidate.setAdditionalInfo(buildTrafficInfo(traffic));
                candidates.add(candidate);
            }
        }
        
        candidates.sort((a, b) -> b.getConfidence().compareTo(a.getConfidence()));
        
        return candidates;
    }

    private BigDecimal calculateEnterpriseConfidence(
            EnterpriseInfo enterprise,
            double distance,
            AirQualityRecord record
    ) {
        double distanceFactor = Math.max(0.0, 1.0 - distance / 100.0);
        
        double emissionFactor = 0.5;
        if (enterprise.getAnnualEmissionCo2() != null) {
            emissionFactor = Math.min(1.0, enterprise.getAnnualEmissionCo2().doubleValue() / 10000.0);
        }
        
        double keyMonitorFactor = enterprise.getIsKeyMonitor() != null && enterprise.getIsKeyMonitor() ? 1.2 : 1.0;
        
        double violationFactor = 1.0;
        if (enterprise.getViolationCount() != null && enterprise.getViolationCount() > 0) {
            violationFactor = 1.0 + Math.min(0.5, enterprise.getViolationCount() * 0.1);
        }
        
        double confidence = distanceFactor * emissionFactor * keyMonitorFactor * violationFactor;
        
        return BigDecimal.valueOf(Math.min(1.0, confidence)).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateTrafficConfidence(
            TrafficFlowData traffic,
            double distance,
            AirQualityRecord record
    ) {
        double distanceFactor = Math.max(0.0, 1.0 - distance / 100.0);
        
        double congestionFactor = 0.3;
        if (traffic.getCongestionLevel() == TrafficFlowData.CongestionLevel.SEVERE) {
            congestionFactor = 1.0;
        } else if (traffic.getCongestionLevel() == TrafficFlowData.CongestionLevel.CONGESTED) {
            congestionFactor = 0.7;
        } else if (traffic.getCongestionLevel() == TrafficFlowData.CongestionLevel.SLOW) {
            congestionFactor = 0.4;
        }
        
        double heavyDutyFactor = 0.5;
        if (traffic.getHeavyDutyRatio() != null) {
            heavyDutyFactor = traffic.getHeavyDutyRatio().doubleValue() / 100.0;
        }
        
        double volumeFactor = 0.5;
        if (traffic.getTrafficVolume() != null) {
            volumeFactor = Math.min(1.0, traffic.getTrafficVolume() / 5000.0);
        }
        
        double confidence = distanceFactor * congestionFactor * (0.5 + 0.5 * heavyDutyFactor) * volumeFactor;
        
        return BigDecimal.valueOf(Math.min(1.0, confidence)).setScale(4, RoundingMode.HALF_UP);
    }

    private String buildEnterpriseInfo(EnterpriseInfo enterprise) {
        StringBuilder sb = new StringBuilder();
        sb.append("行业类型: ").append(enterprise.getIndustryCategory() != null ? 
            enterprise.getIndustryCategory().getDescription() : "未知");
        if (enterprise.getIsKeyMonitor() != null && enterprise.getIsKeyMonitor()) {
            sb.append(" | 重点监控企业");
        }
        if (enterprise.getViolationCount() != null && enterprise.getViolationCount() > 0) {
            sb.append(" | 违规记录: ").append(enterprise.getViolationCount()).append("次");
        }
        if (enterprise.getAnnualEmissionCo2() != null) {
            sb.append(" | 年CO2排放: ").append(enterprise.getAnnualEmissionCo2()).append("吨");
        }
        return sb.toString();
    }

    private String buildTrafficInfo(TrafficFlowData traffic) {
        StringBuilder sb = new StringBuilder();
        sb.append("拥堵等级: ").append(traffic.getCongestionLevel() != null ? 
            traffic.getCongestionLevel().getDescription() : "未知");
        if (traffic.getTrafficVolume() != null) {
            sb.append(" | 车流量: ").append(traffic.getTrafficVolume()).append("辆");
        }
        if (traffic.getAverageSpeed() != null) {
            sb.append(" | 平均速度: ").append(traffic.getAverageSpeed()).append("km/h");
        }
        if (traffic.getHeavyDutyRatio() != null) {
            sb.append(" | 重型车占比: ").append(traffic.getHeavyDutyRatio()).append("%");
        }
        return sb.toString();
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

    private double getStationLatitude(String stationCode) {
        return 39.9042;
    }

    private double getStationLongitude(String stationCode) {
        return 116.4074;
    }

    public static class TrajectoryPoint {
        private int step;
        private double latitude;
        private double longitude;
        private LocalDateTime time;
        private BigDecimal confidence;

        public TrajectoryPoint(int step, double latitude, double longitude, LocalDateTime time, BigDecimal confidence) {
            this.step = step;
            this.latitude = latitude;
            this.longitude = longitude;
            this.time = time;
            this.confidence = confidence;
        }

        public int getStep() { return step; }
        public double getLatitude() { return latitude; }
        public double getLongitude() { return longitude; }
        public LocalDateTime getTime() { return time; }
        public BigDecimal getConfidence() { return confidence; }
    }

    public static class SourceCandidate {
        private PollutionSourceAnalysis.SourceType sourceType;
        private String sourceId;
        private String sourceName;
        private double latitude;
        private double longitude;
        private BigDecimal distanceKm;
        private BigDecimal confidence;
        private String additionalInfo;

        public PollutionSourceAnalysis.SourceType getSourceType() { return sourceType; }
        public void setSourceType(PollutionSourceAnalysis.SourceType sourceType) { this.sourceType = sourceType; }
        public String getSourceId() { return sourceId; }
        public void setSourceId(String sourceId) { this.sourceId = sourceId; }
        public String getSourceName() { return sourceName; }
        public void setSourceName(String sourceName) { this.sourceName = sourceName; }
        public double getLatitude() { return latitude; }
        public void setLatitude(double latitude) { this.latitude = latitude; }
        public double getLongitude() { return longitude; }
        public void setLongitude(double longitude) { this.longitude = longitude; }
        public BigDecimal getDistanceKm() { return distanceKm; }
        public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
        public BigDecimal getConfidence() { return confidence; }
        public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
        public String getAdditionalInfo() { return additionalInfo; }
        public void setAdditionalInfo(String additionalInfo) { this.additionalInfo = additionalInfo; }
    }

    public static class TrajectoryResult {
        private String stationCode;
        private String stationName;
        private LocalDateTime analysisTime;
        private Integer backwardHours;
        private List<TrajectoryPoint> trajectoryPoints;
        private List<SourceCandidate> sourceCandidates;
        private SourceCandidate primarySource;
        private Integer triggerAqi;
        private PollutantType triggerPollutant;

        public String getStationCode() { return stationCode; }
        public void setStationCode(String stationCode) { this.stationCode = stationCode; }
        public String getStationName() { return stationName; }
        public void setStationName(String stationName) { this.stationName = stationName; }
        public LocalDateTime getAnalysisTime() { return analysisTime; }
        public void setAnalysisTime(LocalDateTime analysisTime) { this.analysisTime = analysisTime; }
        public Integer getBackwardHours() { return backwardHours; }
        public void setBackwardHours(Integer backwardHours) { this.backwardHours = backwardHours; }
        public List<TrajectoryPoint> getTrajectoryPoints() { return trajectoryPoints; }
        public void setTrajectoryPoints(List<TrajectoryPoint> trajectoryPoints) { this.trajectoryPoints = trajectoryPoints; }
        public List<SourceCandidate> getSourceCandidates() { return sourceCandidates; }
        public void setSourceCandidates(List<SourceCandidate> sourceCandidates) { this.sourceCandidates = sourceCandidates; }
        public SourceCandidate getPrimarySource() { return primarySource; }
        public void setPrimarySource(SourceCandidate primarySource) { this.primarySource = primarySource; }
        public Integer getTriggerAqi() { return triggerAqi; }
        public void setTriggerAqi(Integer triggerAqi) { this.triggerAqi = triggerAqi; }
        public PollutantType getTriggerPollutant() { return triggerPollutant; }
        public void setTriggerPollutant(PollutantType triggerPollutant) { this.triggerPollutant = triggerPollutant; }
    }

    private static class WindInfo {
        BigDecimal speed;
        Integer direction;

        WindInfo(BigDecimal speed, Integer direction) {
            this.speed = speed;
            this.direction = direction;
        }
    }
}
