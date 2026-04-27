package com.aqi.model;

public enum AirQualityLevel {
    EXCELLENT("优", "空气质量令人满意，基本无空气污染，各类人群可正常活动", "#00E400", 0, 50),
    GOOD("良", "空气质量可接受，但某些污染物可能对极少数异常敏感人群健康有较弱影响，建议极少数异常敏感人群减少户外活动", "#FFFF00", 51, 100),
    LIGHT_POLLUTION("轻度污染", "易感人群症状有轻度加剧，健康人群出现刺激症状，建议儿童、老年人及心脏病、呼吸系统疾病患者应减少长时间、高强度的户外锻炼", "#FF7E00", 101, 150),
    MODERATE_POLLUTION("中度污染", "进一步加剧易感人群症状，可能对健康人群心脏、呼吸系统有影响，建议疾病患者避免长时间、高强度的户外锻炼，一般人群适量减少户外活动", "#FF0000", 151, 200),
    HEAVY_POLLUTION("重度污染", "心脏病和肺病患者症状显著加剧，运动耐受力降低，健康人群普遍出现症状，建议儿童、老年人和心脏病、肺病患者应停留在室内，停止户外运动，一般人群减少户外运动", "#99004C", 201, 300),
    SEVERE_POLLUTION("严重污染", "健康人群运动耐受力降低，有明显强烈症状，提前出现某些疾病，建议儿童、老年人和病人应当留在室内，避免体力消耗，一般人群应避免户外活动", "#7E0023", 301, 500);

    private final String levelName;
    private final String healthAdvice;
    private final String color;
    private final int minAqi;
    private final int maxAqi;

    AirQualityLevel(String levelName, String healthAdvice, String color, int minAqi, int maxAqi) {
        this.levelName = levelName;
        this.healthAdvice = healthAdvice;
        this.color = color;
        this.minAqi = minAqi;
        this.maxAqi = maxAqi;
    }

    public static AirQualityLevel fromAqi(int aqi) {
        for (AirQualityLevel level : values()) {
            if (aqi >= level.minAqi && aqi <= level.maxAqi) {
                return level;
            }
        }
        return SEVERE_POLLUTION;
    }

    public String getLevelName() {
        return levelName;
    }

    public String getHealthAdvice() {
        return healthAdvice;
    }

    public String getColor() {
        return color;
    }

    public int getMinAqi() {
        return minAqi;
    }

    public int getMaxAqi() {
        return maxAqi;
    }
}
