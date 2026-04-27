package com.aqi.config;

import com.aqi.model.PollutantType;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public class PollutantLimits {
    
    public static List<AqiLimit> getLimits(PollutantType type) {
        return switch (type) {
            case PM2_5 -> Arrays.asList(
                    new AqiLimit(0, 50, new BigDecimal("0"), new BigDecimal("35")),
                    new AqiLimit(51, 100, new BigDecimal("35"), new BigDecimal("75")),
                    new AqiLimit(101, 150, new BigDecimal("75"), new BigDecimal("115")),
                    new AqiLimit(151, 200, new BigDecimal("115"), new BigDecimal("150")),
                    new AqiLimit(201, 300, new BigDecimal("150"), new BigDecimal("250")),
                    new AqiLimit(301, 500, new BigDecimal("250"), new BigDecimal("500"))
            );
            case PM10 -> Arrays.asList(
                    new AqiLimit(0, 50, new BigDecimal("0"), new BigDecimal("50")),
                    new AqiLimit(51, 100, new BigDecimal("50"), new BigDecimal("150")),
                    new AqiLimit(101, 150, new BigDecimal("150"), new BigDecimal("250")),
                    new AqiLimit(151, 200, new BigDecimal("250"), new BigDecimal("350")),
                    new AqiLimit(201, 300, new BigDecimal("350"), new BigDecimal("420")),
                    new AqiLimit(301, 500, new BigDecimal("420"), new BigDecimal("500"))
            );
            case SO2 -> Arrays.asList(
                    new AqiLimit(0, 50, new BigDecimal("0"), new BigDecimal("50")),
                    new AqiLimit(51, 100, new BigDecimal("50"), new BigDecimal("150")),
                    new AqiLimit(101, 150, new BigDecimal("150"), new BigDecimal("475")),
                    new AqiLimit(151, 200, new BigDecimal("475"), new BigDecimal("800")),
                    new AqiLimit(201, 300, new BigDecimal("800"), new BigDecimal("1600")),
                    new AqiLimit(301, 500, new BigDecimal("1600"), new BigDecimal("2100"))
            );
            case NO2 -> Arrays.asList(
                    new AqiLimit(0, 50, new BigDecimal("0"), new BigDecimal("40")),
                    new AqiLimit(51, 100, new BigDecimal("40"), new BigDecimal("80")),
                    new AqiLimit(101, 150, new BigDecimal("80"), new BigDecimal("180")),
                    new AqiLimit(151, 200, new BigDecimal("180"), new BigDecimal("280")),
                    new AqiLimit(201, 300, new BigDecimal("280"), new BigDecimal("565")),
                    new AqiLimit(301, 500, new BigDecimal("565"), new BigDecimal("750"))
            );
            case CO -> Arrays.asList(
                    new AqiLimit(0, 50, new BigDecimal("0"), new BigDecimal("4")),
                    new AqiLimit(51, 100, new BigDecimal("4"), new BigDecimal("8")),
                    new AqiLimit(101, 150, new BigDecimal("8"), new BigDecimal("10")),
                    new AqiLimit(151, 200, new BigDecimal("10"), new BigDecimal("15")),
                    new AqiLimit(201, 300, new BigDecimal("15"), new BigDecimal("30")),
                    new AqiLimit(301, 500, new BigDecimal("30"), new BigDecimal("40"))
            );
            case O3 -> Arrays.asList(
                    new AqiLimit(0, 50, new BigDecimal("0"), new BigDecimal("160")),
                    new AqiLimit(51, 100, new BigDecimal("160"), new BigDecimal("200")),
                    new AqiLimit(101, 150, new BigDecimal("200"), new BigDecimal("300")),
                    new AqiLimit(151, 200, new BigDecimal("300"), new BigDecimal("400")),
                    new AqiLimit(201, 300, new BigDecimal("400"), new BigDecimal("800")),
                    new AqiLimit(301, 500, new BigDecimal("800"), new BigDecimal("1000"))
            );
        };
    }
    
    public static record AqiLimit(int iaqiLow, int iaqiHigh, BigDecimal bpLow, BigDecimal bpHigh) {}
}
