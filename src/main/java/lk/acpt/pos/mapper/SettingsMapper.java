package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.request.SettingsRequest;
import lk.acpt.pos.dto.response.SettingsResponse;
import lk.acpt.pos.entity.Settings;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface SettingsMapper {

    SettingsResponse toResponse(Settings settings);

    @Mapping(target = "id", ignore = true)
    void updateEntity(SettingsRequest request, @MappingTarget Settings settings);
}
