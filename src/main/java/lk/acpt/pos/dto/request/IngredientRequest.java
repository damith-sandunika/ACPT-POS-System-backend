package lk.acpt.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.enums.Unit;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IngredientRequest {

    @NotBlank(message = "Ingredient name is required")
    @Size(max = 100, message = "Ingredient name must be at most 100 characters")
    private String name;

    @NotNull(message = "Unit is required")
    private Unit unit;

    @NotNull(message = "Current stock is required")
    @DecimalMin(value = "0.000", message = "Current stock cannot be negative")
    private BigDecimal currentStock;

    @NotNull(message = "Reorder level is required")
    @DecimalMin(value = "0.000", message = "Reorder level cannot be negative")
    private BigDecimal reorderLevel;

    @NotNull(message = "Unit cost is required")
    @DecimalMin(value = "0.00", message = "Unit cost cannot be negative")
    private BigDecimal unitCost;

    private Boolean active = true;
}
