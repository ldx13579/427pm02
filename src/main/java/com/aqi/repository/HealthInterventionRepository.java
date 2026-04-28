package com.aqi.repository;

import com.aqi.model.HealthIntervention;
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
public interface HealthInterventionRepository extends JpaRepository<HealthIntervention, Long> {
    
    List<HealthIntervention> findByRegionCodeAndInterventionDateBetween(
            String regionCode, LocalDate startDate, LocalDate endDate);
    
    Page<HealthIntervention> findByRegionCodeAndInterventionDateBetween(
            String regionCode, LocalDate startDate, LocalDate endDate, Pageable pageable);
    
    Optional<HealthIntervention> findFirstByRegionCodeOrderByInterventionDateDesc(String regionCode);
    
    @Query("SELECT h FROM HealthIntervention h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.interventionDate >= :startDate AND " +
           "h.interventionDate <= :endDate " +
           "ORDER BY h.interventionDate ASC")
    List<HealthIntervention> findInterventionsForAnalysis(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT h FROM HealthIntervention h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.interventionDate = :date")
    Optional<HealthIntervention> findByRegionCodeAndInterventionDate(
            @Param("regionCode") String regionCode,
            @Param("date") LocalDate date);
    
    @Query("SELECT h FROM HealthIntervention h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.interventionLevel IN :levels AND " +
           "h.interventionDate BETWEEN :startDate AND :endDate " +
           "ORDER BY h.interventionDate DESC")
    List<HealthIntervention> findHighLevelInterventions(
            @Param("regionCode") String regionCode,
            @Param("levels") List<HealthIntervention.InterventionLevel> levels,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT COUNT(h) FROM HealthIntervention h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.interventionDate BETWEEN :startDate AND :endDate")
    long countInterventions(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT COUNT(h) FROM HealthIntervention h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.notificationSent = true AND " +
           "h.interventionDate BETWEEN :startDate AND :endDate")
    long countNotificationsSent(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
