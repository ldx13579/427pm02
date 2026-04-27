package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.model.Region;
import com.aqi.repository.RegionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/regions")
@CrossOrigin(origins = "*")
public class RegionController {

    @Autowired
    private RegionRepository regionRepository;

    @GetMapping
    public ApiResponse<List<Region>> getAllRegions() {
        List<Region> regions = regionRepository.findAll();
        return ApiResponse.success(regions);
    }

    @GetMapping("/{code}")
    public ApiResponse<Region> getRegionByCode(@PathVariable String code) {
        Optional<Region> region = regionRepository.findByCode(code);
        return region.map(r -> ApiResponse.success(r))
                .orElseGet(() -> ApiResponse.error(404, "区域不存在"));
    }

    @GetMapping("/province/{province}")
    public ApiResponse<List<Region>> getRegionsByProvince(@PathVariable String province) {
        List<Region> regions = regionRepository.findByProvince(province);
        return ApiResponse.success(regions);
    }

    @GetMapping("/city/{city}")
    public ApiResponse<List<Region>> getRegionsByCity(@PathVariable String city) {
        List<Region> regions = regionRepository.findByCity(city);
        return ApiResponse.success(regions);
    }

    @GetMapping("/parent/{parentCode}")
    public ApiResponse<List<Region>> getRegionsByParent(@PathVariable String parentCode) {
        List<Region> regions = regionRepository.findByParentCode(parentCode);
        return ApiResponse.success(regions);
    }

    @PostMapping
    public ApiResponse<Region> createRegion(@RequestBody Region region) {
        if (regionRepository.existsByCode(region.getCode())) {
            return ApiResponse.error(400, "区域代码已存在");
        }
        Region saved = regionRepository.save(region);
        return ApiResponse.success("创建成功", saved);
    }

    @PutMapping("/{code}")
    public ApiResponse<Region> updateRegion(
            @PathVariable String code,
            @RequestBody Region region
    ) {
        Optional<Region> existing = regionRepository.findByCode(code);
        if (existing.isEmpty()) {
            return ApiResponse.error(404, "区域不存在");
        }
        region.setId(existing.get().getId());
        region.setCode(code);
        Region updated = regionRepository.save(region);
        return ApiResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{code}")
    public ApiResponse<Void> deleteRegion(@PathVariable String code) {
        Optional<Region> existing = regionRepository.findByCode(code);
        if (existing.isEmpty()) {
            return ApiResponse.error(404, "区域不存在");
        }
        regionRepository.delete(existing.get());
        return ApiResponse.success("删除成功", null);
    }
}
