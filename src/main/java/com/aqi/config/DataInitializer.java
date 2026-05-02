package com.aqi.config;

import com.aqi.model.*;
import com.aqi.repository.MonitoringStationRepository;
import com.aqi.repository.RegionRepository;
import com.aqi.repository.AirQualityRecordRepository;
import com.aqi.service.AqiCalculationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private RegionRepository regionRepository;

    @Autowired
    private MonitoringStationRepository monitoringStationRepository;

    @Autowired
    private AirQualityRecordRepository airQualityRecordRepository;

    @Autowired
    private AqiCalculationService aqiCalculationService;

    private final Random random = new Random();

    @Override
    @Transactional
    public void run(String... args) {
        if (regionRepository.count() == 0) {
            initRegions();
        }
        
        if (monitoringStationRepository.count() == 0) {
            initMonitoringStations();
        }
        
        if (airQualityRecordRepository.count() == 0) {
            initAirQualityRecords();
        }
    }

    private void initRegions() {
        List<Region> regions = new ArrayList<>();
        
        regions.add(createRegion("CN", "中国", null, null, 35.8617, 104.1954, RegionLevel.PROVINCE, null));
        
        String[][] cityData = {
            {"BJ", "北京市", "北京", "北京", "39.9042", "116.4074"},
            {"SH", "上海市", "上海", "上海", "31.2304", "121.4737"},
            {"GZ", "广州市", "广东省", "广州", "23.1291", "113.2644"},
            {"SZ", "深圳市", "广东省", "深圳", "22.5431", "114.0579"},
            {"CD", "成都市", "四川省", "成都", "30.5728", "104.0668"},
            {"WH", "武汉市", "湖北省", "武汉", "30.5928", "114.3055"},
            {"NJ", "南京市", "江苏省", "南京", "32.0603", "118.7969"},
            {"HZ", "杭州市", "浙江省", "杭州", "30.2741", "120.1551"}
        };
        
        for (String[] data : cityData) {
            regions.add(createRegion(
                data[0], data[1], data[2], data[3],
                Double.parseDouble(data[4]), Double.parseDouble(data[5]),
                RegionLevel.CITY, "CN"
            ));
        }
        
        regionRepository.saveAll(regions);
    }

    private Region createRegion(
            String code, String name, String province, String city,
            Double latitude, Double longitude, RegionLevel level, String parentCode
    ) {
        Region region = new Region();
        region.setCode(code);
        region.setName(name);
        region.setProvince(province);
        region.setCity(city);
        region.setLatitude(latitude);
        region.setLongitude(longitude);
        region.setLevel(level);
        region.setParentCode(parentCode);
        return region;
    }

    private void initMonitoringStations() {
        List<MonitoringStation> stations = new ArrayList<>();
        
        stations.add(createStation("BJ-001", "东四", "北京市", "北京", "BJ", 39.9339, 116.4341));
        stations.add(createStation("BJ-002", "天坛", "北京市", "北京", "BJ", 39.8862, 116.4174));
        stations.add(createStation("BJ-003", "农展馆", "北京市", "北京", "BJ", 39.9421, 116.4735));
        stations.add(createStation("BJ-004", "官园", "北京市", "北京", "BJ", 39.9495, 116.3612));
        stations.add(createStation("BJ-005", "海淀区万柳", "北京市", "北京", "BJ", 39.9620, 116.2969));
        
        stations.add(createStation("SH-001", "黄浦", "上海市", "上海", "SH", 31.2304, 121.4737));
        stations.add(createStation("SH-002", "徐汇", "上海市", "上海", "SH", 31.1941, 121.4365));
        stations.add(createStation("SH-003", "浦东新区", "上海市", "上海", "SH", 31.2222, 121.5443));
        
        stations.add(createStation("GZ-001", "天河", "广州市", "广州", "GZ", 23.1291, 113.2644));
        stations.add(createStation("GZ-002", "越秀", "广州市", "广州", "GZ", 23.1318, 113.2668));
        stations.add(createStation("GZ-003", "海珠", "广州市", "广州", "GZ", 23.0930, 113.3508));
        
        stations.add(createStation("SZ-001", "福田", "深圳市", "深圳", "SZ", 22.5332, 114.0579));
        stations.add(createStation("SZ-002", "南山", "深圳市", "深圳", "SZ", 22.5346, 113.9294));
        stations.add(createStation("SZ-003", "罗湖", "深圳市", "深圳", "SZ", 22.5429, 114.1289));
        
        stations.add(createStation("CD-001", "武侯", "成都市", "成都", "CD", 30.6447, 104.0428));
        stations.add(createStation("CD-002", "锦江", "成都市", "成都", "CD", 30.6147, 104.0815));
        
        stations.add(createStation("WH-001", "江汉", "武汉市", "武汉", "WH", 30.5954, 114.2885));
        stations.add(createStation("WH-002", "武昌", "武汉市", "武汉", "WH", 30.5489, 114.3117));
        
        stations.add(createStation("NJ-001", "鼓楼", "南京市", "南京", "NJ", 32.0617, 118.7778));
        stations.add(createStation("NJ-002", "玄武", "南京市", "南京", "NJ", 32.0593, 118.7972));
        
        stations.add(createStation("HZ-001", "拱墅", "杭州市", "杭州", "HZ", 30.3016, 120.1489));
        stations.add(createStation("HZ-002", "西湖", "杭州市", "杭州", "HZ", 30.2500, 120.1500));
        
        monitoringStationRepository.saveAll(stations);
    }

    private MonitoringStation createStation(
            String code, String name, String cityName, String regionName,
            String cityCode, Double latitude, Double longitude
    ) {
        MonitoringStation station = new MonitoringStation();
        station.setCode(code);
        station.setName(name);
        station.setCityName(cityName);
        station.setRegionName(regionName);
        station.setCityCode(cityCode);
        station.setRegionCode(cityCode);
        station.setLatitude(latitude);
        station.setLongitude(longitude);
        station.setActive(true);
        station.setAddress(regionName + "区" + name + "监测点");
        return station;
    }

    private void initAirQualityRecords() {
        List<MonitoringStation> stations = monitoringStationRepository.findAll();
        List<AirQualityRecord> records = new ArrayList<>();
        
        LocalDateTime now = LocalDateTime.now();
        
        for (MonitoringStation station : stations) {
            int baseAqi = 30 + random.nextInt(150);
            
            for (int i = 0; i < 168; i++) {
                LocalDateTime recordTime = now.minusHours(168 - 1 - i);
                
                double variation = (random.nextDouble() - 0.5) * 40;
                int currentBaseAqi = (int) Math.max(0, Math.min(500, baseAqi + variation));
                
                var concentrations = generateConcentrations(currentBaseAqi);
                
                var result = aqiCalculationService.calculateFromConcentrations(
                    concentrations.get(PollutantType.PM2_5),
                    concentrations.get(PollutantType.PM10),
                    concentrations.get(PollutantType.SO2),
                    concentrations.get(PollutantType.NO2),
                    concentrations.get(PollutantType.CO),
                    concentrations.get(PollutantType.O3)
                );
                
                AirQualityRecord record = new AirQualityRecord();
                record.setStationCode(station.getCode());
                record.setStationName(station.getName());
                record.setCityCode(station.getCityCode());
                record.setCityName(station.getCityName());
                record.setRegionCode(station.getRegionCode());
                record.setRegionName(station.getRegionName());
                record.setRecordTime(recordTime);
                
                record.setPm2_5(concentrations.get(PollutantType.PM2_5));
                record.setPm10(concentrations.get(PollutantType.PM10));
                record.setSo2(concentrations.get(PollutantType.SO2));
                record.setNo2(concentrations.get(PollutantType.NO2));
                record.setCo(concentrations.get(PollutantType.CO));
                record.setO3(concentrations.get(PollutantType.O3));
                
                record.setAqi(result.getAqi());
                record.setPrimaryPollutant(result.getPrimaryPollutant());
                record.setAirQualityLevel(result.getAirQualityLevel());
                
                records.add(record);
            }
        }
        
        airQualityRecordRepository.saveAll(records);
    }

    private Map<PollutantType, BigDecimal> generateConcentrations(int baseAqi) {
        Map<PollutantType, BigDecimal> concentrations = new EnumMap<>(PollutantType.class);
        
        if (baseAqi <= 50) {
            concentrations.put(PollutantType.PM2_5, randomBigDecimal(0, 35));
            concentrations.put(PollutantType.PM10, randomBigDecimal(0, 50));
            concentrations.put(PollutantType.SO2, randomBigDecimal(0, 50));
            concentrations.put(PollutantType.NO2, randomBigDecimal(0, 40));
            concentrations.put(PollutantType.CO, randomBigDecimal(0, 4));
            concentrations.put(PollutantType.O3, randomBigDecimal(0, 160));
        } else if (baseAqi <= 100) {
            concentrations.put(PollutantType.PM2_5, randomBigDecimal(35, 75));
            concentrations.put(PollutantType.PM10, randomBigDecimal(50, 150));
            concentrations.put(PollutantType.SO2, randomBigDecimal(50, 150));
            concentrations.put(PollutantType.NO2, randomBigDecimal(40, 80));
            concentrations.put(PollutantType.CO, randomBigDecimal(4, 8));
            concentrations.put(PollutantType.O3, randomBigDecimal(160, 200));
        } else if (baseAqi <= 150) {
            concentrations.put(PollutantType.PM2_5, randomBigDecimal(75, 115));
            concentrations.put(PollutantType.PM10, randomBigDecimal(150, 250));
            concentrations.put(PollutantType.SO2, randomBigDecimal(150, 475));
            concentrations.put(PollutantType.NO2, randomBigDecimal(80, 180));
            concentrations.put(PollutantType.CO, randomBigDecimal(8, 10));
            concentrations.put(PollutantType.O3, randomBigDecimal(200, 300));
        } else {
            concentrations.put(PollutantType.PM2_5, randomBigDecimal(115, 200));
            concentrations.put(PollutantType.PM10, randomBigDecimal(250, 400));
            concentrations.put(PollutantType.SO2, randomBigDecimal(475, 800));
            concentrations.put(PollutantType.NO2, randomBigDecimal(180, 280));
            concentrations.put(PollutantType.CO, randomBigDecimal(10, 15));
            concentrations.put(PollutantType.O3, randomBigDecimal(300, 400));
        }
        
        return concentrations;
    }

    private BigDecimal randomBigDecimal(double min, double max) {
        double value = min + (max - min) * random.nextDouble();
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
