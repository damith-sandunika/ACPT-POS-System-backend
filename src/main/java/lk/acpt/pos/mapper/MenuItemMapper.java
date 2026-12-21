package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.response.MenuItemResponse;
import lk.acpt.pos.dto.response.RecipeItemResponse;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.RecipeItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MenuItemMapper {

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "recipe", source = "recipeItems")
    @Mapping(target = "available", ignore = true)
    @Mapping(target = "suggestedCost", ignore = true)
    MenuItemResponse toResponse(MenuItem menuItem);

    @Mapping(target = "ingredientId", source = "ingredient.id")
    @Mapping(target = "ingredientName", source = "ingredient.name")
    @Mapping(target = "unit", source = "ingredient.unit")
    RecipeItemResponse toRecipeResponse(RecipeItem recipeItem);
}
