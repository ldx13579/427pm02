package com.aqi.repository;

import com.aqi.model.EnterpriseInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnterpriseInfoRepository extends JpaRepository<EnterpriseInfo, Long> {
    
    Optional<EnterpriseInfo> findByEnterpriseCode(String enterpriseCode);
    
    List<EnterpriseInfo> findByRegionCode(String regionCode);
    
    Page<EnterpriseInfo> findByRegionCode(String regionCode, Pageable pageable);
    
    List<EnterpriseInfo> findByIsKeyMonitorTrue();
    
    List<EnterpriseInfo> findByIndustryCategory(EnterpriseInfo.IndustryCategory category);
    
    List<EnterpriseInfo> findByStatus(EnterpriseInfo.EnterpriseStatus status);
    
    @Query("SELECT e FROM EnterpriseInfo e WHERE " +
           "e.latitude BETWEEN :latMin AND :latMax AND " +
           "e.longitude BETWEEN :lngMin AND :lngMax")
    List<EnterpriseInfo> findByLatitudeBetweenAndLongitudeBetween(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax);
    
    @Query("SELECT e FROM EnterpriseInfo e WHERE " +
           "e.latitude BETWEEN :latMin AND :latMax AND " +
           "e.longitude BETWEEN :lngMin AND :lngMax AND " +
           "e.isKeyMonitor = true")
    List<EnterpriseInfo> findKeyEnterprisesInArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax);
    
    @Query("SELECT e FROM EnterpriseInfo e WHERE " +
           "e.latitude BETWEEN :latMin AND :latMax AND " +
           "e.longitude BETWEEN :lngMin AND :lngMax " +
           "ORDER BY e.annualEmissionCo2 DESC")
    List<EnterpriseInfo> findHighEmissionEnterprisesInArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax);
    
    boolean existsByEnterpriseCode(String enterpriseCode);
    
    @Query("SELECT COUNT(e) FROM EnterpriseInfo e WHERE e.regionCode = :regionCode AND e.isKeyMonitor = true")
    long countKeyEnterprisesByRegionCode(@Param("regionCode") String regionCode);
}
