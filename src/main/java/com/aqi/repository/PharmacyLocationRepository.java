package com.aqi.repository;

import com.aqi.model.PharmacyLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PharmacyLocationRepository extends JpaRepository<PharmacyLocation, Long> {

    Optional<PharmacyLocation> findByPharmacyCode(String pharmacyCode);

    List<PharmacyLocation> findByRegionCode(String regionCode);

    List<PharmacyLocation> findByRegionCodeAndIsActiveTrue(String regionCode);

    List<PharmacyLocation> findByIs24hTrueAndIsActiveTrue();

    @Query("SELECT p FROM PharmacyLocation p WHERE " +
           "p.latitude BETWEEN :latMin AND :latMax AND " +
           "p.longitude BETWEEN :lngMin AND :lngMax AND " +
           "p.isActive = true " +
           "ORDER BY p.rating DESC NULLS LAST")
    List<PharmacyLocation> findActivePharmaciesInArea(
            @Param("latMin") Double latMin,
            @Param("latMax") Double latMax,
            @Param("lngMin") Double lngMin,
            @Param("lngMax") Double lngMax
    );

    @Query("SELECT p FROM PharmacyLocation p WHERE " +
           "p.regionCode = :regionCode AND " +
           "p.isActive = true " +
           "ORDER BY p.rating DESC NULLS LAST")
    List<PharmacyLocation> findActiveByRegionCodeOrderByRatingDesc(@Param("regionCode") String regionCode);

    @Query("SELECT COUNT(p) FROM PharmacyLocation p WHERE p.regionCode = :regionCode AND p.isActive = true")
    long countActiveByRegionCode(@Param("regionCode") String regionCode);

    @Query("SELECT p FROM PharmacyLocation p WHERE " +
           "p.is24h = true AND " +
           "p.regionCode = :regionCode AND " +
           "p.isActive = true")
    List<PharmacyLocation> find24hPharmaciesByRegionCode(@Param("regionCode") String regionCode);

    boolean existsByPharmacyCode(String pharmacyCode);
}
