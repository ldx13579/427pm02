package com.aqi.repository;

import com.aqi.model.AnalysisReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisReportRepository extends JpaRepository<AnalysisReport, Long> {

    Optional<AnalysisReport> findByReportCode(String reportCode);

    List<AnalysisReport> findByStationCode(String stationCode);

    List<AnalysisReport> findByRegionCode(String regionCode);

    Page<AnalysisReport> findByRegionCodeOrderByCreatedAtDesc(String regionCode, Pageable pageable);

    Page<AnalysisReport> findByStationCodeOrderByCreatedAtDesc(String stationCode, Pageable pageable);

    @Query("SELECT r FROM AnalysisReport r WHERE " +
           "r.regionCode = :regionCode AND " +
           "r.reportDate BETWEEN :startDate AND :endDate " +
           "ORDER BY r.reportDate DESC")
    List<AnalysisReport> findByRegionCodeAndDateRange(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT r FROM AnalysisReport r WHERE " +
           "r.reportType = :reportType AND " +
           "r.reportStatus = :status " +
           "ORDER BY r.createdAt DESC")
    List<AnalysisReport> findByTypeAndStatus(
            @Param("reportType") AnalysisReport.ReportType reportType,
            @Param("status") AnalysisReport.ReportStatus status
    );

    @Query("SELECT COUNT(r) FROM AnalysisReport r WHERE " +
           "r.regionCode = :regionCode AND " +
           "r.reportDate BETWEEN :startDate AND :endDate AND " +
           "r.reportType = :reportType")
    long countByRegionCodeAndDateRangeAndType(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("reportType") AnalysisReport.ReportType reportType
    );

    @Query("SELECT COUNT(r) FROM AnalysisReport r WHERE " +
           "r.regionCode = :regionCode AND " +
           "r.reportDate BETWEEN :startDate AND :endDate AND " +
           "r.lawEnforcementSuggested = true")
    long countLawEnforcementReports(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    Optional<AnalysisReport> findFirstByStationCodeOrderByCreatedAtDesc(String stationCode);

    Optional<AnalysisReport> findFirstByRegionCodeOrderByCreatedAtDesc(String regionCode);

    @Query("SELECT r FROM AnalysisReport r WHERE " +
           "r.pollutionAnalysisId = :pollutionAnalysisId")
    Optional<AnalysisReport> findByPollutionAnalysisId(@Param("pollutionAnalysisId") Long pollutionAnalysisId);

    boolean existsByReportCode(String reportCode);
}
