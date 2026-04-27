package com.aqi.model;

public enum RegionLevel {
    PROVINCE("省/直辖市"),
    CITY("城市"),
    DISTRICT("区县"),
    STATION("监测点");

    private final String description;

    RegionLevel(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
