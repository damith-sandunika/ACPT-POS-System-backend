package lk.acpt.pos.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.enums.PaymentMethod;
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
public class PayOrderRequest {

    private PaymentMethod method;

    @DecimalMin(value = "0.01", message = "Payment amount must be greater than 0")
    private BigDecimal amount;

    @DecimalMin(value = "0.00", message = "Amount tendered cannot be negative")
    private BigDecimal amountTendered;

    @Size(max = 60, message = "Card reference must be at most 60 characters")
    private String cardReference;

    @Size(max = 60, message = "Reference must be at most 60 characters")
    private String reference;

    @Valid
    private List<PaymentRequest> payments;
}
