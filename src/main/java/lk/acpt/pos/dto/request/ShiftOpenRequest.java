package lk.acpt.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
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
public class ShiftOpenRequest {

    @NotNull(message = "Opening float is required")
    @DecimalMin(value = "0.00", message = "Opening float cannot be negative")
    private BigDecimal openingFloat;

    @Size(max = 255, message = "Notes must be at most 255 characters")
    private String notes;
}
