package com.aqi.repository;

import com.aqi.model.HospitalOutpatientData;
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
public interface HospitalOutpatientDataRepository extends JpaRepository<HospitalOutpatientData, Long> {
    
    List<HospitalOutpatientData> findByRegionCodeAndRecordDateBetween(
            String regionCode, LocalDate startDate, LocalDate endDate);
    
    Page<HospitalOutpatientData> findByRegionCodeAndRecordDateBetween(
            String regionCode, LocalDate startDate, LocalDate endDate, Pageable pageable);
    
    List<HospitalOutpatientData> findByHospitalCodeAndRecordDateBetween(
            String hospitalCode, LocalDate startDate, LocalDate endDate);
    
    List<HospitalOutpatientData> findByRegionCodeAndDepartmentAndRecordDateBetween(
            String regionCode, HospitalOutpatientData.Department department,
            LocalDate startDate, LocalDate endDate);
    
    @Query("SELECT h FROM HospitalOutpatientData h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.department = :department AND " +
           "h.recordDate BETWEEN :startDate AND :endDate " +
           "ORDER BY h.recordDate ASC")
    List<HospitalOutpatientData> findRespiratoryDataForAnalysis(
            @Param("regionCode") String regionCode,
            @Param("department") HospitalOutpatientData.Department department,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT AVG(h.respiratoryRatio) FROM HospitalOutpatientData h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.department = :department AND " +
           "h.recordDate BETWEEN :startDate AND :endDate")
    java.math.BigDecimal calculateAverageRespiratoryRatio(
            @Param("regionCode") String regionCode,
            @Param("department") HospitalOutpatientData.Department department,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT SUM(h.respiratoryPatients) FROM HospitalOutpatientData h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.recordDate BETWEEN :startDate AND :endDate")
    Long sumRespiratoryPatients(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT SUM(h.totalPatients) FROM HospitalOutpatientData h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.recordDate BETWEEN :startDate AND :endDate")
    Long sumTotalPatients(
            @Param("regionCode") String regionCode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    Optional<HospitalOutpatientData> findByHospitalCodeAndRecordDateAndDepartment(
            String hospitalCode, LocalDate recordDate, HospitalOutpatientData.Department department);
}
