package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private PaymentMethod method;
    private BigDecimal amount;
    private BigDecimal amountTendered;
    private BigDecimal changeAmount;
    private String cardReference;
    private String reference;
    private LocalDateTime paidAt;
}
