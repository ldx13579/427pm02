package com.aqi.mapper;

import com.aqi.dto.MonitoringStationDTO;
import com.aqi.model.MonitoringStation;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import java.util.List;

@Mapper(componentModel = "spring")
public interface MonitoringStationMapper {

    MonitoringStationMapper INSTANCE = Mappers.getMapper(MonitoringStationMapper.class);

    MonitoringStationDTO toDTO(MonitoringStation entity);

    List<MonitoringStationDTO> toDTOList(List<MonitoringStation> entities);

    MonitoringStation toEntity(MonitoringStationDTO dto);
}
