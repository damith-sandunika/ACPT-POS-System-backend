package lk.acpt.pos.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuItemPortionResponse {
    private Long id;
    private String name;
    private BigDecimal sellingPrice;
    private BigDecimal costPrice;
    private BigDecimal recipeMultiplier;
    private int displayOrder;
    private boolean active;
}
