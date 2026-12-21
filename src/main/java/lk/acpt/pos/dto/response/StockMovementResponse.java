package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.StockMovementType;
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
public class StockMovementResponse {
    private Long id;
    private StockMovementType type;
    private BigDecimal quantityChange;
    private BigDecimal balanceAfter;
    private String reference;
    private String note;
    private String username;
    private LocalDateTime createdAt;
}
