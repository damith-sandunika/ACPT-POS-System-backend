package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.OrderCreateRequest;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.enums.DiscountType;
import lk.acpt.pos.enums.Role;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface PricingService {

    PricingResult calculate(
            OrderCreateRequest request,
            Map<Long, MenuItem> menuItemsById,
            Settings settings,
            Role userRole
    );

    @Getter
    @Builder
    class PricingResult {
        private final List<PricedLine> lines;
        private final BigDecimal grossTotal;
        private final BigDecimal itemDiscountTotal;
        private final BigDecimal subTotal;
        private final DiscountType billDiscountType;
        private final BigDecimal billDiscountValue;
        private final BigDecimal billDiscountAmount;
        private final BigDecimal netAmount;
        private final BigDecimal serviceChargePercent;
        private final BigDecimal serviceChargeAmount;
        private final BigDecimal grandTotal;
        private final BigDecimal totalCost;
    }

    @Getter
    @Builder
    class PricedLine {
        private final MenuItem menuItem;
        private final String itemName;
        private final String portionName;
        private final String modifiersSummary;
        private final BigDecimal modifiersPrice;
        private final BigDecimal modifiersCost;
        private final String kitchenNote;
        private final BigDecimal recipeMultiplier;
        private final BigDecimal unitPrice;
        private final BigDecimal unitCost;
        private final int quantity;
        private final BigDecimal lineSubtotal;
        private final DiscountType discountType;
        private final BigDecimal discountValue;
        private final BigDecimal discountAmount;
        private final BigDecimal lineTotal;
        private final BigDecimal allocatedBillDiscount;
        private final BigDecimal lineCost;
    }
}
