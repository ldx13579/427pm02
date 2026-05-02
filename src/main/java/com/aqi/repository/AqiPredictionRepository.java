package com.aqi.repository;

import com.aqi.model.AqiPrediction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AqiPredictionRepository extends JpaRepository<AqiPrediction, Long> {
    
    List<AqiPrediction> findByRegionCodeAndPredictionDateBetween(
            String regionCode, LocalDate startDate, LocalDate endDate);
    
    Page<AqiPrediction> findByRegionCodeAndPredictionDateBetween(
            String regionCode, LocalDate startDate, LocalDate endDate, Pageable pageable);
    
    List<AqiPrediction> findByStationCodeAndPredictionDateBetween(
            String stationCode, LocalDate startDate, LocalDate endDate);
    
    Optional<AqiPrediction> findFirstByRegionCodeOrderByPredictionDateDesc(String regionCode);
    
    Optional<AqiPrediction> findFirstByStationCodeOrderByPredictionDateDesc(String stationCode);
    
    @Query("SELECT a FROM AqiPrediction a WHERE " +
           "a.regionCode = :regionCode AND " +
           "a.predictionDate >= :startDate AND " +
           "a.predictionDate <= :endDate " +
           "ORDER BY a.predictionDate ASC")
    List<AqiPrediction> findPredictionsForAnalysis(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT a FROM AqiPrediction a WHERE " +
           "a.regionCode = :regionCode AND " +
           "a.predictionDate >= :startDate AND " +
           "a.predictedAirQualityLevel IN :levels " +
           "ORDER BY a.predictionDate ASC")
    List<AqiPrediction> findHighRiskPredictions(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("levels") List<com.aqi.model.AirQualityLevel> levels);
    
    @Query("SELECT COUNT(a) FROM AqiPrediction a WHERE " +
           "a.regionCode = :regionCode AND " +
           "a.predictionDate BETWEEN :startDate AND :endDate AND " +
           "a.healthInterventionSuggested = true")
    long countInterventionSuggested(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
