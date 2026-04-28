package com.aqi.repository;

import com.aqi.model.PersonalizedTravelAdvice;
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
public interface PersonalizedTravelAdviceRepository extends JpaRepository<PersonalizedTravelAdvice, Long> {
    
    List<PersonalizedTravelAdvice> findByUserIdOrderByAdviceDateDesc(String userId);
    
    Page<PersonalizedTravelAdvice> findByUserIdOrderByAdviceDateDesc(String userId, Pageable pageable);
    
    Optional<PersonalizedTravelAdvice> findFirstByUserIdOrderByAdviceDateDesc(String userId);
    
    Optional<PersonalizedTravelAdvice> findByUserIdAndAdviceDate(String userId, LocalDate adviceDate);
    
    List<PersonalizedTravelAdvice> findByUserIdAndAdviceDateBetween(
            String userId, LocalDate startDate, LocalDate endDate);
    
    @Query("SELECT p FROM PersonalizedTravelAdvice p WHERE " +
           "p.regionCode = :regionCode AND " +
           "p.adviceDate = :date AND " +
           "p.riskLevel IN :riskLevels")
    List<PersonalizedTravelAdvice> findHighRiskAdvices(
            @Param("regionCode") String regionCode,
            @Param("date") LocalDate date,
            @Param("riskLevels") List<PersonalizedTravelAdvice.RiskLevel> riskLevels);
    
    @Query("SELECT COUNT(p) FROM PersonalizedTravelAdvice p WHERE " +
           "p.userId = :userId AND " +
           "p.adviceDate BETWEEN :startDate AND :endDate AND " +
           "p.alertTriggered = true")
    long countAlertsForUser(
            @Param("userId") String userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT p FROM PersonalizedTravelAdvice p WHERE " +
           "p.regionCode = :regionCode AND " +
           "p.adviceDate = :date AND " +
           "p.notificationSent = false")
    List<PersonalizedTravelAdvice> findPendingNotifications(
            @Param("regionCode") String regionCode,
            @Param("date") LocalDate date);
}
