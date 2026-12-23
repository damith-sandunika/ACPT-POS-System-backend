package lk.acpt.pos.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.enums.DiscountType;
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
public class OrderItemRequest {

    @NotNull(message = "Menu item is required")
    private Long menuItemId;

    private Long portionId;

    private List<Long> modifierIds;

    @Size(max = 255, message = "Kitchen note must be at most 255 characters")
    private String kitchenNote;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    private DiscountType discountType;

    @DecimalMin(value = "0.00", message = "Discount value cannot be negative")
    private BigDecimal discountValue;
}
