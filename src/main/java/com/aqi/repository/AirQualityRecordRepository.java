package com.aqi.repository;

import com.aqi.model.AirQualityRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AirQualityRecordRepository extends JpaRepository<AirQualityRecord, Long> {
    
    List<AirQualityRecord> findByStationCodeAndRecordTimeBetween(
            String stationCode, LocalDateTime startTime, LocalDateTime endTime);
    
    Page<AirQualityRecord> findByStationCodeAndRecordTimeBetween(
            String stationCode, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    List<AirQualityRecord> findByCityCodeAndRecordTimeBetween(
            String cityCode, LocalDateTime startTime, LocalDateTime endTime);
    
    Page<AirQualityRecord> findByCityCodeAndRecordTimeBetween(
            String cityCode, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    List<AirQualityRecord> findByRegionCodeAndRecordTimeBetween(
            String regionCode, LocalDateTime startTime, LocalDateTime endTime);
    
    Page<AirQualityRecord> findByRegionCodeAndRecordTimeBetween(
            String regionCode, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    Optional<AirQualityRecord> findFirstByStationCodeOrderByRecordTimeDesc(String stationCode);
    
    List<AirQualityRecord> findByRecordTimeBetweenOrderByRecordTimeAsc(
            LocalDateTime startTime, LocalDateTime endTime);
    
    Page<AirQualityRecord> findByRecordTimeBetweenOrderByRecordTimeAsc(
            LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    @Query("SELECT r FROM AirQualityRecord r WHERE r.cityCode = :cityCode AND r.recordTime <= :time ORDER BY r.recordTime DESC")
    List<AirQualityRecord> findLatestByCityCode(@Param("cityCode") String cityCode, @Param("time") LocalDateTime time);
    
    @Query("SELECT r FROM AirQualityRecord r WHERE r.regionCode = :regionCode AND r.recordTime <= :time ORDER BY r.recordTime DESC")
    List<AirQualityRecord> findLatestByRegionCode(@Param("regionCode") String regionCode, @Param("time") LocalDateTime time);

    @Query("SELECT r FROM AirQualityRecord r WHERE r.regionCode = :regionCode ORDER BY r.recordTime DESC")
    List<AirQualityRecord> findByRegionCodeOrderByRecordTimeDesc(@Param("regionCode") String regionCode, Pageable pageable);
}
