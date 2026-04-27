package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.model.MonitoringStation;
import com.aqi.repository.MonitoringStationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/stations")
@CrossOrigin(origins = "*")
public class MonitoringStationController {

    @Autowired
    private MonitoringStationRepository monitoringStationRepository;

    @GetMapping
    public ApiResponse<List<MonitoringStation>> getAllStations() {
        List<MonitoringStation> stations = monitoringStationRepository.findAll();
        return ApiResponse.success(stations);
    }

    @GetMapping("/active")
    public ApiResponse<List<MonitoringStation>> getActiveStations() {
        List<MonitoringStation> stations = monitoringStationRepository.findByActiveTrue();
        return ApiResponse.success(stations);
    }

    @GetMapping("/{code}")
    public ApiResponse<MonitoringStation> getStationByCode(@PathVariable String code) {
        Optional<MonitoringStation> station = monitoringStationRepository.findByCode(code);
        return station.map(s -> ApiResponse.success(s))
                .orElseGet(() -> ApiResponse.error(404, "监测点不存在"));
    }

    @GetMapping("/city/{cityCode}")
    public ApiResponse<List<MonitoringStation>> getStationsByCity(@PathVariable String cityCode) {
        List<MonitoringStation> stations = monitoringStationRepository.findByCityCode(cityCode);
        return ApiResponse.success(stations);
    }

    @GetMapping("/region/{regionCode}")
    public ApiResponse<List<MonitoringStation>> getStationsByRegion(@PathVariable String regionCode) {
        List<MonitoringStation> stations = monitoringStationRepository.findByRegionCode(regionCode);
        return ApiResponse.success(stations);
    }

    @PostMapping
    public ApiResponse<MonitoringStation> createStation(@RequestBody MonitoringStation station) {
        if (monitoringStationRepository.existsByCode(station.getCode())) {
            return ApiResponse.error(400, "监测点代码已存在");
        }
        MonitoringStation saved = monitoringStationRepository.save(station);
        return ApiResponse.success("创建成功", saved);
    }

    @PutMapping("/{code}")
    public ApiResponse<MonitoringStation> updateStation(
            @PathVariable String code,
            @RequestBody MonitoringStation station
    ) {
        Optional<MonitoringStation> existing = monitoringStationRepository.findByCode(code);
        if (existing.isEmpty()) {
            return ApiResponse.error(404, "监测点不存在");
        }
        station.setId(existing.get().getId());
        station.setCode(code);
        MonitoringStation updated = monitoringStationRepository.save(station);
        return ApiResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{code}")
    public ApiResponse<Void> deleteStation(@PathVariable String code) {
        Optional<MonitoringStation> existing = monitoringStationRepository.findByCode(code);
        if (existing.isEmpty()) {
            return ApiResponse.error(404, "监测点不存在");
        }
        monitoringStationRepository.delete(existing.get());
        return ApiResponse.success("删除成功", null);
    }
}
