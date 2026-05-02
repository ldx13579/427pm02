package com.aqi.mapper;

import com.aqi.dto.AirQualityRecordDTO;
import com.aqi.model.AirQualityRecord;
import com.aqi.model.AirQualityLevel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;
import java.util.List;

@Mapper(componentModel = "spring")
public interface AirQualityRecordMapper {

    AirQualityRecordMapper INSTANCE = Mappers.getMapper(AirQualityRecordMapper.class);

    @Mapping(target = "airQualityLevelName", source = "airQualityLevel", qualifiedByName = "mapLevelName")
    @Mapping(target = "levelColor", source = "airQualityLevel", qualifiedByName = "mapLevelColor")
    @Mapping(target = "healthAdvice", source = "airQualityLevel", qualifiedByName = "mapHealthAdvice")
    AirQualityRecordDTO toDTO(AirQualityRecord entity);

    List<AirQualityRecordDTO> toDTOList(List<AirQualityRecord> entities);

    @Named("mapLevelName")
    default String mapLevelName(AirQualityLevel level) {
        return level != null ? level.getLevelName() : null;
    }

    @Named("mapLevelColor")
    default String mapLevelColor(AirQualityLevel level) {
        return level != null ? level.getColor() : null;
    }

    @Named("mapHealthAdvice")
    default String mapHealthAdvice(AirQualityLevel level) {
        return level != null ? level.getHealthAdvice() : null;
    }
}
