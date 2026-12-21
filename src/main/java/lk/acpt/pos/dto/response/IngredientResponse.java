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
public class IngredientResponse {
    private Long id;
    private String name;
    private Unit unit;
    private BigDecimal currentStock;
    private BigDecimal reorderLevel;
    private BigDecimal unitCost;
    private boolean active;
    private boolean lowStock;
}
