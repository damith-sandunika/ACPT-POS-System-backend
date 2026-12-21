package lk.acpt.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.enums.StockMovementType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockAdjustmentRequest {

    @NotNull(message = "Adjustment type is required")
    private StockMovementType type;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.000", message = "Quantity cannot be negative")
    private BigDecimal quantity;

    @NotBlank(message = "Note is required for stock adjustments")
    @Size(max = 255, message = "Note must be at most 255 characters")
    private String note;
}
