package com.aqi.repository;

import com.aqi.model.TrafficFlowData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TrafficFlowDataRepository extends JpaRepository<TrafficFlowData, Long> {
    
    List<TrafficFlowData> findByRoadCodeAndRecordTimeBetween(
            String roadCode, LocalDateTime startTime, LocalDateTime endTime);
    
    Page<TrafficFlowData> findByRoadCodeAndRecordTimeBetween(
            String roadCode, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    List<TrafficFlowData> findByRegionCodeAndRecordTimeBetween(
            String regionCode, LocalDateTime startTime, LocalDateTime endTime);
    
    List<TrafficFlowData> findByRegionCodeAndCongestionLevelAndRecordTimeBetween(
            String regionCode, TrafficFlowData.CongestionLevel congestionLevel,
            LocalDateTime startTime, LocalDateTime endTime);
    
    @Query("SELECT t FROM TrafficFlowData t WHERE " +
           "t.startLatitude BETWEEN :latMin AND :latMax AND " +
           "t.startLongitude BETWEEN :lngMin AND :lngMax AND " +
           "t.recordTime BETWEEN :startTime AND :endTime")
    List<TrafficFlowData> findTrafficInArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
    
    @Query("SELECT t FROM TrafficFlowData t WHERE " +
           "t.startLatitude BETWEEN :latMin AND :latMax AND " +
           "t.startLongitude BETWEEN :lngMin AND :lngMax AND " +
           "t.congestionLevel IN (:levels) AND " +
           "t.recordTime BETWEEN :startTime AND :endTime " +
           "ORDER BY t.heavyDutyRatio DESC")
    List<TrafficFlowData> findCongestedTrafficInArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax,
            @Param("levels") List<TrafficFlowData.CongestionLevel> levels,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
    
    @Query("SELECT SUM(t.trafficVolume) FROM TrafficFlowData t WHERE " +
           "t.startLatitude BETWEEN :latMin AND :latMax AND " +
           "t.startLongitude BETWEEN :lngMin AND :lngMax AND " +
           "t.recordTime BETWEEN :startTime AND :endTime")
    Long sumTrafficVolumeInArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
}
