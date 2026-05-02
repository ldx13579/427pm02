package com.aqi.service;

import com.aqi.model.*;
import com.aqi.repository.TrajectoryHeatmapRepository;
import com.aqi.repository.MonitoringStationRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class TrajectoryHeatmapService {

    @Autowired
    private TrajectoryHeatmapRepository heatmapRepository;

    @Autowired
    private MonitoringStationRepository stationRepository;

    @Autowired
    private AirQualityRecordRepository airQualityRepository;

    @Autowired
    private BackwardTrajectoryService backwardTrajectoryService;

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double DEFAULT_RADIUS_KM = 50.0;
    private static final int DEFAULT_GRID_RESOLUTION = 50;
    private static final double HIGH_PROBABILITY_THRESHOLD = 0.5;

    @Transactional
    public TrajectoryHeatmap generateHeatmap(
            String stationCode,
            LocalDateTime analysisTime,
            Integer backwardHours,
            Double radiusKm,
            Integer gridResolution
    ) {
        var stationOpt = stationRepository.findByCode(stationCode);
        if (stationOpt.isEmpty()) {
            throw new IllegalArgumentException("监测点不存在");
        }
        
        MonitoringStation station = stationOpt.get();
        double centerLat = station.getLatitude() != null ? station.getLatitude() : 39.9042;
        double centerLng = station.getLongitude() != null ? station.getLongitude() : 116.4074;
        
        int hours = backwardHours != null ? backwardHours : 24;
        double radius = radiusKm != null ? radiusKm : DEFAULT_RADIUS_KM;
        int resolution = gridResolution != null ? gridResolution : DEFAULT_GRID_RESOLUTION;
        
        BackwardTrajectoryService.TrajectoryResult trajectoryResult = 
            backwardTrajectoryService.calculateBackwardTrajectory(stationCode, analysisTime, hours);
        
        List<BackwardTrajectoryService.TrajectoryPoint> points = trajectoryResult.getTrajectoryPoints();
        
        Map<GridCell, CellStats> gridStats = calculateGridDensity(
            points, centerLat, centerLng, radius, resolution
        );
        
        List<TrajectoryHeatmap.HeatmapPoint> heatmapPoints = generateHeatmapPoints(
            gridStats, centerLat, centerLng, radius, resolution
        );
        
        List<TrajectoryHeatmap.SourceCluster> clusters = identifySourceClusters(
            heatmapPoints, centerLat, centerLng
        );
        
        TrajectoryHeatmap heatmap = new TrajectoryHeatmap();
        heatmap.setHeatmapCode(generateHeatmapCode());
        heatmap.setStationCode(stationCode);
        heatmap.setStationName(station.getName());
        heatmap.setRegionCode(station.getRegionCode());
        heatmap.setRegionName(station.getRegionName());
        heatmap.setAnalysisTime(analysisTime != null ? analysisTime : LocalDateTime.now());
        heatmap.setBackwardTrajectoryHours(hours);
        heatmap.setCenterLatitude(centerLat);
        heatmap.setCenterLongitude(centerLng);
        heatmap.setRadiusKm(radius);
        heatmap.setGridResolution(resolution);
        heatmap.setGridPointsCount(heatmapPoints.size());
        
        if (!heatmapPoints.isEmpty()) {
            BigDecimal maxProb = heatmapPoints.stream()
                .map(TrajectoryHeatmap.HeatmapPoint::getProbability)
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);
            heatmap.setMaxProbability(maxProb);
            
            double avgProb = heatmapPoints.stream()
                .mapToDouble(p -> p.getProbability().doubleValue())
                .average()
                .orElse(0.0);
            heatmap.setAvgProbability(BigDecimal.valueOf(avgProb).setScale(4, RoundingMode.HALF_UP));
        }
        
        heatmap.setHighProbabilityAreasCount((int) heatmapPoints.stream()
            .filter(p -> p.getProbability().compareTo(BigDecimal.valueOf(HIGH_PROBABILITY_THRESHOLD)) >= 0)
            .count());
        
        heatmap.setHeatmapData(serializeHeatmapData(heatmapPoints));
        heatmap.setSourceClusters(serializeClusters(clusters));
        heatmap.setGeneratedAt(LocalDateTime.now());
        
        return heatmapRepository.save(heatmap);
    }

    private Map<GridCell, CellStats> calculateGridDensity(
            List<BackwardTrajectoryService.TrajectoryPoint> points,
            double centerLat,
            double centerLng,
            double radiusKm,
            int resolution
    ) {
        Map<GridCell, CellStats> gridStats = new HashMap<>();
        
        double kmPerDegreeLat = 111.0;
        double kmPerDegreeLng = 111.0 * Math.cos(Math.toRadians(centerLat));
        
        double latRange = radiusKm / kmPerDegreeLat * 2;
        double lngRange = radiusKm / kmPerDegreeLng * 2;
        double latStep = latRange / resolution;
        double lngStep = lngRange / resolution;
        
        for (BackwardTrajectoryService.TrajectoryPoint point : points) {
            double relLat = point.getLatitude() - (centerLat - radiusKm / kmPerDegreeLat);
            double relLng = point.getLongitude() - (centerLng - radiusKm / kmPerDegreeLng);
            
            int cellX = (int) (relLng / lngStep);
            int cellY = (int) (relLat / latStep);
            
            if (cellX >= 0 && cellX < resolution && cellY >= 0 && cellY < resolution) {
                GridCell cell = new GridCell(cellX, cellY);
                CellStats stats = gridStats.computeIfAbsent(cell, k -> new CellStats());
                stats.count++;
                stats.totalProbability = stats.totalProbability.add(point.getConfidence());
            }
        }
        
        return gridStats;
    }

    private List<TrajectoryHeatmap.HeatmapPoint> generateHeatmapPoints(
            Map<GridCell, CellStats> gridStats,
            double centerLat,
            double centerLng,
            double radiusKm,
            int resolution
    ) {
        List<TrajectoryHeatmap.HeatmapPoint> points = new ArrayList<>();
        
        double kmPerDegreeLat = 111.0;
        double kmPerDegreeLng = 111.0 * Math.cos(Math.toRadians(centerLat));
        
        double latRange = radiusKm / kmPerDegreeLat * 2;
        double lngRange = radiusKm / kmPerDegreeLng * 2;
        double latStep = latRange / resolution;
        double lngStep = lngRange / resolution;
        
        int maxCount = gridStats.values().stream()
            .mapToInt(s -> s.count)
            .max()
            .orElse(1);
        
        for (Map.Entry<GridCell, CellStats> entry : gridStats.entrySet()) {
            GridCell cell = entry.getKey();
            CellStats stats = entry.getValue();
            
            double cellCenterLat = centerLat - radiusKm / kmPerDegreeLat + (cell.y + 0.5) * latStep;
            double cellCenterLng = centerLng - radiusKm / kmPerDegreeLng + (cell.x + 0.5) * lngStep;
            
            double normalizedProbability = (double) stats.count / maxCount;
            BigDecimal probability = BigDecimal.valueOf(normalizedProbability)
                .setScale(4, RoundingMode.HALF_UP);
            
            points.add(new TrajectoryHeatmap.HeatmapPoint(
                cellCenterLat,
                cellCenterLng,
                probability,
                stats.count
            ));
        }
        
        return points;
    }

    private List<TrajectoryHeatmap.SourceCluster> identifySourceClusters(
            List<TrajectoryHeatmap.HeatmapPoint> points,
            double centerLat,
            double centerLng
    ) {
        List<TrajectoryHeatmap.SourceCluster> clusters = new ArrayList<>();
        
        List<TrajectoryHeatmap.HeatmapPoint> highProbPoints = new ArrayList<>();
        for (TrajectoryHeatmap.HeatmapPoint point : points) {
            if (point.getProbability().compareTo(BigDecimal.valueOf(HIGH_PROBABILITY_THRESHOLD)) >= 0) {
                highProbPoints.add(point);
            }
        }
        
        if (highProbPoints.isEmpty()) {
            return clusters;
        }
        
        List<List<TrajectoryHeatmap.HeatmapPoint>> clusteredPoints = new ArrayList<>();
        Set<TrajectoryHeatmap.HeatmapPoint> visited = new HashSet<>();
        
        for (TrajectoryHeatmap.HeatmapPoint point : highProbPoints) {
            if (!visited.contains(point)) {
                List<TrajectoryHeatmap.HeatmapPoint> cluster = new ArrayList<>();
                Queue<TrajectoryHeatmap.HeatmapPoint> queue = new LinkedList<>();
                queue.offer(point);
                visited.add(point);
                
                while (!queue.isEmpty()) {
                    TrajectoryHeatmap.HeatmapPoint current = queue.poll();
                    cluster.add(current);
                    
                    for (TrajectoryHeatmap.HeatmapPoint neighbor : highProbPoints) {
                        if (!visited.contains(neighbor)) {
                            double distance = calculateDistance(
                                current.getLatitude(), current.getLongitude(),
                                neighbor.getLatitude(), neighbor.getLongitude()
                            );
                            if (distance < 5.0) {
                                visited.add(neighbor);
                                queue.offer(neighbor);
                            }
                        }
                    }
                }
                
                if (!cluster.isEmpty()) {
                    clusteredPoints.add(cluster);
                }
            }
        }
        
        for (int i = 0; i < Math.min(5, clusteredPoints.size()); i++) {
            List<TrajectoryHeatmap.HeatmapPoint> cluster = clusteredPoints.get(i);
            
            double avgLat = cluster.stream()
                .mapToDouble(TrajectoryHeatmap.HeatmapPoint::getLatitude)
                .average()
                .orElse(centerLat);
            double avgLng = cluster.stream()
                .mapToDouble(TrajectoryHeatmap.HeatmapPoint::getLongitude)
                .average()
                .orElse(centerLng);
            
            BigDecimal avgProbability = BigDecimal.valueOf(
                cluster.stream()
                    .mapToDouble(p -> p.getProbability().doubleValue())
                    .average()
                    .orElse(0.0)
            ).setScale(4, RoundingMode.HALF_UP);
            
            TrajectoryHeatmap.SourceCluster clusterObj = new TrajectoryHeatmap.SourceCluster();
            clusterObj.setClusterId("CLUSTER_" + (i + 1));
            clusterObj.setCenterLatitude(avgLat);
            clusterObj.setCenterLongitude(avgLng);
            clusterObj.setAvgProbability(avgProbability);
            clusterObj.setPointCount(cluster.size());
            clusterObj.setRadiusKm(calculateClusterRadius(cluster, avgLat, avgLng));
            
            clusters.add(clusterObj);
        }
        
        return clusters;
    }

    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        return EARTH_RADIUS_KM * c;
    }

    private double calculateClusterRadius(
            List<TrajectoryHeatmap.HeatmapPoint> cluster,
            double centerLat,
            double centerLng
    ) {
        double maxDistance = 0.0;
        for (TrajectoryHeatmap.HeatmapPoint point : cluster) {
            double distance = calculateDistance(
                centerLat, centerLng,
                point.getLatitude(), point.getLongitude()
            );
            maxDistance = Math.max(maxDistance, distance);
        }
        return maxDistance;
    }

    private String generateHeatmapCode() {
        return "HM_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String serializeHeatmapData(List<TrajectoryHeatmap.HeatmapPoint> points) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.writeValueAsString(points);
        } catch (Exception e) {
            return "";
        }
    }

    private String serializeClusters(List<TrajectoryHeatmap.SourceCluster> clusters) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.writeValueAsString(clusters);
        } catch (Exception e) {
            return "";
        }
    }

    public Optional<TrajectoryHeatmap> getHeatmapByCode(String heatmapCode) {
        return heatmapRepository.findByHeatmapCode(heatmapCode);
    }

    public Optional<TrajectoryHeatmap> getLatestHeatmap(String stationCode) {
        return heatmapRepository.findFirstByStationCodeOrderByGeneratedAtDesc(stationCode);
    }

    private static class GridCell {
        int x;
        int y;

        GridCell(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof GridCell)) return false;
            GridCell gridCell = (GridCell) o;
            return x == gridCell.x && y == gridCell.y;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y);
        }
    }

    private static class CellStats {
        int count = 0;
        BigDecimal totalProbability = BigDecimal.ZERO;
    }
}
