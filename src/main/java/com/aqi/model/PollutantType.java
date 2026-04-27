package com.aqi.model;

public enum PollutantType {
    PM2_5("PM2.5", "细颗粒物"),
    PM10("PM10", "可吸入颗粒物"),
    SO2("SO2", "二氧化硫"),
    NO2("NO2", "二氧化氮"),
    CO("CO", "一氧化碳"),
    O3("O3", "臭氧");

    private final String code;
    private final String description;

    PollutantType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
