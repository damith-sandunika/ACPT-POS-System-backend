package lk.acpt.pos.dto.response;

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
public class OrderCalculationResponse {

    private List<CalculatedItem> items;
    private BigDecimal grossTotal;
    private BigDecimal itemDiscountTotal;
    private BigDecimal subTotal;
    private BigDecimal billDiscountAmount;
    private BigDecimal netAmount;
    private BigDecimal serviceChargePercent;
    private BigDecimal serviceChargeAmount;
    private BigDecimal grandTotal;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CalculatedItem {
        private Long menuItemId;
        private String itemName;
        private String portionName;
        private String modifiersSummary;
        private BigDecimal unitPrice;
        private int quantity;
        private BigDecimal lineSubtotal;
        private BigDecimal discountAmount;
        private BigDecimal lineTotal;
    }
}
