package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.response.IngredientResponse;
import lk.acpt.pos.dto.response.StockMovementResponse;
import lk.acpt.pos.entity.Ingredient;
import lk.acpt.pos.entity.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface IngredientMapper {

    @Mapping(target = "lowStock", expression = "java(ingredient.getCurrentStock().compareTo(ingredient.getReorderLevel()) <= 0)")
    IngredientResponse toResponse(Ingredient ingredient);

    @Mapping(target = "username", source = "user.username")
    StockMovementResponse toMovementResponse(StockMovement movement);
}
