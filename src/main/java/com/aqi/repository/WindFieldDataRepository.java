package com.aqi.repository;

import com.aqi.model.WindFieldData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WindFieldDataRepository extends JpaRepository<WindFieldData, Long> {
    
    List<WindFieldData> findByRegionCodeAndRecordTimeBetween(
            String regionCode, LocalDateTime startTime, LocalDateTime endTime);
    
    Page<WindFieldData> findByRegionCodeAndRecordTimeBetween(
            String regionCode, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    List<WindFieldData> findByRegionCodeOrderByRecordTimeDesc(String regionCode);
    
    Optional<WindFieldData> findFirstByRegionCodeOrderByRecordTimeDesc(String regionCode);
    
    List<WindFieldData> findByRecordTimeBetween(LocalDateTime startTime, LocalDateTime endTime);
    
    Page<WindFieldData> findByRecordTimeBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
    
    List<WindFieldData> findByLatitudeBetweenAndLongitudeBetweenAndRecordTimeBetween(
            Double latMin, Double latMax, Double lngMin, Double lngMax,
            LocalDateTime startTime, LocalDateTime endTime);
}
