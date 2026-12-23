package lk.acpt.pos.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuItemResponse {
    private Long id;
    private String code;
    private String name;
    private Long categoryId;
    private String categoryName;
    private BigDecimal sellingPrice;
    private BigDecimal costPrice;
    private String imageUrl;
    private boolean active;
    private boolean available;
    private BigDecimal suggestedCost;
    private List<RecipeItemResponse> recipe;
    private List<MenuItemPortionResponse> portions;
    private List<MenuItemModifierResponse> modifiers;
}
