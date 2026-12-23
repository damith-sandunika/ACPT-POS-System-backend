package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.CashMovementType;
import lk.acpt.pos.enums.ShiftStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShiftResponse {
    private Long id;
    private Long userId;
    private String userName;
    private ShiftStatus status;
    private LocalDateTime openedAt;
    private LocalDateTime closedAt;
    private BigDecimal openingFloat;
    private BigDecimal cashSalesTotal;
    private BigDecimal cashRefundsTotal;
    private BigDecimal cashInTotal;
    private BigDecimal cashOutTotal;
    private BigDecimal expectedCash;
    private BigDecimal countedCash;
    private BigDecimal variance;
    private BigDecimal cardSalesTotal;
    private BigDecimal lankaQrSalesTotal;
    private BigDecimal bankTransferSalesTotal;
    private long totalOrders;
    private String notes;
    private List<MovementItem> movements;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MovementItem {
        private Long id;
        private CashMovementType type;
        private BigDecimal amount;
        private String reason;
        private LocalDateTime createdAt;
    }
}
