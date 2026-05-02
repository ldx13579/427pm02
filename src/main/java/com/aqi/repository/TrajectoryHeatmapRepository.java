package com.aqi.repository;

import com.aqi.model.TrajectoryHeatmap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TrajectoryHeatmapRepository extends JpaRepository<TrajectoryHeatmap, Long> {

    Optional<TrajectoryHeatmap> findByHeatmapCode(String heatmapCode);

    List<TrajectoryHeatmap> findByStationCode(String stationCode);

    List<TrajectoryHeatmap> findByRegionCode(String regionCode);

    Optional<TrajectoryHeatmap> findFirstByStationCodeOrderByGeneratedAtDesc(String stationCode);

    Optional<TrajectoryHeatmap> findFirstByRegionCodeOrderByGeneratedAtDesc(String regionCode);

    @Query("SELECT h FROM TrajectoryHeatmap h WHERE " +
           "h.stationCode = :stationCode AND " +
           "h.analysisTime BETWEEN :startTime AND :endTime " +
           "ORDER BY h.analysisTime DESC")
    List<TrajectoryHeatmap> findByStationCodeAndTimeRange(
            @Param("stationCode") String stationCode,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("SELECT h FROM TrajectoryHeatmap h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.maxProbability >= :minProbability " +
           "ORDER BY h.maxProbability DESC")
    List<TrajectoryHeatmap> findHighProbabilityHeatmaps(
            @Param("regionCode") String regionCode,
            @Param("minProbability") java.math.BigDecimal minProbability
    );

    @Query("SELECT COUNT(h) FROM TrajectoryHeatmap h WHERE " +
           "h.regionCode = :regionCode AND " +
           "h.analysisTime BETWEEN :startTime AND :endTime")
    long countByRegionCodeAndTimeRange(
            @Param("regionCode") String regionCode,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    boolean existsByHeatmapCode(String heatmapCode);
}
