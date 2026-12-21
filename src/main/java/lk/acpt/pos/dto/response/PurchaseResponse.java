package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.PurchasePaymentStatus;
import lk.acpt.pos.enums.Unit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseResponse {
    private Long id;
    private String purchaseNo;
    private Long supplierId;
    private String supplierName;
    private String invoiceNo;
    private LocalDate purchaseDate;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal balanceDue;
    private PurchasePaymentStatus paymentStatus;
    private String notes;
    private String createdByName;
    private LocalDateTime createdAt;
    private List<PurchaseItemResponse> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PurchaseItemResponse {
        private Long id;
        private Long ingredientId;
        private String ingredientName;
        private Unit unit;
        private BigDecimal quantity;
        private BigDecimal unitCost;
        private BigDecimal lineTotal;
    }
}
