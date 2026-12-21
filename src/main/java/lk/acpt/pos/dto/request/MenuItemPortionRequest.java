package lk.acpt.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuItemPortionRequest {

    private Long id;

    @NotBlank(message = "Portion name is required")
    @Size(max = 60, message = "Portion name must be at most 60 characters")
    private String name;

    @NotNull(message = "Portion selling price is required")
    @DecimalMin(value = "0.01", message = "Portion selling price must be greater than 0")
    private BigDecimal sellingPrice;

    @NotNull(message = "Portion cost price is required")
    @DecimalMin(value = "0.00", message = "Portion cost price cannot be negative")
    private BigDecimal costPrice;

    @Builder.Default
    @DecimalMin(value = "0.001", message = "Recipe multiplier must be greater than 0")
    private BigDecimal recipeMultiplier = new BigDecimal("1.000");

    @Builder.Default
    private Integer displayOrder = 0;

    @Builder.Default
    private Boolean active = true;
}
