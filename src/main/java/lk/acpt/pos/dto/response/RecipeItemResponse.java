package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.Unit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipeItemResponse {
    private Long id;
    private Long ingredientId;
    private String ingredientName;
    private Unit unit;
    private BigDecimal quantity;
}
