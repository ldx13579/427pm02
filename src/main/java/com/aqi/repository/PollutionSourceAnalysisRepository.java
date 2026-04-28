package com.aqi.repository;

import com.aqi.model.PollutionSourceAnalysis;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PollutionSourceAnalysisRepository extends JpaRepository<PollutionSourceAnalysis, Long> {
    
    List<PollutionSourceAnalysis> findByStationCodeOrderByAnalysisTimeDesc(String stationCode);
    
    Page<PollutionSourceAnalysis> findByStationCodeOrderByAnalysisTimeDesc(String stationCode, Pageable pageable);
    
    List<PollutionSourceAnalysis> findByRegionCodeOrderByAnalysisTimeDesc(String regionCode);
    
    Page<PollutionSourceAnalysis> findByRegionCodeOrderByAnalysisTimeDesc(String regionCode, Pageable pageable);
    
    List<PollutionSourceAnalysis> findByAnalysisTimeBetweenOrderByAnalysisTimeDesc(
            LocalDateTime startTime, LocalDateTime endTime);
    
    List<PollutionSourceAnalysis> findByRegionCodeAndAnalysisTimeBetweenOrderByAnalysisTimeDesc(
            String regionCode, LocalDateTime startTime, LocalDateTime endTime);
    
    @Query("SELECT p FROM PollutionSourceAnalysis p WHERE " +
           "p.regionCode = :regionCode AND " +
           "p.triggerAqi >= :minAqi AND " +
           "p.analysisTime BETWEEN :startTime AND :endTime " +
           "ORDER BY p.triggerAqi DESC")
    List<PollutionSourceAnalysis> findHighAqiAnalyses(
            @Param("regionCode") String regionCode,
            @Param("minAqi") Integer minAqi,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
    
    @Query("SELECT p FROM PollutionSourceAnalysis p WHERE " +
           "p.regionCode = :regionCode AND " +
           "p.lawEnforcementSuggested = true AND " +
           "p.analysisTime BETWEEN :startTime AND :endTime " +
           "ORDER BY p.lawEnforcementPriority DESC, p.triggerAqi DESC")
    List<PollutionSourceAnalysis> findLawEnforcementCases(
            @Param("regionCode") String regionCode,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
    
    @Query("SELECT COUNT(p) FROM PollutionSourceAnalysis p WHERE " +
           "p.regionCode = :regionCode AND " +
           "p.lawEnforcementSuggested = true AND " +
           "p.analysisTime BETWEEN :startTime AND :endTime")
    long countLawEnforcementCases(
            @Param("regionCode") String regionCode,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
    
    @Query("SELECT p FROM PollutionSourceAnalysis p WHERE " +
           "p.sourceRegionCode = :sourceRegionCode AND " +
           "p.analysisTime BETWEEN :startTime AND :endTime")
    List<PollutionSourceAnalysis> findBySourceRegionCodeAndAnalysisTimeBetween(
            @Param("sourceRegionCode") String sourceRegionCode,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
}
