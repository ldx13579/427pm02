package com.aqi.repository;

import com.aqi.model.Region;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface RegionRepository extends JpaRepository<Region, Long> {
    Optional<Region> findByCode(String code);
    List<Region> findByParentCode(String parentCode);
    List<Region> findByProvince(String province);
    List<Region> findByCity(String city);
    boolean existsByCode(String code);
}
