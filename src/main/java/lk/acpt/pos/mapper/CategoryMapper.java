package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.response.CategoryResponse;
import lk.acpt.pos.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(target = "itemCount", source = "itemCount")
    CategoryResponse toResponse(Category category, long itemCount);
}
