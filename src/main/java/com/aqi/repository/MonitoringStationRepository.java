package com.aqi.repository;

import com.aqi.model.MonitoringStation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface MonitoringStationRepository extends JpaRepository<MonitoringStation, Long> {
    Optional<MonitoringStation> findByCode(String code);
    List<MonitoringStation> findByRegionCode(String regionCode);
    List<MonitoringStation> findByCityCode(String cityCode);
    List<MonitoringStation> findByActiveTrue();
    boolean existsByCode(String code);
}
