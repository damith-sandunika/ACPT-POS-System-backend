package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.PurchasePaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseSummaryResponse {
    private Long id;
    private String purchaseNo;
    private Long supplierId;
    private String supplierName;
    private String invoiceNo;
    private LocalDate purchaseDate;
    private int itemCount;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal balanceDue;
    private PurchasePaymentStatus paymentStatus;
    private LocalDateTime createdAt;
}
