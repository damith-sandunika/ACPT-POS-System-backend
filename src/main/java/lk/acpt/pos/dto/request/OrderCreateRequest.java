package lk.acpt.pos.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.enums.DiscountType;
import lk.acpt.pos.enums.OrderType;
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
public class OrderCreateRequest {

    @NotNull(message = "Order type is required")
    private OrderType orderType;

    private Long tableId;

    @Size(max = 40, message = "Table number must be at most 40 characters")
    private String tableNo;

    private Long customerId;

    @Valid
    @NotEmpty(message = "Order must contain at least one item")
    private List<OrderItemRequest> items;

    private DiscountType billDiscountType;

    @DecimalMin(value = "0.00", message = "Bill discount value cannot be negative")
    private BigDecimal billDiscountValue;

    @Size(max = 150, message = "Discount note must be at most 150 characters")
    private String discountNote;

    @Builder.Default
    private Boolean applyServiceCharge = true;

    @Valid
    private PaymentRequest payment;

    @Valid
    private List<PaymentRequest> payments;
}
