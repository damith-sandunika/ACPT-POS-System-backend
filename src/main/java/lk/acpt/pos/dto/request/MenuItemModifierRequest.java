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
public class MenuItemModifierRequest {

    private Long id;

    @NotBlank(message = "Modifier name is required")
    @Size(max = 80, message = "Modifier name must be at most 80 characters")
    private String name;

    @NotNull(message = "Modifier price is required")
    @DecimalMin(value = "0.00", message = "Modifier price cannot be negative")
    private BigDecimal price;

    @NotNull(message = "Modifier cost is required")
    @DecimalMin(value = "0.00", message = "Modifier cost cannot be negative")
    private BigDecimal cost;

    @Builder.Default
    private Boolean active = true;
}
