package lk.acpt.pos.dto.response;

import lk.acpt.pos.enums.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponse {
    private Long id;
    private Long menuItemId;
    private String itemName;
    private String portionName;
    private String modifiersSummary;
    private BigDecimal modifiersPrice;
    private String kitchenNote;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal lineSubtotal;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal discountAmount;
    private BigDecimal lineTotal;
}
